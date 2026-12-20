package com.example.security

import android.content.Context
import android.content.Intent
import android.os.Debug
import android.provider.Settings

data class SecurityStatus(
    val isUsbDebuggingEnabled: Boolean = false,
    val isWirelessDebuggingEnabled: Boolean = false,
    val isDebuggerAttached: Boolean = false
) {
    val isBlocked: Boolean
        get() = isUsbDebuggingEnabled || isWirelessDebuggingEnabled || isDebuggerAttached
}

object SecurityInspector {

    fun evaluateFlags(
        adbGlobalValue: Int,
        adbSecureValue: Int,
        wirelessAdbValue: Int,
        debuggerAttached: Boolean
    ): SecurityStatus {
        return SecurityStatus(
            isUsbDebuggingEnabled = adbGlobalValue == 1 || adbSecureValue == 1,
            isWirelessDebuggingEnabled = wirelessAdbValue == 1,
            isDebuggerAttached = debuggerAttached
        )
    }

    @Suppress("DEPRECATION")
    fun inspect(context: Context): SecurityStatus {
        val resolver = context.contentResolver
        val adbGlobal = runCatching {
            Settings.Global.getInt(resolver, Settings.Global.ADB_ENABLED, 0)
        }.getOrDefault(0)
        val adbSecure = runCatching {
            Settings.Secure.getInt(resolver, Settings.Secure.ADB_ENABLED, 0)
        }.getOrDefault(0)
        val wirelessAdb = runCatching {
            Settings.Global.getInt(resolver, "adb_wifi_enabled", 0)
        }.getOrDefault(0)
        val debuggerAttached = runCatching {
            Debug.isDebuggerConnected() || Debug.waitingForDebugger()
        }.getOrDefault(false)

        return evaluateFlags(
            adbGlobalValue = adbGlobal,
            adbSecureValue = adbSecure,
            wirelessAdbValue = wirelessAdb,
            debuggerAttached = debuggerAttached
        )
    }

    fun openDeveloperSettings(context: Context) {
        val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(devIntent)
        } catch (_: Exception) {
            runCatching {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        }
    }
}
