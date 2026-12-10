package com.example.features.ride

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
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
    val driver = uiState.selectedProduct.driver

    Text(
      text = Brand.Copy.CONFIRM_PICKUP_TITLE,
      style = MaterialTheme.typography.headlineSmall,
      color = UberColors.Black,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = "Enviar pedido para o WhatsApp de ${driver.name} (${driver.vehicleModel} · ${driver.plate})",
      style = MaterialTheme.typography.bodyLarge,
      color = UberColors.SecondaryText,
    )
    Spacer(Modifier.height(20.dp))
    Button(
      onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        val rider = uiState.rider
        val dest = uiState.selectedDestination
        val prod = uiState.selectedProduct

        val destName = dest?.name ?: "Matinhos"
        val destAddr = dest?.address ?: "Centro"
        val price = prod.priceFormatted

        val message = "🚗 *Novo Pedido Ubertinho*\n\n" +
          "👤 Passageiro: ${rider.name}\n" +
          "📞 Celular: ${rider.phone}\n" +
          "📍 Destino: $destName ($destAddr)\n" +
          "💰 Valor: $price (Pix na hora / Sem taxas)\n\n" +
          "Favor confirmar corrida no ${driver.vehicleModel} (${driver.plate})!"

        try {
          val url = "https://api.whatsapp.com/send?phone=${uiState.driverWhatsAppNumber}&text=${URLEncoder.encode(message, "UTF-8")}"
          val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
          context.startActivity(intent)
        } catch (e: Exception) {
          // fallback
        }

        viewModel.confirmPickupAndFindDriver()
      },
      colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().height(54.dp).testTag("confirm_pickup_button"),
    ) {
      Text("Chamar via WhatsApp (${driver.name})", style = MaterialTheme.typography.titleMedium)
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = "WhatsApp do motorista: ${uiState.driverWhatsAppNumber}",
      style = MaterialTheme.typography.bodySmall,
      color = UberColors.SecondaryText,
    )
    Spacer(Modifier.height(8.dp))
  }
}
