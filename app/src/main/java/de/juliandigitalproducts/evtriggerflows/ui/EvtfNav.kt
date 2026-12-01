package de.juliandigitalproducts.evtriggerflows.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.navigation.NavHostController
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.ui.screens.AddressesScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.AboutScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.LicensesScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.NoticesScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.BackupScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.AutomationScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.Car3DScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.BehaviorScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.CarFinderScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.DesignScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.GuideScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.GuideTargets
import de.juliandigitalproducts.evtriggerflows.ui.screens.HomeScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.KeyCardScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.MenuConfigScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.MenuSection
import de.juliandigitalproducts.evtriggerflows.ui.screens.PairScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.ReportScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.SettingsScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.VehicleScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.VehiclesScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.WearConfigScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.WearKeyCardScreen
import de.juliandigitalproducts.evtriggerflows.ui.screens.WearPairScreen

private enum class Tab(val route: String, val labelRes: Int, val icon: ImageVector) {
  HOME("home", R.string.tab_favorites, Icons.Filled.Star),
  VEHICLE("vehicle", R.string.tab_vehicle, Icons.Filled.DirectionsCar),
  SETTINGS("settings", R.string.tab_settings, Icons.Filled.Settings),
}

const val TAG_NAV_BAR = "nav_bar"
const val TAG_NAV_RAIL = "nav_rail"

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun EvtfNavHost(vm: EvtfViewModel, state: EvtfUiState, pendingRoute: String? = null, onRouteShown: () -> Unit = {}) {
  val nav = rememberNavController()
  LaunchedEffect(pendingRoute, state.loaded) {
    // Only once the NavHost (and its graph) exists.
    if (pendingRoute != null && state.loaded) {
      nav.navigate(pendingRoute) { launchSingleTop = true }
      onRouteShown()
    }
  }
  val backStack by nav.currentBackStackEntryAsState()
  val currentRoute = backStack?.destination?.route
  // Start where the app was left (vehicle the first time); remember each tab switch.
  val startRoute = remember(state.loaded) {
    Tab.entries.firstOrNull { it.route == state.settings.lastTab }?.route ?: Tab.VEHICLE.route
  }
  LaunchedEffect(currentRoute) {
    if (state.loaded && currentRoute != null && Tab.entries.any { it.route == currentRoute }) vm.rememberTab(currentRoute)
  }
  if (!state.loaded) return

  // U9: landscape with room for it (≥ 600 dp wide) gets a navigation rail at the side, phones the bottom bar.
  val window = windowSize()
  val useRail = window.width > window.height && window.width >= 600.dp
  val showTabs = currentRoute in Tab.entries.map { it.route }
  fun isSelected(tab: Tab) = backStack?.destination?.hierarchy?.any { it.route == tab.route } == true
  fun open(tab: Tab) = nav.navigate(tab.route) {
    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
  }

  Scaffold(
    bottomBar = {
      if (showTabs && !useRail) {
        NavigationBar(Modifier.testTag(TAG_NAV_BAR)) {
          Tab.entries.forEach { tab ->
            NavigationBarItem(
              selected = isSelected(tab),
              onClick = { open(tab) },
              icon = { Icon(tab.icon, contentDescription = null) },
              label = { Text(stringResource(tab.labelRes)) },
            )
          }
        }
      }
    },
  ) { padding ->
    // Consume the bars' insets here, so the screens' own top bars don't add the status bar a second time.
    Row(Modifier.padding(padding).consumeWindowInsets(padding)) {
      if (showTabs && useRail) {
        NavigationRail(Modifier.testTag(TAG_NAV_RAIL)) {
          Tab.entries.forEach { tab ->
            NavigationRailItem(
              selected = isSelected(tab),
              onClick = { open(tab) },
              icon = { Icon(tab.icon, contentDescription = null) },
              label = { Text(stringResource(tab.labelRes)) },
            )
          }
        }
      }
      EvtfNavGraph(vm, state, nav, startRoute, Modifier.weight(1f))
    }
  }
}

