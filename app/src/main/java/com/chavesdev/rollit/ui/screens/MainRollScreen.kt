package com.chavesdev.rollit.ui.screens

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chavesdev.rollit.R
import com.chavesdev.rollit.model.DiceRollHistoryItem
import com.chavesdev.rollit.model.DiceType
import com.chavesdev.rollit.model.RollResult
import com.chavesdev.rollit.ui.components.AnimatedDiceView3D
import com.chavesdev.rollit.ui.components.BannerAdView
import com.chavesdev.rollit.ui.components.RpgDicePanel
import com.chavesdev.rollit.ui.components.SettingsSheet
import com.chavesdev.rollit.ui.components.ShakeSensorEffect
import com.chavesdev.rollit.ui.components.UpdateAvailableSheet
import com.chavesdev.rollit.ui.theme.DeepNavyBackground
import com.chavesdev.rollit.ui.theme.RollitTheme
import com.chavesdev.rollit.viewmodel.RollTrigger
import com.chavesdev.rollit.viewmodel.RollUiState
import com.chavesdev.rollit.viewmodel.RollViewModel
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest

/** Set to true to start the ads SDK and bring back the banner and the support button in the top bar. */
internal const val SHOW_ADS = false

/**
 * Main Roll Screen composable bound to [RollViewModel].
 */
@Composable
fun MainRollScreen(
    viewModel: RollViewModel,
    onUpdateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var nativeAdState by remember { mutableStateOf<NativeAd?>(null) }
    var nativeAdIsDisposed by remember { mutableStateOf(false) }
    val adUnitId = stringResource(R.string.native_add_id)

    DisposableEffect(Unit) {
        // The support button only appears after an ad loads, so skipping the request also hides it.
        if (!SHOW_ADS) return@DisposableEffect onDispose { }

        val adRequest =
            NativeAdRequest
                .Builder(adUnitId, listOf(NativeAd.NativeAdType.NATIVE))
                .build()

        val adCallback =
            object : NativeAdLoaderCallback {
                override fun onNativeAdLoaded(nativeAd: NativeAd) {
                    Log.d("MainRollScreen", "Native ad loaded successfully.")
                    if (!nativeAdIsDisposed) {
                        nativeAdState = nativeAd
                        viewModel.showVolunteerButton()
                    } else {
                        nativeAd.destroy()
                    }
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Log.e("MainRollScreen", "Native ad failed to load: $adError")
                }
            }

        NativeAdLoader.load(adRequest, adCallback)

        onDispose {
            nativeAdIsDisposed = true
            nativeAdState?.destroy()
            nativeAdState = null
        }
    }

    if (uiState.showVolunteerScreen) {
        VolunteerSupportScreen(
            nativeAd = nativeAdState,
            onBackClick = { viewModel.showVolunteerScreen(false) },
            modifier = modifier,
        )
    } else {
        MainRollScreenContent(
            uiState = uiState,
            onSwipeRoll = { viewModel.triggerRoll(RollTrigger.GESTURE_SWIPE) },
            onShakeRoll = { viewModel.rollDice(RollTrigger.DEVICE_SHAKE) },
            onRpgModeToggle = viewModel::setRpgMode,
            onDiceTypeSelected = viewModel::selectDiceType,
            onVolunteerClick = { viewModel.showVolunteerScreen(true) },
            onShakeToggle = viewModel::setShakeEnabled,
            onSoundToggle = viewModel::setSoundEnabled,
            onHapticsToggle = viewModel::setHapticsEnabled,
            onSensitivityChange = viewModel::setShakeSensitivity,
            onUpdateClick = onUpdateClick,
            onUpdateDismiss = { viewModel.setUpdateAvailable(false) },
            modifier = modifier,
        )
    }
}

