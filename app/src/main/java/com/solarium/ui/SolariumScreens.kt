package com.solarium.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
        when {
            activeWeeds.isNotEmpty() -> "${activeWeeds.size} Weeds Detected"
            state.ecosystem.ecosystemState == "Needs Pruning" -> "Serene Balance"
            else -> state.ecosystem.ecosystemState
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Pure Minimalist Masthead (Zero developer subtitles!)
            SolariumHeader(
                connectedAddress = state.connectedAddress,
                isWalletBusy = state.isWalletBusy,
                solPriceUsd = state.pulse.solPriceUsd.takeIf { it > 0 } ?: state.ecosystem.solPriceUsd,
                isLoading = state.isLoadingData,
                seekerGenesis = state.ecosystem.seekerGenesisHolder,
                onConnect = onConnect,
                onDisconnect = onDisconnect,
                onRefresh = onRefresh,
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
                        onSelectSource = onSelectSource,
                        onCustomWalletChange = onCustomWalletChange,
                        onInspectCustomWallet = onInspectCustomWallet,
                        onPlantTap = onPlantTap,
                        onWeedTap = onWeedTap,
                        onEmptyDomeTap = onEmptyDomeTap,
                        onDomeDrag = onDomeDrag,
                        onPruneAllWeeds = onPruneAllWeeds,
                        onRestoreWeeds = onRestoreWeeds,
                        onConnect = onConnect,
                        onSealCommit = onSealCommit,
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
                        onTestHaptic = onTestHaptic,
                        onTestNotification = onTestNotification,
                        onToggleSound = onToggleSound,
                        onSyncWidget = onSyncWidget,
                        onConnect = onConnect,
                        onDisconnect = onDisconnect,
                    )
                }

                CoingeckoAttributionFooter()
                // Generous clearance for the floating capsule dock
                Spacer(modifier = Modifier.height(92.dp))
            }
        }

        // 3. Floating Frosted Capsule Bottom Dock
        FloatingCapsuleDock(
            activeTab = state.activeTab,
            onSelectTab = onSelectTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    // 4. Elevated Specimen Detail Modal Bottom Sheet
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
    solPriceUsd: Double,
    isLoading: Boolean,
    seekerGenesis: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onRefresh: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.clickable { onRefresh() },
        ) {
            Text(
                text = "SOLARIUM",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                letterSpacing = 3.5.sp,
                color = BotanicalInk,
            )
            if (seekerGenesis) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MineralBrass.copy(alpha = 0.16f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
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
            Text(
                text = if (isLoading && solPriceUsd <= 0) "…" else String.format("SOL $%.2f", solPriceUsd),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = ForestEmerald,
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
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.5.dp)
                        .clip(CircleShape)
                        .background(if (connectedAddress != null) ForestEmerald else Color(0xFF9EE3C0)),
                )
                Text(
                    text = when {
                        isWalletBusy -> "Linking…"
                        connectedAddress != null -> "${connectedAddress.take(4)}…${connectedAddress.takeLast(4)}"
                        else -> "Connect"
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
    onPruneAllWeeds: () -> Unit,
    onRestoreWeeds: () -> Unit,
    onConnect: () -> Unit,
    onSealCommit: () -> Unit,
) {
    val eco = state.ecosystem

    // Centered Compact Source Switcher
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(GalleryWhite.copy(alpha = 0.85f))
                .border(1.dp, HairlineSage.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SanctuarySource.entries.forEach { src ->
                MiniSegment(src.label, state.sanctuarySource == src) { onSelectSource(src) }
            }
        }
    }

    // Inline Address Bar (only when Inspect is active)
    if (state.sanctuarySource == SanctuarySource.CUSTOM) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = GalleryWhite,
            border = BorderStroke(1.dp, HairlineSage),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (state.customWalletInput.isEmpty()) {
                        Text(
                            text = "Paste Solana wallet address…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SageInk.copy(alpha = 0.6f),
                            fontSize = 13.sp,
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
        onPlantTap = onPlantTap,
        onWeedTap = onWeedTap,
        onEmptyDomeTap = onEmptyDomeTap,
        onDomeDrag = onDomeDrag,
        modifier = Modifier.padding(horizontal = 2.dp),
    )

    // Poetic Minimalist Readout (Zero instructional text!)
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
            text = if (eco.totalUsd > 0) formatCompactUsd(eco.totalUsd) else "${eco.flora.size} Specimens",
            fontFamily = FontFamily.Serif,
            fontSize = 38.sp,
            lineHeight = 42.sp,
            letterSpacing = (-1.0).sp,
            color = BotanicalInk,
        )
        Text(
            text = "${formatCompactUsd(eco.totalLiquidityUsd)} Liquidity  ·  ${eco.buyPressurePct}% Buy Flow",
            style = MaterialTheme.typography.labelSmall,
            color = SageInk,
        )
    }

    // Weightless Auto-Fading Floating Toast Pill
    val toastMsg = state.statusBanner ?: state.lastPulseNotice
    AnimatedVisibility(
        visible = toastMsg != null,
        enter = fadeIn(tween(240)) + expandVertically(),
        exit = fadeOut(tween(320)) + shrinkVertically(),
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = EmeraldSoftBg,
                border = BorderStroke(1.dp, ForestEmerald.copy(alpha = 0.25f)),
            ) {
                Text(
                    text = toastMsg.orEmpty(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = BotanicalInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }

    // ONE Unified Primary Action Pill (Zero duplicate Connect buttons, zero redundant Weed cards!)
    val primaryBg = when {
        activeWeeds.isNotEmpty() -> CoralWeed
        state.connectedAddress != null -> ForestEmerald
        else -> BotanicalInk
    }
    val primaryLabel = when {
        state.isWalletBusy -> "Awaiting Seeker Wallet…"
        activeWeeds.isNotEmpty() -> "Sweep ${activeWeeds.size} Spam Weeds"
        state.connectedAddress == null -> "Connect Seeker Wallet"
        else -> "Seal Snapshot on Solana"
    }
    Surface(
        onClick = {
            when {
                state.isWalletBusy -> Unit
                activeWeeds.isNotEmpty() -> onPruneAllWeeds()
                state.connectedAddress == null -> onConnect()
                else -> onSealCommit()
            }
        },
        shape = RoundedCornerShape(999.dp),
        color = primaryBg,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = primaryLabel,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                letterSpacing = 0.2.sp,
                color = GalleryWhite,
            )
        }
    }

    // Clean Minimalist Specimens Card (Soft 24.dp surface, zero instructional copy!)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Specimens", style = MaterialTheme.typography.titleMedium)
                if (eco.weeds.isNotEmpty() && activeWeeds.size < eco.weeds.size) {
                    Text(
                        text = "Undo prune",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onRestoreWeeds() }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            if (eco.flora.isEmpty()) {
                Text(
                    text = "Plant specimens from Explore.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                eco.flora.forEachIndexed { idx, spec ->
                    if (idx > 0) HorizontalDivider(color = HairlineSage.copy(alpha = 0.45f))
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
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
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
                    text = spec.symbol,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = BotanicalInk,
                )
                Text(
                    text = spec.name,
                    fontSize = 12.sp,
                    color = SageInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (spec.usdValue > 0) formatCompactUsd(spec.usdValue) else formatCompactUsd(spec.priceUsd),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = BotanicalInk,
                )
                if (spec.usdValue > 0) {
                    Text(
                        text = formatCompactUsd(spec.priceUsd),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            Text(text = "›", fontSize = 18.sp, color = SageInk.copy(alpha = 0.55f))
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
    // Sleek Capsule Search Bar
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (state.searchQuery.isEmpty()) {
                    Text(
                        text = "Search Solana tokens or xStocks…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SageInk.copy(alpha = 0.6f),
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
                    text = "×",
                    fontSize = 18.sp,
                    color = SageInk,
                    modifier = Modifier.clickable { onSearchQueryChange("") },
                )
            }
        }
    }

    if (state.searchQuery.isNotEmpty()) {
        DiscoverCardSection(
            title = "Results",
            items = state.searchResults,
            plantedMints = state.plantedMints,
            onOpen = onOpenSpecimen,
            onTogglePlant = onTogglePlant,
        )
    } else {
        DiscoverCardSection(
            title = "Tokenized Stocks & Core",
            items = state.discover.featured,
            plantedMints = state.plantedMints,
            onOpen = onOpenSpecimen,
            onTogglePlant = onTogglePlant,
        )
        DiscoverCardSection(
            title = "Trending Now",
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
    items: List<DiscoverItem>,
    plantedMints: Set<String>,
    onOpen: (String) -> Unit,
    onTogglePlant: (String, String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (items.isEmpty()) {
                Text(text = "Loading…", style = MaterialTheme.typography.bodyMedium)
            } else {
                items.forEachIndexed { idx, item ->
                    if (idx > 0) HorizontalDivider(color = HairlineSage.copy(alpha = 0.45f))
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
                                Text(text = item.symbol, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = BotanicalInk)
                                if (item.category.contains("RWA")) {
                                    Text(text = "RWA", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MineralBrass)
                                }
                            }
                            Text(
                                text = item.name,
                                fontSize = 12.sp,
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
                                text = if (isPlanted) "✓" else "+",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPlanted) ForestEmerald else BotanicalInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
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
            Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ForestEmerald, strokeWidth = 2.5.dp)
            }
            return
        }

        // Crisp Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = detail.plainVerdict.uppercase(), style = MaterialTheme.typography.labelSmall, color = ForestEmerald)
                Text(text = detail.symbol, style = MaterialTheme.typography.headlineMedium, fontStyle = FontStyle.Normal)
                Text(text = detail.name, style = MaterialTheme.typography.bodyMedium, fontSize = 13.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatCompactUsd(detail.priceUsd),
                    fontFamily = FontFamily.Serif,
                    fontSize = 28.sp,
                    color = BotanicalInk,
                )
                Text(
                    text = String.format("%+.2f%%", detail.change24h),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = if (detail.change24h >= 0) ForestEmerald else CoralWeed,
                )
            }
        }

        // 7-Day Coingecko OHLCV Sparkline with Luminous Emerald Gradient Fill
        if (detail.sparkline7d.size >= 4) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = GalleryWhite,
                border = BorderStroke(1.dp, HairlineSage.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val pts = detail.sparkline7d
                    val minP = pts.min()
                    val maxP = pts.max()
                    val span = (maxP - minP).coerceAtLeast(0.000001)
                    val linePath = Path()
                    val fillPath = Path()
                    pts.forEachIndexed { i, v ->
                        val x = (i.toFloat() / (pts.size - 1)) * size.width
                        val y = size.height - ((v - minP) / span).toFloat() * size.height
                        if (i == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, size.height)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(size.width, size.height)
                    fillPath.close()
                    drawPath(
                        fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(ForestEmerald.copy(alpha = 0.18f), Color.Transparent),
                        ),
                    )
                    drawPath(linePath, color = ForestEmerald, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
                }
            }
        }

        // Clean 2x2 Architectural Vitals Grid
        val authValue = when {
            detail.isRegulatedRwa -> "Regulated"
            detail.mintRevoked == true && detail.freezeRevoked == true -> "Both Revoked"
            detail.mintRevoked == false -> "Mint Active"
            else -> "Verified"
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VitalTile("GT SCORE", if (detail.gtScore > 0) "${detail.gtScore} / 100" else "Indexed", Modifier.weight(1f))
                VitalTile("POOL DEPTH", formatCompactUsd(detail.liquidityUsd), Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VitalTile("AUTHORITIES", authValue, Modifier.weight(1f))
                VitalTile("BUY FLOW", "${detail.buyPressurePct}% Buy", Modifier.weight(1f))
            }
        }

        // Compact Live $100 Jupiter Quote Pill
        if (detail.quote100UsdOut > 0) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EmeraldSoftBg,
                border = BorderStroke(1.dp, ForestEmerald.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(text = "JUPITER QUOTE", style = MaterialTheme.typography.labelSmall, color = ForestEmerald)
                        Text(
                            text = "$100 ≈ ${detail.quote100UsdOut} ${detail.symbol}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = BotanicalInk,
                        )
                    }
                    Text(
                        text = "${detail.quotePriceImpactPct}% impact",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageInk,
                    )
                }
            }
        }

        // Sleek Action Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = { onTogglePlant(detail) },
                shape = RoundedCornerShape(999.dp),
                color = if (isPlanted) EmeraldSoftBg else GalleryWhite,
                border = BorderStroke(1.dp, if (isPlanted) ForestEmerald else HairlineSage),
                modifier = Modifier.weight(1f),
            ) {
                Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isPlanted) "✓ Planted" else "+ Garden",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPlanted) ForestEmerald else BotanicalInk,
                    )
                }
            }
            Surface(
                onClick = { onSetAlert(detail) },
                shape = RoundedCornerShape(999.dp),
                color = GalleryWhite,
                border = BorderStroke(1.dp, HairlineSage),
                modifier = Modifier.weight(1f),
            ) {
                Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Alert",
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
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://jup.ag/swap/USDC-${detail.mint}")))
                }
                onClose()
            },
            shape = RoundedCornerShape(999.dp),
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
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun VitalTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage.copy(alpha = 0.55f)),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = SageInk)
            Text(
                text = value,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = BotanicalInk,
                maxLines = 1,
            )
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
        "bitcoin" to "BTC",
        "jupiter-exchange-solana" to "JUP",
        "pax-gold" to "GOLD",
    )

    // Compact Top Row: Coins + Gyro Toggle (Zero clutter!)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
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
        Surface(
            onClick = onToggleGyroCrown,
            shape = RoundedCornerShape(999.dp),
            color = if (state.gyroCrownEnabled) EmeraldSoftBg else GalleryWhite,
            border = BorderStroke(1.dp, if (state.gyroCrownEnabled) ForestEmerald else HairlineSage),
        ) {
            Text(
                text = "Gyro",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (state.gyroCrownEnabled) ForestEmerald else MineralBrass,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }

    // Hero Time-Lapse Terrarium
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
        modifier = Modifier.padding(horizontal = 2.dp),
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
            text = if (pt != null) formatCompactUsd(pt.priceUsd) else "…",
            fontFamily = FontFamily.Serif,
            fontSize = 38.sp,
            color = BotanicalInk,
        )
        Text(
            text = pt?.mood ?: "Historical Era",
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
        )
    }

    // Pure Horological 37-Tick Engraved Brass Crown Scale (ZERO instructional manual text!)
    val maxIdx = (state.chrono.points.size - 1).coerceAtLeast(1)
    val frac = (state.chronoIndex.toFloat() / maxIdx.toFloat()).coerceIn(0f, 1f)
    val currentOnScrub by rememberUpdatedState(onScrub)
    val currentMaxIdx by rememberUpdatedState(maxIdx)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = state.chrono.startYear, style = MaterialTheme.typography.labelSmall)
                Text(text = state.chrono.endYear, style = MaterialTheme.typography.labelSmall)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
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
                        val h = if (isMajor) 15f else 7.5f
                        drawLine(
                            color = if (isMajor) BotanicalInk.copy(alpha = 0.52f) else HairlineSage,
                            start = Offset(tx, midY - h),
                            end = Offset(tx, midY + h),
                            strokeWidth = if (isMajor) 2.0f else 1.2f,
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
                    drawCircle(color = MineralBrass.copy(alpha = 0.24f), radius = 18f, center = Offset(thumbX, midY))
                    drawCircle(color = MineralBrass, radius = 9.0f, center = Offset(thumbX, midY))
                    drawCircle(color = GalleryWhite, radius = 3.0f, center = Offset(thumbX, midY))
                }
            }
        }
    }
}

