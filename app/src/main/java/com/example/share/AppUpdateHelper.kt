package com.example.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.model.AppUpdate

object AppUpdateHelper {

    fun findLatestAvailableUpdate(
        updates: List<AppUpdate>,
        currentVersionCode: Long
    ): AppUpdate? {
        return updates
            .filter { it.published && it.versionCode > currentVersionCode }
            .maxByOrNull { it.versionCode }
    }

    fun findLatestPublishedUpdate(updates: List<AppUpdate>): AppUpdate? {
        return updates
            .filter {
                it.published &&
                    it.updateUrl.trim().startsWith("https://", ignoreCase = true)
            }
            .maxByOrNull { it.versionCode }
    }

    fun buildShareMessageWithUpdateLink(
        baseMessage: String,
        latestUpdate: AppUpdate?,
        driveLinkLabel: String
    ): String {
        val cleanUrl = latestUpdate?.updateUrl?.trim().orEmpty()
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return baseMessage
        }
        val versionSuffix = latestUpdate?.versionName?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { " (v$it)" }
            .orEmpty()
        return "$baseMessage\n\n$driveLinkLabel$versionSuffix:\n$cleanUrl"
    }

    fun buildDriveOnlyShareText(latestUpdate: AppUpdate?): String {
        val cleanUrl = latestUpdate?.updateUrl?.trim().orEmpty()
        return if (cleanUrl.startsWith("https://", ignoreCase = true)) cleanUrl else ""
    }

    fun shouldAutoPromptUpdate(
        latestUpdate: AppUpdate?,
        dismissedUpdateId: String?
    ): Boolean {
        if (latestUpdate == null) return false
        return latestUpdate.mandatory || latestUpdate.id != dismissedUpdateId
    }

    fun safeOpenUpdateUrl(context: Context, rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        if (!clean.startsWith("https://") && !clean.startsWith("market://")) {
            return false
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
