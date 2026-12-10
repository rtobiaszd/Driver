package com.example.features.ride

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.net.URLEncoder

@Composable
fun ConfirmPickupSheet(uiState: UberUiState, viewModel: UberViewModel) {
  val haptics = LocalHapticFeedback.current
  val context = LocalContext.current
  val driver = uiState.selectedProduct.driver
  val dest = uiState.selectedDestination
  val prod = uiState.selectedProduct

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

    if (uiState.firebaseSyncError != null) {
      Spacer(Modifier.height(8.dp))
      Text(
        text = uiState.firebaseSyncError,
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.ErrorRed,
      )
    }

    Spacer(Modifier.height(16.dp))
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
            val message =
              "🚗 *Novo Pedido Ubertinho*\n\n" +
                "👤 Passageiro: ${uiState.rider.name}\n" +
                "💺 Lugar: ${uiState.seatOptionLabel}\n" +
                "📍 Embarque: ${uiState.userCurrentLocationName}\n" +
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