@Composable
private fun FieldNotesContent(
    state: SolariumUiState,
    onTestHaptic: (String) -> Unit,
    onTestNotification: () -> Unit,
    onToggleSound: () -> Unit,
    onSyncWidget: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    // Card 1: Quiet Luxury Watch Caseback (Sensors, Haptics & Guardian Push Alert unified)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Instrument & Sensors", style = MaterialTheme.typography.titleMedium)
                Surface(
                    onClick = onTestNotification,
                    shape = RoundedCornerShape(999.dp),
                    color = EmeraldSoftBg,
                    border = BorderStroke(1.dp, ForestEmerald.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = "Test Alert",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ForestEmerald,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            TelemetryRow("Gravity Tilt", String.format("%+.2f  /  %+.2f", state.motion.tiltX, state.motion.tiltY))
            TelemetryRow("Zen Shield", if (state.motion.isFaceDownZen) "Armed" else "Standby")
            TelemetryRow("Seeker Genesis (SGT)", if (state.ecosystem.seekerGenesisHolder) "Verified" else "Not detected")
            TelemetryRow("Acoustic Chimes", if (state.soundEnabled) "On" else "Muted") { onToggleSound() }

            HorizontalDivider(color = HairlineSage.copy(alpha = 0.45f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HapticChip("Bloom", Modifier.weight(1f)) { onTestHaptic("rising_bloom") }
                HapticChip("Tide", Modifier.weight(1f)) { onTestHaptic("steady_tide") }
                HapticChip("Pulse", Modifier.weight(1f)) { onTestHaptic("volatile_pulse") }
            }
        }
    }

    // Card 2: On-Chain Seals & Home Widget (Zero instructional prose!)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GalleryWhite,
        border = BorderStroke(1.dp, HairlineSage.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "On-Chain Seals (${state.seals.size})", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (state.connectedAddress == null) "Connect" else "Disconnect",
                    style = MaterialTheme.typography.labelSmall,
                    color = ForestEmerald,
                    modifier = Modifier.clickable { if (state.connectedAddress == null) onConnect() else onDisconnect() },
                )
            }

            if (state.seals.isEmpty()) {
                Text(text = "No sealed proofs yet.", style = MaterialTheme.typography.bodyMedium, fontSize = 13.sp)
            } else {
                state.seals.take(4).forEach { s ->
                    HorizontalDivider(color = HairlineSage.copy(alpha = 0.45f))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${s.kind} · ${s.ecosystemState}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = BotanicalInk,
                        )
                        Text(
                            text = "${s.signatureBase58.take(18)}…${s.signatureBase58.takeLast(10)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ForestEmerald,
                        )
                    }
                }
            }

            HorizontalDivider(color = HairlineSage.copy(alpha = 0.45f))
            TelemetryRow("Home-Screen Widget", "Sync ↗") { onSyncWidget() }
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
        shape = RoundedCornerShape(999.dp),
        color = SoftPaper,
        border = BorderStroke(1.dp, HairlineSage.copy(alpha = 0.7f)),
        modifier = modifier,
    ) {
        Box(modifier = Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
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
    val bg by animateColorAsState(if (selected) BotanicalInk else Color.Transparent, tween(220), label = "seg_bg")
    val fg by animateColorAsState(if (selected) GalleryWhite else SageInk, tween(220), label = "seg_fg")
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.SansSerif,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

@Composable
private fun FloatingCapsuleDock(
    activeTab: InstrumentTab,
    onSelectTab: (InstrumentTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = GalleryWhite.copy(alpha = 0.96f),
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, HairlineSage.copy(alpha = 0.7f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InstrumentTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val pillBg by animateColorAsState(if (selected) EmeraldSoftBg else Color.Transparent, tween(220), label = "dock_bg")
                    val textColor by animateColorAsState(if (selected) ForestEmerald else SageInk, tween(220), label = "dock_fg")
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(pillBg)
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 15.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = tab.label,
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                        )
                    }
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
            .padding(top = 4.dp)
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
            text = "Powered by Coingecko API ↗",
            style = MaterialTheme.typography.labelSmall,
            color = SageInk.copy(alpha = 0.75f),
        )
    }
}