/**
 * Main Roll Screen stateless UI content for previewing and modularity.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainRollScreenContent(
    uiState: RollUiState,
    onSwipeRoll: () -> Unit,
    onShakeRoll: () -> Unit,
    onRpgModeToggle: (Boolean) -> Unit,
    onDiceTypeSelected: (DiceType) -> Unit,
    onVolunteerClick: () -> Unit,
    onShakeToggle: (Boolean) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onHapticsToggle: (Boolean) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onUpdateClick: () -> Unit,
    onUpdateDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSettingsSheet by remember { mutableStateOf(false) }

    // Sensor lifecycle integration for device shake gestures
    ShakeSensorEffect(
        isShakeEnabled = uiState.isShakeEnabled,
        sensitivity = uiState.shakeSensitivity,
        onShake = onShakeRoll,
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style =
                            MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                    )
                },
                actions = {
                    IconToggleButton(
                        checked = uiState.isRpgMode,
                        onCheckedChange = onRpgModeToggle,
                        colors =
                            IconButtonDefaults.iconToggleButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = stringResource(R.string.rpg_mode),
                        )
                    }
                    // Volunteer Activism Icon beside the settings icon
                    if (uiState.shouldShowVolunteerButton) {
                        IconButton(onClick = onVolunteerClick) {
                            Icon(
                                imageVector = Icons.Default.VolunteerActivism,
                                contentDescription = stringResource(R.string.volunteer_donation_title),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    IconButton(onClick = { showSettingsSheet = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.settings),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                    ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF0F172A), DeepNavyBackground),
                            radius = 1200f,
                        ),
                    ).padding(innerPadding)
                    .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Immersive Fullscreen Animated Dice View
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedDiceView3D(
                    diceType = uiState.selectedDiceType,
                    quantity = uiState.quantity,
                    isRolling = uiState.isRolling,
                    isSettling = uiState.isSettling,
                    currentResult = uiState.currentResult,
                    onSwipeRoll = onSwipeRoll,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            AnimatedVisibility(
                visible = uiState.isRpgMode,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                RpgDicePanel(
                    selectedDiceType = uiState.selectedDiceType,
                    onDiceTypeSelected = onDiceTypeSelected,
                )
            }

            // Banner Ad at the bottom of the screen
            if (SHOW_ADS) {
                BannerAdView(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    adUnitId = stringResource(R.string.banner_home_bottom),
                )
            }
        }

        // Settings Bottom Sheet
        if (showSettingsSheet) {
            SettingsSheet(
                isShakeEnabled = uiState.isShakeEnabled,
                isSoundEnabled = uiState.isSoundEnabled,
                isHapticsEnabled = uiState.isHapticsEnabled,
                shakeSensitivity = uiState.shakeSensitivity,
                onShakeToggle = onShakeToggle,
                onSoundToggle = onSoundToggle,
                onHapticsToggle = onHapticsToggle,
                onSensitivityChange = onSensitivityChange,
                onDismissRequest = { showSettingsSheet = false },
            )
        }

        // Update Available Bottom Sheet
        if (uiState.isUpdateAvailable) {
            UpdateAvailableSheet(
                onUpdateClick = onUpdateClick,
                onDismissRequest = onUpdateDismiss,
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainRollScreenPreview() {
    val sampleRoll =
        RollResult(
            diceType = DiceType.D20,
            quantity = 1,
            rolls = listOf(20),
            modifier = 3,
            label = "Attack Roll",
        )
    val sampleState =
        RollUiState(
            selectedDiceType = DiceType.D20,
            isRpgMode = true,
            quantity = 1,
            modifier = 3,
            currentResult = sampleRoll,
            history =
                listOf(
                    DiceRollHistoryItem(
                        rollResult = sampleRoll,
                        presetName = "Attack Roll",
                        isFavorite = true,
                    ),
                ),
        )

    RollitTheme {
        MainRollScreenContent(
            uiState = sampleState,
            onSwipeRoll = {},
            onShakeRoll = {},
            onRpgModeToggle = {},
            onDiceTypeSelected = {},
            onVolunteerClick = {},
            onShakeToggle = {},
            onSoundToggle = {},
            onHapticsToggle = {},
            onSensitivityChange = {},
            onUpdateClick = {},
            onUpdateDismiss = {},
        )
    }
}
