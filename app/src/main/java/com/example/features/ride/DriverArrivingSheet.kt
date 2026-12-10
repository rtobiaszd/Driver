package com.example.features.ride

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.DriverAvatar
import com.example.components.ProductCarImage
import com.example.model.ActiveSheetModal
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.net.URLEncoder
import java.util.Locale

@Composable
fun DriverArrivingSheet(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val context = LocalContext.current
  val product = uiState.selectedProduct
  val driver = product.driver
  var showCancelDialog by remember { mutableStateOf(false) }

  val animTransition = rememberInfiniteTransition(label = "driver_approach_anim")
  val travelProgress by animTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1800, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "approach_bar_x",
  )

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

    Spacer(Modifier.height(12.dp))

    // Header: Arrival status + ETA countdown badge
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (uiState.driverArrived) "${driver.name} chegou!" else "${driver.name} aceitou sua corrida",
          style = MaterialTheme.typography.titleLarge,
          color = UberColors.Black,
        )
        Text(
          text =
            if (uiState.driverArrived) "Encontre o motorista no ponto de embarque"
            else "Previsão de chegada em ~${uiState.arrivingMinutesLeft} min",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )
      }
      Spacer(Modifier.width(8.dp))
      Surface(
        color = if (uiState.driverArrived) UberColors.EcoGreen else UberColors.Black,
        shape = RoundedCornerShape(10.dp),
      ) {
        Text(
          text = if (uiState.driverArrived) "No local" else "~${uiState.arrivingMinutesLeft} min",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = UberColors.White,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
      }
    }

    if (!uiState.driverArrived) {
      Spacer(Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.DirectionsCar,
          contentDescription = null,
          tint = UberColors.Black,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Canvas(modifier = Modifier.weight(1f).height(6.dp)) {
          drawRoundRect(
            color = UberColors.Divider,
            size = size,
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
          )
          val segW = size.width * 0.35f
          val startX = -segW + (size.width + segW) * travelProgress
          val clippedStart = startX.coerceIn(0f, size.width)
          val clippedEnd = (startX + segW).coerceIn(0f, size.width)
          if (clippedEnd > clippedStart) {
            drawRoundRect(
              color = UberColors.UberBlue,
              topLeft = Offset(clippedStart, 0f),
              size = Size(clippedEnd - clippedStart, size.height),
              cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
          }
        }
      }
    }

    Spacer(Modifier.height(14.dp))
    HorizontalDivider(color = UberColors.Divider)
    Spacer(Modifier.height(14.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(contentAlignment = Alignment.BottomCenter) {
        DriverAvatar(usesMarcusPhoto = driver.usesMarcusPhoto, name = driver.name, size = 62.dp)
        Surface(
          color = UberColors.White,
          shape = RoundedCornerShape(12.dp),
          shadowElevation = 2.dp,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = String.format(Locale.US, "%.2f", driver.rating),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = UberColors.Black,
            )
            Spacer(Modifier.width(2.dp))
            Icon(Icons.Filled.Star, contentDescription = null, tint = UberColors.StarGold, modifier = Modifier.size(11.dp))
          }
        }
      }

      Spacer(Modifier.width(10.dp))

      ProductCarImage(
        carVisual = product.carVisual,
        isSelected = false,
        nudgeOnSelect = false,
        width = 82.dp,
        height = 54.dp,
      )

      Spacer(Modifier.width(10.dp))

      Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
        Text(
          text = driver.plate,
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
          color = UberColors.Black,
        )
        Text(
          text = "${driver.name} · ${driver.vehicleModel} · ${driver.vehicleColor}",
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = UberColors.SecondaryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (driver.isTopRated) {
          Spacer(Modifier.height(4.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Verified, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(
              text = Brand.Copy.TOP_RATED_DRIVER,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = UberColors.UberBlue,
            )
          }
        }
      }
    }

    Spacer(Modifier.height(16.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(26.dp),
        modifier =
          Modifier
            .weight(1f)
            .height(48.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable { viewModel.openModal(ActiveSheetModal.DriverChat) }
            .testTag("driver_send_message_field"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Filled.ChatBubbleOutline, contentDescription = "Mensagem", tint = UberColors.Black, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(10.dp))
          Text(
            text = Brand.Copy.SEND_A_MESSAGE,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = UberColors.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      IconButton(
        onClick = {
          val text = "Olá ${driver.name}, estou aguardando minha corrida no Ubertinho (${uiState.userCurrentLocationName})!"
          val encodedText = URLEncoder.encode(text, "UTF-8")
          val phoneParam = uiState.driverWhatsAppNumber.filter { it.isDigit() }
          val url =
            if (phoneParam.isNotBlank()) "https://api.whatsapp.com/send?phone=$phoneParam&text=$encodedText"
            else "https://api.whatsapp.com/send?text=$encodedText"
          try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
          } catch (_: Exception) {
            viewModel.openModal(ActiveSheetModal.DriverChat)
          }
        },
        modifier =
          Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(UberColors.EcoGreen)
            .testTag("driver_whatsapp_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Chat,
          contentDescription = "Enviar WhatsApp para motorista",
          tint = UberColors.White,
        )
      }
    }

    Spacer(Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = { showCancelDialog = true },
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("passenger_cancel_arriving_button"),
      ) {
        Icon(Icons.Filled.Close, contentDescription = null, tint = UberColors.ErrorRed, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Cancelar Corrida", style = MaterialTheme.typography.labelLarge, color = UberColors.ErrorRed, maxLines = 1)
      }

      if (uiState.driverArrived && uiState.activeRideId == null) {
        Button(
          onClick = { viewModel.startOnTrip() },
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("start_trip_button"),
        ) {
          Text(Brand.Copy.START_TRIP_ACTION, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
      }
    }
  }

  if (showCancelDialog) {
    AlertDialog(
      onDismissRequest = { showCancelDialog = false },
      containerColor = UberColors.White,
      title = { Text("Cancelar corrida?", color = UberColors.Black, fontWeight = FontWeight.Bold) },
      text = { Text("O motorista ${driver.name} será avisado do cancelamento.", color = UberColors.SecondaryText) },
      confirmButton = {
        Button(
          onClick = {
            showCancelDialog = false
            viewModel.cancelRideAsPassenger()
          },
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.ErrorRed, contentColor = UberColors.White),
          modifier = Modifier.testTag("confirm_passenger_cancel_arriving"),
        ) {
          Text("Sim, cancelar")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCancelDialog = false }) {
          Text("Voltar", color = UberColors.Black)
        }
      },
    )
  }
}
