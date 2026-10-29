package com.pevuPDF.ads

import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.nativead.*
import com.pevuPDF.R

/** Clicks, impressions and AdChoices belong to the SDK, never custom click handlers. */
@Composable
fun HomeNativeAdCard(ad: NativeAd?) {
    if (ad == null) return
    val colors = MaterialTheme.colorScheme
    key(ad, colors.surfaceVariant.toArgb(), colors.onSurface.toArgb()) {
        Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)) {
            AndroidView(modifier = Modifier.fillMaxWidth(), factory = { context ->
                (LayoutInflater.from(context).inflate(R.layout.home_native_ad, null) as NativeAdView).apply {
                    fun text(id: Int, value: String?): TextView = findViewById<TextView>(id).apply {
                        text = value; visibility = if (value.isNullOrBlank()) View.GONE else View.VISIBLE
                        setTextColor(colors.onSurface.toArgb())
                    }
                    findViewById<TextView>(R.id.ad_badge).setTextColor(colors.onSurfaceVariant.toArgb())
                    headlineView = text(R.id.ad_headline, ad.headline)
                    bodyView = text(R.id.ad_body, ad.body)
                    advertiserView = text(R.id.ad_advertiser, ad.advertiser)
                    iconView = findViewById<ImageView>(R.id.ad_icon).apply {
                        setImageDrawable(ad.icon?.drawable); visibility = if (ad.icon == null) View.GONE else View.VISIBLE
                    }
                    callToActionView = text(R.id.ad_action, ad.callToAction)
                    (callToActionView as TextView).apply {
                        setTextColor(colors.onPrimary.toArgb())
                        backgroundTintList = android.content.res.ColorStateList.valueOf(colors.primary.toArgb())
                    }
                    mediaView = findViewById<MediaView>(R.id.ad_media).apply {
                        mediaContent = ad.mediaContent
                        setImageScaleType(ImageView.ScaleType.FIT_CENTER)
                        visibility = if (ad.mediaContent == null) View.GONE else View.VISIBLE
                    }
                    setNativeAd(ad)
                }
            }, onReset = null, onRelease = { it.destroy() })
        }
    }
}
