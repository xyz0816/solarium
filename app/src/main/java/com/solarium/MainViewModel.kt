package com.solarium

import android.app.Application
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.funkatronics.encoders.Base58
import com.solarium.data.ChronoHistory
import com.solarium.data.DiscoverFeed
import com.solarium.data.DiscoverItem
import com.solarium.data.EcosystemData
import com.solarium.data.GuardianRule
import com.solarium.data.PulseData
import com.solarium.data.SealRecord
import com.solarium.data.SolariumApi
import com.solarium.data.SolariumPrefs
import com.solarium.data.SpecimenDetail
import com.solarium.data.formatCompactUsd
import com.solarium.hardware.HapticAcousticEngine
import com.solarium.hardware.MotionSensorController
import com.solarium.hardware.MotionState
import com.solarium.hardware.SolariumAlertNotifier
import com.solarium.widget.SolariumWidgetProvider
import com.solanamobile.seekerconnect.DappIdentity
import com.solanamobile.seekerconnect.SeekerConnect
import com.solanamobile.seekerconnect.SeekerConnectConfig
import com.solanamobile.seekerconnect.SeekerConnectException
import com.solanamobile.seekerconnect.android.MwaSeekerLink
import com.solanamobile.seekerconnect.android.SharedPreferencesAuthorizationCache
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

enum class InstrumentTab(val label: String) {
    SANCTUARY("Sanctuary"),
    EXPLORE("Explore"),
    CHRONO("Chrono"),
    FIELD_NOTES("Field"),
}

enum class SanctuarySource(val label: String) {
    SHOWCASE("Showcase"),
    MY_GARDEN("My Garden"),
    CUSTOM("Inspect"),
}

