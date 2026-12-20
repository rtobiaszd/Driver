package com.example

import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.components.UberModalHost
import com.example.data.DriverPreferences
import com.example.data.FixtureDataSource
import com.example.data.RideAlertNotifier
import com.example.features.account.AccountScreen
import com.example.features.activity.ActivityScreen
import com.example.features.admin.SuperAdminScreen
import com.example.features.auth.GoogleSignInScreen
import com.example.features.auth.MandatoryPhoneRegistrationScreen
import com.example.features.commerce.CommerceAdminScreen
import com.example.features.driver.DriverAdminScreen
import com.example.features.home.HomeScreen
import com.example.features.home.NearbyDriversScreen
import com.example.features.ride.RideFlowOverlay
import com.example.features.services.ServicesScreen
import com.example.firebase.GoogleAuthManager
import com.example.firebase.UberFirestoreRepository
import com.example.model.AdminTab
import com.example.model.CommerceTab
import com.example.model.DriverTab
import com.example.model.MainTab
import com.example.model.RidePhase
import com.example.model.UserRole
import com.example.service.DriverOnlineService
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.theme.UberTheme
import com.example.viewmodel.UberViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private var deepLinkCodeState = mutableStateOf("")

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
    }
    deepLinkCodeState.value = extractDriverCode(intent)
    RideAlertNotifier.ensureChannel(this)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
    )
    setContent {
      UberTheme {
        AuthGateRoot(deepLinkCode = deepLinkCodeState.value)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val extracted = extractDriverCode(intent)
    if (extracted.isNotEmpty()) {
      deepLinkCodeState.value = extracted
    }
  }

  private fun extractDriverCode(intent: Intent?): String {
    val data = intent?.data ?: return ""
    if ((data.scheme == "mytinhos" || data.scheme == "ubertinho") && data.host == "driver") {
      val pathCode = data.lastPathSegment?.trim().orEmpty()
      val queryCode = data.getQueryParameter("code")?.trim().orEmpty()
      return (queryCode.ifEmpty { pathCode }).uppercase()
    }
    return ""
  }
}

@Composable
fun AuthGateRoot(deepLinkCode: String) {
  val context = LocalContext.current
  val hasFirebase = remember(context) {
    try {
      FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
    } catch (_: Exception) {
      false
    }
  }

  if (!hasFirebase) {
    // Fallback for local JVM/Robolectric environment without Play Services
    UberRootApp(onSignOutClick = {})
    return
  }

  var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }
  val scope = rememberCoroutineScope()

  DisposableEffect(Unit) {
    val auth = Firebase.auth
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      currentUser = firebaseAuth.currentUser
    }
    auth.addAuthStateListener(listener)
    onDispose { auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    GoogleSignInScreen(
      isLoading = isSigningIn,
      errorMessage = authError,
      onSignInClick = {
        scope.launch {
          isSigningIn = true
          authError = null
          GoogleAuthManager.signInWithGoogle(context)
            .onSuccess { signedInUser ->
              currentUser = signedInUser
              isSigningIn = false
            }
            .onFailure { err ->
              isSigningIn = false
              authError = err.localizedMessage ?: "Falha ao autenticar com Google."
            }
        }
      },
    )
  } else {
    key(user.uid) {
      val application = context.applicationContext as Application
      val repository = remember(user.uid) { UberFirestoreRepository(application) }
      val vm: UberViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
          initializer {
            UberViewModel(
              application = application,
              dataSource = FixtureDataSource(),
              repository = repository,
              userId = user.uid,
              initialUserName = user.displayName ?: "",
              initialDeepLinkCode = deepLinkCode,
              userEmail = user.email ?: "",
            )
          }
        },
      )

      val lifecycleOwner = LocalLifecycleOwner.current
      DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
          when (event) {
            Lifecycle.Event.ON_START -> vm.setAppForeground(true)
            Lifecycle.Event.ON_STOP -> vm.setAppForeground(false)
            else -> Unit
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      LaunchedEffect(deepLinkCode) {
        if (deepLinkCode.isNotEmpty()) {
          vm.handleDeepLinkCode(deepLinkCode)
        }
      }

      UberRootApp(
        viewModel = vm,
        onSignOutClick = {
          scope.launch {
            RideAlertNotifier.stopAlert(context)
            DriverOnlineService.stop(context)
            DriverPreferences.saveAppMode(context, null)
            GoogleAuthManager.signOut(context)
            currentUser = null
          }
        },
      )
    }
  }
}

