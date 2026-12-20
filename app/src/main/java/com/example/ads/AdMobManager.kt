package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object AdMobManager {

    private const val TAG = "AdMobManager"

    const val DEFAULT_BANNER_UNIT_ID = "ca-app-pub-2576634625134564/6756790977"
    const val DEFAULT_INTERSTITIAL_UNIT_ID = "ca-app-pub-2576634625134564/2218780164"
    const val INTERSTITIAL_COOLDOWN_MS = 180_000L

    @Volatile
    private var sdkInitialized = false

    @Volatile
    private var interstitialAd: InterstitialAd? = null

    @Volatile
    private var isLoadingInterstitial = false

    @Volatile
    private var lastInterstitialShownMs: Long = 0L

    fun resolveAdUnitId(configuredValue: String?, fallbackId: String): String {
        val trimmed = configuredValue?.trim().orEmpty()
        return if (trimmed.startsWith("ca-app-pub-")) trimmed else fallbackId
    }

    fun bannerAdUnitId(context: Context): String {
        val fromRes = runCatching { context.getString(R.string.admob_banner_unit_id) }.getOrNull()
        return resolveAdUnitId(fromRes, DEFAULT_BANNER_UNIT_ID)
    }

    fun interstitialAdUnitId(context: Context): String {
        val fromRes = runCatching { context.getString(R.string.admob_interstitial_unit_id) }.getOrNull()
        return resolveAdUnitId(fromRes, DEFAULT_INTERSTITIAL_UNIT_ID)
    }

    fun shouldShowInterstitial(
        lastShownEpochMs: Long,
        nowEpochMs: Long,
        isBlocked: Boolean,
        isSpeaking: Boolean,
        isAdmin: Boolean,
        cooldownMs: Long = INTERSTITIAL_COOLDOWN_MS
    ): Boolean {
        if (isBlocked || isSpeaking || isAdmin) return false
        if (lastShownEpochMs == 0L) return true
        return (nowEpochMs - lastShownEpochMs) >= cooldownMs
    }

    fun initialize(context: Context) {
        if (sdkInitialized) return
        val appContext = context.applicationContext
        runCatching {
            MobileAds.initialize(appContext) {
                sdkInitialized = true
                Handler(Looper.getMainLooper()).post { loadInterstitial(appContext) }
            }
        }.onFailure { err ->
            Log.w(TAG, "AdMob initialization skipped or failed", err)
        }
    }

    fun loadInterstitial(context: Context) {
        if (!sdkInitialized || interstitialAd != null || isLoadingInterstitial) return
        isLoadingInterstitial = true
        val appContext = context.applicationContext
        val request = AdRequest.Builder().build()

        runCatching {
            InterstitialAd.load(
                appContext,
                interstitialAdUnitId(appContext),
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoadingInterstitial = false
                    }

                    override fun onAdFailedToLoad(loadError: LoadAdError) {
                        interstitialAd = null
                        isLoadingInterstitial = false
                        Log.d(TAG, "Interstitial failed to load: ${loadError.message}")
                    }
                }
            )
        }.onFailure {
            isLoadingInterstitial = false
        }
    }

    fun maybeShowInterstitial(
        activity: Activity?,
        isBlocked: Boolean,
        isSpeaking: Boolean,
        isAdmin: Boolean,
        onFinished: () -> Unit = {}
    ) {
        if (activity == null) {
            onFinished()
            return
        }
        val now = System.currentTimeMillis()
        if (!shouldShowInterstitial(lastInterstitialShownMs, now, isBlocked, isSpeaking, isAdmin)) {
            onFinished()
            return
        }
        val ad = interstitialAd
        if (ad == null) {
            loadInterstitial(activity)
            onFinished()
            return
        }

        lastInterstitialShownMs = now
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                loadInterstitial(activity)
                onFinished()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                loadInterstitial(activity)
                onFinished()
            }
        }
        ad.show(activity)
    }
}
