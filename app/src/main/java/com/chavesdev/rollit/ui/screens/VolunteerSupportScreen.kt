package com.chavesdev.rollit.ui.screens

import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.VideoOptions
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest

/**
 * Full screen Volunteer / Support screen showing the message "Seeing this helps the app to keep alive"
 * and an AdMob Native Ad.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolunteerSupportScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.volunteer_donation_title),
                        style =
                            MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Text on top as requested
            Text(
                text = stringResource(R.string.volunteer_donation_header),
                style =
                    MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    ),
                modifier = Modifier.padding(20.dp),
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Native Ad Container
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                NativeAdLoader()
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun NativeAdLoader() {
    var nativeAdState by remember { mutableStateOf<NativeAd?>(null) }
    var nativeAdIsDisposed by remember { mutableStateOf(false) }

    // State for ad loading options.
//    var requestVideo by remember { mutableStateOf(false) }
    var startMuted by remember { mutableStateOf(true) }
    val adUnitId = stringResource(R.string.native_add_id)

    /** Loads a native ad based on the current configuration. */
    fun loadAd() {
//        val adUnitId = if (requestVideo) VIDEO_AD_UNIT_ID else IMAGE_AD_UNIT_ID

        val videoOptions: VideoOptions = VideoOptions.Builder().setStartMuted(startMuted).build()
        val adRequest =
            NativeAdRequest
                .Builder(adUnitId, listOf(NativeAd.NativeAdType.NATIVE))
                .setVideoOptions(videoOptions)
                .build()
        val adCallback =
            object : NativeAdLoaderCallback {
                override fun onNativeAdLoaded(nativeAd: NativeAd) {
                    Log.d("Volunteer Screen", "Native ad loaded.")
                    // Update the state with the loaded ad, triggering a recomposition to display it.
                    if (!nativeAdIsDisposed) {
                        nativeAdState = nativeAd
                    } else {
                        // If the view is already gone, destroy the ad to prevent memory leaks.
                        nativeAd.destroy()
                    }
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Log.e("Volunteer Screen", "Native ad failed to load: $adError")
                }
            }
        NativeAdLoader.load(adRequest, adCallback)
    }

    // `DisposableEffect` cleans up resources when the composable leaves the screen.
    DisposableEffect(Unit) {
        onDispose {
            // This `onDispose` block runs on cleanup, destroying the ad to prevent memory leaks.
            nativeAdIsDisposed = true
            nativeAdState?.destroy()
            nativeAdState = null
        }
    }

    LaunchedEffect(Unit) {
        loadAd()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Renders the ad if it's loaded.
        nativeAdState?.let { DisplayNativeAdView(ad = it) }
    }
}

/** Displays the native ad content. */
@Composable
fun DisplayNativeAdView(ad: NativeAd) {
    // `NativeAdView` is a custom composable (in NativeComposableUtility.kt) that wraps the
    // SDK's `NativeAdView` for use in Compose.
    NativeAdView(ad) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth()) {
                // Check if ad assets are available before displaying them.
                ad.icon?.let { icon ->
                    NativeAdIconView(Modifier.padding(5.dp)) {
                        // Convert the drawable to a bitmap for the `Image` composable.
                        icon.drawable
                            ?.toBitmap()
                            ?.let { Image(bitmap = it.asImageBitmap(), "Icon") }
                    }
                }
                Column {
                    ad.headline?.let { NativeAdHeadlineView { Text(text = it) } }
                    ad.starRating?.let { NativeAdStarRatingView { Text(text = "Rated $it") } }
                }
            }

            // The MediaView must be at least 120x120 dp.
            // To ensure the MediaView consistently meets the size requirements for video ads,
            // use the aspectRatio modifier from Compose. This will force the composable to adhere to
            // the video's aspect ratio while respecting the width constraint.
            val mediaModifier =
                if (ad.mediaContent.hasVideoContent) {
                    val aspectRatio = ad.mediaContent.aspectRatio
                    Modifier
                        .fillMaxWidth()
                        .let {
                            // Enforce the aspect ratio if it's available, otherwise default to a 16:9 ratio
                            // to ensure a valid size.
                            if (aspectRatio > 0) it.aspectRatio(aspectRatio) else it.aspectRatio(16f / 9f)
                        }.heightIn(min = 120.dp) // Keep heightIn as a safeguard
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
