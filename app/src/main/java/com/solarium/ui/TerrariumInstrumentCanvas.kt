package com.solarium.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import com.solarium.data.ChronoPoint
import com.solarium.data.FloraSpecimen
import com.solarium.data.SpamWeed
import com.solarium.ui.theme.BotanicalInk
import com.solarium.ui.theme.CoralWeed
import com.solarium.ui.theme.ForestEmerald
import com.solarium.ui.theme.HairlineSage
import com.solarium.ui.theme.MineralBrass
import com.solarium.ui.theme.MineralStone
import com.solarium.ui.theme.MossLight
import com.solarium.ui.theme.WaterDeep
import com.solarium.ui.theme.WaterSurface
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class HitTarget(val id: String, val center: Offset, val radiusPx: Float)

/**
 * SOLARIUM v2.5 Poetic Botanical Glass Instrument.
 * - Volumetric sunlit rays + 10 rising luminous golden & jade pollen motes
 * - 3 distinct botanical archetypes (Branching Blossom Sprig, Phase-Lagged Kyoto Reed, Broad Lotus Pad)
 * - Smooth 420ms animated coral weed dissolve on prune
 * - Collision-free staggered frosted specimen pills (left / center / right)
 * - Unified single awaitEachGesture handler (tap weed to snip, tap plant to inspect, drag to tilt water)
 */
