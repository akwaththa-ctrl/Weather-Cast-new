package com.example.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ApkShareHelper {

    const val SHARE_DIR_NAME = "shared_apks"
    const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    fun buildShareApkFileName(versionName: String): String {
        val sanitized = versionName.trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('_')
            .ifBlank { "1.0" }
        return "Weather_Cast_v$sanitized.apk"
    }

    fun copyApkToShareCache(
        sourceApkFile: File,
        cacheDir: File,
        versionName: String
    ): File? {
        if (!sourceApkFile.exists() || !sourceApkFile.isFile || !sourceApkFile.canRead()) {
            return null
        }
        val targetDir = File(cacheDir, SHARE_DIR_NAME)
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            return null
        }

        // Remove any previously generated APK files in the share cache folder
        targetDir.listFiles()?.forEach { existing ->
            if (existing.isFile && existing.name.endsWith(".apk", ignoreCase = true)) {
                existing.delete()
            }
        }

        val targetFile = File(targetDir, buildShareApkFileName(versionName))
        return try {
            sourceApkFile.inputStream().use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (targetFile.exists() && targetFile.length() > 0L) targetFile else null
        } catch (_: Exception) {
            targetFile.delete()
            null
        }
    }

    fun resolveSourceApkFile(context: Context): File? {
        val appInfo = context.applicationInfo ?: return null
        val candidates = listOfNotNull(
            appInfo.sourceDir,
            appInfo.publicSourceDir
        )
        return candidates
            .map { File(it) }
            .firstOrNull { it.exists() && it.isFile && it.canRead() }
    }

    suspend fun createShareApkChooserIntent(
        context: Context,
        title: String,
        shareMessage: String,
        versionName: String = BuildConfig.VERSION_NAME
    ): Intent = withContext(Dispatchers.IO) {
        val generatedApk = runCatching {
            val sourceFile = resolveSourceApkFile(context)
            if (sourceFile != null) {
                copyApkToShareCache(
                    sourceApkFile = sourceFile,
                    cacheDir = context.cacheDir,
                    versionName = versionName
                )
            } else {
                null
            }
        }.getOrNull()

        if (generatedApk != null) {
            val authority = "${context.packageName}.fileprovider"
            val apkUri = runCatching {
                FileProvider.getUriForFile(context, authority, generatedApk)
            }.getOrNull()

            if (apkUri != null) {
                val apkIntent = Intent(Intent.ACTION_SEND).apply {
                    type = APK_MIME_TYPE
                    putExtra(Intent.EXTRA_STREAM, apkUri)
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    if (shareMessage.isNotBlank()) {
                        putExtra(Intent.EXTRA_TEXT, shareMessage)
                    }
                    clipData = ClipData.newRawUri(generatedApk.name, apkUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                return@withContext Intent.createChooser(apkIntent, title).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }

        val textFallbackIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, shareMessage.ifBlank { title })
        }
        Intent.createChooser(textFallbackIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
