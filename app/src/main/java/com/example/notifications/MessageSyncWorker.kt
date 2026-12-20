package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AdminRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class MessageSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val currentUser = Firebase.auth.currentUser ?: return Result.success()
        val settingsStore = SettingsDataStore(applicationContext)
        val settings = settingsStore.settingsFlow.first()
        val alreadyNotified = settingsStore.notifiedIdsFlow.first()
        val adminRepo = AdminRepository(applicationContext)
        val isAdmin = adminRepo.isBootstrappedAdmin(currentUser)

        val snapshot = adminRepo.fetchNotificationSnapshot(currentUser.uid, isAdmin)
        val helper = WeatherNotificationHelper(applicationContext)
        val newlySeen = helper.dispatchAdminUpdateNotifications(
            announcements = snapshot.announcements,
            messages = snapshot.messages,
            appUpdates = snapshot.appUpdates,
            alreadyNotifiedIds = alreadyNotified,
            language = settings.language,
            postSystemNotifications = true
        )
        settingsStore.addNotifiedIds(newlySeen)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "lanka_weather_admin_message_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<MessageSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
