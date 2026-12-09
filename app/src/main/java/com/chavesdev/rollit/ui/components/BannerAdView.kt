package com.chavesdev.rollit.ui.components

import android.app.Activity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError

/**
 * Composable component rendering a Google AdMob Banner Ad at the bottom of the screen using ads-mobile-sdk.
 */
@Composable
fun BannerAdView(
    modifier: Modifier = Modifier,
    adUnitId: String,
) {
    val context = LocalContext.current
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .wrapContentHeight(),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                AdView(ctx).apply {
                    val request = BannerAdRequest.Builder(adUnitId, AdSize.BANNER).build()
                    loadAd(
                        request,
                        object : AdLoadCallback<BannerAd> {
                            override fun onAdLoaded(ad: BannerAd) {
                                val activity = ctx as? Activity ?: (context as? Activity)
                                if (activity != null) {
                                    registerBannerAd(ad, activity)
                                }
                            }

                            override fun onAdFailedToLoad(adError: LoadAdError) {
                                // Handle failure if needed
                            }
                        },
                    )
                }
            },
            onRelease = { adView ->
                adView.destroy()
            },
        )
    }
}