@Composable
fun TerrariumInstrumentCanvas(
    flora: List<FloraSpecimen>,
    activeWeeds: List<SpamWeed>,
    sparkline: List<Double>,
    waterLevel: Float,
    waterClarity: Float,
    buyPressurePct: Int,
    tiltX: Float,
    tiltY: Float,
    moodTag: String,
    isChronoMode: Boolean,
    chronoPoints: List<ChronoPoint>,
    chronoIndex: Int,
    isZenShield: Boolean,
    onPlantTap: (mint: String) -> Unit,
    onWeedTap: (mint: String) -> Unit,
    onEmptyDomeTap: () -> Unit,
    onDomeDrag: (dx: Float, dy: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnPlantTap by rememberUpdatedState(onPlantTap)
    val currentOnWeedTap by rememberUpdatedState(onWeedTap)
    val currentOnEmptyDomeTap by rememberUpdatedState(onEmptyDomeTap)
    val currentOnDomeDrag by rememberUpdatedState(onDomeDrag)

    val plantHits = remember { mutableListOf<HitTarget>() }
    val weedHits = remember { mutableListOf<HitTarget>() }

    var rippleOrigin by remember { mutableStateOf<Offset?>(null) }
    var rippleTrigger by remember { mutableLongStateOf(0L) }
    val rippleProgress by animateFloatAsState(
        targetValue = if (rippleTrigger > 0L) 1f else 0f,
        animationSpec = tween(durationMillis = 680),
        label = "ripple",
    )

    // Smooth 420ms weed dissolve animation per slot (6 slots)
    val weedPresence = (0 until 6).map { idx ->
        animateFloatAsState(
            targetValue = if (idx < activeWeeds.size) 1f else 0f,
            animationSpec = tween(durationMillis = 420),
            label = "weed_presence_$idx",
        ).value
    }

    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#162921")
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }
    val pillBgPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(218, 255, 255, 255)
            style = Paint.Style.FILL
        }
    }
    val pillBorderPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(46, 22, 41, 33)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
    }

    val infinite = rememberInfiniteTransition(label = "solarium_physics")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (buyPressurePct > 58) 3800 else 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave",
    )
    val breezePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "breeze",
    )

    val chronoNorm = chronoPoints.getOrNull(chronoIndex)?.normalized ?: 0.5f
    val animatedChronoNorm by animateFloatAsState(
        targetValue = chronoNorm.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 120f),
        label = "chronoNorm",
    )
    val animatedWater by animateFloatAsState(
        targetValue = waterLevel.coerceIn(0.20f, 0.82f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 90f),
        label = "waterLevel",
    )
    val animatedTiltX by animateFloatAsState(
        targetValue = tiltX.coerceIn(-1f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 140f),
        label = "tiltX",
    )
    val animatedTiltY by animateFloatAsState(
        targetValue = tiltY.coerceIn(-1f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 140f),
        label = "tiltY",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    var lastPos = startPos
                    var totalDist = 0f
                    var draggedHorizontally = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val delta = change.position - lastPos
                        lastPos = change.position
                        totalDist += hypot(delta.x, delta.y)
                        if (abs(delta.x) > abs(delta.y) * 1.15f && totalDist > 16f) {
                            draggedHorizontally = true
                            change.consume()
                            currentOnDomeDrag(delta.x / 360f, delta.y / 360f)
                        }
                    }

                    if (!draggedHorizontally && totalDist < 24f) {
                        val tap = startPos
                        val hitWeed = weedHits.minByOrNull { hypot(tap.x - it.center.x, tap.y - it.center.y) }
                            ?.takeIf { hypot(tap.x - it.center.x, tap.y - it.center.y) <= it.radiusPx }
                        if (hitWeed != null) {
                            currentOnWeedTap(hitWeed.id)
                        } else {
                            val hitPlant = plantHits.minByOrNull { hypot(tap.x - it.center.x, tap.y - it.center.y) }
                                ?.takeIf { hypot(tap.x - it.center.x, tap.y - it.center.y) <= it.radiusPx }
                            if (hitPlant != null) {
                                currentOnPlantTap(hitPlant.id)
                            } else {
                                rippleOrigin = tap
                                rippleTrigger = System.currentTimeMillis()
                                currentOnEmptyDomeTap()
                            }
                        }
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = size.minDimension * 0.468f
            val domeR = size.minDimension * 0.382f

            plantHits.clear()
            weedHits.clear()

            // 1. Delicate orbital hairline + soft ground shadow
            drawCircle(
                color = HairlineSage.copy(alpha = 0.44f),
                radius = outerR * 1.042f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.1f),
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(BotanicalInk.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(cx + animatedTiltX * 14f, cy + domeR * 1.02f),
                    radius = domeR * 0.86f,
                ),
                topLeft = Offset(cx - domeR * 0.74f, cy + domeR * 0.90f),
                size = Size(domeR * 1.48f, domeR * 0.24f),
            )

            // 2. Precision 60-Tick Horological Watch Bezel
            for (i in 0 until 60) {
                val angleRad = Math.toRadians((i * 6.0) - 90.0)
                val isMajor = i % 5 == 0
                val tickInner = outerR - (if (isMajor) 13.5f else 7f)
                val sx = cx + (tickInner * cos(angleRad)).toFloat()
                val sy = cy + (tickInner * sin(angleRad)).toFloat()
                val ex = cx + (outerR * cos(angleRad)).toFloat()
                val ey = cy + (outerR * sin(angleRad)).toFloat()
                drawLine(
                    color = if (isMajor) BotanicalInk.copy(alpha = 0.48f) else HairlineSage.copy(alpha = 0.85f),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = if (isMajor) 2.0f else 1.1f,
                    cap = StrokeCap.Round,
                )
            }

            // 3. Outer Bezel Telemetry Arc (Chrono Sweep OR Live 7d OHLCV Arc)
            val arcR = outerR - 21f
            if (isChronoMode && chronoPoints.isNotEmpty()) {
                val frac = chronoIndex.toFloat() / (chronoPoints.size - 1).coerceAtLeast(1).toFloat()
                val sweep = 240f * frac
                drawArc(
                    color = HairlineSage.copy(alpha = 0.62f),
                    startAngle = 150f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 3.0f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = MineralBrass,
                    startAngle = 150f,
                    sweepAngle = sweep.coerceAtLeast(2f),
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 4.0f, cap = StrokeCap.Round),
                )
                val needleRad = Math.toRadians(150.0 + sweep)
                val nx = cx + (arcR * cos(needleRad)).toFloat()
                val ny = cy + (arcR * sin(needleRad)).toFloat()
                drawCircle(color = MineralBrass.copy(alpha = 0.24f), radius = 13f, center = Offset(nx, ny))
                drawCircle(color = MineralBrass, radius = 6.0f, center = Offset(nx, ny))
            } else if (sparkline.size >= 4) {
                val minP = sparkline.min()
                val maxP = sparkline.max()
                val span = (maxP - minP).coerceAtLeast(0.000001)
                val sparkPath = Path()
                for (idx in sparkline.indices) {
                    val t = idx.toFloat() / (sparkline.size - 1).toFloat()
                    val deg = 195.0 + t * 150.0
                    val norm = ((sparkline[idx] - minP) / span).toFloat()
                    val r = arcR + (norm - 0.5f) * 15f
                    val px = cx + (r * cos(Math.toRadians(deg))).toFloat()
                    val py = cy + (r * sin(Math.toRadians(deg))).toFloat()
                    if (idx == 0) sparkPath.moveTo(px, py) else sparkPath.lineTo(px, py)
                }
                drawPath(
                    path = sparkPath,
                    color = ForestEmerald.copy(alpha = 0.68f),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round),
                )
            }

            // 4. Inside the Hand-Blown Circular Glass Dome
            val domePath = Path().apply {
                addOval(Rect(cx - domeR, cy - domeR, cx + domeR, cy + domeR))
            }

            clipPath(domePath) {
                val skyTop = when {
                    isZenShield -> Color(0xFFE7EFEA)
                    moodTag.contains("Winter") || moodTag.contains("Misty") -> Color(0xFFEEF4F7)
                    moodTag.contains("Weed") || moodTag.contains("Pruning") -> Color(0xFFFDF8F3)
                    moodTag.contains("Peak") || moodTag.contains("Bloom") -> Color(0xFFFEFEF8)
                    else -> Color(0xFFFCFDF9)
                }
                val skyBottom = when {
                    isZenShield -> Color(0xFFDCE7E0)
                    moodTag.contains("Winter") || moodTag.contains("Misty") -> Color(0xFFD8E6EC)
                    moodTag.contains("Weed") || moodTag.contains("Pruning") -> Color(0xFFF3EAE2)
                    moodTag.contains("Peak") || moodTag.contains("Bloom") -> Color(0xFFE3F4E7)
                    else -> Color(0xFFEBF4EC)
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(skyTop, skyBottom),
                        center = Offset(cx - domeR * 0.25f + animatedTiltX * 35f, cy - domeR * 0.32f + animatedTiltY * 24f),
                        radius = domeR * 1.45f,
                    ),
                    radius = domeR,
                    center = Offset(cx, cy),
                )

                // 4a. Volumetric Diagonal Sunbeams drifting softly with phone tilt!
                val beamShift = animatedTiltX * 26f + sin(breezePhase * 0.5f) * 12f
                val beam1 = Path().apply {
                    moveTo(cx - domeR * 0.75f + beamShift, cy - domeR)
                    lineTo(cx - domeR * 0.18f + beamShift, cy - domeR)
                    lineTo(cx + domeR * 0.38f + beamShift * 0.6f, cy + domeR * 0.65f)
                    lineTo(cx - domeR * 0.22f + beamShift * 0.6f, cy + domeR * 0.65f)
                    close()
                }
                drawPath(
                    path = beam1,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.12f), Color.Transparent),
                        startY = cy - domeR,
                        endY = cy + domeR * 0.65f,
                    ),
                )
                val beam2 = Path().apply {
                    moveTo(cx - domeR * 0.05f + beamShift * 0.8f, cy - domeR)
                    lineTo(cx + domeR * 0.28f + beamShift * 0.8f, cy - domeR)
                    lineTo(cx + domeR * 0.78f + beamShift * 0.4f, cy + domeR * 0.50f)
                    lineTo(cx + domeR * 0.42f + beamShift * 0.4f, cy + domeR * 0.50f)
                    close()
                }
                drawPath(
                    path = beam2,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                        startY = cy - domeR,
                        endY = cy + domeR * 0.50f,
                    ),
                )

                val displayFlora = if (flora.isNotEmpty()) {
                    flora.take(5)
                } else {
                    listOf(
                        FloraSpecimen("So11111111111111111111111111111111111111112", "SOL", "Solana", 0.0, 60.0, 0.0, 2.0, 10_000_000.0, "native", "canopy", "", 0.8f, planted = true),
                        FloraSpecimen("JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN", "JUP", "Jupiter", 0.0, 0.21, 0.0, 4.0, 3_000_000.0, "defi", "fern", "", 0.62f, planted = true),
                        FloraSpecimen("Xsc9qvGR1efVDFGLrVsmkzv3qi45LTBjeUKSPmx9qEh", "NVDAx", "NVIDIA xStock", 0.0, 140.0, 0.0, 1.0, 4_000_000.0, "rwa", "mineral_stone", "", 0.72f, planted = true),
                    )
                }

                val floorY = cy + domeR * 0.72f
                val waterSurfaceY = cy + domeR - (domeR * 1.72f * animatedWater)
                val slopePx = animatedTiltX * domeR * 0.32f
                val activeBloom = moodTag.contains("Bloom") || moodTag.contains("Surge") || moodTag.contains("Sunlit") || moodTag.contains("Serene")

                // 4b. 3 Distinct Organic Botanical Archetypes with Phase-Lagged Fluid Motion!
                val xSlots = when (displayFlora.size) {
                    1 -> listOf(0f)
                    2 -> listOf(-0.28f, 0.28f)
                    3 -> listOf(-0.36f, 0f, 0.36f)
                    4 -> listOf(-0.42f, -0.14f, 0.16f, 0.42f)
                    else -> listOf(-0.44f, -0.22f, 0.01f, 0.23f, 0.44f)
                }

                val chronoScale = if (isChronoMode) (0.26f + animatedChronoNorm * 0.92f) else 1f
                val leafPairs = if (isChronoMode) (1 + (animatedChronoNorm * 3.2f).toInt()).coerceIn(1, 4) else 4

                // Choose at most 3 widely separated indices for collision-free specimen pills: left, center, right
                val labelIndices = when {
                    displayFlora.size <= 3 -> displayFlora.indices.toSet()
                    else -> setOf(0, displayFlora.size / 2, displayFlora.lastIndex)
                }

                val drawnTips = mutableListOf<Triple<Int, FloraSpecimen, Offset>>()

                displayFlora.forEachIndexed { idx, spec ->
                    val spread = xSlots.getOrElse(idx) { 0f }
                    val rootX = cx + spread * domeR
                    val archFactor = 1f - abs(spread) * 0.38f
                    val stemHeight = domeR * (0.68f + spec.weight * 0.54f) * archFactor * chronoScale
                    val midSway = sin(breezePhase + idx * 1.15f) * 7f + animatedTiltX * 14f
                    val tipSway = sin(breezePhase - 0.65f + idx * 1.15f) * (12f + (buyPressurePct - 50) * 0.14f) + animatedTiltX * 26f
                    val leafColor = when {
                        isChronoMode && animatedChronoNorm < 0.22f -> Color(0xFF7B9B96)
                        spec.category == "native" -> ForestEmerald
                        idx % 3 == 0 -> Color(0xFF1F6F50)
                        idx % 3 == 1 -> Color(0xFF45876A)
                        else -> MossLight
                    }
                    val hasBloom = (if (isChronoMode) animatedChronoNorm > 0.62f else activeBloom)
                    val tip = when (idx % 3) {
                        0 -> drawBlossomSprig(
                            root = Offset(rootX, floorY + 20f),
                            height = stemHeight,
                            midSway = midSway,
                            tipSway = tipSway,
                            leanX = spread * domeR * 0.16f,
                            leafColor = leafColor,
                            leafPairs = leafPairs,
                            hasBloom = hasBloom,
                            breezePhase = breezePhase,
                            seed = idx,
                        )
                        1 -> drawKyotoWillowReed(
                            root = Offset(rootX, floorY + 20f),
                            height = stemHeight * 1.06f,
                            midSway = midSway,
                            tipSway = tipSway,
                            leanX = spread * domeR * 0.20f,
                            leafColor = leafColor,
                            leafPairs = leafPairs,
                            seed = idx,
                        )
                        else -> drawLotusPadPlant(
                            root = Offset(rootX, floorY + 20f),
                            height = stemHeight * 0.94f,
                            midSway = midSway,
                            tipSway = tipSway,
                            leanX = spread * domeR * 0.14f,
                            leafColor = leafColor,
                            hasBloom = hasBloom,
                            breezePhase = breezePhase,
                        )
                    }
                    if (!isChronoMode) {
                        plantHits.add(HitTarget(spec.mint, Offset((rootX + tip.x) * 0.5f, tip.y + 18f), 70f))
                        if (idx in labelIndices) drawnTips.add(Triple(idx, spec, tip))
                    }
                }

                // 4c. Sculpted Mineral Anchor Stones with Soft Subsurface Caustic Highlights
                val stoneCount = displayFlora.count { it.botanicalRole == "mineral_stone" }.coerceIn(2, 5)
                for (s in 0 until stoneCount) {
                    val frac = if (stoneCount == 1) 0f else (s.toFloat() / (stoneCount - 1) - 0.5f) * 2f
                    val sx = cx + frac * domeR * 0.48f
                    val sy = floorY + (if (s % 2 == 0) 14f else 24f)
                    val rw = domeR * (0.19f + (s % 2) * 0.05f)
                    val rh = domeR * (0.11f + (s % 3) * 0.025f)
                    val stoneTint = when (s % 3) {
                        0 -> MineralStone.copy(alpha = 0.78f)
                        1 -> MineralBrass.copy(alpha = 0.62f)
                        else -> BotanicalInk.copy(alpha = 0.52f)
                    }
                    drawOval(
                        brush = Brush.verticalGradient(
                            colors = listOf(stoneTint.copy(alpha = 0.92f), BotanicalInk.copy(alpha = 0.58f)),
                            startY = sy - rh,
                            endY = sy + rh,
                        ),
                        topLeft = Offset(sx - rw, sy - rh * 0.6f),
                        size = Size(rw * 2f, rh * 1.4f),
                    )
                    // Delicate sunlit caustic shimmer on pebble crest
                    drawArc(
                        color = Color.White.copy(alpha = 0.28f + sin(wavePhase + s) * 0.10f),
                        startAngle = 205f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(sx - rw * 0.7f, sy - rh * 0.42f),
                        size = Size(rw * 1.4f, rh * 0.8f),
                        style = Stroke(width = 2.0f, cap = StrokeCap.Round),
                    )
                }

                // 4d. Gravity-Tilted Translucent Water Strata
                val waterColorBack = WaterSurface.copy(alpha = 0.21f + (1f - waterClarity) * 0.11f)
                val waterColorFront = WaterDeep.copy(alpha = 0.28f + (1f - waterClarity) * 0.13f)
                drawTiltedWaterLayer(cx, cy, domeR, waterSurfaceY - 5f, slopePx * 0.92f, wavePhase + 1.4f, 7.0f, waterColorBack, false)
                drawTiltedWaterLayer(cx, cy, domeR, waterSurfaceY, slopePx, wavePhase, 9.0f, waterColorFront, true)

                // 4e. 10 Rising Luminous Golden & Jade Pollen Motes!
                for (m in 0 until 10) {
                    val life = ((breezePhase / (2f * PI.toFloat())) + m * 0.137f) % 1f
                    val fade = sin(life * PI.toFloat()).coerceIn(0f, 1f)
                    val mx = cx + sin(m * 1.9f + breezePhase * 0.7f) * domeR * (0.24f + (m % 3) * 0.18f) + animatedTiltX * 16f
                    val my = (cy + domeR * 0.55f) - life * (domeR * 1.18f)
                    val moteColor = if (m % 2 == 0) MineralBrass else ForestEmerald
                    drawCircle(
                        color = moteColor.copy(alpha = 0.18f * fade),
                        radius = if (m % 3 == 0) 9.5f else 6.5f,
                        center = Offset(mx, my),
                    )
                    drawCircle(
                        color = moteColor.copy(alpha = 0.65f * fade),
                        radius = if (m % 3 == 0) 3.4f else 2.2f,
                        center = Offset(mx, my),
                    )
                }

                // 4f. Smoothly Dissolving Coral Weed Tendrils (420ms fade & shrink on Prune!)
                for (w in 0 until 6) {
                    val pres = weedPresence[w]
                    if (pres <= 0.02f) continue
                    val weed = activeWeeds.getOrNull(w)
                    val isLeft = w % 2 == 0
                    val tier = w / 2
                    val angleDeg = if (isLeft) (144.0 + tier * 17.0) else (36.0 - tier * 17.0)
                    val rad = Math.toRadians(angleDeg)
                    val anchorX = cx + (domeR * 0.96f * cos(rad)).toFloat()
                    val anchorY = cy + (domeR * 0.96f * sin(rad)).toFloat()
                    val dir = if (isLeft) 1f else -1f
                    val sway = sin(breezePhase * 1.3f + w * 1.1f) * 6f
                    val reach = pres * domeR
                    val midX = anchorX + dir * reach * 0.14f
                    val midY = anchorY - 12f * pres + sway * 0.5f
                    val tipX = anchorX + dir * reach * (0.24f + (tier % 2) * 0.05f)
                    val tipY = anchorY - 32f * pres + sway

                    if (weed != null && pres > 0.5f) {
                        weedHits.add(HitTarget(weed.mint, Offset((anchorX + tipX) * 0.5f, (anchorY + tipY) * 0.5f), 64f))
                    }

                    val tendril = Path().apply {
                        moveTo(anchorX, anchorY)
                        cubicTo(
                            anchorX + dir * reach * 0.07f,
                            anchorY - 26f * pres,
                            midX + dir * 10f * pres,
                            midY + 14f * pres,
                            tipX,
                            tipY,
                        )
                    }
                    drawPath(tendril, color = CoralWeed.copy(alpha = 0.78f * pres), style = Stroke(width = 2.6f * pres, cap = StrokeCap.Round))
                    drawCircle(color = CoralWeed.copy(alpha = 0.24f * pres), radius = 8f * pres, center = Offset(tipX, tipY))
                    drawCircle(color = CoralWeed.copy(alpha = pres), radius = 3.6f * pres, center = Offset(tipX, tipY))
                }

                // 4g. Collision-Free Staggered Frosted Specimen Pills (drawn above water so crystal clear!)
                if (!isChronoMode && drawnTips.isNotEmpty()) {
                    val slotXs = listOf(cx - domeR * 0.48f, cx, cx + domeR * 0.48f)
                    drawnTips.forEachIndexed { posIdx, (_, spec, tip) ->
                        val lx = slotXs.getOrElse(posIdx) { tip.x }
                        val staggerY = if (posIdx == 1) -28f else 6f
                        val ly = (tip.y - 26f + staggerY).coerceIn(cy - domeR * 0.68f, cy - domeR * 0.12f)
                        val label = spec.symbol.take(6)
                        val tw = labelPaint.measureText(label)
                        val padX = 14f
                        drawContext.canvas.nativeCanvas.drawRoundRect(
                            lx - tw / 2f - padX,
                            ly - 20f,
                            lx + tw / 2f + padX,
                            ly + 8f,
                            16f,
                            16f,
                            pillBgPaint,
                        )
                        drawContext.canvas.nativeCanvas.drawRoundRect(
                            lx - tw / 2f - padX,
                            ly - 20f,
                            lx + tw / 2f + padX,
                            ly + 8f,
                            16f,
                            16f,
                            pillBorderPaint,
                        )
                        drawContext.canvas.nativeCanvas.drawText(label, lx, ly + 1f, labelPaint)
                    }
                }

                // 4h. Expanding Pulse Ripple Ring on water tap
                rippleOrigin?.let { origin ->
                    if (rippleProgress in 0.01f..0.98f) {
                        val alpha = (1f - rippleProgress) * 0.55f
                        drawCircle(
                            color = ForestEmerald.copy(alpha = alpha),
                            radius = 18f + rippleProgress * domeR * 0.55f,
                            center = origin,
                            style = Stroke(width = 3.0f * (1f - rippleProgress * 0.5f)),
                        )
                    }
                }

                // 4i. Curved Optical Glass Specular Reflection
                val specRect = Rect(
                    cx - domeR * 0.84f + animatedTiltX * 12f,
                    cy - domeR * 0.84f + animatedTiltY * 10f,
                    cx + domeR * 0.84f + animatedTiltX * 12f,
                    cy + domeR * 0.84f + animatedTiltY * 10f,
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.68f),
                    startAngle = 205f,
                    sweepAngle = 56f,
                    useCenter = false,
                    topLeft = specRect.topLeft,
                    size = specRect.size,
                    style = Stroke(width = 8.5f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.36f),
                    startAngle = 22f,
                    sweepAngle = 28f,
                    useCenter = false,
                    topLeft = specRect.topLeft,
                    size = specRect.size,
                    style = Stroke(width = 4.2f, cap = StrokeCap.Round),
                )
            }

            // 5. Crisp Glass Rim Ring
            drawCircle(color = BotanicalInk.copy(alpha = 0.16f), radius = domeR, center = Offset(cx, cy), style = Stroke(width = 2.2f))
            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = domeR - 2.2f, center = Offset(cx, cy), style = Stroke(width = 1.6f))
        }
    }
}

