// The file name starts with a digit, which ktlint's PascalCase file name rule rejects.
@file:Suppress("ktlint:standard:filename")

package com.chavesdev.rollit.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chavesdev.rollit.R
import com.chavesdev.rollit.model.DiceType
import com.chavesdev.rollit.model.RollResult
import com.chavesdev.rollit.ui.theme.RollitTheme
import com.google.android.filament.MaterialInstance
import io.github.sceneview.SceneScope
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelInstance
import io.github.sceneview.rememberModelLoader
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SETTLE_DURATION_MS = 700
private const val BODY_MATERIAL = "Body"
private const val PERCENTILE_SCALE = 0.7f
private const val PERCENTILE_OFFSET = 0.42f

private val DieColor = Color(0xFFF8FAFC)
private val NumberColor = Color(0xFF003355)
private val CritHitDieColor = Color(0xFF3D8C31)

/**
 * Interactive dice box that renders real 3D models (GLB meshes) with SceneView/Filament.
 *
 * The die spins while [isRolling] is true. When the result arrives it decelerates and lands on the
 * rolled face, and only then is the total announced.
 */
@Composable
fun AnimatedDiceView3D(
    diceType: DiceType,
    quantity: Int,
    isRolling: Boolean,
    currentResult: RollResult?,
    onSwipeRoll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isSettled by remember(diceType) { mutableStateOf(!isRolling) }
    LaunchedEffect(diceType, isRolling) {
        if (isRolling) {
            isSettled = false
        } else if (!isSettled) {
            delay(SETTLE_DURATION_MS.toLong())
            isSettled = true
        }
    }

    val isBusy = isRolling || !isSettled
    val value =
        currentResult
            ?.takeIf { it.diceType == diceType && it.quantity == quantity }
            ?.rolls
            ?.firstOrNull()
            ?: diceType.sides
    val isCritHit = !isBusy && currentResult?.isCriticalHit == true
    val isCritFail = !isBusy && currentResult?.isCriticalFail == true

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        // Gives up height first on small screens, so the result card always fits.
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .height(280.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (LocalInspectionMode.current) {
                    // Filament's native libraries don't run in Android Studio previews.
                    SingleDieView(
                        diceType = diceType,
                        value = value,
                        isCritHit = isCritHit,
                        isCritFail = isCritFail,
                        size = 180.dp,
                    )
                } else {
                    DiceScene(
                        dice = diceFor(diceType, value),
                        isRolling = isRolling,
                        dieColor =
                            when {
                                isCritHit -> CritHitDieColor
                                isCritFail -> MaterialTheme.colorScheme.error
                                else -> DieColor
                            },
                        numberColor = if (isCritFail) Color.White else NumberColor,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            RollResultCard(
                isRolling = isBusy,
                currentResult = currentResult,
                isCritHit = isCritHit,
                isCritFail = isCritFail,
            )

            Spacer(modifier = Modifier.height(32.dp))
        }

        // Sits above the scene, whose Android view would otherwise swallow the touches.
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .pointerInput(isBusy) {
                        detectDragGestures { change, dragAmount ->
                            if (!isBusy && (dragAmount.y > 10f || dragAmount.x != 0f)) {
                                change.consume()
                                onSwipeRoll()
                            }
                        }
                    }.pointerInput(isBusy) {
                        detectTapGestures {
                            if (!isBusy) {
                                onSwipeRoll()
                            }
                        }
                    },
        )
    }
}

@Composable
private fun DiceScene(
    dice: List<DieFace>,
    isRolling: Boolean,
    dieColor: Color,
    numberColor: Color,
    modifier: Modifier = Modifier,
) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val cameraNode =
        rememberCameraNode(engine) {
            position = Position(x = 0f, y = 0.25f, z = 1.9f)
            lookAt(Position(x = 0f, y = 0f, z = 0f))
        }

    SceneView(
        modifier = modifier,
        // TextureView + non-opaque lets the screen's gradient show behind the die.
        surfaceType = SurfaceType.TextureSurface,
        engine = engine,
        modelLoader = modelLoader,
        isOpaque = false,
        // The models already spin around their own center of mass.
        autoCenterContent = false,
        cameraNode = cameraNode,
        cameraManipulator = null,
    ) {
        dice.forEachIndexed { index, die ->
            key(index, die.model) {
                DieNode(
                    die = die,
                    isRolling = isRolling,
                    modelLoader = modelLoader,
                    dieColor = dieColor,
                    numberColor = numberColor,
                )
            }
        }
    }
}

