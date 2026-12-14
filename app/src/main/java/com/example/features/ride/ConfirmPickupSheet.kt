package com.example.features.ride

import android.Manifest
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.components.PaymentIntermediaryNotice
import com.example.data.LocationService
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.net.URLEncoder
import kotlin.math.roundToInt

@Composable
fun ConfirmPickupSheet(uiState: UberUiState, viewModel: UberViewModel) {
  val haptics = LocalHapticFeedback.current
  val context = LocalContext.current
  val driver = uiState.selectedProduct.driver
  val dest = uiState.selectedDestination
  val prod = uiState.selectedProduct
  val coordsText = uiState.userCurrentCoordsLabel.ifBlank {
    LocationService.formatCoordinates(uiState.userCurrentCoordinate.lat, uiState.userCurrentCoordinate.lon)
  }

  val gpsPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
  ) { permissions ->
    val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (granted) {
      viewModel.fetchDeviceLocation(context)
    }
  }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 12.dp),
  ) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
      Box(
        modifier =
          Modifier
            .width(38.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(UberColors.ChipBorder),
      )
    }
    Spacer(Modifier.height(14.dp))

    Text(
      text = Brand.Copy.CONFIRM_PICKUP_TITLE,
      style = MaterialTheme.typography.headlineSmall,
      color = UberColors.Black,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = "Embarque em ${uiState.userCurrentLocationName} · ${uiState.seatOptionLabel} · Motorista: ${driver.name} (${driver.vehicleModel} · ${driver.plate})",
      style = MaterialTheme.typography.bodyMedium,
      color = UberColors.SecondaryText,
    )
    Spacer(Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      val accText = uiState.userCurrentAccuracyMeters?.let { " (±${it.roundToInt()}m)" }.orEmpty()
      Text(
        text = "Coordenadas: $coordsText$accText",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = UberColors.UberBlue,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.width(8.dp))
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(8.dp),
        modifier =
          Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable {
              if (LocationService.hasLocationPermission(context)) {
                viewModel.fetchDeviceLocation(context)
              } else {
                gpsPermissionLauncher.launch(
                  arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                  )
                )
              }
            }
            .testTag("confirm_pickup_refresh_gps_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Filled.MyLocation, contentDescription = "Atualizar GPS", tint = UberColors.UberBlue, modifier = Modifier.size(14.dp))
          Spacer(Modifier.width(4.dp))
          Text(
            text = if (uiState.isFetchingGps) "Obtendo..." else "Atualizar GPS",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
        }
      }
    }

    if (uiState.firebaseSyncError != null) {
      Spacer(Modifier.height(8.dp))
      Text(
        text = uiState.firebaseSyncError,
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.ErrorRed,
      )
    }

    Spacer(Modifier.height(10.dp))
    PaymentIntermediaryNotice(compact = true)
    Spacer(Modifier.height(12.dp))
    Button(
      onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.confirmPickupAndFindDriver()
      },
      colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
      modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("confirm_pickup_button"),
    ) {
      Text("Chamar ${driver.name} (${prod.priceFormatted})", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    Spacer(Modifier.height(10.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = { viewModel.closeRideFlowToHome() },
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        modifier = Modifier.weight(0.8f).heightIn(min = 48.dp).testTag("cancel_confirm_pickup_button"),
      ) {
        Text("Cancelar", style = MaterialTheme.typography.labelLarge, color = UberColors.ErrorRed, maxLines = 1)
      }

      if (uiState.driverWhatsAppNumber.isNotBlank()) {
        OutlinedButton(
          onClick = {
            val destName = dest?.name ?: "Matinhos"
            val lat = uiState.userCurrentCoordinate.lat
            val lon = uiState.userCurrentCoordinate.lon
            val message =
              "🚗 *Novo Pedido Mytinhos*\n\n" +
                "👤 Passageiro: ${uiState.rider.name}\n" +
                "💺 Lugar: ${uiState.seatOptionLabel}\n" +
                "📍 Embarque: ${uiState.userCurrentLocationName}\n" +
                "🧭 GPS exato: https://maps.google.com/?q=$lat,$lon\n" +
                "🏁 Destino: $destName\n" +
                "💰 Valor: ${prod.priceFormatted}\n\n" +
                "Chamado enviado pelo aplicativo!"
            try {
              val url = "https://api.whatsapp.com/send?phone=${uiState.driverWhatsAppNumber}&text=${URLEncoder.encode(message, "UTF-8")}"
              context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
            }
            viewModel.confirmPickupAndFindDriver()
          },
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
          modifier = Modifier.weight(1.4f).heightIn(min = 48.dp),
        ) {
          Text("Chamar + WhatsApp", style = MaterialTheme.typography.labelLarge, color = UberColors.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
    Spacer(Modifier.height(6.dp))
  }
}
