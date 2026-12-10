package com.example.features.ride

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.components.DriverAvatar
import com.example.model.ActiveSheetModal
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun OnTripSheet(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val destName = uiState.selectedDestination?.name ?: "Matinhos"
  val tripMinutes = uiState.selectedDestination?.defaultTripMinutes ?: 12
  val remainingMinutes = ((1f - uiState.tripProgress) * tripMinutes).toInt().coerceAtLeast(1)
  val arrivalStr =
    remember(remainingMinutes) {
      val cal = Calendar.getInstance()
      cal.add(Calendar.MINUTE, remainingMinutes)
      SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(cal.time)
    }
  val driver = uiState.selectedProduct.driver
  var showCancelDialog by remember { mutableStateOf(false) }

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

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "${Brand.Copy.HEADING_TO_PREFIX}$destName",
          style = MaterialTheme.typography.titleLarge,
          color = UberColors.Black,
        )
        Text(
          text = "Chegada às $arrivalStr · $remainingMinutes min",
          style = MaterialTheme.typography.bodyMedium,
          color = UberColors.SecondaryText,
        )
      }
      Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(8.dp)) {
        Text(
          text = arrivalStr,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }

    Spacer(Modifier.height(12.dp))
    LinearProgressIndicator(
      progress = { uiState.tripProgress.coerceIn(0f, 1f) },
      color = UberColors.Black,
      trackColor = UberColors.Divider,
      modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
    )

    Spacer(Modifier.height(14.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
      DriverAvatar(usesMarcusPhoto = driver.usesMarcusPhoto, name = driver.name, size = 40.dp)
      Spacer(Modifier.width(10.dp))
      Text(
        text = "${driver.name} · ${driver.vehicleModel} · ${driver.plate}",
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        color = UberColors.Black,
      )
    }

    Spacer(Modifier.height(14.dp))
    HorizontalDivider(color = UberColors.Divider)
    Spacer(Modifier.height(12.dp))

    OutlinedButton(
      onClick = { viewModel.openModal(ActiveSheetModal.ShareTrip) },
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("share_trip_status_button"),
    ) {
      Icon(Icons.Filled.Share, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(Brand.Copy.SHARE_TRIP_STATUS, color = UberColors.UberBlue, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }

    Spacer(Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = { showCancelDialog = true },
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("passenger_cancel_ontrip_button"),
      ) {
        Icon(Icons.Filled.Close, contentDescription = null, tint = UberColors.ErrorRed, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Cancelar", color = UberColors.ErrorRed, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }

      Button(
        onClick = { viewModel.completeTripToRate() },
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        modifier = Modifier.weight(1.25f).heightIn(min = 50.dp).testTag("complete_trip_button"),
      ) {
        Text(Brand.Copy.FINISH_TRIP, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }

  if (showCancelDialog) {
    AlertDialog(
      onDismissRequest = { showCancelDialog = false },
      containerColor = UberColors.White,
      title = { Text("Cancelar corrida?", color = UberColors.Black, fontWeight = FontWeight.Bold) },
      text = { Text("A corrida em andamento será encerrada e o motorista será avisado.", color = UberColors.SecondaryText) },
      confirmButton = {
        Button(
          onClick = {
            showCancelDialog = false
            viewModel.cancelRideAsPassenger()
          },
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.ErrorRed, contentColor = UberColors.White),
          modifier = Modifier.testTag("confirm_passenger_cancel_ontrip"),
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