@Composable
private fun SceneScope.DieNode(
    die: DieFace,
    isRolling: Boolean,
    modelLoader: ModelLoader,
    dieColor: Color,
    numberColor: Color,
) {
    val instance = rememberModelInstance(modelLoader, die.model.asset)
    val pose = die.model.poses.getValue(die.face)
    val rotationX = remember { Animatable(pose.x) }
    val rotationY = remember { Animatable(pose.y) }
    val rotationZ = remember { Animatable(pose.z) }
    var hasToSettle by remember { mutableStateOf(false) }

    LaunchedEffect(isRolling, pose) {
        when {
            isRolling -> {
                hasToSettle = true
                launch { rotationX.spin(periodMs = 350) }
                launch { rotationY.spin(periodMs = 280) }
                launch { rotationZ.spin(periodMs = 700) }
            }

            hasToSettle -> {
                coroutineScope {
                    launch { rotationX.settleOn(pose.x) }
                    launch { rotationY.settleOn(pose.y) }
                    launch { rotationZ.settleOn(pose.z) }
                }
                hasToSettle = false
            }

            else -> {
                rotationX.snapTo(pose.x)
                rotationY.snapTo(pose.y)
                rotationZ.snapTo(pose.z)
            }
        }
    }

    LaunchedEffect(instance, dieColor, numberColor) {
        instance?.materialInstances?.forEach { material ->
            material.setBaseColor(if (material.name == BODY_MATERIAL) dieColor else numberColor)
        }
    }

    if (instance != null) {
        ModelNode(
            modelInstance = instance,
            scaleToUnits = die.model.units * die.scale,
            position = Position(x = die.offsetX, y = 0f, z = 0f),
            rotation = Rotation(rotationX.value, rotationY.value, rotationZ.value),
        )
    }
}

private suspend fun Animatable<Float, AnimationVector1D>.spin(periodMs: Int) {
    while (true) {
        animateTo(value + 360f, tween(durationMillis = periodMs, easing = LinearEasing))
    }
}

/** Keeps turning forward for one to two turns and stops at [angle]. */
private suspend fun Animatable<Float, AnimationVector1D>.settleOn(angle: Float) {
    val target = value + 360f + (angle - value).mod(360f)
    animateTo(target, tween(durationMillis = SETTLE_DURATION_MS, easing = LinearOutSlowInEasing))
}

private fun MaterialInstance.setBaseColor(color: Color) {
    val linear = color.convert(ColorSpaces.LinearSrgb)
    setParameter("baseColorFactor", linear.red, linear.green, linear.blue, linear.alpha)
}

@Composable
private fun RollResultCard(
    isRolling: Boolean,
    currentResult: RollResult?,
    isCritHit: Boolean,
    isCritFail: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        shadowElevation = 8.dp,
        modifier = Modifier.padding(horizontal = 24.dp),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            when {
                isRolling -> {
                    Text(
                        text = stringResource(R.string.rolling),
                        style =
                            MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.5.sp,
                            ),
                    )
                }

                currentResult == null -> {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = stringResource(R.string.swipe_or_tap_to_roll),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.roll_instructions),
                        style =
                            MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            ),
                    )
                }

                else -> {
                    Text(
                        text = stringResource(R.string.total_label),
                        style =
                            MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                            ),
                    )
                    Text(
                        text = "${currentResult.total}",
                        style =
                            MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Black,
                                color =
                                    when {
                                        isCritHit -> Color(0xFFFFD700)
                                        isCritFail -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                            ),
                    )
                }
            }
        }
    }
}

/** One physical die in the scene and the [face] it has to show. */
private data class DieFace(
    val model: DieModel,
    val face: Int,
    val offsetX: Float = 0f,
    val scale: Float = 1f,
)

/**
 * Maps a rolled [value] to the dice that show it. A D10 shows 10 as "0", and a D100 is a pair of
 * ten-sided dice (tens + ones) where "00" + "0" reads as 100.
 */
private fun diceFor(
    diceType: DiceType,
    value: Int,
): List<DieFace> =
    when (diceType) {
        DiceType.D4 -> listOf(DieFace(DieModel.D4, value))
        DiceType.D6 -> listOf(DieFace(DieModel.D6, value))
        DiceType.D8 -> listOf(DieFace(DieModel.D8, value))
        DiceType.D10 -> listOf(DieFace(DieModel.D10, value % 10))
        DiceType.D12 -> listOf(DieFace(DieModel.D12, value))
        DiceType.D20 -> listOf(DieFace(DieModel.D20, value))
        DiceType.D100 -> percentileDice(value)
    }

private fun percentileDice(value: Int): List<DieFace> =
    listOf(
        DieFace(DieModel.TENS, value % 100 / 10 * 10, -PERCENTILE_OFFSET, PERCENTILE_SCALE),
        DieFace(DieModel.D10, value % 10, PERCENTILE_OFFSET, PERCENTILE_SCALE),
    )

/**
 * GLB models under `assets/`. [units] evens out the visual size between shapes, and [poses] holds
 * the rotation, in degrees, that turns each face upright towards the camera.
 */
