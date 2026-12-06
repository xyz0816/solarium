package com.solarium.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.solarium.ui.theme.SageInk
import com.solarium.ui.theme.WaterDeep
import com.solarium.ui.theme.WaterSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Museum-Grade Sunlit Glass Botanical Instrument (Jetpack Compose Canvas).
 * Every physical layer is driven by real Coingecko telemetry + native Android gravity sensors:
 * - Outer horological bezel (60 engraved ticks + live 7d OHLCV or 13y Chrono arc)
 * - Gravity-tilted translucent water body (height = real pool liquidity depth)
 * - Sculpted mineral anchor stones (RWA tokenized stocks / stablecoins)
 * - Organic cubic-Bezier botanical stems & leaves (1 specimen per verified holding)
 * - Withered coral thorns on the glass rim (real detected spam airdrops that vanish when pruned)
 * - Optical glass specular reflection shifting with phone tilt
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
    onDomeTap: () -> Unit,
    onDomeDrag: (dx: Float, dy: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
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

    val animatedWater by animateFloatAsState(
        targetValue = waterLevel.coerceIn(0.22f, 0.82f),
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
                detectTapGestures(onTap = { onDomeTap() })
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDomeDrag(dragAmount.x / 420f, dragAmount.y / 420f)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = size.minDimension * 0.465f
            val domeR = size.minDimension * 0.375f

            // 1. Delicate orbital geometry hairlines behind the bezel (homage to XYZ signature craft)
            drawCircle(
                color = HairlineSage.copy(alpha = 0.48f),
                radius = outerR * 1.045f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2f),
            )
            // Soft ground shadow beneath glass vessel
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
                val tickOuter = outerR
                val sx = cx + (tickInner * cos(angleRad)).toFloat()
                val sy = cy + (tickInner * sin(angleRad)).toFloat()
                val ex = cx + (tickOuter * cos(angleRad)).toFloat()
                val ey = cy + (tickOuter * sin(angleRad)).toFloat()
                drawLine(
                    color = if (isMajor) BotanicalInk.copy(alpha = 0.55f) else HairlineSage,
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = if (isMajor) 2.2f else 1.2f,
                    cap = StrokeCap.Round,
                )
            }

            // 3. Horological Arc Telemetry (either 13-year Chrono Sweep OR Live 7-day OHLCV Arc)
            val arcR = outerR - 22f
            if (isChronoMode && chronoPoints.isNotEmpty()) {
                val frac = chronoIndex.toFloat() / (chronoPoints.size - 1).coerceAtLeast(1).toFloat()
                val sweep = 240f * frac
                // Background track (-210 deg to +30 deg across top)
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
                val needleDeg = 150.0 + sweep
                val needleRad = Math.toRadians(needleDeg)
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
                    val deg = 195.0 + t * 150.0 // graceful upper crown arc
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
                // Sunlit sky interior reacting to live Coingecko market mood or Zen Shield
                val skyTop = when {
                    isZenShield -> Color(0xFFE7EFEA)
                    moodTag.contains("Winter") || moodTag.contains("Misty") -> Color(0xFFF0F5F6)
                    moodTag.contains("Pruning") -> Color(0xFFFDF7F2)
                    else -> Color(0xFFFCFDF9)
                }
                val skyBottom = when {
                    isZenShield -> Color(0xFFDCE7E0)
                    moodTag.contains("Winter") || moodTag.contains("Misty") -> Color(0xFFDFEBEE)
                    moodTag.contains("Pruning") -> Color(0xFFF4EAE2)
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

                // Sunbeam halo behind foliage
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFFFF).copy(alpha = 0.85f), Color.Transparent),
                        center = Offset(cx - domeR * 0.28f + animatedTiltX * 28f, cy - domeR * 0.34f),
                        radius = domeR * 0.72f,
                    ),
                    radius = domeR * 0.72f,
                    center = Offset(cx - domeR * 0.28f + animatedTiltX * 28f, cy - domeR * 0.34f),
                )

                // 4a. Living Procedural Botanical Stems & Leaves (1 per verified holding!)
                val displayFlora = if (flora.isNotEmpty()) {
                    flora.take(6)
                } else {
                    // Graceful seedling before wallet loads
                    listOf(
                        FloraSpecimen("sol", "SOL", "Solana", 1.0, 60.0, 60.0, 2.0, 10_000_000.0, "native", "canopy", "", 0.85f),
                        FloraSpecimen("jup", "JUP", "Jupiter", 10.0, 0.2, 20.0, 4.0, 3_000_000.0, "defi", "fern", "", 0.62f),
                        FloraSpecimen("nvda", "NVDAx", "NVIDIA xStock", 1.0, 138.0, 138.0, 1.0, 4_000_000.0, "rwa", "mineral_stone", "", 0.72f),
                    )
                }

                val floorY = cy + domeR * 0.72f
                val waterSurfaceY = cy + domeR - (domeR * 1.72f * animatedWater)
                val slopePx = animatedTiltX * domeR * 0.32f
                val activeBloom = moodTag.contains("Bloom") || moodTag.contains("Surge") || moodTag.contains("Sunlit")

                // Draw lush multi-specimen Kyoto botanical canopy rooted among the mineral stones!
                val stemSpecimens = displayFlora.take(5)
                val xSlots = when (stemSpecimens.size) {
                    1 -> listOf(0f)
                    2 -> listOf(-0.26f, 0.26f)
                    3 -> listOf(-0.34f, 0f, 0.34f)
                    4 -> listOf(-0.40f, -0.14f, 0.16f, 0.42f)
                    else -> listOf(-0.44f, -0.22f, 0.02f, 0.24f, 0.44f)
                }
                stemSpecimens.forEachIndexed { idx, spec ->
                    val spread = xSlots.getOrElse(idx) { 0f }
                    val rootX = cx + spread * domeR
                    val archFactor = 1f - kotlin.math.abs(spread) * 0.42f
                    val stemHeight = domeR * (0.68f + spec.weight * 0.54f) * archFactor * (if (isChronoMode) (0.58f + animatedWater * 0.56f) else 1f)
                    val sway = sin(breezePhase + idx * 1.15f) * (9f + (buyPressurePct - 50) * 0.16f) + animatedTiltX * 24f
                    val leafColor = when {
                        spec.category == "native" -> ForestEmerald
                        idx % 3 == 0 -> Color(0xFF1F6F50)
                        idx % 3 == 1 -> Color(0xFF45876A)
                        else -> MossLight
                    }
                    drawBotanicalStem(
                        root = Offset(rootX, floorY + 20f),
                        height = stemHeight,
                        swayX = sway,
                        leanX = spread * domeR * 0.20f,
                        leafColor = leafColor,
                        hasBloom = (activeBloom || idx == 2) && idx % 2 == 0,
                        seed = idx,
                    )
                }

                // 4b. Sculpted Mineral Anchor Stones at Floor (RWA Tokenized Stocks & Stablecoins!)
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

                // 4c. Gravity-Tilted Translucent Water Strata (Driven by Real Pool Liquidity Depth!)
                val waterColorBack = WaterSurface.copy(alpha = 0.22f + (1f - waterClarity) * 0.12f)
                val waterColorFront = WaterDeep.copy(alpha = 0.30f + (1f - waterClarity) * 0.14f)
                drawTiltedWaterLayer(
                    cx = cx,
                    cy = cy,
                    domeR = domeR,
                    baseY = waterSurfaceY - 5f,
                    slopePx = slopePx * 0.92f,
                    phase = wavePhase + 1.4f,
                    amp = 7.5f,
                    color = waterColorBack,
                    drawMeniscus = false,
                )
                drawTiltedWaterLayer(
                    cx = cx,
                    cy = cy,
                    domeR = domeR,
                    baseY = waterSurfaceY,
                    slopePx = slopePx,
                    phase = wavePhase,
                    amp = 9.5f,
                    color = waterColorFront,
                    drawMeniscus = true,
                )

                // 4d. Floating Golden Spores / Micro-Bubbles responding to tilt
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

                // 4e. Organic Curling Coral Weed Tendrils Clinging to the Glass Rim (Real Spam Airdrops!)
                val weedDrawCount = activeWeeds.size.coerceAtMost(6)
                for (w in 0 until weedDrawCount) {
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
                    drawPath(
                        path = tendril,
                        color = CoralWeed.copy(alpha = 0.78f),
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round),
                    )
                    // Delicate coral barb + spore droplet
                    val barb = Path().apply {
                        moveTo(midX, midY - 4f)
                        quadraticTo(midX + dir * 12f, midY - 18f, midX + dir * 6f, midY - 24f)
                    }
                    drawPath(
                        path = barb,
                        color = CoralWeed.copy(alpha = 0.62f),
                        style = Stroke(width = 1.9f, cap = StrokeCap.Round),
                    )
                    drawCircle(color = CoralWeed.copy(alpha = 0.25f), radius = 7.5f, center = Offset(tipX, tipY))
                    drawCircle(color = CoralWeed, radius = 3.6f, center = Offset(tipX, tipY))
                }

                // 4f. Curved Optical Glass Specular Reflection (shifts with gyroscope tilt!)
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
            drawCircle(
                color = BotanicalInk.copy(alpha = 0.18f),
                radius = domeR,
                center = Offset(cx, cy),
                style = Stroke(width = 2.4f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.82f),
                radius = domeR - 2.4f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.6f),
            )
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
        drawPath(
            path = linePath,
            color = Color.White.copy(alpha = 0.65f),
            style = Stroke(width = 2.4f, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawBotanicalStem(
    root: Offset,
    height: Float,
    swayX: Float,
    leanX: Float,
    leafColor: Color,
    hasBloom: Boolean,
    seed: Int,
) {
    val tip = Offset(root.x + leanX + swayX, root.y - height)
    val ctrl1 = Offset(root.x + leanX * 0.3f, root.y - height * 0.42f)
    val ctrl2 = Offset(root.x + leanX * 0.85f + swayX * 0.55f, root.y - height * 0.76f)

    val stemPath = Path().apply {
        moveTo(root.x, root.y)
        cubicTo(ctrl1.x, ctrl1.y, ctrl2.x, ctrl2.y, tip.x, tip.y)
    }
    drawPath(
        path = stemPath,
        color = BotanicalInk.copy(alpha = 0.62f),
        style = Stroke(width = 3.2f, cap = StrokeCap.Round),
    )

    // Paired graceful botanical teardrop leaves along the stem
    val leafNodes = listOf(0.28f, 0.46f, 0.64f, 0.82f)
    leafNodes.forEachIndexed { i, frac ->
        val lx = root.x + (tip.x - root.x) * frac + sin(frac * 3f + seed) * 5f
        val ly = root.y - height * frac
        val dir = if ((i + seed) % 2 == 0) 1f else -1f
        val leafLen = (44f - i * 5f) * (height / 210f).coerceIn(0.75f, 1.32f)
        val leafPath = Path().apply {
            moveTo(lx, ly)
            quadraticTo(
                lx + dir * leafLen * 0.68f,
                ly - leafLen * 0.78f,
                lx + dir * leafLen,
                ly - leafLen * 0.22f,
            )
            quadraticTo(
                lx + dir * leafLen * 0.46f,
                ly + leafLen * 0.26f,
                lx,
                ly,
            )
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
}