private fun DrawScope.drawTiltedWaterLayer(
    cx: Float,
    cy: Float,
    domeR: Float,
    baseY: Float,
    slopePx: Float,
    phase: Float,
    amp: Float,
    color: Color,
    drawMeniscus: Boolean,
) {
    val leftX = cx - domeR - 12f
    val rightX = cx + domeR + 12f
    val bottomY = cy + domeR + 12f
    val steps = 36

    val fillPath = Path()
    val linePath = Path()
    for (i in 0..steps) {
        val t = i.toFloat() / steps.toFloat()
        val x = leftX + (rightX - leftX) * t
        val tiltOffset = (t - 0.5f) * 2f * slopePx
        val wave = sin(t * 2.2f * PI.toFloat() + phase) * amp + cos(t * 4.1f * PI.toFloat() - phase * 0.7f) * (amp * 0.35f)
        val y = baseY + tiltOffset + wave
        if (i == 0) {
            fillPath.moveTo(x, y)
            linePath.moveTo(x, y)
        } else {
            fillPath.lineTo(x, y)
            linePath.lineTo(x, y)
        }
    }
    fillPath.lineTo(rightX, bottomY)
    fillPath.lineTo(leftX, bottomY)
    fillPath.close()

    drawPath(path = fillPath, color = color)
    if (drawMeniscus) {
        drawPath(path = linePath, color = Color.White.copy(alpha = 0.70f), style = Stroke(width = 2.5f, cap = StrokeCap.Round))
    }
}

