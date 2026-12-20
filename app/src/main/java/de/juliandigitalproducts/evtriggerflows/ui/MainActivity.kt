package de.juliandigitalproducts.evtriggerflows.ui

import android.content.Intent
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort
import kotlinx.coroutines.launch
import de.juliandigitalproducts.evtriggerflows.widget.CarFinderWidget
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.juliandigitalproducts.evtriggerflows.core.WearContract
import de.juliandigitalproducts.evtriggerflows.nfc.KeyCardRegistration
import de.juliandigitalproducts.evtriggerflows.ui.components.ActivationOverlay
import de.juliandigitalproducts.evtriggerflows.ui.components.OnboardingSheet
import de.juliandigitalproducts.evtriggerflows.ui.theme.EvtfTheme
import de.juliandigitalproducts.evtriggerflows.ui.theme.SystemBarsForTheme

class MainActivity : FragmentActivity() {
  /** Screen to open from a deep link (e.g. the watch opening its pairing assistant); null once shown. */
  private val pendingRoute = mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    super.onCreate(savedInstanceState)
    if (savedInstanceState == null) pendingRoute.value = routeFor(intent)
    enableEdgeToEdge()
    setContent {
      val vm: EvtfViewModel = viewModel()
      val state by vm.state.collectAsStateWithLifecycle()
      EvtfTheme(
        themeMode = state.settings.theme,
        dynamicColor = state.settings.dynamicColor,
        design = state.settings.design,
      ) {
        SystemBarsForTheme()
        Box(Modifier.fillMaxSize()) {
          EvtfNavHost(vm, state, pendingRoute.value, onRouteShown = { pendingRoute.value = null })
          ActivationOverlay(vm)
          if (!state.settings.onboarded) OnboardingSheet(onDismiss = { vm.markOnboarded() })
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    routeFor(intent)?.let { pendingRoute.value = it }
  }

  private fun routeFor(intent: Intent?): String? = when (intent?.data?.toString()) {
    WearContract.DEEP_LINK_WEAR_PAIR -> "wear_pair"
    DEEP_LINK_FIND_CAR -> "find_car"
    DEEP_LINK_CAR_3D -> "car3d"
    else -> null
  }

  companion object {
    /** Opened by the "find my car" widget (explicit intent, not exported as a link). */
    const val DEEP_LINK_FIND_CAR = "evtf://find-car"
    /** Full-screen 3D car (explicit intent only). */
    const val DEEP_LINK_CAR_3D = "evtf://car3d"
  }

  override fun onResume() {
    super.onResume()
    // The "find my car" widget shows the distance from the phone's position: refresh it when the app opens.
    lifecycleScope.launch { runBestEffort("refresh finder widget") { CarFinderWidget().updateAll(this@MainActivity) } }
    KeyCardRegistration.setForeground(this, resumed = true)
  }

  override fun onPause() {
    KeyCardRegistration.setForeground(this, resumed = false)
    super.onPause()
  }
}
