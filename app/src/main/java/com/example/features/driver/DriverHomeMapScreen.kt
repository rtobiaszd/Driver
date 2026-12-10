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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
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
  var rideToCancelConfirm by remember { mutableStateOf<FirestoreRide?>(null) }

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
      activeRide != null -> 335.dp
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

    // Responsive Top Floating Overlay: Earnings + Online Pill + QR + Settings
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = UberColors.Black,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp,
        modifier =
          Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable { viewModel.toggleHideDriverEarnings() }
            .testTag("driver_earnings_pill"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (uiState.hideDriverEarnings) "R$ ••••" else earningsText,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
            color = UberColors.White,
            maxLines = 1,
          )
          Spacer(Modifier.width(6.dp))
          Icon(
            imageVector = if (uiState.hideDriverEarnings) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
            contentDescription = if (uiState.hideDriverEarnings) "Mostrar ganhos" else "Esconder ganhos",
            tint = UberColors.White.copy(alpha = 0.85f),
            modifier = Modifier.size(16.dp),
          )
        }
      }

      Surface(
        color = UberColors.White,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp,
        modifier =
          Modifier
            .weight(1f)
            .clip(RoundedCornerShape(24.dp))
            .clickable { viewModel.toggleDriverOnline() }
            .testTag("driver_status_pill"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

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
      modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max = 440.dp),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
      ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          Box(
            modifier = Modifier.width(38.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(UberColors.ChipBorder),
          )
        }
        Spacer(Modifier.height(10.dp))

        if (uiState.firebaseSyncError != null) {
          Surface(
            color = UberColors.ErrorRed.copy(alpha = 0.12f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = uiState.firebaseSyncError,
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.ErrorRed,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = { viewModel.clearFirebaseError() },
                modifier = Modifier.size(36.dp),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Fechar aviso", tint = UberColors.ErrorRed, modifier = Modifier.size(16.dp))
              }
            }
          }
        } else if (uiState.rideStatusNotice != null) {
          Surface(
            color = UberColors.SelectedRow,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = uiState.rideStatusNotice,
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.Black,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = { viewModel.clearFirebaseError() },
                modifier = Modifier.size(36.dp),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Fechar aviso", tint = UberColors.Black, modifier = Modifier.size(16.dp))
              }
            }
          }
        }

        if (activeRide != null) {
          val isRideBusy = uiState.busyRideId == activeRide.id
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
            Spacer(Modifier.width(8.dp))
            Text(priceStr, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
          }

          Spacer(Modifier.height(8.dp))
          Text("Embarque: ${activeRide.originName}", style = MaterialTheme.typography.bodySmall, color = UberColors.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text("Destino: ${activeRide.destinationName}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)

          Spacer(Modifier.height(12.dp))
          OutlinedButton(
            onClick = { onOpenRoutePicker(activeRide) },
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("driver_open_route_button"),
          ) {
            Icon(Icons.Filled.Map, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = "Abrir Rota (Maps / Waze)",
              style = MaterialTheme.typography.labelLarge,
              color = UberColors.Black,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { rideToCancelConfirm = activeRide },
              enabled = !isRideBusy,
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
              modifier = Modifier.weight(0.85f).heightIn(min = 50.dp).testTag("driver_cancel_active_ride_button"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = null, tint = UberColors.ErrorRed, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(
                text = "Cancelar",
                style = MaterialTheme.typography.labelLarge,
                color = UberColors.ErrorRed,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            when (activeRide.status) {
              "accepted" -> {
                Button(
                  onClick = { viewModel.advanceRideAsDriver(activeRide, "arriving") },
                  enabled = !isRideBusy,
                  colors = ButtonDefaults.buttonColors(containerColor = UberColors.UberBlue, contentColor = UberColors.White),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                  modifier = Modifier.weight(1.45f).heightIn(min = 50.dp).testTag("driver_arrived_pickup_button"),
                ) {
                  if (isRideBusy) {
                    CircularProgressIndicator(color = UberColors.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                  } else {
                    Text(
                      text = "Cheguei no Embarque",
                      style = MaterialTheme.typography.labelLarge,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
              "arriving" -> {
                Button(
                  onClick = { viewModel.advanceRideAsDriver(activeRide, "in_progress") },
                  enabled = !isRideBusy,
                  colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                  modifier = Modifier.weight(1.45f).heightIn(min = 50.dp).testTag("driver_start_ride_button"),
                ) {
                  if (isRideBusy) {
                    CircularProgressIndicator(color = UberColors.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                  } else {
                    Text(
                      text = "Iniciar Corrida",
                      style = MaterialTheme.typography.labelLarge,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
              else -> {
                Button(
                  onClick = { viewModel.advanceRideAsDriver(activeRide, "completed") },
                  enabled = !isRideBusy,
                  colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                  modifier = Modifier.weight(1.45f).heightIn(min = 50.dp).testTag("driver_finish_ride_button"),
                ) {
                  if (isRideBusy) {
                    CircularProgressIndicator(color = UberColors.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                  } else {
                    Text(
                      text = "Finalizar Corrida",
                      style = MaterialTheme.typography.labelLarge,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        } else {
          if (pendingFriends.isNotEmpty()) {
            DriverFriendRequestsBanner(
              pendingRequests = pendingFriends,
              busyFriendshipIds = uiState.busyFriendshipIds,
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
              val rateStr = String.format(Locale("pt", "BR"), "%.2f", uiState.myDriverProfile?.pricePerKm ?: uiState.selectedProduct.driver.pricePerKm)
              Text(
                text =
                  if (uiState.isDriverOnline) {
                    if (inviteCode.isNotEmpty()) "Amigos: ${uiState.acceptedClientsForDriver.size} · Cód $inviteCode · R$ $rateStr/km"
                    else "Salve seu perfil em Configurações para gerar seu QR Code"
                  } else "Toque em Ficar Online para receber chamados",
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("driver_toggle_online_button"),
          ) {
            Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (uiState.isDriverOnline) "Pausar (Ficar Offline)" else "Iniciar (Ficar Online)",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
              maxLines = 1,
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

  val ridePendingCancel = rideToCancelConfirm
  if (ridePendingCancel != null) {
    AlertDialog(
      onDismissRequest = { rideToCancelConfirm = null },
      containerColor = UberColors.White,
      title = {
        Text("Cancelar corrida?", color = UberColors.Black, fontWeight = FontWeight.Bold)
      },
      text = {
        Text(
          "A corrida com ${ridePendingCancel.passengerName} será encerrada e o passageiro será notificado.",
          color = UberColors.SecondaryText,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.cancelRideAsDriver(ridePendingCancel)
            rideToCancelConfirm = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.ErrorRed, contentColor = UberColors.White),
          modifier = Modifier.testTag("confirm_driver_cancel_ride_dialog"),
        ) {
          Text("Sim, cancelar", maxLines = 1)
        }
      },
      dismissButton = {
        TextButton(onClick = { rideToCancelConfirm = null }) {
          Text("Voltar", color = UberColors.Black)
        }
      },
    )
  }
}