/** Archetype 0: Branching Blossom Sprig with breathing ivory-brass bloom */
private fun DrawScope.drawBlossomSprig(
    root: Offset,
    height: Float,
    midSway: Float,
    tipSway: Float,
    leanX: Float,
    leafColor: Color,
    leafPairs: Int,
    hasBloom: Boolean,
    breezePhase: Float,
    seed: Int,
): Offset {
    val tip = Offset(root.x + leanX + tipSway, root.y - height)
    val ctrl1 = Offset(root.x + leanX * 0.3f + midSway * 0.4f, root.y - height * 0.40f)
    val ctrl2 = Offset(root.x + leanX * 0.8f + midSway, root.y - height * 0.75f)

    val stem = Path().apply {
        moveTo(root.x, root.y)
        cubicTo(ctrl1.x, ctrl1.y, ctrl2.x, ctrl2.y, tip.x, tip.y)
    }
    drawPath(stem, color = BotanicalInk.copy(alpha = 0.58f), style = Stroke(width = 3.0f, cap = StrokeCap.Round))

    // Delicate side fork branch
    val forkBase = Offset(root.x + (tip.x - root.x) * 0.52f, root.y - height * 0.52f)
    val forkDir = if (seed % 2 == 0) 1f else -1f
    val forkTip = Offset(forkBase.x + forkDir * height * 0.24f + tipSway * 0.5f, forkBase.y - height * 0.28f)
    val branch = Path().apply {
        moveTo(forkBase.x, forkBase.y)
        quadraticTo(forkBase.x + forkDir * height * 0.10f, forkBase.y - height * 0.18f, forkTip.x, forkTip.y)
    }
    drawPath(branch, color = BotanicalInk.copy(alpha = 0.46f), style = Stroke(width = 2.1f, cap = StrokeCap.Round))

    val fracs = listOf(0.28f, 0.48f, 0.68f, 0.84f).take(leafPairs)
    fracs.forEachIndexed { i, f ->
        val lx = root.x + (tip.x - root.x) * f
        val ly = root.y - height * f
        val dir = if ((i + seed) % 2 == 0) 1f else -1f
        val len = (40f - i * 4.5f) * (height / 210f).coerceIn(0.65f, 1.25f)
        val leaf = Path().apply {
            moveTo(lx, ly)
            quadraticTo(lx + dir * len * 0.66f, ly - len * 0.76f, lx + dir * len, ly - len * 0.18f)
            quadraticTo(lx + dir * len * 0.45f, ly + len * 0.28f, lx, ly)
            close()
        }
        drawPath(leaf, color = leafColor.copy(alpha = 0.85f - i * 0.08f))
    }

    if (hasBloom) {
        val pulse = sin(breezePhase * 2f + seed) * 1.4f
        drawCircle(color = MineralBrass.copy(alpha = 0.24f), radius = 13f + pulse, center = tip)
        drawCircle(color = Color(0xFFFFFCF3), radius = 6.5f + pulse * 0.4f, center = tip)
        drawCircle(color = MineralBrass, radius = 3.0f, center = tip)
        drawCircle(color = Color(0xFFFFFCF3), radius = 4.2f, center = forkTip)
        drawCircle(color = MineralBrass, radius = 2.0f, center = forkTip)
    } else {
        drawCircle(color = leafColor, radius = 4.0f, center = tip)
    }
    return tip
}

