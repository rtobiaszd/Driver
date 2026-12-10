package com.example.features.ride

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.DriverAvatar
import com.example.components.ProductCarImage
import com.example.model.ActiveSheetModal
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

@Composable
fun DriverArrivingSheet(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val product = uiState.selectedProduct
  val driver = product.driver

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

    // Header: "Meet at your pickup spot" / "Your Uber is here" + countdown box
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (uiState.driverArrived) "${driver.name} chegou!" else "${driver.name} está a caminho",
        style = MaterialTheme.typography.titleLarge,
        color = UberColors.Black,
        modifier = Modifier.weight(1f),
      )
      Surface(
        color = if (uiState.driverArrived) UberColors.UberBlue else UberColors.Black,
        shape = RoundedCornerShape(8.dp),
      ) {
        Text(
          text = if (uiState.driverArrived) "No local" else "${uiState.arrivingMinutesLeft} min",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = UberColors.White,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }

    Spacer(Modifier.height(14.dp))
    HorizontalDivider(color = UberColors.Divider)
    Spacer(Modifier.height(14.dp))

    // Driver photo with rating badge + Car render + Big license plate + model + Top-rated driver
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
              text = String.format("%.2f", driver.rating),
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

    // "Send a message" field + phone button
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
          Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = UberColors.SecondaryText, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(10.dp))
          Text(
            text = Brand.Copy.SEND_A_MESSAGE,
            style = MaterialTheme.typography.bodyMedium,
            color = UberColors.SecondaryText,
          )
        }
      }

      IconButton(
        onClick = { viewModel.openModal(ActiveSheetModal.DriverCall) },
        modifier =
          Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(UberColors.SelectedRow)
            .testTag("driver_call_button"),
      ) {
        Icon(Icons.Filled.Call, contentDescription = "Call driver", tint = UberColors.Black)
      }
    }

    if (uiState.driverArrived) {
      Spacer(Modifier.height(12.dp))
      Button(
        onClick = { viewModel.startOnTrip() },
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("start_trip_button"),
      ) {
        Text(Brand.Copy.START_TRIP_ACTION, style = MaterialTheme.typography.titleMedium)
      }
    }
  }
}
