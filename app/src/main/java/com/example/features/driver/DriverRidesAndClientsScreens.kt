package com.example.features.driver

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.QrCodeImage
import com.example.firebase.FirestoreRide
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverRidesScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
  onOpenRoutePicker: (FirestoreRide) -> Unit,
) {
  var selectedSubTab by remember { mutableIntStateOf(0) }
  val activeOrPending = remember(uiState.liveDriverRides) {
    uiState.liveDriverRides.filter { it.status in listOf("pending", "accepted", "arriving", "in_progress") }
  }
  val completedRides = remember(uiState.liveDriverRides) {
    uiState.liveDriverRides.filter { it.status == "completed" }
  }
  val cancelledRides = remember(uiState.liveDriverRides) {
    uiState.liveDriverRides.filter { it.status == "cancelled" }
  }
  val completedEarnings = remember(completedRides) {
    completedRides.sumOf { it.priceBrl + it.tipBrl }
  }
  val earningsText = "R$ " + String.format(Locale("pt", "BR"), "%.2f", completedEarnings)
  val ratePerKm = uiState.myDriverProfile?.pricePerKm ?: uiState.selectedProduct.driver.pricePerKm
  val rateText = "R$ " + String.format(Locale("pt", "BR"), "%.2f", ratePerKm) + "/km"

  val displayedRides = when (selectedSubTab) {
    0 -> activeOrPending
    1 -> completedRides
    else -> cancelledRides
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(UberColors.White)
      .padding(contentPadding),
  ) {
    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
      Text(
        text = "Corridas e Ganhos",
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        color = UberColors.Black,
      )
      Spacer(Modifier.height(10.dp))

      // Summary metrics card with earnings visibility toggle
      Surface(
        color = UberColors.Black,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("Ganhos concluídos", style = MaterialTheme.typography.labelMedium, color = UberColors.White.copy(alpha = 0.75f))
              Spacer(Modifier.width(6.dp))
              IconButton(
                onClick = { viewModel.toggleHideDriverEarnings() },
                modifier = Modifier.size(32.dp).testTag("driver_rides_toggle_earnings_visibility"),
              ) {
                Icon(
                  imageVector = if (uiState.hideDriverEarnings) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                  contentDescription = if (uiState.hideDriverEarnings) "Mostrar valores" else "Esconder valores",
                  tint = UberColors.White,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            Text(
              text = if (uiState.hideDriverEarnings) "R$ •••••" else earningsText,
              style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
              color = UberColors.White,
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = "${completedRides.size} finalizadas",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = UberColors.EcoGreen,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Tarifa: $rateText",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.White.copy(alpha = 0.8f),
            )
          }
        }
      }
    }

    PrimaryTabRow(
      selectedTabIndex = selectedSubTab,
      containerColor = UberColors.White,
      contentColor = UberColors.Black,
    ) {
      Tab(
        selected = selectedSubTab == 0,
        onClick = { selectedSubTab = 0 },
        text = { Text("Ativas (${activeOrPending.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.testTag("driver_rides_subtab_active"),
      )
      Tab(
        selected = selectedSubTab == 1,
        onClick = { selectedSubTab = 1 },
        text = { Text("Concluídas (${completedRides.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.testTag("driver_rides_subtab_completed"),
      )
      Tab(
        selected = selectedSubTab == 2,
        onClick = { selectedSubTab = 2 },
        text = { Text("Canceladas (${cancelledRides.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.testTag("driver_rides_subtab_cancelled"),
      )
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (displayedRides.isEmpty()) {
        item {
          Surface(
            color = UberColors.SelectedRow,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = UberColors.SecondaryText, modifier = Modifier.size(36.dp))
              Spacer(Modifier.height(8.dp))
              Text(
                text =
                  when (selectedSubTab) {
                    0 -> "Nenhuma corrida ativa no momento"
                    1 -> "Nenhuma corrida concluída ainda"
                    else -> "Nenhuma corrida cancelada"
                  },
                style = MaterialTheme.typography.titleMedium,
                color = UberColors.Black,
              )
            }
          }
        }
      } else {
        items(displayedRides, key = { it.id }) { ride ->
          DriverRideDetailCard(
            ride = ride,
            hideEarnings = uiState.hideDriverEarnings,
            isBusy = uiState.busyRideId == ride.id,
            onOpenRoute = { onOpenRoutePicker(ride) },
            onAccept = { viewModel.acceptIncomingRide(ride) },
            onDecline = { viewModel.declineIncomingRide(ride) },
            onAdvanceStatus = { next -> viewModel.advanceRideAsDriver(ride, next) },
            onCancel = { viewModel.cancelRideAsDriver(ride) },
          )
        }
      }
    }
  }
}

@Composable
private fun DriverRideDetailCard(
  ride: FirestoreRide,
  hideEarnings: Boolean,
  isBusy: Boolean,
  onOpenRoute: () -> Unit,
  onAccept: () -> Unit,
  onDecline: () -> Unit,
  onAdvanceStatus: (String) -> Unit,
  onCancel: () -> Unit,
) {
  val totalPrice = ride.priceBrl + ride.tipBrl
  val priceText = if (hideEarnings) "R$ •••••" else "R$ " + String.format(Locale("pt", "BR"), "%.2f", totalPrice)
  val statusLabel = when (ride.status) {
    "pending" -> "Pendente"
    "accepted" -> "Aceita · Indo buscar"
    "arriving" -> "No embarque"
    "in_progress" -> "Em andamento"
    "completed" -> "Concluída"
    "cancelled" -> "Cancelada"
    else -> ride.status
  }
  val statusColor = when (ride.status) {
    "pending" -> UberColors.UberBlue
    "completed" -> UberColors.EcoGreen
    "cancelled" -> UberColors.ErrorRed
    else -> UberColors.Black
  }

  Surface(
    color = UberColors.SelectedRow,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().testTag("driver_ride_card_${ride.id}"),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(ride.passengerName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
          Text("${ride.seatOption.ifBlank { "1 lugar" }} · ${ride.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(priceText, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
          Text(statusLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = statusColor)
        }
      }

      Spacer(Modifier.height(8.dp))
      Text("Embarque: ${ride.originName}", style = MaterialTheme.typography.bodySmall, color = UberColors.Black)
      Text("Destino: ${ride.destinationName}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)

      if (ride.status in listOf("pending", "accepted", "arriving", "in_progress")) {
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (ride.status == "pending") {
            OutlinedButton(
              onClick = onDecline,
              enabled = !isBusy,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
              Icon(Icons.Filled.Close, contentDescription = null, tint = UberColors.ErrorRed, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Recusar", color = UberColors.ErrorRed, maxLines = 1)
            }
            Button(
              onClick = onAccept,
              enabled = !isBusy,
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1.3f).heightIn(min = 48.dp),
            ) {
              Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Aceitar", maxLines = 1)
            }
          } else {
            OutlinedButton(
              onClick = onOpenRoute,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
              Icon(Icons.Filled.Map, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Rota", color = UberColors.Black, maxLines = 1)
            }
            val nextAction = when (ride.status) {
              "accepted" -> "arriving" to "Cheguei"
              "arriving" -> "in_progress" to "Iniciar"
              else -> "completed" to "Finalizar"
            }
            Button(
              onClick = { onAdvanceStatus(nextAction.first) },
              enabled = !isBusy,
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.UberBlue, contentColor = UberColors.White),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1.2f).heightIn(min = 48.dp),
            ) {
              Text(nextAction.second, maxLines = 1)
            }
            IconButton(
              onClick = onCancel,
              enabled = !isBusy,
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Cancelar corrida", tint = UberColors.ErrorRed)
            }
          }
        }
      }
    }
  }
}

@Composable
fun DriverClientsScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val activeDriver = uiState.selectedProduct.driver
  val inviteCode = uiState.myDriverProfile?.inviteCode.orEmpty()
  var showApkDownloadQrDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(UberColors.White)
      .padding(contentPadding),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = "Clientes Amigos e QR",
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        color = UberColors.Black,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "Compartilhe seu QR Code ou código exclusivo para aceitar novos clientes.",
        style = MaterialTheme.typography.bodyMedium,
        color = UberColors.SecondaryText,
      )
    }

    item {
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("bluetooth_export_card"),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier.size(40.dp).clip(CircleShape).background(UberColors.Black),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, tint = UberColors.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Seu QR Code e Código para Clientes",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Text(
                text = if (inviteCode.isNotEmpty()) "Código exclusivo: $inviteCode" else "Salve seu perfil em Config para gerar seu QR Code",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.UberBlue,
              )
            }
          }

          if (inviteCode.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
              Surface(color = UberColors.White, shape = RoundedCornerShape(14.dp)) {
                QrCodeImage(
                  content = "ubertinho://driver/$inviteCode",
                  sizePx = 480,
                  modifier = Modifier.size(180.dp).padding(10.dp).testTag("driver_settings_qr_image"),
                )
              }
            }
            Spacer(Modifier.height(12.dp))
            var copied by remember(inviteCode) { mutableStateOf(false) }
            Surface(
              color = UberColors.White,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  clipboard.setText(AnnotatedString(inviteCode))
                  copied = true
                },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text("Código do Motorista", style = MaterialTheme.typography.labelSmall, color = UberColors.SecondaryText)
                  Text(
                    inviteCode,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 2.sp),
                    color = UberColors.Black,
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar código", tint = UberColors.UberBlue, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(if (copied) "Copiado!" else "Copiar", style = MaterialTheme.typography.labelLarge, color = UberColors.UberBlue)
                }
              }
            }
          }

          Spacer(Modifier.height(12.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = {
                exportApkViaBluetooth(
                  context = context,
                  driverName = activeDriver.name,
                  inviteCode = inviteCode.ifBlank { "SALVE-O-PERFIL" },
                  vehicleLabel = "${activeDriver.vehicleModel} · ${activeDriver.plate}",
                )
              },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_export_bluetooth_apk"),
            ) {
              Text("Enviar APK", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
              enabled = inviteCode.isNotEmpty(),
              onClick = {
                shareInviteViaWhatsApp(
                  context = context,
                  driverName = activeDriver.name,
                  inviteCode = inviteCode,
                  vehicleLabel = "${activeDriver.vehicleModel} · ${activeDriver.plate}",
                )
              },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_share_invite_whatsapp"),
            ) {
              Text("WhatsApp", style = MaterialTheme.typography.labelLarge, color = UberColors.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }

          Spacer(Modifier.height(8.dp))
          OutlinedButton(
            onClick = { showApkDownloadQrDialog = true },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_show_apk_download_qr"),
          ) {
            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("QR Code para Cliente Baixar o APK", style = MaterialTheme.typography.labelLarge, color = UberColors.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }

    item {
      DriverClientsFriendsCard(uiState = uiState, viewModel = viewModel)
    }
  }

  if (showApkDownloadQrDialog) {
    DriverApkDownloadQrDialog(
      driverName = activeDriver.name,
      inviteCode = inviteCode,
      customApkUrl = uiState.apkDownloadUrl,
      onDismiss = { showApkDownloadQrDialog = false },
    )
  }
}