data class SolariumUiState(
    val activeTab: InstrumentTab = InstrumentTab.SANCTUARY,
    val sanctuarySource: SanctuarySource = SanctuarySource.SHOWCASE,
    val customWalletInput: String = "",
    val connectedAddress: String? = null,
    val isWalletBusy: Boolean = false,
    val isLoadingData: Boolean = true,
    val statusBanner: String? = null,
    val pulse: PulseData = PulseData(),
    val ecosystem: EcosystemData = EcosystemData(),
    val prunedMints: Set<String> = emptySet(),
    val plantedMints: Set<String> = emptySet(),
    val discover: DiscoverFeed = DiscoverFeed(),
    val searchQuery: String = "",
    val searchResults: List<DiscoverItem> = emptyList(),
    val isSearching: Boolean = false,
    val selectedSpecimenMint: String? = null,
    val specimenDetail: SpecimenDetail? = null,
    val isLoadingSpecimen: Boolean = false,
    val chronoCoinId: String = "solana",
    val chrono: ChronoHistory = ChronoHistory(),
    val chronoIndex: Int = 0,
    val gyroCrownEnabled: Boolean = false,
    val guardianRules: List<GuardianRule> = emptyList(),
    val seals: List<SealRecord> = emptyList(),
    val soundEnabled: Boolean = true,
    val motion: MotionState = MotionState(),
    val lastPulseNotice: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val dialogs = SeekerConnectDialogState()
    val haptics = HapticAcousticEngine(application)
    val motionController = MotionSensorController(
        context = application,
        onPocketShake = { triggerPocketHeartbeat(fromShake = true) },
    )

    private val seekerConnect = SeekerConnect(
        SeekerConnectConfig(
            identity = DappIdentity("Solarium", SolariumApi.BASE_URL, "favicon.ico"),
            chain = "solana:devnet",
        ),
        MwaSeekerLink(application),
        SharedPreferencesAuthorizationCache(application),
        dialogs,
    )

    private val _uiState = MutableStateFlow(
        SolariumUiState(
            prunedMints = SolariumPrefs.loadPrunedMints(application),
            plantedMints = SolariumPrefs.loadPlantedMints(application),
            guardianRules = SolariumPrefs.loadGuardianRules(application),
            seals = SolariumPrefs.loadSeals(application),
        )
    )
    val uiState: StateFlow<SolariumUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null

    init {
        SolariumAlertNotifier.ensureChannel(application)
        seekerConnect.authorization
            .onEach { auth ->
                val addr = auth?.accounts?.firstOrNull()?.address
                _uiState.update { it.copy(connectedAddress = addr) }
                if (addr != null && _uiState.value.sanctuarySource == SanctuarySource.MY_GARDEN) {
                    refreshActiveEcosystem()
                }
            }
            .launchIn(viewModelScope)

        motionController.state
            .onEach { ms ->
                _uiState.update { it.copy(motion = ms) }
                // Optional hands-free Gyroscope Chrono Crown scrubbing!
                val st = _uiState.value
                if (st.activeTab == InstrumentTab.CHRONO && st.gyroCrownEnabled && st.chrono.points.isNotEmpty()) {
                    val norm = ((ms.tiltX + 0.75f) / 1.5f).coerceIn(0f, 1f)
                    val targetIdx = (norm * st.chrono.points.lastIndex).toInt()
                    if (targetIdx != st.chronoIndex) {
                        setChronoIndex(targetIdx)
                    }
                }
            }
            .launchIn(viewModelScope)

        viewModelScope.launch { seekerConnect.restore() }
        refreshAll()
    }

    fun selectTab(tab: InstrumentTab) {
        haptics.tickCrown(if (tab == InstrumentTab.CHRONO) 1.15f else 0.95f)
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == InstrumentTab.CHRONO && _uiState.value.chrono.points.isEmpty()) {
            loadChrono(_uiState.value.chronoCoinId)
        }
        if (tab == InstrumentTab.EXPLORE && _uiState.value.discover.featured.isEmpty()) {
            loadDiscover()
        }
    }

    fun selectSanctuarySource(source: SanctuarySource) {
        haptics.tickCrown(1.05f)
        _uiState.update { it.copy(sanctuarySource = source) }
        if (source != SanctuarySource.CUSTOM) {
            refreshActiveEcosystem()
        }
    }

    fun updateCustomWalletInput(input: String) {
        _uiState.update { it.copy(customWalletInput = input) }
    }

    fun inspectCustomWallet() {
        val addr = _uiState.value.customWalletInput.trim()
        if (addr.length < 28) {
            _uiState.update { it.copy(statusBanner = "Enter a valid Solana wallet address (32–44 chars).") }
            return
        }
        haptics.tickCrown(1.1f)
        _uiState.update { it.copy(sanctuarySource = SanctuarySource.CUSTOM, statusBanner = "Inspecting ${addr.take(6)}…${addr.takeLast(4)}") }
        refreshActiveEcosystem()
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        haptics.soundEnabled = next
        if (next) haptics.tickCrown(1.2f)
        _uiState.update { it.copy(soundEnabled = next) }
    }

    fun toggleGyroCrown() {
        val next = !_uiState.value.gyroCrownEnabled
        haptics.tickCrown(if (next) 1.25f else 0.9f)
        _uiState.update { it.copy(gyroCrownEnabled = next) }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingData = true, statusBanner = null) }
            try {
                val pulse = SolariumApi.getPulse()
                val eco = fetchCurrentEcosystem()
                val chrono = SolariumApi.getChrono(_uiState.value.chronoCoinId)
                val discover = runCatching { SolariumApi.getDiscover() }.getOrDefault(DiscoverFeed())
                val lastIdx = (chrono.points.size - 1).coerceAtLeast(0)
                _uiState.update {
                    it.copy(
                        isLoadingData = false,
                        pulse = pulse,
                        ecosystem = eco,
                        chrono = chrono,
                        chronoIndex = lastIdx,
                        discover = discover,
                    )
                }
                syncHomeWidget(eco)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingData = false,
                        statusBanner = "Network sync notice: ${e.message?.take(80)}",
                    )
                }
            }
        }
    }

    private suspend fun fetchCurrentEcosystem(): EcosystemData {
        val st = _uiState.value
        return when (st.sanctuarySource) {
            SanctuarySource.SHOWCASE -> SolariumApi.getEcosystem("showcase")
            SanctuarySource.MY_GARDEN -> {
                val target = st.connectedAddress ?: "11111111111111111111111111111111"
                SolariumApi.getEcosystem(target, st.plantedMints)
            }
            SanctuarySource.CUSTOM -> {
                val target = st.customWalletInput.trim().ifBlank { "showcase" }
                SolariumApi.getEcosystem(target)
            }
        }
    }

    fun refreshActiveEcosystem() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingData = true) }
            runCatching { fetchCurrentEcosystem() }
                .onSuccess { eco ->
                    _uiState.update { it.copy(isLoadingData = false, ecosystem = eco) }
                    syncHomeWidget(eco)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingData = false, statusBanner = "Sync error: ${err.message?.take(70)}") }
                }
        }
    }

    fun loadDiscover() {
        viewModelScope.launch {
            runCatching { SolariumApi.getDiscover() }
                .onSuccess { feed -> _uiState.update { it.copy(discover = feed) } }
        }
    }

    fun updateSearchQuery(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
        searchJob?.cancel()
        if (q.trim().isEmpty()) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(350L)
            _uiState.update { it.copy(isSearching = true) }
            runCatching { SolariumApi.searchTokens(q.trim()) }
                .onSuccess { list -> _uiState.update { it.copy(searchResults = list, isSearching = false) } }
                .onFailure { _uiState.update { it.copy(isSearching = false) } }
        }
    }

    fun togglePlantMint(mint: String, symbol: String) {
        haptics.tickCrown(1.18f)
        val current = _uiState.value.plantedMints
        val next = if (mint in current) current - mint else current + mint
        SolariumPrefs.savePlantedMints(getApplication(), next)
        val actionLabel = if (mint in next) "Planted $symbol in My Garden." else "Removed $symbol from My Garden."
        _uiState.update { it.copy(plantedMints = next, statusBanner = actionLabel) }
        if (_uiState.value.sanctuarySource == SanctuarySource.MY_GARDEN) {
            refreshActiveEcosystem()
        }
    }

    fun openSpecimenSheet(mint: String) {
        haptics.tickCrown(1.08f)
        _uiState.update { it.copy(selectedSpecimenMint = mint, specimenDetail = null, isLoadingSpecimen = true) }
        viewModelScope.launch {
            runCatching { SolariumApi.getSpecimenDetail(mint) }
                .onSuccess { detail -> _uiState.update { it.copy(specimenDetail = detail, isLoadingSpecimen = false) } }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingSpecimen = false,
                            selectedSpecimenMint = null,
                            statusBanner = "Could not load specimen: ${err.message?.take(60)}",
                        )
                    }
                }
        }
    }

    fun closeSpecimenSheet() {
        _uiState.update { it.copy(selectedSpecimenMint = null, specimenDetail = null, isLoadingSpecimen = false) }
    }

    fun addGuardianRule(detail: SpecimenDetail) {
        haptics.playSealCommitted()
        val targetPrice = if (detail.priceUsd > 0) detail.priceUsd * 1.08 else 1.0
        val rule = GuardianRule(
            mint = detail.mint,
            symbol = detail.symbol,
            targetAboveUsd = targetPrice,
            minLiquidityUsd = (detail.liquidityUsd * 0.5).coerceAtLeast(25_000.0),
        )
        val next = (listOf(rule) + _uiState.value.guardianRules.filterNot { it.mint == detail.mint }).take(8)
        SolariumPrefs.saveGuardianRules(getApplication(), next)
        _uiState.update { it.copy(guardianRules = next, statusBanner = "Guardian alert armed for ${detail.symbol} (> ${formatCompactUsd(targetPrice)}).") }
    }

    fun fireTestGuardianNotification() {
        val p = _uiState.value.pulse
        val eco = _uiState.value.ecosystem
        haptics.playMarketHeartbeat(p.hapticPattern, p.hapticBpm)
        val solStr = String.format("$%.2f (%+.2f%%)", p.solPriceUsd.takeIf { it > 0 } ?: eco.solPriceUsd, p.solChange24h)
        val posted = SolariumAlertNotifier.postGuardianAlert(
            context = getApplication(),
            title = "Solarium Guardian · SOL $solStr",
            body = "Sanctuary ${eco.ecosystemState} · ${eco.buyPressurePct}% buy flow · Liquidity ${formatCompactUsd(eco.totalLiquidityUsd)} (Coingecko API)",
        )
        _uiState.update {
            it.copy(
                statusBanner = if (posted) {
                    "Live Android Guardian notification posted."
                } else {
                    "Enable notification permission to receive Seeker Guardian alerts."
                }
            )
        }
    }

    fun loadChrono(coinId: String) {
        haptics.tickCrown(1.1f)
        _uiState.update { it.copy(chronoCoinId = coinId) }
        viewModelScope.launch {
            runCatching { SolariumApi.getChrono(coinId) }
                .onSuccess { hist ->
                    _uiState.update {
                        it.copy(
                            chrono = hist,
                            chronoIndex = (hist.points.size - 1).coerceAtLeast(0),
                        )
                    }
                }
        }
    }

    fun setChronoIndex(newIndex: Int) {
        val pts = _uiState.value.chrono.points
        if (pts.isEmpty()) return
        val clamped = newIndex.coerceIn(0, pts.lastIndex)
        if (clamped != _uiState.value.chronoIndex) {
            val norm = pts[clamped].normalized
            haptics.tickCrown(0.75f + norm * 0.65f)
            _uiState.update { it.copy(chronoIndex = clamped) }
        }
    }

    fun triggerPocketHeartbeat(fromShake: Boolean = false) {
        val p = _uiState.value.pulse
        haptics.playMarketHeartbeat(p.hapticPattern, p.hapticBpm)
        val label = when (p.hapticPattern) {
            "rising_bloom" -> "Rising Bloom (${p.hapticBpm} BPM · ${p.buyPressurePct}% buy flow)"
            "volatile_pulse" -> "Volatility Pulse (${p.hapticBpm} BPM · SOL ${String.format("%+.2f%%", p.solChange24h)})"
            else -> "Steady Tide (${p.hapticBpm} BPM · Calm liquidity)"
        }
        _uiState.update {
            it.copy(lastPulseNotice = if (fromShake) "Pocket shake felt · $label" else label)
        }
    }

    fun pruneWeed(mint: String) {
        haptics.playPruneSnip()
        val next = _uiState.value.prunedMints + mint
        SolariumPrefs.savePrunedMints(getApplication(), next)
        val remaining = _uiState.value.ecosystem.weeds.count { it.mint !in next }
        _uiState.update {
            it.copy(
                prunedMints = next,
                statusBanner = if (remaining == 0) "Glass dome pruned clean · Serene Balance restored." else "Snipped coral weed ($remaining remaining).",
            )
        }
        syncHomeWidget(_uiState.value.ecosystem)
    }

    fun pruneAllWeeds() {
        val allMints = _uiState.value.ecosystem.weeds.map { it.mint }.toSet()
        if (allMints.isEmpty()) return
        haptics.playPruneSnip()
        val next = _uiState.value.prunedMints + allMints
        SolariumPrefs.savePrunedMints(getApplication(), next)
        _uiState.update {
            it.copy(
                prunedMints = next,
                statusBanner = "Pruned all ${allMints.size} spam airdrops · Water clarity restored to 100%.",
            )
        }
        syncHomeWidget(_uiState.value.ecosystem)
    }

    fun restoreWeeds() {
        haptics.tickCrown(0.9f)
        SolariumPrefs.savePrunedMints(getApplication(), emptySet())
        _uiState.update { it.copy(prunedMints = emptySet(), statusBanner = "Restored detected weeds for inspection.") }
        syncHomeWidget(_uiState.value.ecosystem)
    }

    fun connect(host: ComponentActivity) = host.lifecycleScope.launch {
        performWalletAction {
            seekerConnect.connect(host)
            haptics.playSealCommitted()
            "Connected to Solana Mobile wallet via Seeker Connect."
        }
    }

    fun disconnect() = viewModelScope.launch {
        performWalletAction {
            seekerConnect.disconnect()
            "Wallet disconnected."
        }
    }

    /**
     * Real Solana Mobile Wallet Adapter Transaction Signing (`signTransactions`):
     * Builds a real legacy Solana Memo v2 transaction via `/api/tx/memo`, signs it inside
     * the user's Solana Mobile wallet (Fake Wallet / Seeker Seed Vault / Phantom),
     * extracts the verifiable 64-byte Base58 transaction signature, and falls back gracefully
     * to `signMessages` if RPC blockhash is unavailable.
     */
    fun sealEcosystemOnSolana(host: ComponentActivity) = host.lifecycleScope.launch {
        val addr = _uiState.value.connectedAddress
        if (addr == null) {
            connect(host)
            return@launch
        }
        performWalletAction {
            val eco = _uiState.value.ecosystem
            val nowIso = Instant.now().toString()
            val prunedCount = eco.weeds.count { it.mint in _uiState.value.prunedMints }
            val activeWeeds = (eco.weeds.size - prunedCount).coerceAtLeast(0)
            val resolvedState = if (activeWeeds == 0 && eco.ecosystemState == "Needs Pruning") "Serene Balance" else eco.ecosystemState

            val memoText = "SOLARIUM v2 | $resolvedState | ${formatCompactUsd(eco.totalUsd)} | SOL ${String.format("$%.2f", eco.solPriceUsd)} | Pruned:$prunedCount | $nowIso"

            var sigB58: String? = null
            var kind = "MWA Memo Tx"

            // Primary: real Solana Memo v2 transaction signed via MWA signTransactions!
            val memoTx = runCatching { SolariumApi.buildDevnetMemoTx(addr, memoText) }.getOrNull()
            if (memoTx != null && memoTx.txBase64.isNotBlank()) {
                val txBytes = Base64.decode(memoTx.txBase64, Base64.DEFAULT)
                val signedTxBytes = seekerConnect.signTransactions(host, listOf(txBytes)).single()
                // Signature bytes sit at offset [1..65) right after the 1-byte signature count
                val sigBytes = if (signedTxBytes.size >= 65) signedTxBytes.copyOfRange(1, 65) else signedTxBytes
                sigB58 = Base58.encodeToString(sigBytes)
            } else {
                kind = "MWA Signed Proof"
                val sigBytes = seekerConnect.signMessages(host, listOf(addr), listOf(memoText.encodeToByteArray())).single()
                sigB58 = Base58.encodeToString(sigBytes)
            }

            val rec = SealRecord(
                timestampIso = nowIso,
                wallet = addr,
                ecosystemState = resolvedState,
                totalUsd = eco.totalUsd,
                solPriceUsd = eco.solPriceUsd,
                prunedCount = prunedCount,
                signatureBase58 = sigB58!!,
                kind = kind,
            )
            val updatedSeals = SolariumPrefs.addSeal(getApplication(), rec)
            _uiState.update { it.copy(seals = updatedSeals) }
            haptics.playSealCommitted()
            "$kind Sealed · ${sigB58.take(8)}…${sigB58.takeLast(6)}"
        }
    }

    fun syncHomeWidget(eco: EcosystemData = _uiState.value.ecosystem) {
        val remainingWeeds = eco.weeds.count { it.mint !in _uiState.value.prunedMints }
        val resolvedState = if (remainingWeeds == 0 && eco.ecosystemState == "Needs Pruning") "Serene Balance" else eco.ecosystemState
        SolariumPrefs.saveWidgetSnapshot(
            context = getApplication(),
            state = resolvedState,
            totalUsd = eco.totalUsd,
            solPriceUsd = eco.solPriceUsd.takeIf { it > 0 } ?: _uiState.value.pulse.solPriceUsd,
            change24h = _uiState.value.pulse.solChange24h,
            weedsRemaining = remainingWeeds,
        )
        SolariumWidgetProvider.refreshAll(getApplication())
    }

    private suspend fun performWalletAction(action: suspend () -> String?) {
        _uiState.update { it.copy(isWalletBusy = true) }
        try {
            val msg = action()
            if (msg != null) _uiState.update { it.copy(statusBanner = msg) }
        } catch (e: SeekerConnectException) {
            _uiState.update { it.copy(statusBanner = "Wallet action cancelled or failed (${e.code}).") }
        } catch (e: Exception) {
            _uiState.update { it.copy(statusBanner = "Wallet notice: ${e.message?.take(90)}") }
        } finally {
            _uiState.update { it.copy(isWalletBusy = false) }
        }
    }
}
