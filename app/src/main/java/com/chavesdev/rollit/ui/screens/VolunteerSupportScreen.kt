package com.chavesdev.rollit.ui.screens

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.chavesdev.rollit.R
import com.chavesdev.rollit.ui.ads.NativeAdBodyView
import com.chavesdev.rollit.ui.ads.NativeAdButton
import com.chavesdev.rollit.ui.ads.NativeAdCallToActionView
import com.chavesdev.rollit.ui.ads.NativeAdHeadlineView
import com.chavesdev.rollit.ui.ads.NativeAdIconView
import com.chavesdev.rollit.ui.ads.NativeAdMediaView
import com.chavesdev.rollit.ui.ads.NativeAdPriceView
import com.chavesdev.rollit.ui.ads.NativeAdStarRatingView
import com.chavesdev.rollit.ui.ads.NativeAdStoreView
import com.chavesdev.rollit.ui.ads.NativeAdView
import com.google.android.libraries.ads.mobile.sdk.common.VideoController
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full screen Volunteer / Support screen showing an AdMob Native Ad with a close button
 * that enables 3 seconds after the video starts.
 */
@Composable
fun VolunteerSupportScreen(
    nativeAd: NativeAd?,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isCloseEnabled by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Always available, so nobody gets stuck here if the ad video never starts.
    BackHandler(onBack = onBackClick)

    DisposableEffect(nativeAd) {
        var timerJob: Job? = null
        val ad = nativeAd

        fun startCloseTimer() {
            if (timerJob == null) {
                timerJob =
                    scope.launch {
                        delay(3000L)
                        isCloseEnabled = true
                    }
            }
        }

        if (ad != null) {
            val videoController = ad.mediaContent.videoController
            if (ad.mediaContent.hasVideoContent && videoController != null) {
                videoController.videoLifecycleCallbacks =
                    object : VideoController.VideoLifecycleCallbacks {
                        override fun onVideoStart() {
                            Log.d("VolunteerScreen", "Native ad video started.")
                            startCloseTimer()
                        }

                        override fun onVideoPlay() {
                            Log.d("VolunteerScreen", "Native ad video playing.")
                            startCloseTimer()
                        }

                        override fun onVideoEnd() {
                            Log.d("VolunteerScreen", "Native ad video finished.")
                            isCloseEnabled = true
                        }
                    }
            } else {
                // No video content (e.g. static image ad), enable close button immediately
                isCloseEnabled = true
            }
        } else {
            // Ad not loaded yet, allow user to close screen
            isCloseEnabled = true
        }

        onDispose {
            timerJob?.cancel()
            nativeAd?.mediaContent?.videoController?.videoLifecycleCallbacks = null
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Native Ad Container
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                if (nativeAd != null) {
                    DisplayNativeAdView(ad = nativeAd)
                } else {
                    CircularProgressIndicator()
                }
            }
        }

        // Close button at top right using statusBarsPadding
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(end = 16.dp, top = 8.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
            IconButton(
                onClick = onBackClick,
                enabled = isCloseEnabled,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close),
                    tint =
                        if (isCloseEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        },
                )
            }
        }
    }
}

/** Displays the native ad content. */
@Composable
fun DisplayNativeAdView(ad: NativeAd) {
    NativeAdView(ad) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                ad.icon?.let { icon ->
                    NativeAdIconView(Modifier.padding(5.dp)) {
                        icon.drawable
                            ?.toBitmap()
                            ?.let { Image(bitmap = it.asImageBitmap(), contentDescription = stringResource(R.string.ad_icon)) }
                    }
                }
                Column {
                    ad.headline?.let { NativeAdHeadlineView { Text(text = it) } }
                    ad.starRating?.let { NativeAdStarRatingView { Text(text = stringResource(R.string.ad_rating_format, it.toString())) } }
                }
            }

            val mediaModifier =
                if (ad.mediaContent.hasVideoContent) {
                    val aspectRatio = ad.mediaContent.aspectRatio
                    Modifier
                        .fillMaxWidth()
                        .let {
                            if (aspectRatio > 0) it.aspectRatio(aspectRatio) else it.aspectRatio(16f / 9f)
                        }.heightIn(min = 120.dp)
                        .padding(vertical = 5.dp)
                } else {
                    Modifier.fillMaxWidth().padding(vertical = 5.dp)
                }
            NativeAdMediaView(modifier = mediaModifier)

            ad.body?.let { NativeAdBodyView(modifier = Modifier.padding(5.dp)) { Text(text = it) } }

            Row(
                Modifier.align(Alignment.End).padding(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ad.price?.let { NativeAdPriceView(Modifier.padding(5.dp)) { Text(text = it) } }
                ad.store?.let { NativeAdStoreView(Modifier.padding(5.dp)) { Text(text = it) } }
                ad.callToAction?.let {
                    NativeAdCallToActionView(Modifier.padding(5.dp)) { NativeAdButton(text = it) }
                }
            }
        }
    }
}

@Preview
@Composable
fun VolunteerSupportPreview() {
    MaterialTheme {
        VolunteerSupportScreen(nativeAd = null, onBackClick = {})
    }
}
