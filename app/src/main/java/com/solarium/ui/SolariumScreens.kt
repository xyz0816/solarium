package com.solarium.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solarium.InstrumentTab
import com.solarium.SolariumUiState
import com.solarium.data.FloraSpecimen
import com.solarium.data.SpamWeed
import com.solarium.data.formatCompactUsd
import com.solarium.ui.theme.BotanicalInk
import com.solarium.ui.theme.CoralSoftBg
import com.solarium.ui.theme.CoralWeed
import com.solarium.ui.theme.EmeraldSoftBg
import com.solarium.ui.theme.ForestEmerald
import com.solarium.ui.theme.GalleryWhite
import com.solarium.ui.theme.HairlineSage
import com.solarium.ui.theme.MineralBrass
import com.solarium.ui.theme.SageInk
import com.solarium.ui.theme.SoftPaper
import com.solarium.ui.theme.VellumBg
import com.solarium.ui.theme.VellumMist
import com.solarium.ui.theme.VellumWarm
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SolariumAppScreen(
    state: SolariumUiState,
    onSelectTab: (InstrumentTab) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onToggleSpecimen: (Boolean) -> Unit,
    onDomeTap: () -> Unit,
    onDomeDrag: (Float, Float) -> Unit,
    onPruneWeed: (String) -> Unit,
    onRestoreWeeds: () -> Unit,
    onSealHoldStep: (Float) -> Unit,
    onSealCommit: () -> Unit,
    onChronoCoinSelect: (String) -> Unit,
    onChronoScrub: (Int) -> Unit,
    onTestHaptic: (String) -> Unit,
    onToggleSound: () -> Unit,
    onSyncWidget: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeWeeds = remember(state.ecosystem.weeds, state.prunedMints) {
        state.ecosystem.weeds.filter { it.mint !in state.prunedMints }
    }
    val resolvedEcoState = remember(state.ecosystem.ecosystemState, activeWeeds.size) {
        if (activeWeeds.isEmpty() && state.ecosystem.ecosystemState == "Needs Pruning") {
            "Serene Balance"
        } else {
            state.ecosystem.ecosystemState
        }
    }
    val resolvedClarity = remember(activeWeeds.size) {
        (1f - activeWeeds.size * 0.06f).coerceIn(0.4f, 1.0f)
    }

    val chronoPoint = state.chrono.points.getOrNull(state.chronoIndex)
    val bgTarget = when {
        state.motion.isFaceDownZen -> VellumMist
        state.activeTab == InstrumentTab.CHRONO && chronoPoint?.mood == "Winter Frost" -> VellumMist
        activeWeeds.isNotEmpty() && state.activeTab == InstrumentTab.SANCTUARY -> VellumWarm
        else -> VellumBg
    }
    val bgColor by animateColorAsState(bgTarget, tween(550), label = "ambient_bg")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
    ) {
        // 1. Minimalist Architectural Masthead
        SolariumHeader(
            connectedAddress = state.connectedAddress,
            isWalletBusy = state.isWalletBusy,
            seekerGenesis = state.ecosystem.seekerGenesisHolder,
            onConnect = onConnect,
            onDisconnect = onDisconnect,
        )

        // 2. Scrollable Primary Content
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (state.activeTab) {
                InstrumentTab.SANCTUARY -> SanctuaryContent(
                    state = state,
                    activeWeeds = activeWeeds,
                    resolvedEcoState = resolvedEcoState,
                    resolvedClarity = resolvedClarity,
                    onToggleSpecimen = onToggleSpecimen,
                    onDomeTap = onDomeTap,
                    onDomeDrag = onDomeDrag,
                    onPruneWeed = onPruneWeed,
                    onRestoreWeeds = onRestoreWeeds,
                    onSealHoldStep = onSealHoldStep,
                    onSealCommit = onSealCommit,
                    onRefresh = onRefresh,
                )

                InstrumentTab.CHRONO -> ChronoContent(
                    state = state,
                    onCoinSelect = onChronoCoinSelect,
                    onScrub = onChronoScrub,
                    onDomeTap = onDomeTap,
                    onDomeDrag = onDomeDrag,
                )

                InstrumentTab.FIELD_NOTES -> FieldNotesContent(
                    state = state,
                    activeWeedsCount = activeWeeds.size,
                    onTestHaptic = onTestHaptic,
                    onToggleSound = onToggleSound,
                    onSyncWidget = onSyncWidget,
                    onConnect = onConnect,
                    onDisconnect = onDisconnect,
                )
            }

            // Mandatory Coingecko API Attribution Footer
            CoingeckoAttributionFooter()
            Spacer(modifier = Modifier.height(12.dp))
        }

        // 3. Precision Bottom Instrument Switcher
        InstrumentBottomBar(
            activeTab = state.activeTab,
            onSelectTab = onSelectTab,
        )
    }
}

