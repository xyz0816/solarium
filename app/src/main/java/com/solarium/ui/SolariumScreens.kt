package com.solarium.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solarium.InstrumentTab
import com.solarium.SanctuarySource
import com.solarium.SolariumUiState
import com.solarium.data.DiscoverItem
import com.solarium.data.FloraSpecimen
import com.solarium.data.SpamWeed
import com.solarium.data.SpecimenDetail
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolariumAppScreen(
    state: SolariumUiState,
    onSelectTab: (InstrumentTab) -> Unit,
    onSelectSource: (SanctuarySource) -> Unit,
    onCustomWalletChange: (String) -> Unit,
    onInspectCustomWallet: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onPlantTap: (String) -> Unit,
    onWeedTap: (String) -> Unit,
    onEmptyDomeTap: () -> Unit,
    onDomeDrag: (Float, Float) -> Unit,
    onPruneWeed: (String) -> Unit,
    onPruneAllWeeds: () -> Unit,
    onRestoreWeeds: () -> Unit,
    onSealHoldStep: (Float) -> Unit,
    onSealCommit: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onTogglePlantMint: (String, String) -> Unit,
    onCloseSpecimen: () -> Unit,
    onAddGuardianRule: (SpecimenDetail) -> Unit,
    onChronoCoinSelect: (String) -> Unit,
    onChronoScrub: (Int) -> Unit,
    onToggleGyroCrown: () -> Unit,
    onTestHaptic: (String) -> Unit,
    onTestNotification: () -> Unit,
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
        // 1. Minimalist Architectural Masthead with explicit statusBarsPadding (fixes top clock clipping!)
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (state.activeTab) {
                InstrumentTab.SANCTUARY -> SanctuaryContent(
                    state = state,
                    activeWeeds = activeWeeds,
                    resolvedEcoState = resolvedEcoState,
                    resolvedClarity = resolvedClarity,
                    onSelectSource = onSelectSource,
                    onCustomWalletChange = onCustomWalletChange,
                    onInspectCustomWallet = onInspectCustomWallet,
                    onPlantTap = onPlantTap,
                    onWeedTap = onWeedTap,
                    onEmptyDomeTap = onEmptyDomeTap,
                    onDomeDrag = onDomeDrag,
                    onPruneWeed = onPruneWeed,
                    onPruneAllWeeds = onPruneAllWeeds,
                    onRestoreWeeds = onRestoreWeeds,
                    onSealHoldStep = onSealHoldStep,
                    onSealCommit = onSealCommit,
                    onRefresh = onRefresh,
                )

                InstrumentTab.EXPLORE -> ExploreContent(
                    state = state,
                    onSearchQueryChange = onSearchQueryChange,
                    onOpenSpecimen = onPlantTap,
                    onTogglePlant = onTogglePlantMint,
                )

                InstrumentTab.CHRONO -> ChronoContent(
                    state = state,
                    onCoinSelect = onChronoCoinSelect,
                    onScrub = onChronoScrub,
                    onToggleGyroCrown = onToggleGyroCrown,
                    onEmptyDomeTap = onEmptyDomeTap,
                    onDomeDrag = onDomeDrag,
                )

                InstrumentTab.FIELD_NOTES -> FieldNotesContent(
                    state = state,
                    activeWeedsCount = activeWeeds.size,
                    onTestHaptic = onTestHaptic,
                    onTestNotification = onTestNotification,
                    onToggleSound = onToggleSound,
                    onSyncWidget = onSyncWidget,
                    onConnect = onConnect,
                    onDisconnect = onDisconnect,
                )
            }

            CoingeckoAttributionFooter()
            Spacer(modifier = Modifier.height(14.dp))
        }

        // 3. Precision 4-Tab Bottom Bar with explicit navigationBarsPadding
        InstrumentBottomBar(
            activeTab = state.activeTab,
            onSelectTab = onSelectTab,
        )
    }

    // 4. Interactive Botanical Specimen Detail Modal Bottom Sheet
    if (state.selectedSpecimenMint != null) {
        ModalBottomSheet(
            onDismissRequest = onCloseSpecimen,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SoftPaper,
        ) {
            SpecimenDetailSheetContent(
                detail = state.specimenDetail,
                isLoading = state.isLoadingSpecimen,
                isPlanted = state.selectedSpecimenMint in state.plantedMints,
                onTogglePlant = { d -> onTogglePlantMint(d.mint, d.symbol) },
                onSetAlert = onAddGuardianRule,
                onClose = onCloseSpecimen,
            )
        }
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
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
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
                text = "SOLANA SEEKER INSTRUMENT · v2",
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
                        isWalletBusy -> "Linking…"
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
    onSelectSource: (SanctuarySource) -> Unit,
    onCustomWalletChange: (String) -> Unit,
    onInspectCustomWallet: () -> Unit,
    onPlantTap: (String) -> Unit,
    onWeedTap: (String) -> Unit,
    onEmptyDomeTap: () -> Unit,
    onDomeDrag: (Float, Float) -> Unit,
    onPruneWeed: (String) -> Unit,
    onPruneAllWeeds: () -> Unit,
    onRestoreWeeds: () -> Unit,
    onSealHoldStep: (Float) -> Unit,
    onSealCommit: () -> Unit,
    onRefresh: () -> Unit,
) {
    val eco = state.ecosystem

    // Source Switcher (Showcase $1.5M | My Garden | Inspect Any Address)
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
            SanctuarySource.entries.forEach { src ->
                MiniSegment(src.label, state.sanctuarySource == src) { onSelectSource(src) }
            }
        }

        Text(
            text = if (state.isLoadingData) "SYNCING…" else "SOL $${String.format("%.2f", state.pulse.solPriceUsd.takeIf { it > 0 } ?: eco.solPriceUsd)}",
            style = MaterialTheme.typography.labelMedium,
            color = ForestEmerald,
            modifier = Modifier.clickable { onRefresh() },
        )
    }

    // Inline Custom Solana Wallet Inspector when "Inspect" source is selected
    if (state.sanctuarySource == SanctuarySource.CUSTOM) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GalleryWhite,
            border = BorderStroke(1.dp, HairlineSage),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (state.customWalletInput.isEmpty()) {
                        Text(
                            text = "Paste any Solana wallet address…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SageInk.copy(alpha = 0.65f),
                            fontSize = 12.sp,
                        )
                    }
                    BasicTextField(
                        value = state.customWalletInput,
                        onValueChange = onCustomWalletChange,
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = BotanicalInk),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Surface(
                    onClick = onInspectCustomWallet,
                    shape = RoundedCornerShape(999.dp),
                    color = BotanicalInk,
                ) {
                    Text(
                        text = "Scan",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GalleryWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

    // Centerpiece: Interactive Living Glass Botanical Terrarium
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
        onPlantTap = onPlantTap,
        onWeedTap = onWeedTap,
        onEmptyDomeTap = onEmptyDomeTap,
        onDomeDrag = onDomeDrag,
        modifier = Modifier.padding(horizontal = 8.dp),
    )

    // Editorial Readout below Glass Dome
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = resolvedEcoState,
            style = MaterialTheme.typography.headlineMedium,
            color = if (activeWeeds.isNotEmpty()) CoralWeed else ForestEmerald,
        )
        Text(
            text = if (eco.totalUsd > 0) formatCompactUsd(eco.totalUsd) else "${eco.flora.size} Planted Specimens",
            style = MaterialTheme.typography.displaySmall,
        )
        Text(
            text = "LIQ ${formatCompactUsd(eco.totalLiquidityUsd)} · ${eco.buyPressurePct}% BUY FLOW · TAP PLANTS OR WEEDS",
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }

    // IMMEDIATE In-View Weed Pruning Action Bar right below the dome (see tendrils disappear live!)
    if (activeWeeds.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = { onPruneWeed(activeWeeds.first().mint) },
                shape = RoundedCornerShape(12.dp),
                color = CoralSoftBg,
                border = BorderStroke(1.dp, CoralWeed.copy(alpha = 0.38f)),
                modifier = Modifier.weight(1f),
            ) {
                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Snip 1 Weed (${activeWeeds.first().symbol})",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CoralWeed,
                    )
                }
            }
            Surface(
                onClick = onPruneAllWeeds,
                shape = RoundedCornerShape(12.dp),
                color = CoralWeed,
                modifier = Modifier.weight(1f),
            ) {
                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Prune All ${activeWeeds.size} Weeds",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GalleryWhite,
                    )
                }
            }
        }
    }

    // Tactile Feedback Banner (Pulse, Prune, or MWA Memo Tx Signature Receipt)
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

    // Press-and-Hold Ceramic Seal Ritual (Real Mobile Wallet Adapter signTransactions Memo Tx!)
    HoldToSealCeramicBar(
        isConnected = state.connectedAddress != null,
        isBusy = state.isWalletBusy,
        onStep = onSealHoldStep,
        onCommitted = onSealCommit,
    )

    // Spam Weeds Detail Card (with Restore option after pruning)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeWeeds.isNotEmpty()) "Spam Weeds (${activeWeeds.size} Active)" else "Glass Dome Pruned Clean",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (activeWeeds.isNotEmpty()) CoralWeed else ForestEmerald,
                        )
                        Text(
                            text = if (activeWeeds.isNotEmpty()) {
                                "Spoofed/zero-liquidity airdrops caught via Coingecko Analyst API"
                            } else {
                                "All ${eco.weeds.size} phishing airdrops pruned · water clarity 100%"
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

    // Verified Botanical Flora Specimen Ledger (Tap any row -> SpecimenDetailSheet!)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Living Specimens (${eco.flora.size})", style = MaterialTheme.typography.titleMedium)
                Text(text = "TAP TO INSPECT", style = MaterialTheme.typography.labelSmall, color = ForestEmerald)
            }
            if (eco.flora.isEmpty()) {
                Text(
                    text = "Open Explore to search Coingecko's 51M+ Solana tokens and plant specimens into your garden.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                eco.flora.forEachIndexed { idx, spec ->
                    if (idx > 0) HorizontalDivider(color = HairlineSage.copy(alpha = 0.55f))
                    FloraLedgerRow(spec) { onPlantTap(spec.mint) }
                }
            }
        }
    }
}