private enum class DieModel(
    val asset: String,
    val units: Float,
    val poses: Map<Int, Rotation>,
) {
    D4(
        asset = "models/d4.glb",
        units = 0.72f,
        poses =
            mapOf(
                1 to Rotation(135f, -35.26f, -90f),
                2 to Rotation(45f, 35.26f, -150f),
                3 to Rotation(-135f, 35.26f, -150f),
                4 to Rotation(-45f, -35.26f, 150f),
            ),
    ),
    D6(
        asset = "models/d6.glb",
        units = 0.85f,
        poses =
            mapOf(
                1 to Rotation(0f, 0f, 0f),
                2 to Rotation(90f, 0f, 0f),
                3 to Rotation(0f, -90f, 0f),
                4 to Rotation(0f, 90f, 0f),
                5 to Rotation(-90f, 0f, 0f),
                6 to Rotation(0f, 180f, 0f),
            ),
    ),
    D8(
        asset = "models/d8.glb",
        units = 1.25f,
        poses =
            mapOf(
                1 to Rotation(45f, -35.26f, -150f),
                2 to Rotation(-45f, 35.26f, 150f),
                3 to Rotation(-135f, -35.26f, -150f),
                4 to Rotation(135f, 35.26f, -90f),
                5 to Rotation(-45f, -35.26f, -150f),
                6 to Rotation(45f, 35.26f, -90f),
                7 to Rotation(135f, -35.26f, -150f),
                8 to Rotation(-135f, 35.26f, 30f),
            ),
    ),
    D10(
        asset = "models/d10.glb",
        units = 1.1f,
        poses =
            mapOf(
                0 to Rotation(-180f, -47.87f, -90f),
                1 to Rotation(-46.44f, 13.25f, 12.3f),
                2 to Rotation(46.44f, 13.25f, 167.7f),
                3 to Rotation(146.98f, 36.87f, 42.72f),
                4 to Rotation(-146.98f, 36.87f, 137.28f),
                5 to Rotation(33.02f, -36.87f, -137.28f),
                6 to Rotation(-33.02f, -36.87f, -42.72f),
                7 to Rotation(-133.56f, -13.25f, -167.7f),
                8 to Rotation(133.56f, -13.25f, -12.3f),
                9 to Rotation(0f, 47.87f, 90f),
            ),
    ),
    D12(
        asset = "models/d12.glb",
        units = 1.0f,
        poses =
            mapOf(
                1 to Rotation(-90f, -58.28f, 126f),
                2 to Rotation(-90f, 58.28f, 162f),
                3 to Rotation(121.72f, 0f, -144f),
                4 to Rotation(58.28f, 0f, -108f),
                5 to Rotation(0f, 31.72f, 126f),
                6 to Rotation(-180f, 31.72f, -18f),
                7 to Rotation(0f, -31.72f, 162f),
                8 to Rotation(-180f, -31.72f, -54f),
                9 to Rotation(-121.72f, 0f, -108f),
                10 to Rotation(-58.28f, 0f, -144f),
                11 to Rotation(90f, -58.28f, -18f),
                12 to Rotation(90f, 58.28f, -54f),
            ),
    ),
    D20(
        asset = "models/d20.glb",
        units = 1.0f,
        poses =
            mapOf(
                1 to Rotation(45f, 35.26f, -127.76f),
                2 to Rotation(-45f, -35.26f, 172.24f),
                3 to Rotation(-135f, 35.26f, -127.76f),
                4 to Rotation(180f, 20.91f, -90f),
                5 to Rotation(69.09f, 0f, -60f),
                6 to Rotation(-90f, -69.09f, 150f),
                7 to Rotation(135f, -35.26f, -67.76f),
                8 to Rotation(-69.09f, 0f, -120f),
                9 to Rotation(90f, -69.09f, 30f),
                10 to Rotation(-180f, -20.91f, -30f),
                11 to Rotation(0f, 20.91f, 150f),
                12 to Rotation(-90f, 69.09f, 90f),
                13 to Rotation(110.91f, 0f, -120f),
                14 to Rotation(-45f, 35.26f, 67.76f),
                15 to Rotation(90f, 69.09f, -30f),
                16 to Rotation(-110.91f, 0f, 180f),
                17 to Rotation(0f, -20.91f, 90f),
                18 to Rotation(45f, -35.26f, 7.76f),
                19 to Rotation(135f, 35.26f, -172.24f),
                20 to Rotation(-135f, -35.26f, 127.76f),
            ),
    ),
    TENS(
        asset = "models/d100.glb",
        units = 1.1f,
        poses =
            mapOf(
                0 to Rotation(-180f, -47.87f, -90f),
                10 to Rotation(-46.44f, 13.25f, 12.3f),
                20 to Rotation(46.44f, 13.25f, 167.7f),
                30 to Rotation(146.98f, 36.87f, 42.72f),
                40 to Rotation(-146.98f, 36.87f, 137.28f),
                50 to Rotation(33.02f, -36.87f, -137.28f),
                60 to Rotation(-33.02f, -36.87f, -42.72f),
                70 to Rotation(-133.56f, -13.25f, -167.7f),
                80 to Rotation(133.56f, -13.25f, -12.3f),
                90 to Rotation(0f, 47.87f, 90f),
            ),
    ),
}

@Preview(showBackground = true)
@Composable
private fun AnimatedDiceView3DPreview() {
    RollitTheme {
        AnimatedDiceView3D(
            diceType = DiceType.D6,
            quantity = 1,
            isRolling = false,
            currentResult = null,
            onSwipeRoll = {},
        )
    }
}