@Composable
fun UberRootApp(
  viewModel: UberViewModel = viewModel(),
  onSignOutClick: () -> Unit = {},
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  if (uiState.requiresMandatoryClientPhone && uiState.isUserProfileLoaded && !uiState.hasValidClientPhone) {
    MandatoryPhoneRegistrationScreen(
      uiState = uiState,
      viewModel = viewModel,
      onSignOutClick = onSignOutClick,
    )
    return
  }

  when (uiState.userRole) {
    UserRole.DriverAdmin -> {
      Scaffold(
        containerColor = UberColors.White,
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
          Column(modifier = Modifier.fillMaxWidth().background(UberColors.White)) {
            androidx.compose.material3.HorizontalDivider(color = UberColors.Divider)
            NavigationBar(
              containerColor = UberColors.White,
              tonalElevation = 0.dp,
            ) {
            val activeRideCount = uiState.liveDriverRides.count { it.status in listOf("pending", "accepted", "arriving", "in_progress") }
            val pendingFriendsCount = uiState.incomingFriendRequestsForDriver.size
            val driverTabs =
              listOf(
                Triple(DriverTab.MapHome, "Mapa", Pair(Icons.Filled.Map, Icons.Outlined.Map)),
                Triple(DriverTab.Rides, "Corridas", Pair(Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong)),
                Triple(DriverTab.Clients, "Amigos", Pair(Icons.Filled.Group, Icons.Outlined.Group)),
                Triple(DriverTab.Settings, "Config", Pair(Icons.Filled.Settings, Icons.Outlined.Settings)),
              )
            driverTabs.forEach { (tab, label, icons) ->
              val selected = uiState.driverTab == tab
              val badgeCount = when (tab) {
                DriverTab.Rides -> activeRideCount
                DriverTab.Clients -> pendingFriendsCount
                else -> 0
              }
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectDriverTab(tab) },
                icon = {
                  if (badgeCount > 0) {
                    BadgedBox(
                      badge = {
                        Badge(containerColor = UberColors.UberBlue, contentColor = UberColors.White) {
                          Text("$badgeCount")
                        }
                      },
                    ) {
                      Icon(
                        imageVector = if (selected) icons.first else icons.second,
                        contentDescription = label,
                      )
                    }
                  } else {
                    Icon(
                      imageVector = if (selected) icons.first else icons.second,
                      contentDescription = label,
                    )
                  }
                },
                label = {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontSize = 11.sp,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                  )
                },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = UberColors.Black,
                    selectedTextColor = UberColors.Black,
                    unselectedIconColor = UberColors.SecondaryText,
                    unselectedTextColor = UberColors.SecondaryText,
                    indicatorColor = UberColors.SelectedRow,
                  ),
                modifier = Modifier.testTag("driver_tab_${label.lowercase()}"),
              )
            }
          }
          }
        },
      ) { innerPadding ->
        DriverAdminScreen(
          uiState = uiState,
          viewModel = viewModel,
          contentPadding = innerPadding,
          onSignOutClick = onSignOutClick,
        )
      }
      UberModalHost(uiState = uiState, viewModel = viewModel)
    }
    UserRole.Client -> {
      Box(modifier = Modifier.fillMaxSize()) {
        if (uiState.ridePhase == RidePhase.None) {
          Scaffold(
            containerColor = UberColors.White,
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
              Column(modifier = Modifier.fillMaxWidth().background(UberColors.White)) {
                androidx.compose.material3.HorizontalDivider(color = UberColors.Divider)
                NavigationBar(
                  containerColor = UberColors.White,
                  tonalElevation = 0.dp,
                ) {
                val items =
                  listOf(
                    Triple(MainTab.Home, Brand.Copy.TAB_HOME, Pair(Icons.Filled.Home, Icons.Outlined.Home)),
                    Triple(MainTab.NearbyDrivers, "Próximos", Pair(Icons.Filled.Group, Icons.Outlined.Group)),
                    Triple(MainTab.Services, Brand.Copy.TAB_SERVICES, Pair(Icons.Filled.Apps, Icons.Outlined.Apps)),
                    Triple(MainTab.Activity, Brand.Copy.TAB_ACTIVITY, Pair(Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong)),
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
                        maxLines = 1,
                      )
                    },
                    colors =
                      NavigationBarItemDefaults.colors(
                        selectedIconColor = UberColors.Black,
                        selectedTextColor = UberColors.Black,
                        unselectedIconColor = UberColors.SecondaryText,
                        unselectedTextColor = UberColors.SecondaryText,
                        indicatorColor = UberColors.SelectedRow,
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
                MainTab.NearbyDrivers -> NearbyDriversScreen(uiState = uiState, viewModel = viewModel, contentPadding = innerPadding)
                MainTab.Services -> ServicesScreen(uiState = uiState, viewModel = viewModel, contentPadding = innerPadding)
                MainTab.Activity -> ActivityScreen(uiState = uiState, viewModel = viewModel, contentPadding = innerPadding)
                MainTab.Account -> AccountScreen(uiState = uiState, viewModel = viewModel, contentPadding = innerPadding, onSignOutClick = onSignOutClick)
              }
            }
          }
        }

        // Active ride flow overlay (WhereTo, ChooseRide, ConfirmPickup, FindingRide, DriverArriving, OnTrip, RateTrip)
        RideFlowOverlay(uiState = uiState, viewModel = viewModel)

        // Modals (sheets for Now, For me, Payment, Chat, Call, Share trip, Custom tip, Account/Services)
        UberModalHost(uiState = uiState, viewModel = viewModel)
      }
    }
    UserRole.CommerceAdmin -> {
      Scaffold(
        containerColor = UberColors.White,
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
          Column(modifier = Modifier.fillMaxWidth().background(UberColors.White)) {
            androidx.compose.material3.HorizontalDivider(color = UberColors.Divider)
            NavigationBar(
              containerColor = UberColors.White,
              tonalElevation = 0.dp,
            ) {
            val pendingOrdersCount = uiState.liveCommerceOrders.count { it.status in listOf("pending", "confirmed", "preparing") }
            val commerceTabs =
              listOf(
                Triple(CommerceTab.Orders, "Pedidos", Pair(Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong)),
                Triple(CommerceTab.Catalog, "Catálogo", Pair(Icons.Filled.Inventory2, Icons.Outlined.Inventory2)),
                Triple(CommerceTab.Profile, "Minha Loja", Pair(Icons.Filled.Storefront, Icons.Outlined.Storefront)),
              )
            commerceTabs.forEach { (tab, label, icons) ->
              val selected = uiState.commerceTab == tab
              val badgeCount = if (tab == CommerceTab.Orders) pendingOrdersCount else 0
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectCommerceTab(tab) },
                icon = {
                  if (badgeCount > 0) {
                    BadgedBox(
                      badge = {
                        Badge(containerColor = UberColors.EcoGreen, contentColor = UberColors.White) {
                          Text("$badgeCount")
                        }
                      },
                    ) {
                      Icon(
                        imageVector = if (selected) icons.first else icons.second,
                        contentDescription = label,
                      )
                    }
                  } else {
                    Icon(
                      imageVector = if (selected) icons.first else icons.second,
                      contentDescription = label,
                    )
                  }
                },
                label = {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontSize = 11.sp,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                  )
                },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = UberColors.Black,
                    selectedTextColor = UberColors.Black,
                    unselectedIconColor = UberColors.SecondaryText,
                    unselectedTextColor = UberColors.SecondaryText,
                    indicatorColor = UberColors.SelectedRow,
                  ),
                modifier = Modifier.testTag("commerce_tab_${label.lowercase().replace(" ", "_")}"),
              )
            }
          }
          }
        },
      ) { innerPadding ->
        CommerceAdminScreen(
          uiState = uiState,
          viewModel = viewModel,
          contentPadding = innerPadding,
          onSignOutClick = onSignOutClick,
        )
      }
      UberModalHost(uiState = uiState, viewModel = viewModel)
    }
    UserRole.SuperAdmin -> {
      Scaffold(
        containerColor = UberColors.White,
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
          Column(modifier = Modifier.fillMaxWidth().background(UberColors.White)) {
            androidx.compose.material3.HorizontalDivider(color = UberColors.Divider)
            NavigationBar(
              containerColor = UberColors.White,
              tonalElevation = 0.dp,
            ) {
            val pendingPixCount = uiState.pendingAdminPixRequests.size
            val adminTabs = listOf(
              Triple(AdminTab.Overview, "Resumo", Pair(Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)),
              Triple(AdminTab.Drivers, "Motoristas", Pair(Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar)),
              Triple(AdminTab.Commerces, "Lojas", Pair(Icons.Filled.Storefront, Icons.Outlined.Storefront)),
              Triple(AdminTab.Config, "Config", Pair(Icons.Filled.Settings, Icons.Outlined.Settings)),
            )
            adminTabs.forEach { (tab, label, icons) ->
              val selected = uiState.adminTab == tab
              val badgeCount = if (tab == AdminTab.Overview) pendingPixCount else 0
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectAdminTab(tab) },
                icon = {
                  if (badgeCount > 0) {
                    BadgedBox(
                      badge = {
                        Badge(containerColor = UberColors.ErrorRed, contentColor = UberColors.White) {
                          Text("$badgeCount")
                        }
                      },
                    ) {
                      Icon(
                        imageVector = if (selected) icons.first else icons.second,
                        contentDescription = label,
                      )
                    }
                  } else {
                    Icon(
                      imageVector = if (selected) icons.first else icons.second,
                      contentDescription = label,
                    )
                  }
                },
                label = {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontSize = 11.sp,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                  )
                },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = UberColors.Black,
                    selectedTextColor = UberColors.Black,
                    unselectedIconColor = UberColors.SecondaryText,
                    unselectedTextColor = UberColors.SecondaryText,
                    indicatorColor = UberColors.SelectedRow,
                  ),
                modifier = Modifier.testTag("admin_tab_${label.lowercase()}"),
              )
            }
          }
          }
        },
      ) { innerPadding ->
        SuperAdminScreen(
          uiState = uiState,
          viewModel = viewModel,
          contentPadding = innerPadding,
          onSignOutClick = onSignOutClick,
        )
      }
      UberModalHost(uiState = uiState, viewModel = viewModel)
    }
  }

  val pendingUpdate = uiState.availableAppUpdate
  if (pendingUpdate != null && uiState.incomingRidePopup == null) {
    AlertDialog(
      onDismissRequest = { viewModel.dismissUpdatePrompt() },
      containerColor = UberColors.White,
      title = {
        Text(
          text = "Nova atualização v${pendingUpdate.versionName}",
          color = UberColors.Black,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = pendingUpdate.releaseNotes.ifBlank { "Nova versão disponível para instalação." },
          style = MaterialTheme.typography.bodyMedium,
          color = UberColors.SecondaryText,
        )
      },
      confirmButton = {
        Button(
          onClick = { viewModel.downloadAndInstallUpdate() },
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
          modifier = Modifier.testTag("confirm_auto_update_button"),
        ) {
          Text("Atualizar")
        }
      },
      dismissButton = {
        TextButton(onClick = { viewModel.dismissUpdatePrompt() }) {
          Text("Depois", color = UberColors.Black)
        }
      },
    )
  }
}
