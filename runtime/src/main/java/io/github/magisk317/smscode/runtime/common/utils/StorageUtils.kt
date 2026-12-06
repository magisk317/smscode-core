package io.github.magisk317.smscode.runtime.common.utils

import android.content.Context
import android.os.Environment
import java.io.File

/**
 * Utils for storage.
 */
object StorageUtils {

    private const val LOG_DIR_NAME = "log"
    private const val CRASH_DIR_NAME = "crash"

    /**
     * Export directories written by releases that named the archive after one specific host
     * app. The name now follows the product token, so these are only ever cleared.
     */
    private val LEGACY_PRIVATE_LOG_EXPORT_DIR_NAMES = listOf("xsms_logs")

    /**
     * 获取日志路径
     */
    @JvmStatic
    fun getLogDir(context: Context): File? = ensurePrivateSubDir(context, LOG_DIR_NAME)

    /**
     * 获取Crash日志路径
     */
    @JvmStatic
    fun getCrashLogDir(context: Context): File? = ensurePrivateSubDir(context, CRASH_DIR_NAME)

    /**
     * 获取日志导出目录（应用私有）
     */
    @JvmStatic
    fun getPrivateLogExportDir(context: Context, dirName: String): File = ensurePrivateSubDir(
        context,
        dirName,
    ) ?: File(context.filesDir, dirName)

    @JvmStatic
    fun getLegacyPrivateLogExportDirs(context: Context, currentDirName: String): List<File> =
        LEGACY_PRIVATE_LOG_EXPORT_DIR_NAMES
            .filter { it != currentDirName }
            .map { name -> File(context.filesDir, name) }
            .filter { it.exists() }

    @JvmStatic
    fun getFilesDir(context: Context): File {
        val internalFilesDir = context.filesDir
        if (!internalFilesDir.exists()) internalFilesDir.mkdirs()
        migrateLegacyExternalFiles(context, internalFilesDir)
        return internalFilesDir
    }

    private fun migrateLegacyExternalFiles(context: Context, target: File) {
        val marker = File(context.noBackupFilesDir, ".external-storage-migrated")
        if (marker.exists()) return
        val legacy = File(
            Environment.getExternalStorageDirectory(),
            "Android/data/${context.packageName}/files",
        )
        if (!legacy.isDirectory || legacy.canonicalFile == target.canonicalFile) {
            marker.parentFile?.mkdirs()
            marker.writeText("migrated")
            return
        }
        runCatching {
            fun merge(source: File, destination: File) {
                if (source.isDirectory) {
                    if (!destination.exists()) destination.mkdirs()
                    require(destination.isDirectory) { "migration target is not a directory" }
                    source.listFiles().orEmpty().forEach { child ->
                        merge(child, File(destination, child.name))
                    }
                } else {
                    if (!destination.exists()) {
                        source.copyTo(destination)
                    } else {
                        require(source.length() == destination.length()) { "migration target differs" }
                        require(source.readBytes().contentEquals(destination.readBytes())) {
                            "migration target content differs"
                        }
                    }
                }
            }
            merge(legacy, target)
            require(legacy.listFiles().orEmpty().all { child ->
                val destination = File(target, child.name)
                if (child.isDirectory) destination.exists() && destination.isDirectory
                else destination.isFile && child.length() == destination.length() &&
                    child.readBytes().contentEquals(destination.readBytes())
            }) { "migration verification failed" }
            legacy.deleteRecursively()
            marker.parentFile?.mkdirs()
            marker.writeText("migrated")
        }.onFailure { error ->
            BuildChannelLog.w("XSmsCode", "legacy external data migration failed: ${error.javaClass.simpleName}")
        }
    }

    private fun ensurePrivateSubDir(context: Context, name: String): File? {
        val baseDir = runCatching { context.filesDir }.getOrNull() ?: return null
        val dir = File(baseDir, name)
        if (!dir.exists() && !dir.mkdirs()) {
            return null
        }
        return dir
    }


}

