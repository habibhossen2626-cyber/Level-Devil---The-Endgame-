package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.model.UiPageConfig
import com.example.model.UiPageId
import com.example.ui.dev.DevSection
import com.example.ui.dev.DeveloperAuthDialog
import com.example.ui.dev.DeveloperHubScreen
import com.example.ui.game.GameplayScreen
import com.example.ui.screens.*
import com.example.ui.theme.TrapAmber
import com.example.ui.theme.TrapCharcoal
import com.example.ui.theme.TrapCraftTheme
import com.example.ui.theme.TrapCream
import com.example.viewmodel.AuthResult
import com.example.viewmodel.TrapCraftViewModel
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable data object RouteSplash
@Serializable data object RouteMainMenu
@Serializable data object RouteLevelSelect
@Serializable data class RouteGameplay(val levelNumber: Int, val isTestMode: Boolean = false)
@Serializable data object RouteShop
@Serializable data object RouteSettings
@Serializable data object RouteCustomize
@Serializable data class RouteDeveloperHub(val initialSection: String = "LEVEL_EDITOR", val initialLevel: Int = 1)

class MainActivity : ComponentActivity() {

  private val viewModel: TrapCraftViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      window.attributes.layoutInDisplayCutoutMode =
        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
    WindowCompat.getInsetsController(window, window.decorView).apply {
      systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      hide(WindowInsetsCompat.Type.statusBars())
    }

