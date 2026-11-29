package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.BuildConfig
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

data class InstalledApkInfo(
    val fileName: String,
    val sourceFile: File,
    val sizeBytes: Long,
    val hasSplitApks: Boolean
)

data class ExportApkResult(
    val fileName: String,
    val bytesWritten: Long,
    val hasSplitApks: Boolean
)

object StudioApkExporter {

    private const val BUFFER_SIZE = 32 * 1024

    fun getInstalledApkInfo(context: Context): InstalledApkInfo? {
        val appInfo = context.applicationInfo
        val sourcePath = appInfo.publicSourceDir?.takeIf { it.isNotBlank() } ?: appInfo.sourceDir
        if (sourcePath.isNullOrBlank()) return null

        val sourceFile = File(sourcePath)
        if (!sourceFile.exists() || !sourceFile.canRead() || sourceFile.length() <= 0L) {
            return null
        }

        val cleanVersion = BuildConfig.VERSION_NAME
            .trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "1.0" }
        val fileName = "Kangbas_Studio_v$cleanVersion.apk"
        val hasSplitApks = !appInfo.splitPublicSourceDirs.isNullOrEmpty()

        return InstalledApkInfo(
            fileName = fileName,
            sourceFile = sourceFile,
            sizeBytes = sourceFile.length(),
            hasSplitApks = hasSplitApks
        )
    }

    fun exportToUri(context: Context, uri: Uri): ExportApkResult {
        val info = getInstalledApkInfo(context)
            ?: error("File APK terpasang tidak ditemukan di perangkat ini.")
        var totalWritten = 0L
        context.contentResolver.openOutputStream(uri)?.use { out ->
            FileInputStream(info.sourceFile).use { input ->
                val buffer = ByteArray(BUFFER_SIZE)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    totalWritten += read
                }
            }
            out.flush()
        } ?: error("Tidak dapat membuka lokasi tujuan penyimpanan APK.")

        return ExportApkResult(
            fileName = info.fileName,
            bytesWritten = totalWritten,
            hasSplitApks = info.hasSplitApks
        )
    }

    fun prepareShareIntent(context: Context): Pair<Intent, ExportApkResult> {
        val info = getInstalledApkInfo(context)
            ?: error("File APK terpasang tidak ditemukan di perangkat ini.")
        val exportDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
        exportDir.listFiles()?.forEach { old ->
            if (old.name.endsWith(".apk", ignoreCase = true)) {
                old.delete()
            }
        }

        val targetFile = File(exportDir, info.fileName)
        var totalWritten = 0L
        FileInputStream(info.sourceFile).use { input ->
            FileOutputStream(targetFile).use { out ->
                val buffer = ByteArray(BUFFER_SIZE)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    totalWritten += read
                }
                out.flush()
            }
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            targetFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_SUBJECT, info.fileName)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(shareIntent, "Bagikan ${info.fileName}") to ExportApkResult(
            fileName = info.fileName,
            bytesWritten = totalWritten,
            hasSplitApks = info.hasSplitApks
        )
    }

    fun formatFileSize(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        }
    }
}