/** Archetype 1: Slender Kyoto Willow / Reed with sweeping narrow blades */
private fun DrawScope.drawKyotoWillowReed(
    root: Offset,
    height: Float,
    midSway: Float,
    tipSway: Float,
    leanX: Float,
    leafColor: Color,
    leafPairs: Int,
    seed: Int,
): Offset {
    val tip = Offset(root.x + leanX + tipSway * 1.15f, root.y - height)
    val ctrl1 = Offset(root.x + midSway * 0.5f, root.y - height * 0.38f)
    val ctrl2 = Offset(root.x + leanX * 0.7f + midSway * 1.1f, root.y - height * 0.78f)
    val stem = Path().apply {
        moveTo(root.x, root.y)
        cubicTo(ctrl1.x, ctrl1.y, ctrl2.x, ctrl2.y, tip.x, tip.y)
    }
    drawPath(stem, color = BotanicalInk.copy(alpha = 0.54f), style = Stroke(width = 2.6f, cap = StrokeCap.Round))

    val fracs = listOf(0.30f, 0.50f, 0.70f, 0.88f).take(leafPairs)
    fracs.forEachIndexed { i, f ->
        val lx = root.x + (tip.x - root.x) * f
        val ly = root.y - height * f
        val dir = if ((i + seed) % 2 == 0) 1f else -1f
        val len = (54f - i * 6f) * (height / 220f).coerceIn(0.65f, 1.3f)
        val blade = Path().apply {
            moveTo(lx, ly)
            quadraticTo(lx + dir * len * 0.55f, ly - len * 0.52f, lx + dir * len, ly - len * 0.04f)
            quadraticTo(lx + dir * len * 0.45f, ly - len * 0.18f, lx, ly)
            close()
        }
        drawPath(blade, color = leafColor.copy(alpha = 0.78f - i * 0.07f))
    }
    drawCircle(color = leafColor.copy(alpha = 0.9f), radius = 3.6f, center = tip)
    return tip
}