@Composable
private fun SolariumHeader(
    connectedAddress: String?,
    isWalletBusy: Boolean,
    seekerGenesis: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SOLARIUM",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    letterSpacing = 3.2.sp,
                    color = BotanicalInk,
                )
                if (seekerGenesis) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MineralBrass.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "SGT",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MineralBrass,
                        )
                    }
                }
            }
            Text(
                text = "SOLANA SEEKER INSTRUMENT",
                style = MaterialTheme.typography.labelSmall,
            )
        }

        Surface(
            onClick = { if (connectedAddress == null) onConnect() else onDisconnect() },
            enabled = !isWalletBusy,
            shape = RoundedCornerShape(999.dp),
            color = if (connectedAddress == null) BotanicalInk else GalleryWhite,
            border = BorderStroke(1.dp, if (connectedAddress == null) BotanicalInk else HairlineSage),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (connectedAddress != null) ForestEmerald else Color(0xFF9EE3C0)),
                )
                Text(
                    text = when {
                        isWalletBusy -> "Linking..."
                        connectedAddress != null -> "${connectedAddress.take(4)}…${connectedAddress.takeLast(4)}"
                        else -> "Connect Seeker"
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (connectedAddress == null) GalleryWhite else BotanicalInk,
                )
            }
        }
    }
}

@Composable
private fun SanctuaryContent(
    state: SolariumUiState,
    activeWeeds: List<SpamWeed>,
    resolvedEcoState: String,
    resolvedClarity: Float,
    onToggleSpecimen: (Boolean) -> Unit,
    onDomeTap: () -> Unit,
    onDomeDrag: (Float, Float) -> Unit,
    onPruneWeed: (String) -> Unit,
    onRestoreWeeds: () -> Unit,
    onSealHoldStep: (Float) -> Unit,
    onSealCommit: () -> Unit,
    onRefresh: () -> Unit,
) {
    val eco = state.ecosystem

    // Clean Source Toggle (Real Mainnet Botanical Specimen vs Connected MWA Wallet)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(GalleryWhite)
                .border(1.dp, HairlineSage, RoundedCornerShape(999.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            MiniSegment("Mainnet Specimen", state.useShowcaseSpecimen) { onToggleSpecimen(true) }
            MiniSegment("My Seeker Wallet", !state.useShowcaseSpecimen) { onToggleSpecimen(false) }
        }

        Text(
            text = if (state.isLoadingData) "SYNCING…" else "SOL $${String.format("%.2f", state.pulse.solPriceUsd.takeIf { it > 0 } ?: eco.solPriceUsd)}",
            style = MaterialTheme.typography.labelMedium,
            color = ForestEmerald,
            modifier = Modifier.clickable { onRefresh() },
        )
    }

    // Centerpiece: Living Glass Botanical Terrarium
    TerrariumInstrumentCanvas(
        flora = eco.flora,
        activeWeeds = activeWeeds,
        sparkline = eco.sparkline7d,
        waterLevel = eco.waterLevel,
        waterClarity = resolvedClarity,
        buyPressurePct = eco.buyPressurePct,
        tiltX = state.motion.tiltX,
        tiltY = state.motion.tiltY,
        moodTag = resolvedEcoState,
        isChronoMode = false,
        chronoPoints = emptyList(),
        chronoIndex = 0,
        isZenShield = state.motion.isFaceDownZen,
        onDomeTap = onDomeTap,
        onDomeDrag = onDomeDrag,
        modifier = Modifier.padding(horizontal = 6.dp),
    )

    // Editorial Readout below Glass Dome
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = resolvedEcoState,
            style = MaterialTheme.typography.headlineMedium,
            color = if (activeWeeds.isNotEmpty()) CoralWeed else ForestEmerald,
        )
        Text(
            text = formatCompactUsd(eco.totalUsd),
            style = MaterialTheme.typography.displaySmall,
        )
        Text(
            text = "LIQ ${formatCompactUsd(eco.totalLiquidityUsd)} · ${eco.buyPressurePct}% BUY FLOW · TAP GLASS FOR PULSE",
            style = MaterialTheme.typography.labelSmall,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 1,
        )
    }

    // Tactile Feedback Banner (Pulse or MWA Seal Receipt)
    (state.statusBanner ?: state.lastPulseNotice)?.let { banner ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = EmeraldSoftBg,
            border = BorderStroke(1.dp, ForestEmerald.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = banner,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = BotanicalInk,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }

    // Press-and-Hold Ceramic Seal Ritual (Real Mobile Wallet Adapter signMessages!)
    HoldToSealCeramicBar(
        isConnected = state.connectedAddress != null,
        isBusy = state.isWalletBusy,
        onStep = onSealHoldStep,
        onCommitted = onSealCommit,
    )

    // Coral Weed Pruning Shelf (Real Detected Spoofed Phishing Airdrops!)
    if (eco.weeds.isNotEmpty()) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = GalleryWhite,
            border = BorderStroke(1.dp, if (activeWeeds.isNotEmpty()) CoralWeed.copy(alpha = 0.35f) else HairlineSage),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = if (activeWeeds.isNotEmpty()) "Spam Weeds Clinging to Glass" else "Glass Dome Pruned Clean",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (activeWeeds.isNotEmpty()) CoralWeed else ForestEmerald,
                        )
                        Text(
                            text = if (activeWeeds.isNotEmpty()) {
                                "${activeWeeds.size} unindexed/spoofed airdrops detected via Coingecko Analyst API"
                            } else {
                                "All ${eco.weeds.size} phishing airdrops pruned · water clarity restored"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 12.sp,
                        )
                    }
                    if (activeWeeds.size < eco.weeds.size) {
                        Text(
                            text = "RESTORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = SageInk,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onRestoreWeeds() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                activeWeeds.take(4).forEach { weed ->
                    HorizontalDivider(color = HairlineSage.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${weed.symbol}  ·  Liq $${String.format("%.4f", weed.liquidityUsd)}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = BotanicalInk,
                            )
                            Text(
                                text = weed.reason,
                                fontSize = 11.sp,
                                color = SageInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = { onPruneWeed(weed.mint) },
                            shape = RoundedCornerShape(999.dp),
                            color = CoralSoftBg,
                            border = BorderStroke(1.dp, CoralWeed.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = "Prune",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = CoralWeed,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    // Verified Botanical Flora Specimen Ledger
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Living Specimens (${eco.flora.size})",
                style = MaterialTheme.typography.titleMedium,
            )
            if (eco.flora.isEmpty()) {
                Text(
                    text = "Connect a Solana wallet with tokens or switch to Mainnet Specimen to view live xStocks and flora.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                eco.flora.forEachIndexed { idx, spec ->
                    if (idx > 0) HorizontalDivider(color = HairlineSage.copy(alpha = 0.55f))
                    FloraLedgerRow(spec)
                }
            }
        }
    }
}