    setContent {
      TrapCraftTheme {
        TrapCraftApp(viewModel = viewModel)
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.soundEngine.startBgm()
  }

  override fun onPause() {
    super.onPause()
    viewModel.soundEngine.stopBgm()
  }
}

@Composable
fun TrapCraftApp(viewModel: TrapCraftViewModel) {
  val navController = rememberNavController()
  val isLoaded by viewModel.isLoaded.collectAsState()
  val devConfig by viewModel.developerConfig.collectAsState()
  val playerSave by viewModel.playerSave.collectAsState()
  val isDevUnlocked by viewModel.isDeveloperUnlocked.collectAsState()
  val billingState by viewModel.billingState.collectAsState()
  val productDetails by viewModel.productDetailsMap.collectAsState()
  val statusBanner by viewModel.statusBanner.collectAsState()

  var showDevAuthDialog by remember { mutableStateOf(false) }

  LaunchedEffect(statusBanner) {
    if (statusBanner != null) {
      delay(3000L)
      viewModel.dismissBanner()
    }
  }

  if (!isLoaded) return

  Box(modifier = Modifier.fillMaxSize()) {
    NavHost(navController = navController, startDestination = RouteSplash) {
      composable<RouteSplash> {
        SplashScreen(
          uiPage = devConfig.ui.pages[UiPageId.LOADING] ?: UiPageConfig(UiPageId.LOADING),
          assets = devConfig.assets,
          onFinished = {
            navController.navigate(RouteMainMenu) {
              popUpTo(RouteSplash) { inclusive = true }
            }
          },
        )
      }

      composable<RouteMainMenu> {
        MainMenuScreen(
          developerConfig = devConfig,
          playerSave = playerSave,
          onPlay = {
            viewModel.soundEngine.playClick()
            val targetLevel = playerSave.unlockedLevelNumber.coerceIn(1, 20)
            navController.navigate(RouteGameplay(levelNumber = targetLevel, isTestMode = false))
          },
          onLevels = {
            viewModel.soundEngine.playClick()
            navController.navigate(RouteLevelSelect)
          },
          onShop = {
            viewModel.soundEngine.playClick()
            navController.navigate(RouteShop)
          },
          onCustomize = {
            viewModel.soundEngine.playClick()
            navController.navigate(RouteCustomize)
          },
          onSettings = {
            viewModel.soundEngine.playClick()
            navController.navigate(RouteSettings)
          },
          onOpenHiddenOwnerAuth = {
            if (isDevUnlocked && viewModel.hasAuthorizedDeveloperSession()) {
              navController.navigate(RouteDeveloperHub())
            } else {
              showDevAuthDialog = true
            }
          },
        )
      }

      composable<RouteLevelSelect> {
        LevelSelectionScreen(
          levels = devConfig.levels,
          playerSave = playerSave,
          onSelectLevel = { num ->
            viewModel.soundEngine.playClick()
            navController.navigate(RouteGameplay(levelNumber = num, isTestMode = false))
          },
          onBack = { navController.popBackStack() },
        )
      }

      composable<RouteGameplay> { entry ->
        val route = entry.toRoute<RouteGameplay>()
        val authorizedTestMode = route.isTestMode && viewModel.hasAuthorizedDeveloperSession()
        val levelAccessible =
          authorizedTestMode ||
            playerSave.premiumUnlocked ||
            route.levelNumber <= playerSave.unlockedLevelNumber
        if (!levelAccessible) {
          LaunchedEffect(route.levelNumber) {
            navController.popBackStack()
          }
          Box(modifier = Modifier.fillMaxSize())
        } else {
          val level = devConfig.levels.firstOrNull { it.number == route.levelNumber } ?: devConfig.levels.first()
          GameplayScreen(
            level = level,
            developerConfig = devConfig,
            playerSave = playerSave,
            soundEngine = viewModel.soundEngine,
            isTestMode = authorizedTestMode,
            onDeathRecorded = viewModel::recordDeath,
            onLevelCompleted = { timeMs, deaths, coins ->
              viewModel.completeLevel(level.number, timeMs, deaths, coins)
            },
            onNextLevel = { nextNum ->
              navController.navigate(RouteGameplay(levelNumber = nextNum, isTestMode = false)) {
                popUpTo(RouteGameplay(levelNumber = route.levelNumber, isTestMode = false)) { inclusive = true }
              }
            },
            onExitToMenu = { navController.popBackStack() },
          )
        }
      }

      composable<RouteShop> {
        ShopScreen(
          shopConfig = devConfig.shop,
          playerSave = playerSave,
          billingState = billingState,
          productDetailsMap = productDetails,
          isServerVerificationConfigured = viewModel.isBillingVerificationConfigured(),
          onConnectBilling = viewModel::connectBilling,
          onBuyVirtualItem = viewModel::purchaseVirtualItem,
          onBuyRealMoneyProduct = viewModel::buyRealMoneyProduct,
          onRestorePurchases = viewModel::restoreRealMoneyPurchases,
          onClearBillingMessage = viewModel.billingManager::clearMessage,
          onBack = { navController.popBackStack() },
        )
      }

      composable<RouteCustomize> {
        CharacterCustomizationScreen(
          developerConfig = devConfig,
          playerSave = playerSave,
          onEquipItem = viewModel::equipVirtualItem,
          onOpenShop = { navController.navigate(RouteShop) },
          onBack = { navController.popBackStack() },
        )
      }

      composable<RouteSettings> {
        PlayerSettingsScreen(
          settings = playerSave.playerSettings,
          onUpdateSettings = viewModel::updatePlayerSettings,
          onResetProgress = viewModel::resetPlayerProgress,
          onBack = { navController.popBackStack() },
        )
      }

      composable<RouteDeveloperHub> { entry ->
        if (!isDevUnlocked || !viewModel.hasAuthorizedDeveloperSession()) {
          LaunchedEffect(Unit) {
            navController.popBackStack(RouteMainMenu, inclusive = false)
          }
          Box(modifier = Modifier.fillMaxSize())
        } else {
          val route = entry.toRoute<RouteDeveloperHub>()
          val section = DevSection.entries.firstOrNull { it.name == route.initialSection } ?: DevSection.LEVEL_EDITOR
          DeveloperHubScreen(
            viewModel = viewModel,
            initialSection = section,
            initialLevelNumber = route.initialLevel,
            onTestLevel = { lvl ->
              if (viewModel.hasAuthorizedDeveloperSession()) {
                navController.navigate(RouteGameplay(levelNumber = lvl.number, isTestMode = true))
              }
            },
            onExit = {
              viewModel.lockDeveloperMode()
              navController.popBackStack()
            },
          )
        }
      }
    }

    statusBanner?.let { msg ->
      Snackbar(
        containerColor = TrapCharcoal,
        contentColor = TrapAmber,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .widthIn(max = 360.dp)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(16.dp),
      ) {
        Text(msg, color = TrapCream)
      }
    }

    if (showDevAuthDialog) {
      DeveloperAuthDialog(
        isOwnerProvisioned = viewModel.isOwnerProvisioned(),
        recoveryHint = devConfig.adminSecurity.recoveryHint,
        onVerifyPin = { pin ->
          val res = viewModel.authenticateAdminPin(pin)
          if (res is AuthResult.Success) {
            showDevAuthDialog = false
            navController.navigate(RouteDeveloperHub())
          }
          res
        },
        onDismiss = { showDevAuthDialog = false },
      )
    }
  }
}