/** Archetype 2: Lush Lotus / Broad Translucent Jade Pad */
private fun DrawScope.drawLotusPadPlant(
    root: Offset,
    height: Float,
    midSway: Float,
    tipSway: Float,
    leanX: Float,
    leafColor: Color,
    hasBloom: Boolean,
    breezePhase: Float,
): Offset {
    val tip = Offset(root.x + leanX + tipSway * 0.85f, root.y - height)
    val stem = Path().apply {
        moveTo(root.x, root.y)
        cubicTo(
            root.x + midSway * 0.6f,
            root.y - height * 0.45f,
            root.x + leanX + midSway,
            root.y - height * 0.78f,
            tip.x,
            tip.y,
        )
    }
    drawPath(stem, color = BotanicalInk.copy(alpha = 0.55f), style = Stroke(width = 3.0f, cap = StrokeCap.Round))

    val padW = (54f * (height / 200f)).coerceIn(28f, 64f)
    val padH = padW * 0.46f
    // Lower companion pad
    val subPos = Offset(root.x + (tip.x - root.x) * 0.62f - 18f, root.y - height * 0.62f)
    drawOval(
        color = leafColor.copy(alpha = 0.62f),
        topLeft = Offset(subPos.x - padW * 0.42f, subPos.y - padH * 0.42f),
        size = Size(padW * 0.84f, padH * 0.84f),
    )
    // Primary cupped jade lotus pad
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF9AC5A4).copy(alpha = 0.92f), leafColor.copy(alpha = 0.86f)),
            center = Offset(tip.x - padW * 0.12f, tip.y - padH * 0.12f),
            radius = padW * 0.75f,
        ),
        topLeft = Offset(tip.x - padW * 0.5f, tip.y - padH * 0.5f),
        size = Size(padW, padH),
    )
    if (hasBloom) {
        val pulse = sin(breezePhase * 1.8f) * 1.2f
        drawCircle(color = Color(0xFFFFFCF3), radius = 6.2f + pulse * 0.4f, center = Offset(tip.x, tip.y - padH * 0.35f))
        drawCircle(color = MineralBrass, radius = 2.8f, center = Offset(tip.x, tip.y - padH * 0.35f))
    }
    return tip
}
