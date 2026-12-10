package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.components.UberModalHost
import com.example.features.account.AccountScreen
import com.example.features.activity.ActivityScreen
import com.example.features.auth.LoginScreen
import com.example.features.driver.DriverAdminScreen
import com.example.features.home.HomeScreen
import com.example.features.ride.RideFlowOverlay
import com.example.features.services.ServicesScreen
import com.example.model.MainTab
import com.example.model.RidePhase
import com.example.model.UserRole
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.theme.UberTheme
import com.example.viewmodel.UberViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
    )
    setContent {
      UberTheme {
        UberRootApp()
      }
    }
  }
}

@Composable
fun UberRootApp(viewModel: UberViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val haptics = LocalHapticFeedback.current

  when (uiState.userRole) {
    UserRole.LoginChoice -> {
      LoginScreen(viewModel = viewModel)
      UberModalHost(uiState = uiState, viewModel = viewModel)
    }
    UserRole.DriverAdmin -> {
      Scaffold(
        containerColor = UberColors.White,
        contentWindowInsets = WindowInsets.navigationBars,
      ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
          DriverAdminScreen(uiState = uiState, viewModel = viewModel, contentPadding = innerPadding)
        }
      }
      UberModalHost(uiState = uiState, viewModel = viewModel)
    }
    UserRole.Client -> {
      Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
          containerColor = UberColors.White,
          contentWindowInsets = WindowInsets.navigationBars,
          bottomBar = {
            if (uiState.ridePhase == RidePhase.None) {
              NavigationBar(
                containerColor = UberColors.White,
                tonalElevation = 0.dp,
              ) {
                val items =
                  listOf(
                    Triple(MainTab.Home, Brand.Copy.TAB_HOME, Pair(Icons.Filled.Home, Icons.Outlined.Home)),
                    Triple(MainTab.Services, Brand.Copy.TAB_SERVICES, Pair(Icons.Filled.Apps, Icons.Outlined.Apps)),
                    Triple(MainTab.Activity, Brand.Copy.TAB_ACTIVITY, Pair(Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong)),
                    Triple(MainTab.Account, Brand.Copy.TAB_ACCOUNT, Pair(Icons.Filled.Person, Icons.Outlined.Person)),
                  )
                items.forEach { (tab, label, icons) ->
                  val selected = uiState.activeTab == tab
                  NavigationBarItem(
                    selected = selected,
                    onClick = { viewModel.selectTab(tab) },
                    icon = {
                      Icon(
                        imageVector = if (selected) icons.first else icons.second,
                        contentDescription = label,
                      )
                    },
                    label = {
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontSize = 11.sp,
                          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                      )
                    },
                    colors =
                      NavigationBarItemDefaults.colors(
                        selectedIconColor = UberColors.Black,
                        selectedTextColor = UberColors.Black,
                        unselectedIconColor = UberColors.SecondaryText,
                        unselectedTextColor = UberColors.SecondaryText,
                        indicatorColor = Color.Transparent,
                      ),
                    modifier = Modifier.testTag("tab_${label.lowercase()}"),
                  )
                }
              }
            }
          },
        ) { innerPadding ->
          Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            when (uiState.activeTab) {
              MainTab.Home -> HomeScreen(uiState = uiState, viewModel = viewModel, contentPadding = innerPadding)
              MainTab.Services -> ServicesScreen(uiState = uiState, viewModel = viewModel, contentPadding = innerPadding)
              MainTab.Activity -> ActivityScreen(uiState = uiState, viewModel = viewModel, contentPadding = innerPadding)
              MainTab.Account -> AccountScreen(uiState = uiState, viewModel = viewModel, contentPadding = innerPadding)
            }
          }
        }

        // Active ride flow overlay (WhereTo, ChooseRide, ConfirmPickup, FindingRide, DriverArriving, OnTrip, RateTrip)
        RideFlowOverlay(uiState = uiState, viewModel = viewModel)

        // Modals (sheets for Now, For me, Payment, Chat, Call, Share trip, Custom tip, Account/Services)
        UberModalHost(uiState = uiState, viewModel = viewModel)

        // Invisible 44x44dp HOOK MODE target at top-right just below the status bar on every screen
        Box(
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .statusBarsPadding()
              .size(44.dp)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.triggerHookMode()
              }
              .testTag("hook_mode_hotspot"),
        )
      }
    }
  }
}
