package com.solarium

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.funkatronics.encoders.Base58
import com.solarium.data.ChronoHistory
import com.solarium.data.EcosystemData
import com.solarium.data.PulseData
import com.solarium.data.SealRecord
import com.solarium.data.SolariumApi
import com.solarium.data.SolariumPrefs
import com.solarium.hardware.HapticAcousticEngine
import com.solarium.hardware.MotionSensorController
import com.solarium.hardware.MotionState
import com.solarium.widget.SolariumWidgetProvider
import com.solanamobile.seekerconnect.DappIdentity
import com.solanamobile.seekerconnect.SeekerConnect
import com.solanamobile.seekerconnect.SeekerConnectConfig
import com.solanamobile.seekerconnect.SeekerConnectException
import com.solanamobile.seekerconnect.android.MwaSeekerLink
import com.solanamobile.seekerconnect.android.SharedPreferencesAuthorizationCache
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogState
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
    CHRONO("Chrono"),
    FIELD_NOTES("Field Notes"),
}

data class SolariumUiState(
    val activeTab: InstrumentTab = InstrumentTab.SANCTUARY,
    val connectedAddress: String? = null,
    val useShowcaseSpecimen: Boolean = true,
    val isWalletBusy: Boolean = false,
    val isLoadingData: Boolean = true,
    val statusBanner: String? = null,
    val pulse: PulseData = PulseData(),
    val ecosystem: EcosystemData = EcosystemData(),
    val prunedMints: Set<String> = emptySet(),
    val chronoCoinId: String = "solana",
    val chrono: ChronoHistory = ChronoHistory(),
    val chronoIndex: Int = 0,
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
            seals = SolariumPrefs.loadSeals(application),
        )
    )
    val uiState: StateFlow<SolariumUiState> = _uiState.asStateFlow()

    init {
        seekerConnect.authorization
            .onEach { auth ->
                val addr = auth?.accounts?.firstOrNull()?.address
                _uiState.update { it.copy(connectedAddress = addr) }
                if (addr != null && !_uiState.value.useShowcaseSpecimen) {
                    refreshEcosystem(addr)
                }
            }
            .launchIn(viewModelScope)

        motionController.state
            .onEach { ms -> _uiState.update { it.copy(motion = ms) } }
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
    }

    fun toggleSpecimenSource(useShowcase: Boolean) {
        haptics.tickCrown(1.05f)
        _uiState.update { it.copy(useShowcaseSpecimen = useShowcase) }
        val target = if (useShowcase) "showcase" else (_uiState.value.connectedAddress ?: "showcase")
        refreshEcosystem(target)
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        haptics.soundEnabled = next
        if (next) haptics.tickCrown(1.2f)
        _uiState.update { it.copy(soundEnabled = next) }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingData = true, statusBanner = null) }
            try {
                val pulse = SolariumApi.getPulse()
                val targetWallet = if (_uiState.value.useShowcaseSpecimen) "showcase" else (_uiState.value.connectedAddress ?: "showcase")
                val eco = SolariumApi.getEcosystem(targetWallet)
                val chrono = SolariumApi.getChrono(_uiState.value.chronoCoinId)
                val lastIdx = (chrono.points.size - 1).coerceAtLeast(0)
                _uiState.update {
                    it.copy(
                        isLoadingData = false,
                        pulse = pulse,
                        ecosystem = eco,
                        chrono = chrono,
                        chronoIndex = lastIdx,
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

    fun refreshEcosystem(walletOrShowcase: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingData = true) }
            runCatching { SolariumApi.getEcosystem(walletOrShowcase) }
                .onSuccess { eco ->
                    _uiState.update { it.copy(isLoadingData = false, ecosystem = eco) }
                    syncHomeWidget(eco)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingData = false, statusBanner = "Sync error: ${err.message?.take(70)}") }
                }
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
        _uiState.update { it.copy(prunedMints = next, statusBanner = "Pruned spam airdrop from glass dome.") }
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
     * Real Mobile Wallet Adapter cryptographic signing ritual:
     * Signs a timestamped Solarium Living Ecosystem Proof (Coingecko spot + liquidity + pruned count)
     * via SeekerConnect.signMessages() and persists the verifiable Base58 signature.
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

            val payload = buildString {
                appendLine("SOLARIUM · LIVING ECOSYSTEM SEAL")
                appendLine("Wallet: $addr")
                appendLine("State: $resolvedState")
                appendLine("Tracked USD: ${String.format("$%.2f", eco.totalUsd)}")
                appendLine("SOL Spot (Coingecko): ${String.format("$%.2f", eco.solPriceUsd)}")
                appendLine("Spam Weeds Pruned: $prunedCount")
                appendLine("Timestamp: $nowIso")
            }
            val sigBytes = seekerConnect.signMessages(
                host,
                listOf(addr),
                listOf(payload.encodeToByteArray()),
            ).single()
            val sigB58 = Base58.encodeToString(sigBytes)
            val rec = SealRecord(
                timestampIso = nowIso,
                wallet = addr,
                ecosystemState = resolvedState,
                totalUsd = eco.totalUsd,
                solPriceUsd = eco.solPriceUsd,
                prunedCount = prunedCount,
                signatureBase58 = sigB58,
            )
            val updatedSeals = SolariumPrefs.addSeal(getApplication(), rec)
            _uiState.update { it.copy(seals = updatedSeals) }
            haptics.playSealCommitted()
            "Ecosystem Sealed · Sig ${sigB58.take(8)}…${sigB58.takeLast(6)}"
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
