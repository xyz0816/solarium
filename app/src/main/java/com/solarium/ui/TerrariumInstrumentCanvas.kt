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
 * SOLARIUM v2.0 Interactive Glass Botanical Instrument.
 * - Unified single awaitEachGesture handler with rememberUpdatedState (zero gesture contention!)
 * - Direct in-dome hit-testing: tap coral weeds on glass to snip them live, tap labeled plants to open Specimen Sheet, tap water for Market Pulse ripple!
 * - Dynamic Chrono Botanical Growth: stems, leaf pairs, blossoms & water scale dramatically across 2013-2026 eras.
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
        animationSpec = tween(durationMillis = 650),
        label = "ripple",
    )

    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#162921")
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }
    val pillBgPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(215, 255, 255, 255)
            style = Paint.Style.FILL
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
            animation = tween(durationMillis = 6400, easing = LinearEasing),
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

                    // Crisp tap handling (no drag occurred)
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
            val outerR = size.minDimension * 0.465f
            val domeR = size.minDimension * 0.375f

            plantHits.clear()
            weedHits.clear()

            // 1. Delicate orbital hairline + soft ground shadow
            drawCircle(
                color = HairlineSage.copy(alpha = 0.48f),
                radius = outerR * 1.045f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2f),
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(BotanicalInk.copy(alpha = 0.11f), Color.Transparent),
                    center = Offset(cx + animatedTiltX * 14f, cy + domeR * 1.02f),
                    radius = domeR * 0.85f,
                ),
                topLeft = Offset(cx - domeR * 0.72f, cy + domeR * 0.90f),
                size = Size(domeR * 1.44f, domeR * 0.24f),
            )

            // 2. Precision 60-Tick Horological Watch Bezel
            for (i in 0 until 60) {
                val angleRad = Math.toRadians((i * 6.0) - 90.0)
                val isMajor = i % 5 == 0
                val tickInner = outerR - (if (isMajor) 14f else 7.5f)
                val sx = cx + (tickInner * cos(angleRad)).toFloat()
                val sy = cy + (tickInner * sin(angleRad)).toFloat()
                val ex = cx + (outerR * cos(angleRad)).toFloat()
                val ey = cy + (outerR * sin(angleRad)).toFloat()
                drawLine(
                    color = if (isMajor) BotanicalInk.copy(alpha = 0.55f) else HairlineSage,
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = if (isMajor) 2.2f else 1.2f,
                    cap = StrokeCap.Round,
                )
            }

            // 3. Outer Bezel Telemetry Arc (13-Year Chrono Sweep OR Live 7d OHLCV Arc)
            val arcR = outerR - 22f
            if (isChronoMode && chronoPoints.isNotEmpty()) {
                val frac = chronoIndex.toFloat() / (chronoPoints.size - 1).coerceAtLeast(1).toFloat()
                val sweep = 240f * frac
                drawArc(
                    color = HairlineSage.copy(alpha = 0.65f),
                    startAngle = 150f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = MineralBrass,
                    startAngle = 150f,
                    sweepAngle = sweep.coerceAtLeast(2f),
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 4.2f, cap = StrokeCap.Round),
                )
                val needleRad = Math.toRadians(150.0 + sweep)
                val nx = cx + (arcR * cos(needleRad)).toFloat()
                val ny = cy + (arcR * sin(needleRad)).toFloat()
                drawCircle(color = MineralBrass.copy(alpha = 0.24f), radius = 13f, center = Offset(nx, ny))
                drawCircle(color = MineralBrass, radius = 6.2f, center = Offset(nx, ny))
            } else if (sparkline.size >= 4) {
                val minP = sparkline.min()
                val maxP = sparkline.max()
                val span = (maxP - minP).coerceAtLeast(0.000001)
                val sparkPath = Path()
                for (idx in sparkline.indices) {
                    val t = idx.toFloat() / (sparkline.size - 1).toFloat()
                    val deg = 195.0 + t * 150.0
                    val norm = ((sparkline[idx] - minP) / span).toFloat()
                    val r = arcR + (norm - 0.5f) * 16f
                    val px = cx + (r * cos(Math.toRadians(deg))).toFloat()
                    val py = cy + (r * sin(Math.toRadians(deg))).toFloat()
                    if (idx == 0) sparkPath.moveTo(px, py) else sparkPath.lineTo(px, py)
                }
                drawPath(
                    path = sparkPath,
                    color = ForestEmerald.copy(alpha = 0.72f),
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round),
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
                    moodTag.contains("Pruning") -> Color(0xFFFDF7F2)
                    moodTag.contains("Peak") || moodTag.contains("Bloom") -> Color(0xFFFEFEF8)
                    else -> Color(0xFFFCFDF9)
                }
                val skyBottom = when {
                    isZenShield -> Color(0xFFDCE7E0)
                    moodTag.contains("Winter") || moodTag.contains("Misty") -> Color(0xFFD9E6EC)
                    moodTag.contains("Pruning") -> Color(0xFFF4EAE2)
                    moodTag.contains("Peak") || moodTag.contains("Bloom") -> Color(0xFFE4F4E7)
                    else -> Color(0xFFECF4ED)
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

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.85f), Color.Transparent),
                        center = Offset(cx - domeR * 0.28f + animatedTiltX * 28f, cy - domeR * 0.34f),
                        radius = domeR * 0.72f,
                    ),
                    radius = domeR * 0.72f,
                    center = Offset(cx - domeR * 0.28f + animatedTiltX * 28f, cy - domeR * 0.34f),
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
                val activeBloom = moodTag.contains("Bloom") || moodTag.contains("Surge") || moodTag.contains("Sunlit")

                // 4a. Living Multi-Specimen Kyoto Botanical Canopy
                val xSlots = when (displayFlora.size) {
                    1 -> listOf(0f)
                    2 -> listOf(-0.26f, 0.26f)
                    3 -> listOf(-0.34f, 0f, 0.34f)
                    4 -> listOf(-0.40f, -0.14f, 0.16f, 0.42f)
                    else -> listOf(-0.44f, -0.22f, 0.02f, 0.24f, 0.44f)
                }

                // Dynamic Chrono growth factor (0.26 in Winter Frost -> 1.18 in Peak Bloom!)
                val chronoScale = if (isChronoMode) (0.26f + animatedChronoNorm * 0.92f) else 1f
                val leafPairs = if (isChronoMode) (1 + (animatedChronoNorm * 3.2f).toInt()).coerceIn(1, 4) else 4

                displayFlora.forEachIndexed { idx, spec ->
                    val spread = xSlots.getOrElse(idx) { 0f }
                    val rootX = cx + spread * domeR
                    val archFactor = 1f - abs(spread) * 0.42f
                    val stemHeight = domeR * (0.68f + spec.weight * 0.54f) * archFactor * chronoScale
                    val sway = sin(breezePhase + idx * 1.15f) * (8f + (buyPressurePct - 50) * 0.14f) + animatedTiltX * 22f
                    val leafColor = when {
                        isChronoMode && animatedChronoNorm < 0.22f -> Color(0xFF7B9B96)
                        spec.category == "native" -> ForestEmerald
                        idx % 3 == 0 -> Color(0xFF1F6F50)
                        idx % 3 == 1 -> Color(0xFF45876A)
                        else -> MossLight
                    }
                    val tip = drawBotanicalStem(
                        root = Offset(rootX, floorY + 20f),
                        height = stemHeight,
                        swayX = sway,
                        leanX = spread * domeR * 0.18f,
                        leafColor = leafColor,
                        leafPairs = leafPairs,
                        hasBloom = (if (isChronoMode) animatedChronoNorm > 0.65f else (activeBloom || idx == 2)) && idx % 2 == 0,
                        seed = idx,
                    )

                    // Register clickable plant hit target (mid-stem + tip) and draw subtle specimen pill label in Sanctuary
                    if (!isChronoMode) {
                        val hitCenter = Offset((rootX + tip.x) * 0.5f, tip.y + 18f)
                        plantHits.add(HitTarget(spec.mint, hitCenter, 68f))
                        if (idx < 3) {
                            val label = spec.symbol.take(6)
                            val labelY = (tip.y - 16f).coerceAtLeast(cy - domeR * 0.72f)
                            val tw = labelPaint.measureText(label)
                            val padX = 12f
                            drawContext.canvas.nativeCanvas.drawRoundRect(
                                tip.x - tw / 2f - padX,
                                labelY - 22f,
                                tip.x + tw / 2f + padX,
                                labelY + 8f,
                                14f,
                                14f,
                                pillBgPaint,
                            )
                            drawContext.canvas.nativeCanvas.drawText(label, tip.x, labelY, labelPaint)
                        }
                    }
                }

                // 4b. Sculpted Mineral Anchor Stones (RWA xStocks & Stablecoins)
                val stoneSpecimens = displayFlora.filter { it.botanicalRole == "mineral_stone" }
                val stoneCount = stoneSpecimens.size.coerceIn(2, 5)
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
                            colors = listOf(stoneTint.copy(alpha = 0.9f), BotanicalInk.copy(alpha = 0.58f)),
                            startY = sy - rh,
                            endY = sy + rh,
                        ),
                        topLeft = Offset(sx - rw, sy - rh * 0.6f),
                        size = Size(rw * 2f, rh * 1.4f),
                    )
                }

                // 4c. Gravity-Tilted Translucent Water Strata
                val waterColorBack = WaterSurface.copy(alpha = 0.22f + (1f - waterClarity) * 0.12f)
                val waterColorFront = WaterDeep.copy(alpha = 0.30f + (1f - waterClarity) * 0.14f)
                drawTiltedWaterLayer(cx, cy, domeR, waterSurfaceY - 5f, slopePx * 0.92f, wavePhase + 1.4f, 7.5f, waterColorBack, false)
                drawTiltedWaterLayer(cx, cy, domeR, waterSurfaceY, slopePx, wavePhase, 9.5f, waterColorFront, true)

                // 4d. Floating Golden Spores
                for (b in 0 until 7) {
                    val angle = breezePhase * 0.6f + b * 1.07f
                    val bx = cx + sin(angle) * domeR * (0.18f + (b % 3) * 0.16f) + animatedTiltX * 18f
                    val by = cy - domeR * 0.35f + (b * 37f % (domeR * 0.72f)) + cos(angle) * 8f
                    drawCircle(
                        color = if (b % 2 == 0) MineralBrass.copy(alpha = 0.42f) else ForestEmerald.copy(alpha = 0.30f),
                        radius = if (b % 3 == 0) 4.2f else 2.6f,
                        center = Offset(bx, by),
                    )
                }

                // 4e. Organic Curling Coral Weed Tendrils (Directly Tappable to Snip!)
                val weedDrawCount = activeWeeds.size.coerceAtMost(6)
                for (w in 0 until weedDrawCount) {
                    val weed = activeWeeds[w]
                    val isLeft = w % 2 == 0
                    val tier = w / 2
                    val angleDeg = if (isLeft) (144.0 + tier * 17.0) else (36.0 - tier * 17.0)
                    val rad = Math.toRadians(angleDeg)
                    val anchorX = cx + (domeR * 0.96f * cos(rad)).toFloat()
                    val anchorY = cy + (domeR * 0.96f * sin(rad)).toFloat()
                    val dir = if (isLeft) 1f else -1f
                    val sway = sin(breezePhase * 1.3f + w * 1.1f) * 6f
                    val midX = anchorX + dir * domeR * 0.14f
                    val midY = anchorY - 12f + sway * 0.5f
                    val tipX = anchorX + dir * domeR * (0.24f + (tier % 2) * 0.05f)
                    val tipY = anchorY - 32f + sway

                    weedHits.add(HitTarget(weed.mint, Offset((anchorX + tipX) * 0.5f, (anchorY + tipY) * 0.5f), 64f))

                    val tendril = Path().apply {
                        moveTo(anchorX, anchorY)
                        cubicTo(
                            anchorX + dir * domeR * 0.07f,
                            anchorY - 26f,
                            midX + dir * 10f,
                            midY + 14f,
                            tipX,
                            tipY,
                        )
                    }
                    drawPath(tendril, color = CoralWeed.copy(alpha = 0.80f), style = Stroke(width = 2.8f, cap = StrokeCap.Round))
                    val barb = Path().apply {
                        moveTo(midX, midY - 4f)
                        quadraticTo(midX + dir * 12f, midY - 18f, midX + dir * 6f, midY - 24f)
                    }
                    drawPath(barb, color = CoralWeed.copy(alpha = 0.65f), style = Stroke(width = 2.0f, cap = StrokeCap.Round))
                    drawCircle(color = CoralWeed.copy(alpha = 0.25f), radius = 8f, center = Offset(tipX, tipY))
                    drawCircle(color = CoralWeed, radius = 3.8f, center = Offset(tipX, tipY))
                }

                // 4f. Interactive Pulse Ripple Ring when user taps water
                rippleOrigin?.let { origin ->
                    if (rippleProgress in 0.01f..0.98f) {
                        val alpha = (1f - rippleProgress) * 0.55f
                        drawCircle(
                            color = ForestEmerald.copy(alpha = alpha),
                            radius = 18f + rippleProgress * domeR * 0.55f,
                            center = origin,
                            style = Stroke(width = 3.2f * (1f - rippleProgress * 0.5f)),
                        )
                    }
                }

                // 4g. Optical Glass Specular Reflection
                val specRect = Rect(
                    cx - domeR * 0.84f + animatedTiltX * 12f,
                    cy - domeR * 0.84f + animatedTiltY * 10f,
                    cx + domeR * 0.84f + animatedTiltX * 12f,
                    cy + domeR * 0.84f + animatedTiltY * 10f,
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.65f),
                    startAngle = 205f,
                    sweepAngle = 56f,
                    useCenter = false,
                    topLeft = specRect.topLeft,
                    size = specRect.size,
                    style = Stroke(width = 8.5f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.38f),
                    startAngle = 22f,
                    sweepAngle = 28f,
                    useCenter = false,
                    topLeft = specRect.topLeft,
                    size = specRect.size,
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round),
                )
            }

            // 5. Crisp Glass Rim Ring
            drawCircle(color = BotanicalInk.copy(alpha = 0.18f), radius = domeR, center = Offset(cx, cy), style = Stroke(width = 2.4f))
            drawCircle(color = Color.White.copy(alpha = 0.82f), radius = domeR - 2.4f, center = Offset(cx, cy), style = Stroke(width = 1.6f))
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
        drawPath(path = linePath, color = Color.White.copy(alpha = 0.65f), style = Stroke(width = 2.4f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawBotanicalStem(
    root: Offset,
    height: Float,
    swayX: Float,
    leanX: Float,
    leafColor: Color,
    leafPairs: Int,
    hasBloom: Boolean,
    seed: Int,
): Offset {
    val tip = Offset(root.x + leanX + swayX, root.y - height)
    val ctrl1 = Offset(root.x + leanX * 0.3f, root.y - height * 0.42f)
    val ctrl2 = Offset(root.x + leanX * 0.85f + swayX * 0.55f, root.y - height * 0.76f)

    val stemPath = Path().apply {
        moveTo(root.x, root.y)
        cubicTo(ctrl1.x, ctrl1.y, ctrl2.x, ctrl2.y, tip.x, tip.y)
    }
    drawPath(path = stemPath, color = BotanicalInk.copy(alpha = 0.62f), style = Stroke(width = 3.2f, cap = StrokeCap.Round))

    val allFracs = listOf(0.28f, 0.46f, 0.64f, 0.82f).take(leafPairs.coerceIn(1, 4))
    allFracs.forEachIndexed { i, frac ->
        val lx = root.x + (tip.x - root.x) * frac + sin(frac * 3f + seed) * 5f
        val ly = root.y - height * frac
        val dir = if ((i + seed) % 2 == 0) 1f else -1f
        val leafLen = (44f - i * 5f) * (height / 210f).coerceIn(0.65f, 1.32f)
        val leafPath = Path().apply {
            moveTo(lx, ly)
            quadraticTo(lx + dir * leafLen * 0.68f, ly - leafLen * 0.78f, lx + dir * leafLen, ly - leafLen * 0.22f)
            quadraticTo(lx + dir * leafLen * 0.46f, ly + leafLen * 0.26f, lx, ly)
            close()
        }
        drawPath(path = leafPath, color = leafColor.copy(alpha = 0.86f - i * 0.08f))
    }

    if (hasBloom) {
        drawCircle(color = MineralBrass.copy(alpha = 0.28f), radius = 12f, center = tip)
        drawCircle(color = Color(0xFFFFFCF2), radius = 6.2f, center = tip)
        drawCircle(color = MineralBrass, radius = 3.0f, center = tip)
    } else {
        drawCircle(color = leafColor, radius = 4.2f, center = tip)
    }
    return tip
}
