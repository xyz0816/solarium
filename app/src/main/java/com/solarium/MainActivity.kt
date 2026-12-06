package com.solarium

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solarium.ui.SolariumAppScreen
import com.solarium.ui.theme.SolariumTheme
import com.solarium.ui.theme.VellumBg
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.fireTestGuardianNotification()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        setContent {
            SolariumTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = VellumBg,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                ) { innerPadding ->
                    SolariumAppScreen(
                        state = state,
                        onSelectTab = viewModel::selectTab,
                        onSelectSource = viewModel::selectSanctuarySource,
                        onCustomWalletChange = viewModel::updateCustomWalletInput,
                        onInspectCustomWallet = viewModel::inspectCustomWallet,
                        onConnect = { viewModel.connect(this) },
                        onDisconnect = viewModel::disconnect,
                        onPlantTap = viewModel::openSpecimenSheet,
                        onWeedTap = viewModel::pruneWeed,
                        onEmptyDomeTap = { viewModel.triggerPocketHeartbeat(fromShake = false) },
                        onDomeDrag = { dx, dy -> viewModel.motionController.nudgeInteractiveTilt(dx, dy) },
                        onPruneWeed = viewModel::pruneWeed,
                        onPruneAllWeeds = viewModel::pruneAllWeeds,
                        onRestoreWeeds = viewModel::restoreWeeds,
                        onSealHoldStep = { p -> viewModel.haptics.playSealStep(p) },
                        onSealCommit = { viewModel.sealEcosystemOnSolana(this) },
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onTogglePlantMint = viewModel::togglePlantMint,
                        onCloseSpecimen = viewModel::closeSpecimenSheet,
                        onAddGuardianRule = viewModel::addGuardianRule,
                        onChronoCoinSelect = viewModel::loadChrono,
                        onChronoScrub = viewModel::setChronoIndex,
                        onToggleGyroCrown = viewModel::toggleGyroCrown,
                        onTestHaptic = { pattern -> viewModel.haptics.playMarketHeartbeat(pattern, 72) },
                        onTestNotification = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.fireTestGuardianNotification()
                        },
                        onToggleSound = viewModel::toggleSound,
                        onSyncWidget = { viewModel.syncHomeWidget() },
                        onRefresh = viewModel::refreshAll,
                        modifier = Modifier.padding(innerPadding),
                    )
                }

                SeekerConnectDialogs(viewModel.dialogs)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.motionController.start()
    }

    override fun onPause() {
        super.onPause()
        viewModel.motionController.stop()
    }
}
