package com.example.features.driver

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.components.SfRouteMap
import com.example.data.AppUpdater
import com.example.data.Routes
import com.example.firebase.FirestoreRide
import com.example.model.DriverTab
import com.example.model.LatLng
import com.example.model.MapCarStyle
import com.example.model.RidePhase
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.io.File
import java.net.URLEncoder

fun exportApkViaBluetooth(
  context: Context,
  driverName: String,
  inviteCode: String,
  vehicleLabel: String,
) {
  val codeHint = if (inviteCode.isNotBlank()) " Código do motorista: $inviteCode." else ""
  try {
    val appInfo = context.applicationInfo
    val originalApk = File(appInfo.sourceDir)
    val cacheDir = File(context.cacheDir, "shared_apk").apply { if (!exists()) mkdirs() }
    val tempApk = File(cacheDir, "mytinhos-cliente.apk")
    if (!tempApk.exists() || tempApk.length() != originalApk.length()) {
      originalApk.copyTo(tempApk, overwrite = true)
    }
    val apkUri: Uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      tempApk,
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "application/vnd.android.package-archive"
      putExtra(Intent.EXTRA_STREAM, apkUri)
      putExtra(Intent.EXTRA_SUBJECT, "Mytinhos - App do Cliente ($driverName)")
      putExtra(
        Intent.EXTRA_TEXT,
        "Instale o app Mytinhos, entre com Google e digite o código $inviteCode para adicionar $driverName ($vehicleLabel) como amigo e pedir corridas.$codeHint",
      )
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Enviar APK do Mytinhos para Cliente"))
  } catch (e: Exception) {
    shareInviteViaWhatsApp(context, driverName, inviteCode, vehicleLabel)
  }
}

fun shareInviteViaWhatsApp(
  context: Context,
  driverName: String,
  inviteCode: String,
  vehicleLabel: String,
) {
  val text =
    "🚗 *Mytinhos — Motorista $driverName*\n\n" +
      "Veículo: $vehicleLabel\n" +
      "1️⃣ Baixe a versão oficial do Mytinhos:\n${AppUpdater.DEFAULT_APK_RELEASE_URL}\n" +
      "2️⃣ Entre com sua conta Google como Cliente\n" +
      "3️⃣ Adicione meu Código Exclusivo em Amigos: *$inviteCode*\n\n" +
      "Link direto (se já instalado): mytinhos://driver/$inviteCode"
  try {
    val intent = Intent(
      Intent.ACTION_VIEW,
      Uri.parse("https://api.whatsapp.com/send?text=${URLEncoder.encode(text, "UTF-8")}"),
    )
    context.startActivity(intent)
  } catch (_: Exception) {
    val fallback = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(fallback, "Compartilhar Código do Motorista"))
  }
}

fun openRideInGoogleMaps(context: Context, ride: FirestoreRide) {
  val goingToPickup = ride.status == "accepted" || ride.status == "arriving" || ride.status == "pending"
  val targetLat = if (goingToPickup) ride.originLat else ride.destLat
  val targetLon = if (goingToPickup) ride.originLon else ride.destLon
  val url = "https://www.google.com/maps/dir/?api=1&destination=$targetLat,$targetLon&travelmode=driving"
  try {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      setPackage("com.google.android.apps.maps")
    }
    context.startActivity(intent)
  } catch (_: Exception) {
    try {
      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
    }
  }
}

