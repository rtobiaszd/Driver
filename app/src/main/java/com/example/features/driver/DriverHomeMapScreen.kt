package com.example.features.driver

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.components.SfRouteMap
import com.example.data.RideAlertNotifier
import com.example.data.Routes
import com.example.firebase.FirestoreRide
import com.example.model.DriverTab
import com.example.model.LatLng
import com.example.model.MapCarStyle
import com.example.model.RidePhase
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.util.Locale

@Composable
fun DriverHomeMapScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
  onOpenRoutePicker: (FirestoreRide) -> Unit,
) {
  val context = LocalContext.current
  val inviteCode = uiState.myDriverProfile?.inviteCode.orEmpty()
  var showQrDialog by remember { mutableStateOf(false) }

  val activeRide = uiState.liveDriverRides.firstOrNull { it.status in listOf("accepted", "arriving", "in_progress") }
  val pendingRides = uiState.liveDriverRides.filter { it.status == "pending" }
  val pendingFriends = uiState.incomingFriendRequestsForDriver
  val completedEarnings = remember(uiState.liveDriverRides) {
    uiState.liveDriverRides.filter { it.status == "completed" }.sumOf { it.priceBrl + it.tipBrl }
  }
  val earningsText = "R$ " + String.format(Locale("pt", "BR"), "%.2f", completedEarnings)

  val permissionsLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) { results ->
    val locGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (locGranted) {
      viewModel.fetchDeviceLocation(context)
    }
  }

  LaunchedEffect(Unit) {
    RideAlertNotifier.ensureChannel(context)
    val needed = buildList {
      val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
      val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
      if (!fineGranted && !coarseGranted) {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
      } else if (!uiState.hasRealGpsLocation) {
        viewModel.fetchDeviceLocation(context)
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val notifGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!notifGranted) add(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
    if (needed.isNotEmpty()) {
      permissionsLauncher.launch(needed.toTypedArray())
    }
  }

  val mapRoutePoints = remember(activeRide, uiState.userCurrentCoordinate) {
    if (activeRide != null) {
      Routes.smoothArc(
        from = LatLng(activeRide.originLat, activeRide.originLon),
        to = LatLng(activeRide.destLat, activeRide.destLon),
      )
    } else {
      listOf(uiState.userCurrentCoordinate)
    }
  }

  val sheetHeightEstimate =
    when {
      activeRide != null -> 300.dp
      pendingFriends.isNotEmpty() -> 320.dp
      pendingRides.isNotEmpty() -> 260.dp
      else -> 210.dp
    }

  Box(modifier = Modifier.fillMaxSize().padding(bottom = contentPadding.calculateBottomPadding())) {
    SfRouteMap(
      phase = RidePhase.None,
      tripRoute = mapRoutePoints,
      destinationName = activeRide?.destinationName ?: "Matinhos",
      tripEtaMinutes = 12,
      driverEtaMinutes = 3,
      mapCarStyle = MapCarStyle.WhiteSedan,
      carPopGeneration = 1,
      approachProgress = 0f,
      tripProgress = 0f,
      bottomSheetHeightDp = sheetHeightEstimate,
      driverOnlineRadar = activeRide == null && uiState.isDriverOnline,
      showDriverRoute = activeRide != null,
    )

    // Uber Driver style Top Floating Overlay: Earnings + Online + QR + Settings
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = UberColors.Black,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.testTag("driver_earnings_pill"),
      ) {
        Text(
          text = earningsText,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = UberColors.White,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
      }

      Surface(
        color = UberColors.White,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp,
        modifier =
          Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable { viewModel.toggleDriverOnline() }
            .testTag("driver_status_pill"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (uiState.isDriverOnline) UberColors.EcoGreen else UberColors.SecondaryText),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text =
              if (uiState.isDriverOnline) {
                if (inviteCode.isNotEmpty()) "Online · $inviteCode" else "Online"
              } else "Offline",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(
          onClick = { showQrDialog = true },
          modifier =
            Modifier
              .size(48.dp)
              .shadow(6.dp, CircleShape)
              .background(UberColors.White, CircleShape)
              .testTag("driver_top_qr_button"),
        ) {
          Icon(Icons.Filled.QrCode2, contentDescription = "Mostrar QR Code do motorista", tint = UberColors.Black)
        }
        IconButton(
          onClick = { viewModel.selectDriverTab(DriverTab.Settings) },
          modifier =
            Modifier
              .size(48.dp)
              .shadow(6.dp, CircleShape)
              .background(UberColors.White, CircleShape)
              .testTag("driver_top_settings_button"),
        ) {
          Icon(Icons.Filled.Settings, contentDescription = "Configurações do motorista", tint = UberColors.Black)
        }
      }
    }

    IconButton(
      onClick = { viewModel.fetchDeviceLocation(context) },
      modifier =
        Modifier
          .align(Alignment.BottomEnd)
          .padding(end = 16.dp, bottom = sheetHeightEstimate + 14.dp)
          .size(48.dp)
          .shadow(6.dp, CircleShape)
          .background(UberColors.White, CircleShape)
          .testTag("driver_recenter_gps_button"),
    ) {
      Icon(Icons.Filled.MyLocation, contentDescription = "Centralizar GPS", tint = UberColors.UberBlue)
    }

    Surface(
      color = UberColors.White,
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
      shadowElevation = 16.dp,
      modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          Box(
            modifier = Modifier.width(38.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(UberColors.ChipBorder),
          )
        }
        Spacer(Modifier.height(12.dp))

        if (activeRide != null) {
          val priceStr = "R$ " + String.format(Locale("pt", "BR"), "%.2f", activeRide.priceBrl)
          val seatText = activeRide.seatOption.ifBlank { "1 lugar" }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  when (activeRide.status) {
                    "accepted" -> "Indo buscar ${activeRide.passengerName}"
                    "arriving" -> "Aguardando ${activeRide.passengerName}"
                    else -> "Em viagem com ${activeRide.passengerName}"
                  },
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Text(
                text = "$seatText · ${activeRide.paymentMethod}",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.UberBlue,
              )
            }
            Text(priceStr, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
          }

          Spacer(Modifier.height(10.dp))
          Text("Embarque: ${activeRide.originName}", style = MaterialTheme.typography.bodySmall, color = UberColors.Black, maxLines = 1)
          Text("Destino: ${activeRide.destinationName}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText, maxLines = 1)

          Spacer(Modifier.height(14.dp))
          OutlinedButton(
            onClick = { onOpenRoutePicker(activeRide) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("driver_open_route_button"),
          ) {
            Icon(Icons.Filled.Map, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Abrir Rota (App / Google Maps / Waze)", style = MaterialTheme.typography.labelLarge, color = UberColors.Black)
          }

          Spacer(Modifier.height(8.dp))
          when (activeRide.status) {
            "accepted" -> {
              Button(
                onClick = { viewModel.advanceRideAsDriver(activeRide, "arriving") },
                colors = ButtonDefaults.buttonColors(containerColor = UberColors.UberBlue, contentColor = UberColors.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
              ) {
                Text("Cheguei no Embarque", style = MaterialTheme.typography.titleMedium)
              }
            }
            "arriving" -> {
              Button(
                onClick = { viewModel.advanceRideAsDriver(activeRide, "in_progress") },
                colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
              ) {
                Text("Iniciar Corrida", style = MaterialTheme.typography.titleMedium)
              }
            }
            "in_progress" -> {
              Button(
                onClick = { viewModel.advanceRideAsDriver(activeRide, "completed") },
                colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
              ) {
                Text("Finalizar Corrida", style = MaterialTheme.typography.titleMedium)
              }
            }
          }
        } else {
          if (pendingFriends.isNotEmpty()) {
            DriverFriendRequestsBanner(
              pendingRequests = pendingFriends,
              onAccept = { viewModel.acceptFriendRequest(it) },
              onReject = { viewModel.rejectFriendRequest(it) },
            )
            Spacer(Modifier.height(10.dp))
          }

          if (pendingRides.isNotEmpty()) {
            val firstPending = pendingRides.first()
            Surface(
              color = UberColors.EcoGreen.copy(alpha = 0.14f),
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { viewModel.reopenPendingRidePopup(firstPending) }
                  .testTag("pending_ride_reopen_banner"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = UberColors.EcoGreen)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${pendingRides.size} corrida pendente — toque para responder",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = UberColors.Black,
                  )
                  Text(
                    text = "${firstPending.passengerName} · ${firstPending.destinationName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = UberColors.SecondaryText,
                  )
                }
              }
            }
            Spacer(Modifier.height(10.dp))
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (uiState.isDriverOnline) "Você está online" else "Você está offline",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Spacer(Modifier.height(2.dp))
              Text(
                text =
                  if (uiState.isDriverOnline) {
                    if (inviteCode.isNotEmpty()) "Amigos ativos: ${uiState.acceptedClientsForDriver.size} · Código $inviteCode"
                    else "Salve seu perfil em Configurações para gerar seu QR Code"
                  } else "Toque em Ficar Online para receber chamados com alerta sonoro",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.SecondaryText,
              )
            }
            Icon(
              imageVector = Icons.Filled.DirectionsCar,
              contentDescription = null,
              tint = if (uiState.isDriverOnline) UberColors.UberBlue else UberColors.SecondaryText,
              modifier = Modifier.size(30.dp),
            )
          }

          Spacer(Modifier.height(14.dp))
          HorizontalDivider(color = UberColors.Divider)
          Spacer(Modifier.height(14.dp))

          Button(
            onClick = { viewModel.toggleDriverOnline() },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (uiState.isDriverOnline) UberColors.Black else UberColors.UberBlue,
                contentColor = UberColors.White,
              ),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("driver_toggle_online_button"),
          ) {
            Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (uiState.isDriverOnline) "Pausar (Ficar Offline)" else "Iniciar (Ficar Online)",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
            )
          }
        }
      }
    }
  }

  if (showQrDialog) {
    DriverQrCodeDialog(
      driverName = uiState.myDriverProfile?.name ?: uiState.currentUserName.ifBlank { "Motorista" },
      inviteCode = inviteCode,
      onDismiss = { showQrDialog = false },
    )
  }
}