@Composable
private fun FloraLedgerRow(spec: FloraSpecimen, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = (if (spec.planted) "PLANTED · " else "") + "Pool ${formatCompactUsd(spec.liquidityUsd)}",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (spec.usdValue > 0) formatCompactUsd(spec.usdValue) else String.format("$%.4f", spec.priceUsd),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = BotanicalInk,
            )
            Text(
                text = if (spec.usdValue > 0) String.format("$%.2f", spec.priceUsd) else "Inspect ↗",
                style = MaterialTheme.typography.labelSmall,
                color = if (spec.usdValue > 0) SageInk else ForestEmerald,
            )
        }
    }
}

@Composable
private fun ExploreContent(
    state: SolariumUiState,
    onSearchQueryChange: (String) -> Unit,
    onOpenSpecimen: (String) -> Unit,
    onTogglePlant: (String, String) -> Unit,
) {
    // Live Coingecko 51M+ Solana Token Search Bar
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (state.searchQuery.isEmpty()) {
                    Text(
                        text = "Search 51M+ Solana tokens, xStocks, or mint…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SageInk.copy(alpha = 0.65f),
                    )
                }
                BasicTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, color = BotanicalInk),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (state.isSearching) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ForestEmerald)
            } else if (state.searchQuery.isNotEmpty()) {
                Text(
                    text = "CLEAR",
                    style = MaterialTheme.typography.labelSmall,
                    color = SageInk,
                    modifier = Modifier.clickable { onSearchQueryChange("") },
                )
            }
        }
    }

    if (state.searchQuery.isNotEmpty()) {
        DiscoverCardSection(
            title = "Search Results (${state.searchResults.size})",
            subtitle = "Live Coingecko Solana pool search · Tap to inspect or plant",
            items = state.searchResults,
            plantedMints = state.plantedMints,
            onOpen = onOpenSpecimen,
            onTogglePlant = onTogglePlant,
        )
    } else {
        DiscoverCardSection(
            title = "Tokenized Stocks & Core Nursery",
            subtitle = "Regulated Solana xStocks (NVDAx, TSLAx, GOOGLx) & blue-chips",
            items = state.discover.featured,
            plantedMints = state.plantedMints,
            onOpen = onOpenSpecimen,
            onTogglePlant = onTogglePlant,
        )
        DiscoverCardSection(
            title = "Trending on Solana Now",
            subtitle = "Live Coingecko on-chain trending pools",
            items = state.discover.trending,
            plantedMints = state.plantedMints,
            onOpen = onOpenSpecimen,
            onTogglePlant = onTogglePlant,
        )
    }
}