@Composable
private fun EvtfNavGraph(vm: EvtfViewModel, state: EvtfUiState, nav: NavHostController, startRoute: String, modifier: Modifier) {
  NavHost(
    navController = nav,
    startDestination = startRoute,
    modifier = modifier,
  ) {
    composable(Tab.HOME.route) {
      HomeScreen(vm, state, onAddVehicle = { nav.navigate("vehicles") }, onAddAddress = { nav.navigate("addresses") })
    }
    composable(Tab.VEHICLE.route) {
      VehicleScreen(
        vm, state,
        onAddVehicle = { nav.navigate("vehicles") },
        onAddAddress = { nav.navigate("addresses") },
        onPair = { nav.navigate("pair") },
        onFindCar = { nav.navigate("find_car") },
        onOpen3d = { nav.navigate("car3d") },
      )
    }
    composable(Tab.SETTINGS.route) {
      SettingsScreen(
        vm, state,
        onVehicles = { nav.navigate("vehicles") },
        onMenu = { nav.navigate("menu") },
        onDesign = { nav.navigate("design") },
        onBehavior = { nav.navigate("behavior") },
        onWear = { nav.navigate("wear") },
        onAutomation = { nav.navigate("automation") },
        onAbout = { nav.navigate("about") },
        onGuide = { nav.navigate("guide") },
        onReport = { nav.navigate("report") },
        onBackup = { nav.navigate("backup") },
        onKeyCard = { nav.navigate("nfc_card") },
        onAddresses = { nav.navigate("addresses") },
      )
    }
    composable("addresses") { AddressesScreen(vm, state, onBack = { nav.popBackStack() }) }
    composable("behavior") { BehaviorScreen(vm, state, onBack = { nav.popBackStack() }, onKeyCard = { nav.navigate("nfc_card") }) }
    composable("design") { DesignScreen(vm, state, onBack = { nav.popBackStack() }) }
    composable("vehicles") { VehiclesScreen(vm, state, onBack = { nav.popBackStack() }) }
    composable("menu") { MenuConfigScreen(vm, state, onBack = { nav.popBackStack() }, onOpen = { nav.navigate("menu/${it.route}") }) }
    composable("menu/{section}") { entry ->
      val section = MenuSection.entries.firstOrNull { it.route == entry.arguments?.getString("section") }
      MenuConfigScreen(vm, state, onBack = { nav.popBackStack() }, section = section)
    }
    composable("wear") {
      WearConfigScreen(
        vm, state,
        onBack = { nav.popBackStack() },
        onPairWatch = { nav.navigate("wear_pair") },
        onWatchKeyCard = { nav.navigate("wear_nfc_card") },
      )
    }
    composable("wear_nfc_card") {
      WearKeyCardScreen(onBack = { nav.popBackStack() }, onReport = { nav.navigate("report") })
    }
    composable("wear_pair") {
      WearPairScreen(vm, state, onBack = { nav.popBackStack() }, onReport = { nav.navigate("report") })
    }
    composable("report") { ReportScreen(onBack = { nav.popBackStack() }) }
    composable("backup") { BackupScreen(vm, onBack = { nav.popBackStack() }) }
    composable("car3d") { Car3DScreen(vm, state, onBack = { nav.popBackStack() }) }
    composable("find_car") { CarFinderScreen(state, onBack = { nav.popBackStack() }) }
    composable("nfc_card") {
      KeyCardScreen(vm, state, onBack = { nav.popBackStack() }, onReport = { nav.navigate("report") })
    }
    composable("automation") { AutomationScreen(vm, state, onBack = { nav.popBackStack() }) }
    composable("about") {
      AboutScreen(
        onBack = { nav.popBackStack() },
        onOpenLicenses = { nav.navigate("licenses") },
        onOpenNotices = { nav.navigate("notices") },
      )
    }
    composable("licenses") { LicensesScreen(onBack = { nav.popBackStack() }) }
    composable("notices") { NoticesScreen(onBack = { nav.popBackStack() }) }
    composable("pair") {
      PairScreen(
        vm, state,
        onBack = { nav.popBackStack() },
        onVehicles = { nav.navigate("vehicles") },
        onReport = { nav.navigate("report") },
      )
    }
    composable("guide") {
      GuideScreen(
        vm, state,
        onBack = { nav.popBackStack() },
        go = GuideTargets(
          vehicles = { nav.navigate("vehicles") },
          pair = { nav.navigate("pair") },
          menu = { nav.navigate("menu") },
          wear = { nav.navigate("wear") },
          automation = { nav.navigate("automation") },
          keyCard = { nav.navigate("nfc_card") },
        ),
      )
    }
  }
}
