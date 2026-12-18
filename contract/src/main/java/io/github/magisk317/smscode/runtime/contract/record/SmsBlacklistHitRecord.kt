package io.github.magisk317.smscode.runtime.contract.record

/**
 * One blacklist enforcement hit: which entry matched which sender/body, and
 * which action the entry asked for.
 *
 * The field set deliberately mirrors the forward engine's read-side hit-data
 * surface so a host can satisfy that repository contract by mapping this
 * record, instead of letting a second definition drift inside the host. Hosts
 * persist it through the shared `SmsBlacklistHit` entity (db module) and surface it in
 * their own hit-list UI; who records a hit and how it travels cross-process
 * stays host-owned.
 */
interface SmsBlacklistHitRecord {
    val id: Long
    val eventId: String
    val source: String
    val sender: String?
    val body: String?
    val smsDate: Long
    val matchType: String?
    val pattern: String?
    val actionDelete: Boolean
    val actionBlock: Boolean
    val blockReason: String?
    val createdAt: Long
}