@Composable
private fun DiscoverCardSection(
    title: String,
    subtitle: String,
    items: List<DiscoverItem>,
    plantedMints: Set<String>,
    onOpen: (String) -> Unit,
    onTogglePlant: (String, String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp)
            }
            if (items.isEmpty()) {
                Text(text = "Loading live Coingecko specimens…", style = MaterialTheme.typography.bodyMedium)
            } else {
                items.forEachIndexed { idx, item ->
                    if (idx > 0) HorizontalDivider(color = HairlineSage.copy(alpha = 0.55f))
                    val isPlanted = item.mint in plantedMints
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(item.mint) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = item.symbol,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = BotanicalInk,
                                )
                                Text(
                                    text = item.category.uppercase(),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                    color = if (item.category.contains("RWA")) MineralBrass else SageInk,
                                )
                            }
                            Text(
                                text = "${item.name} · Liq ${formatCompactUsd(item.liquidityUsd)}",
                                fontSize = 11.sp,
                                color = SageInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatCompactUsd(item.priceUsd),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = BotanicalInk,
                            )
                            Text(
                                text = String.format("%+.1f%%", item.change24h),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = if (item.change24h >= 0) ForestEmerald else CoralWeed,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            onClick = { onTogglePlant(item.mint, item.symbol) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isPlanted) EmeraldSoftBg else SoftPaper,
                            border = BorderStroke(1.dp, if (isPlanted) ForestEmerald else HairlineSage),
                        ) {
                            Text(
                                text = if (isPlanted) "✓ Planted" else "+ Plant",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPlanted) ForestEmerald else BotanicalInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecimenDetailSheetContent(
    detail: SpecimenDetail?,
    isLoading: Boolean,
    isPlanted: Boolean,
    onTogglePlant: (SpecimenDetail) -> Unit,
    onSetAlert: (SpecimenDetail) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (isLoading || detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = ForestEmerald, strokeWidth = 2.5.dp)
                    Text(text = "Querying Coingecko API, Solana RPC & Jupiter…", style = MaterialTheme.typography.bodyMedium)
                }
            }
            return
        }

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = detail.plainVerdict.uppercase(), style = MaterialTheme.typography.labelSmall, color = ForestEmerald)
                Text(text = "${detail.symbol} · ${detail.name}", style = MaterialTheme.typography.headlineMedium, fontStyle = FontStyle.Normal)
                Text(text = "${detail.mint.take(8)}…${detail.mint.takeLast(6)}", style = MaterialTheme.typography.labelSmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatCompactUsd(detail.priceUsd),
                    fontFamily = FontFamily.Serif,
                    fontSize = 26.sp,
                    color = BotanicalInk,
                )
                Text(
                    text = String.format("%+.2f%% (24h)", detail.change24h),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = if (detail.change24h >= 0) ForestEmerald else CoralWeed,
                )
            }
        }

        // 7-Day Coingecko OHLCV Sparkline
        if (detail.sparkline7d.size >= 4) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GalleryWhite,
                border = BorderStroke(1.dp, HairlineSage),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val pts = detail.sparkline7d
                    val minP = pts.min()
                    val maxP = pts.max()
                    val span = (maxP - minP).coerceAtLeast(0.000001)
                    val path = Path()
                    pts.forEachIndexed { i, v ->
                        val x = (i.toFloat() / (pts.size - 1)) * size.width
                        val y = size.height - ((v - minP) / span).toFloat() * size.height
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color = ForestEmerald, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
                }
            }
        }

        // 6 Plain-English Vitals
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GalleryWhite,
            border = BorderStroke(1.dp, HairlineSage),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Botanical Safety & Market Vitals", style = MaterialTheme.typography.titleMedium)
                TelemetryRow("Coingecko GT Score", if (detail.gtScore > 0) "${detail.gtScore} / 100" else "New / Unrated")
                TelemetryRow(
                    "Solana Mint Authority",
                    when {
                        detail.isRegulatedRwa -> "Regulated Issuer"
                        detail.mintRevoked == true -> "Revoked (Fixed Supply)"
                        detail.mintRevoked == false -> "Active (Mintable)"
                        else -> "Verified On-Chain"
                    }
                )
                TelemetryRow(
                    "Solana Freeze Authority",
                    when {
                        detail.isRegulatedRwa -> "Regulated Custody"
                        detail.freezeRevoked == true -> "Revoked (Safe)"
                        detail.freezeRevoked == false -> "Active"
                        else -> "Verified On-Chain"
                    }
                )
                TelemetryRow("Pool Liquidity Depth", formatCompactUsd(detail.liquidityUsd))
                TelemetryRow("Top-10 Holder Spread", if (detail.top10HolderPct > 0) "${detail.top10HolderPct}% (${detail.holderCount} holders)" else "Indexed")
                TelemetryRow("Live DEX Order Flow", "${detail.buyPressurePct}% Buy / ${100 - detail.buyPressurePct}% Sell")
            }
        }

        // Live $100 Jupiter Quote Card
        if (detail.quote100UsdOut > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldSoftBg,
                border = BorderStroke(1.dp, ForestEmerald.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "LIVE JUPITER $100 USDC QUOTE", style = MaterialTheme.typography.labelSmall, color = ForestEmerald)
                    Text(
                        text = "≈ ${detail.quote100UsdOut} ${detail.symbol}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = BotanicalInk,
                    )
                    Text(
                        text = "Route: ${detail.quoteRoute.ifBlank { "Jupiter Aggregator" }} · Impact ${detail.quotePriceImpactPct}%",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        // Action Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = { onTogglePlant(detail) },
                shape = RoundedCornerShape(12.dp),
                color = if (isPlanted) EmeraldSoftBg else GalleryWhite,
                border = BorderStroke(1.dp, if (isPlanted) ForestEmerald else HairlineSage),
                modifier = Modifier.weight(1f),
            ) {
                Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isPlanted) "✓ In My Garden" else "+ Plant in Garden",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPlanted) ForestEmerald else BotanicalInk,
                    )
                }
            }
            Surface(
                onClick = { onSetAlert(detail) },
                shape = RoundedCornerShape(12.dp),
                color = GalleryWhite,
                border = BorderStroke(1.dp, HairlineSage),
                modifier = Modifier.weight(1f),
            ) {
                Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Set Alert",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BotanicalInk,
                    )
                }
            }
        }

        Surface(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://jup.ag/swap/USDC-${detail.mint}"))
                    )
                }
                onClose()
            },
            shape = RoundedCornerShape(14.dp),
            color = BotanicalInk,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(modifier = Modifier.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = "Swap ${detail.symbol} on Jupiter ↗",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = GalleryWhite,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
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
            .height(54.dp)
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
                                delay(90L)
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
                        isConnected -> "Seal On-Chain Memo Tx (MWA)"
                        else -> "Connect Seeker Wallet to Seal"
                    },
                    color = GalleryWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                Text(
                    text = if (isConnected) "SIGN TX" else "CONNECT",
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
    onToggleGyroCrown: () -> Unit,
    onEmptyDomeTap: () -> Unit,
    onDomeDrag: (Float, Float) -> Unit,
) {
    val pt = state.chrono.points.getOrNull(state.chronoIndex)
    val coins = listOf(
        "solana" to "SOL",
        "bitcoin" to "BTC (2013+)",
        "jupiter-exchange-solana" to "JUP",
        "pax-gold" to "GOLD",
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
        waterLevel = 0.22f + (pt?.normalized ?: 0.5f) * 0.56f,
        waterClarity = 0.92f,
        buyPressurePct = if ((pt?.deltaPct ?: 0.0) >= 0) 64 else 42,
        tiltX = state.motion.tiltX,
        tiltY = state.motion.tiltY,
        moodTag = pt?.mood ?: "Quiet Roots",
        isChronoMode = true,
        chronoPoints = state.chrono.points,
        chronoIndex = state.chronoIndex,
        isZenShield = false,
        onPlantTap = {},
        onWeedTap = {},
        onEmptyDomeTap = onEmptyDomeTap,
        onDomeDrag = onDomeDrag,
        modifier = Modifier.padding(horizontal = 8.dp),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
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
            text = "${pt?.mood ?: "Historical Era"}  ·  Range ${formatCompactUsd(state.chrono.minPriceUsd)} – ${formatCompactUsd(state.chrono.maxPriceUsd)}",
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
        )
    }

    // Unified single-gesture 37-tick Engraved Brass Watch-Crown Ruler (56.dp hit area, zero contention!)
    val maxIdx = (state.chrono.points.size - 1).coerceAtLeast(1)
    val frac = (state.chronoIndex.toFloat() / maxIdx.toFloat()).coerceIn(0f, 1f)
    val currentOnScrub by rememberUpdatedState(onScrub)
    val currentMaxIdx by rememberUpdatedState(maxIdx)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = state.chrono.startYear, style = MaterialTheme.typography.labelMedium)
                Text(
                    text = if (state.gyroCrownEnabled) "GYRO CROWN: ON" else "GYRO CROWN: OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.gyroCrownEnabled) ForestEmerald else MineralBrass,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (state.gyroCrownEnabled) EmeraldSoftBg else SoftPaper)
                        .clickable { onToggleGyroCrown() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Text(text = state.chrono.endYear, style = MaterialTheme.typography.labelMedium)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val w = size.width.coerceAtLeast(1).toFloat()
                            currentOnScrub(((down.position.x / w).coerceIn(0f, 1f) * currentMaxIdx).toInt())
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) break
                                ch.consume()
                                currentOnScrub(((ch.position.x / w).coerceIn(0f, 1f) * currentMaxIdx).toInt())
                            }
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
                        val h = if (isMajor) 16f else 8f
                        drawLine(
                            color = if (isMajor) BotanicalInk.copy(alpha = 0.55f) else HairlineSage,
                            start = Offset(tx, midY - h),
                            end = Offset(tx, midY + h),
                            strokeWidth = if (isMajor) 2.2f else 1.3f,
                            cap = StrokeCap.Round,
                        )
                    }
                    val thumbX = padX + frac * usableW
                    drawLine(
                        color = BotanicalInk.copy(alpha = 0.85f),
                        start = Offset(padX, midY),
                        end = Offset(thumbX, midY),
                        strokeWidth = 2.8f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(color = MineralBrass.copy(alpha = 0.24f), radius = 18f, center = Offset(thumbX, midY))
                    drawCircle(color = MineralBrass, radius = 9.5f, center = Offset(thumbX, midY))
                    drawCircle(color = GalleryWhite, radius = 3.2f, center = Offset(thumbX, midY))
                }
            }
            Text(
                text = "Slide the brass crown (or enable Gyro Crown and tilt your phone) to watch & feel 13 years of Coingecko history.",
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
    onTestNotification: () -> Unit,
    onToggleSound: () -> Unit,
    onSyncWidget: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    // 1. Live Hardware Sensor Telemetry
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

    // 2. Native Android Botanical Guardian Push Alerts
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Botanical Guardian Alerts (${state.guardianRules.size})", style = MaterialTheme.typography.titleMedium)
                Surface(
                    onClick = onTestNotification,
                    shape = RoundedCornerShape(999.dp),
                    color = EmeraldSoftBg,
                    border = BorderStroke(1.dp, ForestEmerald.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = "Test Alert",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ForestEmerald,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            state.guardianRules.take(4).forEach { r ->
                TelemetryRow(
                    "${r.symbol} Target",
                    "> ${formatCompactUsd(r.targetAboveUsd)} · Liq > ${formatCompactUsd(r.minLiquidityUsd)}",
                )
            }
        }
    }

    // 3. Eyes-Free Tactile Haptic Palette
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "Pocket Haptic Signatures", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HapticChip("Bloom", Modifier.weight(1f)) { onTestHaptic("rising_bloom") }
                HapticChip("Calm Tide", Modifier.weight(1f)) { onTestHaptic("steady_tide") }
                HapticChip("Alert Knock", Modifier.weight(1f)) { onTestHaptic("volatile_pulse") }
            }
        }
    }

    // 4. Cryptographic MWA Sealed Proofs Ledger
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
                    text = "Tap 'Seal On-Chain Memo Tx' in Sanctuary to sign a verifiable Solana Memo transaction via Mobile Wallet Adapter.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                )
            } else {
                state.seals.take(5).forEach { s ->
                    HorizontalDivider(color = HairlineSage.copy(alpha = 0.6f))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${s.kind} · ${s.ecosystemState} · Pruned ${s.prunedCount}",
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

    // 5. Native Android Home-Screen Widget Sync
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
                    text = "Long-press home screen → Widgets → Solarium Sanctuary ($activeWeedsCount weeds active).",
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
            .padding(horizontal = 10.dp, vertical = 6.dp),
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
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            InstrumentTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) EmeraldSoftBg else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = tab.label,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 12.sp,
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
