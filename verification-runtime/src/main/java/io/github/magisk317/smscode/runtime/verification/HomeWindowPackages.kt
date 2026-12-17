package io.github.magisk317.smscode.runtime.verification

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock

/**
 * The packages that can answer as this device's home screen.
 *
 * Both products need the same answer: the accessibility path refuses to hunt for
 * editable nodes on a launcher (its search field would swallow the code), and the
 * window-settle retry treats a launcher window as "the target has not appeared
 * yet". Resolving it per code means a package-manager query on the receiver
 * thread, so the answer is cached per process - a launcher changes when the user
 * changes launcher, not between verification codes.
 *
 * An empty answer is never cached: a transient package-manager failure must not
 * blind the callers for the whole TTL, and the identity check still has its
 * launcher-name fallback.
 */
object HomeWindowPackages {
    private const val CACHE_TTL_MS = 600_000L

    @Volatile
    private var cachedPackages: Set<String> = emptySet()

    @Volatile
    private var resolvedAtMs = 0L

    fun resolve(context: Context): Set<String> {
        val cached = cachedPackages
        val now = SystemClock.elapsedRealtime()
        if (cached.isNotEmpty() && now - resolvedAtMs < CACHE_TTL_MS) return cached
        val resolved = queryHomePackages(context)
        if (resolved.isNotEmpty()) {
            cachedPackages = resolved
            resolvedAtMs = now
        }
        return resolved
    }

    /** Drops the cache, for callers that know the home identity changed. */
    fun invalidate() {
        cachedPackages = emptySet()
        resolvedAtMs = 0L
    }

    @SuppressLint("QueryPermissionsNeeded")
    private fun queryHomePackages(context: Context): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return runCatching {
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolved.mapNotNull { it.activityInfo?.packageName?.takeIf(String::isNotBlank) }.toSet()
        }.getOrDefault(emptySet())
    }
}
