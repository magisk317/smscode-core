package io.github.magisk317.smscode.db.dao

import androidx.room.*
import io.github.magisk317.smscode.db.entity.AutoInputEvent
import io.github.magisk317.xposed.runtime.contract.autoinput.AutoInputResultBroadcastContract

@Dao
interface AutoInputEventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: AutoInputEvent): Long

    @Query("UPDATE auto_input_event SET success = :success, fail_reason = :reason WHERE id = :id")
    suspend fun updateResult(id: Long, success: Boolean, reason: String?): Int

    @Query(
        """
        INSERT OR REPLACE INTO auto_input_event (id, code_length, success, fail_reason, attempt_at)
        VALUES (:id, :codeLength, :success, :reason, :attemptAt)
        """,
    )
    suspend fun upsertResult(
        id: Long,
        codeLength: Int,
        success: Boolean,
        reason: String?,
        attemptAt: Long = System.currentTimeMillis(),
    ): Long

    @Query("SELECT COUNT(*) FROM auto_input_event WHERE attempt_at >= :fromMs")
    suspend fun countAttempts(fromMs: Long): Long

    @Query("SELECT COUNT(*) FROM auto_input_event WHERE attempt_at >= :fromMs AND success = 1")
    suspend fun countSuccess(fromMs: Long): Long

    /**
     * Deliberate refusals to type are excluded: a row carrying
     * `no_injectable_window` records that the injector stayed out of a
     * launcher's way, which is not a failed input. The predicate comes from
     * [AutoInputResultBroadcastContract.EXCLUDE_INTENTIONAL_REFUSALS_SQL] so the
     * reason constant and this query cannot drift apart.
     */
    @Query(
        """
        SELECT COUNT(*) FROM auto_input_event
        WHERE attempt_at >= :fromMs AND success = 0
        """ + AutoInputResultBroadcastContract.EXCLUDE_INTENTIONAL_REFUSALS_SQL,
    )
    suspend fun countFailed(fromMs: Long): Long
}
