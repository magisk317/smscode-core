package io.github.magisk317.smscode.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.magisk317.smscode.db.entity.SmsBlacklistHit
import kotlinx.coroutines.flow.Flow

/**
 * Hit-log access shared by every host. Retention (the enable gate and the
 * history limit feeding [trimToLimit]) is host-owned because each host reads
 * it from its own preference store.
 */
@Dao
interface SmsBlacklistHitDao {
    @Query("SELECT * FROM sms_blacklist_hit ORDER BY created_at DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<SmsBlacklistHit>

    @Query("SELECT * FROM sms_blacklist_hit ORDER BY created_at DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SmsBlacklistHit>>

    /**
     * REPLACE on the unique (event_id, source) pair is deliberate: a replay of
     * the same event refreshes the row instead of failing or duplicating it.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(hit: SmsBlacklistHit): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(hits: List<SmsBlacklistHit>)

    @Delete
    suspend fun deleteAll(hits: List<SmsBlacklistHit>)

    @Query("DELETE FROM sms_blacklist_hit WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query(
        "DELETE FROM sms_blacklist_hit WHERE id NOT IN (" +
            "SELECT id FROM sms_blacklist_hit ORDER BY created_at DESC LIMIT :limit" +
            ")",
    )
    suspend fun trimToLimit(limit: Int)

    @Query("DELETE FROM sms_blacklist_hit")
    suspend fun clearAll()
}
