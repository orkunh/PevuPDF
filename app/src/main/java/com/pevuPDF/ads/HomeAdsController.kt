package com.pevuPDF.ads

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.android.gms.ads.*
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.ump.*
import com.pevuPDF.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.Closeable

/** Activity-owned: no document metadata is sent to the advertising SDK. */
class HomeAdsController(private val activity: ComponentActivity) : Closeable {
    private val consent = UserMessagingPlatform.getConsentInformation(activity)
    var nativeAd by mutableStateOf<NativeAd?>(null)
        private set
    var privacyOptionsRequired by mutableStateOf(false)
        private set
    private var closed = false
    private var homeVisible = false
    private var consentRequested = false
    private var consentUpdated = false
    private var formPending = false
    private var formShowing = false
    private var pendingForm: ConsentForm? = null
    private var initializing = false
    private var initialized = false
    private var attempted = false
    private var loadedAt = 0L
    private val alive get() = !closed && !activity.isFinishing && !activity.isDestroyed
    private val foreground get() = activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
    private val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME && homeVisible) setHomeVisible(true)
        if (event == Lifecycle.Event.ON_DESTROY) close()
    }
    init { activity.lifecycle.addObserver(observer) }

    fun setHomeVisible(visible: Boolean) {
        homeVisible = visible
        if (!visible || !alive || !foreground || !BuildConfig.ADS_ENABLED) return
        if (nativeAd != null && android.os.SystemClock.elapsedRealtime() - loadedAt >= 55 * 60_000L) {
            discardAd(); attempted = false
        }
        if (!consentRequested) {
            consentRequested = true
            consent.requestConsentInfoUpdate(activity, ConsentRequestParameters.Builder().build(), {
                if (alive) {
                    consentUpdated = true; refreshPrivacyOptions(); formPending = true
                    continueOnHome()
                }
            }, { error ->
                if (BuildConfig.DEBUG) android.util.Log.d("PevuAds", "Consent update: ${error.errorCode}: ${error.message}")
                if (alive) { consentUpdated = true; refreshPrivacyOptions(); continueOnHome() }
            })
        } else continueOnHome()
    }

    private fun refreshPrivacyOptions() {
        privacyOptionsRequired = consent.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun continueOnHome() {
        if (!alive || !foreground || !homeVisible || !consentUpdated || formShowing) return
        val readyForm = pendingForm
        if (readyForm != null) {
            pendingForm = null; formShowing = true
            readyForm.show(activity) {
                if (alive) { formShowing = false; refreshPrivacyOptions(); maybeLoad() }
            }
        } else if (formPending && consent.consentStatus == ConsentInformation.ConsentStatus.REQUIRED) {
            formPending = false; formShowing = true
            // Loading and presenting are separate: navigating into a PDF while it loads
            // must never cause a delayed form to cover the document.
            UserMessagingPlatform.loadConsentForm(activity, { form ->
                if (alive) { formShowing = false; pendingForm = form; continueOnHome() }
            }, {
                if (alive) { formShowing = false; refreshPrivacyOptions(); maybeLoad() }
            })
        } else { formPending = false; maybeLoad() }
    }

    private fun maybeLoad() {
        if (!alive || !foreground || !homeVisible || formShowing || !consentUpdated || !consent.canRequestAds() || attempted) return
        if (!initialized) {
            if (initializing) return
            initializing = true
            activity.lifecycleScope.launch(Dispatchers.IO) {
                MobileAds.initialize(activity.applicationContext) {
                    activity.runOnUiThread { if (alive) { initialized = true; initializing = false; maybeLoad() } }
                }
            }
            return
        }
        attempted = true
        AdLoader.Builder(activity, BuildConfig.HOME_NATIVE_AD_UNIT_ID)
            .forNativeAd { ad ->
                if (!alive || !consent.canRequestAds()) ad.destroy()
                else { discardAd(); nativeAd = ad; loadedAt = android.os.SystemClock.elapsedRealtime()
                    if (BuildConfig.DEBUG) android.util.Log.d("PevuAds", "Native test ad loaded")
                }
            }
            .withNativeAdOptions(NativeAdOptions.Builder()
                .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                .setVideoOptions(VideoOptions.Builder().setStartMuted(true).build()).build())
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    if (BuildConfig.DEBUG) android.util.Log.d("PevuAds", "Native ad load: ${error.code}: ${error.message}")
                    if (alive) discardAd()
                }
            }).build().loadAd(AdRequest.Builder().build())
    }

    fun showPrivacyOptions() {
        if (!alive || !foreground || !privacyOptionsRequired || formShowing) return
        discardAd(); attempted = false; formShowing = true
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            if (alive) { formShowing = false; refreshPrivacyOptions(); maybeLoad() }
        }
    }

    private fun discardAd() { nativeAd?.destroy(); nativeAd = null }
    override fun close() { closed = true; homeVisible = false; pendingForm = null; activity.lifecycle.removeObserver(observer); discardAd() }
}
