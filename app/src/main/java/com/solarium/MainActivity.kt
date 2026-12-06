package com.solarium

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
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
                ) { innerPadding ->
                    SolariumAppScreen(
                        state = state,
                        onSelectTab = viewModel::selectTab,
                        onConnect = { viewModel.connect(this) },
                        onDisconnect = viewModel::disconnect,
                        onToggleSpecimen = viewModel::toggleSpecimenSource,
                        onDomeTap = { viewModel.triggerPocketHeartbeat(fromShake = false) },
                        onDomeDrag = { dx, dy -> viewModel.motionController.nudgeInteractiveTilt(dx, dy) },
                        onPruneWeed = viewModel::pruneWeed,
                        onRestoreWeeds = viewModel::restoreWeeds,
                        onSealHoldStep = { p -> viewModel.haptics.playSealStep(p) },
                        onSealCommit = { viewModel.sealEcosystemOnSolana(this) },
                        onChronoCoinSelect = viewModel::loadChrono,
                        onChronoScrub = viewModel::setChronoIndex,
                        onTestHaptic = { pattern ->
                            viewModel.haptics.playMarketHeartbeat(pattern, 72)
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