@Composable
private fun FloraLedgerRow(spec: FloraSpecimen) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        when (spec.category) {
                            "rwa" -> MineralBrass
                            "native" -> ForestEmerald
                            else -> SageInk
                        }
                    ),
            )
            Column {
                Text(
                    text = "${spec.symbol} · ${spec.name}",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = BotanicalInk,
                )
                Text(
                    text = "${spec.botanicalRole.replace('_', ' ').uppercase()} · Pool ${formatCompactUsd(spec.liquidityUsd)}",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = formatCompactUsd(spec.usdValue),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = BotanicalInk,
            )
            Text(
                text = String.format("$%.2f", spec.priceUsd),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun HoldToSealCeramicBar(
    isConnected: Boolean,
    isBusy: Boolean,
    onStep: (Float) -> Unit,
    onCommitted: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var progress by remember { mutableFloatStateOf(0f) }
    var holding by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BotanicalInk,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(isConnected, isBusy) {
                detectTapGestures(
                    onTap = {
                        if (!isBusy) {
                            onStep(1f)
                            onCommitted()
                        }
                    },
                    onPress = {
                        if (isBusy) return@detectTapGestures
                        holding = true
                        val job = scope.launch {
                            for (step in 1..10) {
                                delay(95L)
                                if (!holding) return@launch
                                progress = step / 10f
                                onStep(progress)
                            }
                            if (holding) {
                                holding = false
                                progress = 0f
                                onCommitted()
                            }
                        }
                        tryAwaitRelease()
                        holding = false
                        job.cancel()
                        progress = 0f
                    },
                )
            },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxSize()
                        .background(ForestEmerald),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = when {
                        isBusy -> "Awaiting Seeker Wallet…"
                        holding -> "Keep Holding to Seal…"
                        isConnected -> "Hold or Tap to Seal Snapshot on Solana"
                        else -> "Connect Seeker Wallet to Seal Ecosystem"
                    },
                    color = GalleryWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                Text(
                    text = if (isConnected) "MWA SIGN" else "CONNECT",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = Color(0xFF9EE3C0),
                )
            }
        }
    }
}