fun openRideInWaze(context: Context, ride: FirestoreRide) {
  val goingToPickup = ride.status == "accepted" || ride.status == "arriving" || ride.status == "pending"
  val targetLat = if (goingToPickup) ride.originLat else ride.destLat
  val targetLon = if (goingToPickup) ride.originLon else ride.destLon
  val wazeUri = "waze://?ll=$targetLat,$targetLon&navigate=yes"
  val fallbackUrl = "https://waze.com/ul?ll=$targetLat,$targetLon&navigate=yes"
  try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(wazeUri)))
  } catch (_: Exception) {
    try {
      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)))
    } catch (_: Exception) {
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverAdminScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
  onSignOutClick: () -> Unit = {},
) {
  val context = LocalContext.current
  var routePickerRide by remember { mutableStateOf<FirestoreRide?>(null) }
  var inAppRouteRide by remember { mutableStateOf<FirestoreRide?>(null) }

  if (uiState.driverTab != DriverTab.MapHome) {
    BackHandler { viewModel.selectDriverTab(DriverTab.MapHome) }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    when (uiState.driverTab) {
      DriverTab.MapHome ->
        DriverHomeMapScreen(
          uiState = uiState,
          viewModel = viewModel,
          contentPadding = contentPadding,
          onOpenRoutePicker = { ride -> routePickerRide = ride },
        )
      DriverTab.Rides ->
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
          DriverRidesScreen(
            uiState = uiState,
            viewModel = viewModel,
            contentPadding = contentPadding,
            onOpenRoutePicker = { ride -> routePickerRide = ride },
          )
        }
      DriverTab.Clients ->
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
          DriverClientsScreen(
            uiState = uiState,
            viewModel = viewModel,
            contentPadding = contentPadding,
          )
        }
      DriverTab.Settings ->
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
          DriverSettingsScreen(
            uiState = uiState,
            viewModel = viewModel,
            contentPadding = contentPadding,
            onSignOutClick = onSignOutClick,
          )
        }
    }

    // Incoming Ride Alert Pop-up (triggers sound in foreground & push+vibration+sound in background)
    val popupRide = uiState.incomingRidePopup
    if (popupRide != null) {
      IncomingRidePopupDialog(
        ride = popupRide,
        onAccept = {
          viewModel.acceptIncomingRide(popupRide)
          routePickerRide = popupRide.copy(status = "accepted")
        },
        onDecline = { viewModel.declineIncomingRide(popupRide) },
      )
    }

    // In-App Route Map Overlay for Driver
    val routeRide = inAppRouteRide
    if (routeRide != null) {
      val latestRide = uiState.liveDriverRides.firstOrNull { it.id == routeRide.id } ?: routeRide
      DriverInAppRouteOverlay(
        ride = latestRide,
        onClose = { inAppRouteRide = null },
        onOpenGoogleMaps = { openRideInGoogleMaps(context, latestRide) },
        onOpenWaze = { openRideInWaze(context, latestRide) },
      )
    }

    // Route Navigation App Chooser Modal
    val pickerRide = routePickerRide
    if (pickerRide != null) {
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      val goingToPickup = pickerRide.status == "accepted" || pickerRide.status == "arriving" || pickerRide.status == "pending"
      ModalBottomSheet(
        onDismissRequest = { routePickerRide = null },
        sheetState = sheetState,
        containerColor = UberColors.White,
        contentColor = UberColors.Black,
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 20.dp)
              .padding(bottom = 24.dp),
        ) {
          Text(
            text = "Como deseja abrir a rota?",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text =
              if (goingToPickup) "Navegar até o embarque: ${pickerRide.originName}"
              else "Navegar até o destino: ${pickerRide.destinationName}",
            style = MaterialTheme.typography.bodyMedium,
            color = UberColors.SecondaryText,
          )
          Spacer(Modifier.height(16.dp))

          Button(
            onClick = {
              val target = pickerRide
              routePickerRide = null
              inAppRouteRide = target
            },
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("driver_route_in_app_btn"),
          ) {
            Icon(Icons.Filled.Map, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text("Abrir no Mapa do App", style = MaterialTheme.typography.titleMedium)
          }

          Spacer(Modifier.height(10.dp))
          OutlinedButton(
            onClick = {
              openRideInGoogleMaps(context, pickerRide)
              routePickerRide = null
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("driver_route_gmaps_btn"),
          ) {
            Icon(Icons.Filled.Directions, contentDescription = null, tint = UberColors.UberBlue)
            Spacer(Modifier.width(10.dp))
            Text("Abrir no Google Maps", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
          }

          Spacer(Modifier.height(10.dp))
          OutlinedButton(
            onClick = {
              openRideInWaze(context, pickerRide)
              routePickerRide = null
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("driver_route_waze_btn"),
          ) {
            Icon(Icons.Filled.Navigation, contentDescription = null, tint = UberColors.EcoGreen)
            Spacer(Modifier.width(10.dp))
            Text("Abrir no Waze", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
          }
        }
      }
    }
  }
}

@Composable
private fun DriverInAppRouteOverlay(
  ride: FirestoreRide,
  onClose: () -> Unit,
  onOpenGoogleMaps: () -> Unit,
  onOpenWaze: () -> Unit,
) {
  BackHandler { onClose() }

  val routePoints = remember(ride.id, ride.originLat, ride.originLon, ride.destLat, ride.destLon) {
    Routes.smoothArc(
      from = LatLng(ride.originLat, ride.originLon),
      to = LatLng(ride.destLat, ride.destLon),
    )
  }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(UberColors.MapLand)
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent(PointerEventPass.Main)
              event.changes.forEach { it.consume() }
            }
          }
        },
  ) {
    SfRouteMap(
      phase = RidePhase.ChooseRide,
      tripRoute = routePoints,
      destinationName = ride.destinationName,
      tripEtaMinutes = 12,
      driverEtaMinutes = 3,
      mapCarStyle = MapCarStyle.WhiteSedan,
      carPopGeneration = 1,
      approachProgress = 0f,
      tripProgress = 0f,
      bottomSheetHeightDp = 250.dp,
    )

    IconButton(
      onClick = onClose,
      modifier =
        Modifier
          .statusBarsPadding()
          .padding(start = 14.dp, top = 8.dp)
          .size(48.dp)
          .shadow(4.dp, CircleShape)
          .background(UberColors.White, CircleShape)
          .testTag("driver_in_app_map_close"),
    ) {
      Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar ao painel", tint = UberColors.Black)
    }

    Surface(
      color = UberColors.White,
      shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
      shadowElevation = 14.dp,
      modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
      ) {
        Text(
          text = "Rota para ${ride.passengerName}",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
        )
        Spacer(Modifier.height(4.dp))
        Text("Embarque: ${ride.originName}", style = MaterialTheme.typography.bodySmall, color = UberColors.Black)
        Text("Destino: ${ride.destinationName} (${ride.destinationAddress})", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedButton(
            onClick = onOpenGoogleMaps,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Icon(Icons.Filled.Directions, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Google Maps", style = MaterialTheme.typography.labelLarge, color = UberColors.Black)
          }
          OutlinedButton(
            onClick = onOpenWaze,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Icon(Icons.Filled.Navigation, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Waze", style = MaterialTheme.typography.labelLarge, color = UberColors.Black)
          }
        }
        Spacer(Modifier.height(10.dp))
        Button(
          onClick = onClose,
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("Voltar para Mapa", style = MaterialTheme.typography.titleMedium)
        }
      }
    }
  }
}