@Composable
private fun ChronoContent(
    state: SolariumUiState,
    onCoinSelect: (String) -> Unit,
    onScrub: (Int) -> Unit,
    onDomeTap: () -> Unit,
    onDomeDrag: (Float, Float) -> Unit,
) {
    val pt = state.chrono.points.getOrNull(state.chronoIndex)
    val coins = listOf(
        "solana" to "SOL",
        "bitcoin" to "BTC (2013+)",
        "jupiter-exchange-solana" to "JUP",
        "pax-gold" to "GOLD",
    )

    // Coin selector strip
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        coins.forEach { (id, label) ->
            val selected = state.chronoCoinId == id
            Surface(
                onClick = { onCoinSelect(id) },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) BotanicalInk else GalleryWhite,
                border = BorderStroke(1.dp, if (selected) BotanicalInk else HairlineSage),
                modifier = Modifier.weight(1f),
            ) {
                Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) GalleryWhite else BotanicalInk,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    // Glass Instrument morphing live across 13 years of real Coingecko history!
    TerrariumInstrumentCanvas(
        flora = state.ecosystem.flora,
        activeWeeds = emptyList(),
        sparkline = emptyList(),
        waterLevel = 0.24f + (pt?.normalized ?: 0.5f) * 0.54f,
        waterClarity = 0.92f,
        buyPressurePct = if ((pt?.deltaPct ?: 0.0) >= 0) 64 else 42,
        tiltX = state.motion.tiltX,
        tiltY = state.motion.tiltY,
        moodTag = pt?.mood ?: "Quiet Roots",
        isChronoMode = true,
        chronoPoints = state.chrono.points,
        chronoIndex = state.chronoIndex,
        isZenShield = false,
        onDomeTap = onDomeTap,
        onDomeDrag = onDomeDrag,
        modifier = Modifier.padding(horizontal = 6.dp),
    )

    // Horological Era Readout
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = pt?.dateLabel ?: "${state.chrono.startYear} – ${state.chrono.endYear}",
            style = MaterialTheme.typography.labelMedium,
            color = MineralBrass,
        )
        Text(
            text = if (pt != null) formatCompactUsd(pt.priceUsd) else "Loading…",
            style = MaterialTheme.typography.displaySmall,
        )
        Text(
            text = "${pt?.mood ?: "Historical Era"}  ·  All-Time Range ${formatCompactUsd(state.chrono.minPriceUsd)} – ${formatCompactUsd(state.chrono.maxPriceUsd)}",
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
        )
    }

    // Custom Engraved Brass Horological Watch-Crown Ruler (Fires Android PRIMITIVE_TICK on every stop!)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = state.chrono.startYear, style = MaterialTheme.typography.labelMedium)
                Text(text = "TACTILE CHRONO CROWN", style = MaterialTheme.typography.labelSmall, color = MineralBrass)
                Text(text = state.chrono.endYear, style = MaterialTheme.typography.labelMedium)
            }
            val maxIdx = (state.chrono.points.size - 1).coerceAtLeast(1)
            val frac = (state.chronoIndex.toFloat() / maxIdx.toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .pointerInput(maxIdx) {
                        detectTapGestures { offset ->
                            val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onScrub((ratio * maxIdx).toInt())
                        }
                    }
                    .pointerInput(maxIdx) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onScrub((ratio * maxIdx).toInt())
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val midY = size.height / 2f
                    val padX = 12f
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    val tickCount = 36
                    for (t in 0..tickCount) {
                        val tx = padX + (t.toFloat() / tickCount.toFloat()) * usableW
                        val isMajor = t % 6 == 0
                        val h = if (isMajor) 14f else 7.5f
                        drawLine(
                            color = if (isMajor) BotanicalInk.copy(alpha = 0.55f) else HairlineSage,
                            start = Offset(tx, midY - h),
                            end = Offset(tx, midY + h),
                            strokeWidth = if (isMajor) 2.0f else 1.3f,
                            cap = StrokeCap.Round,
                        )
                    }
                    val thumbX = padX + frac * usableW
                    drawLine(
                        color = BotanicalInk.copy(alpha = 0.85f),
                        start = Offset(padX, midY),
                        end = Offset(thumbX, midY),
                        strokeWidth = 2.6f,
                        cap = StrokeCap.Round,
                    )
                    // Precision brass jewel indicator
                    drawCircle(color = MineralBrass.copy(alpha = 0.22f), radius = 16f, center = Offset(thumbX, midY))
                    drawCircle(color = MineralBrass, radius = 8.5f, center = Offset(thumbX, midY))
                    drawCircle(color = GalleryWhite, radius = 3.0f, center = Offset(thumbX, midY))
                }
            }
            Text(
                text = "Slide the engraved watch crown to feel Coingecko historical eras click through Android haptics.",
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun FieldNotesContent(
    state: SolariumUiState,
    activeWeedsCount: Int,
    onTestHaptic: (String) -> Unit,
    onToggleSound: () -> Unit,
    onSyncWidget: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    // 1. Live Hardware Sensor Telemetry (Gravity / Tilt / Face-Down Zen Shield)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "Phone Hardware & Sensors", style = MaterialTheme.typography.titleMedium)
            TelemetryRow("Gravity Tilt X / Y", String.format("%+.2f  /  %+.2f", state.motion.tiltX, state.motion.tiltY))
            TelemetryRow("Desk Face-Down Zen Shield", if (state.motion.isFaceDownZen) "ARMED (Face Down)" else "Ready · Flip face down")
            TelemetryRow("Seeker Genesis Token (SGT)", if (state.ecosystem.seekerGenesisHolder) "Verified Holder" else "Not detected on wallet")
            TelemetryRow("SKR Token Balance", String.format("%.2f SKR", state.ecosystem.skrBalance))
            TelemetryRow("Acoustic Wood Chimes", if (state.soundEnabled) "ON (Tap to mute)" else "MUTED (Tap to enable)") {
                onToggleSound()
            }
        }
    }

    // 2. Eyes-Free Tactile Haptic Palette
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "Pocket Haptic Signatures", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Shake your phone in your pocket — or preview the three native Android VibrationEffect waveforms below:",
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HapticChip("Bloom", Modifier.weight(1f)) { onTestHaptic("rising_bloom") }
                HapticChip("Calm Tide", Modifier.weight(1f)) { onTestHaptic("steady_tide") }
                HapticChip("Alert Knock", Modifier.weight(1f)) { onTestHaptic("volatile_pulse") }
            }
        }
    }

    // 3. Cryptographic MWA Sealed Ecosystem Proofs
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Solana MWA Sealed Proofs (${state.seals.size})", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (state.connectedAddress == null) "CONNECT" else "DISCONNECT",
                    style = MaterialTheme.typography.labelSmall,
                    color = ForestEmerald,
                    modifier = Modifier.clickable { if (state.connectedAddress == null) onConnect() else onDisconnect() },
                )
            }
            if (state.seals.isEmpty()) {
                Text(
                    text = "Hold the ceramic seal bar in Sanctuary to cryptographically sign a timestamped Coingecko + Solana ecosystem snapshot via Mobile Wallet Adapter.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                )
            } else {
                state.seals.take(5).forEach { s ->
                    HorizontalDivider(color = HairlineSage.copy(alpha = 0.6f))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${s.ecosystemState} · ${formatCompactUsd(s.totalUsd)} · Pruned ${s.prunedCount}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = BotanicalInk,
                        )
                        Text(
                            text = "Sig: ${s.signatureBase58.take(18)}…${s.signatureBase58.takeLast(10)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ForestEmerald,
                        )
                    }
                }
            }
        }
    }

    // 4. Native Android Home-Screen Widget Sync
    Surface(
        onClick = onSyncWidget,
        shape = RoundedCornerShape(16.dp),
        color = SoftPaper,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Android Home-Screen Widget", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Long-press your Seeker home screen → Widgets → Solarium Sanctuary ($activeWeedsCount weeds active).",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                )
            }
            Text(text = "SYNC", style = MaterialTheme.typography.labelMedium, color = ForestEmerald)
        }
    }
}

@Composable
private fun TelemetryRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = BotanicalInk,
            textAlign = TextAlign.End,
            maxLines = 1,
        )
    }
}

@Composable
private fun HapticChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = SoftPaper,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = modifier,
    ) {
        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = BotanicalInk,
            )
        }
    }
}

@Composable
private fun MiniSegment(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) BotanicalInk else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.SansSerif,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) GalleryWhite else SageInk,
        )
    }
}

@Composable
private fun InstrumentBottomBar(
    activeTab: InstrumentTab,
    onSelectTab: (InstrumentTab) -> Unit,
) {
    Surface(
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            InstrumentTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) EmeraldSoftBg else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = tab.label,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) ForestEmerald else SageInk,
                    )
                }
            }
        }
    }
}

@Composable
private fun CoingeckoAttributionFooter() {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clickable {
                runCatching {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://www.coingecko.com/en/api/?utm_source=solarium&utm_medium=referral"),
                        )
                    )
                }
            },
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Market & on-chain data powered by Coingecko API ↗",
            style = MaterialTheme.typography.labelSmall,
            color = SageInk,
        )
    }
}
