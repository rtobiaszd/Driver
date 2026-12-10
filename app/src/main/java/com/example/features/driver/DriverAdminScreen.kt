package com.example.features.driver

import android.content.Intent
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.DriverAvatar
import com.example.model.ActiveSheetModal
import com.example.model.DriverInfo
import com.example.model.UserRole
import com.example.model.WhatsAppRideRequest
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

@Composable
fun DriverAdminScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize().background(UberColors.White).padding(contentPadding),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Painel do Motorista",
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp, letterSpacing = (-0.6).sp),
            color = UberColors.Black,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Gerencie sua frota e corridas",
            style = MaterialTheme.typography.bodyMedium,
            color = UberColors.SecondaryText,
          )
        }
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(20.dp),
          modifier =
            Modifier
              .clip(RoundedCornerShape(20.dp))
              .clickable { viewModel.setUserRole(UserRole.LoginChoice) }
              .testTag("admin_logout"),
        ) {
          Text(
            text = "Trocar Modo",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }

      Spacer(Modifier.height(20.dp))

      // Action buttons row: Add Driver & Add Ride
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = { viewModel.openModal(ActiveSheetModal.AddDriver) },
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("admin_add_driver_btn"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Novo Motorista", style = MaterialTheme.typography.labelLarge)
        }

        Button(
          onClick = { viewModel.openModal(ActiveSheetModal.AddRide) },
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.SelectedRow, contentColor = UberColors.Black),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("admin_add_ride_btn"),
        ) {
          Icon(Icons.Filled.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Nova Corrida", style = MaterialTheme.typography.labelLarge)
        }
      }

      Spacer(Modifier.height(10.dp))
      val context = LocalContext.current
      Button(
        onClick = {
          val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, "Baixe o Ubertinho · Kwid BDB3C56")
            putExtra(Intent.EXTRA_TEXT, "Olá! Baixe o aplicativo Ubertinho para chamar a Sabrina no Kwid BDB3C56 em Matinhos sem taxas!")
            type = "text/plain"
          }
          context.startActivity(Intent.createChooser(shareIntent, "Compartilhar Ubertinho via Bluetooth / WhatsApp"))
        },
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.SelectedRow, contentColor = UberColors.Black),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Compartilhar App (Bluetooth / WhatsApp)", style = MaterialTheme.typography.labelLarge)
      }

      Spacer(Modifier.height(24.dp))
      Text(
        text = "💬 Corridas Recebidas do WhatsApp (${uiState.whatsAppRequests.size})",
        style = MaterialTheme.typography.titleLarge,
        color = UberColors.Black,
      )
      Spacer(Modifier.height(10.dp))
    }

    items(uiState.whatsAppRequests, key = { it.id }) { wa ->
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(wa.passengerName, style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
            Text(wa.priceFormatted, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
          }
          Spacer(Modifier.height(4.dp))
          Text("De: ${wa.origin} -> Para: ${wa.destination}", style = MaterialTheme.typography.bodyMedium, color = UberColors.SecondaryText)
          Text("Tel: ${wa.passengerPhone} · ${wa.timeLabel}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = { viewModel.acceptWhatsAppRequest(wa) },
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().height(38.dp),
          ) {
            Text("Aceitar Corrida (WhatsApp)", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }

    item {
      Spacer(Modifier.height(24.dp))
      Text(
        text = "Motoristas na Frota (${uiState.drivers.size})",
        style = MaterialTheme.typography.titleLarge,
        color = UberColors.Black,
      )
      Spacer(Modifier.height(10.dp))
    }

    items(uiState.drivers, key = { it.id }) { driver ->
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        DriverAvatar(usesMarcusPhoto = driver.usesMarcusPhoto, name = driver.name, size = 48.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(driver.name, style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
            Spacer(Modifier.width(8.dp))
            Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(6.dp)) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(String.format("%.2f", driver.rating), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.width(2.dp))
                Icon(Icons.Filled.Star, contentDescription = null, tint = UberColors.StarGold, modifier = Modifier.size(10.dp))
              }
            }
          }
          Text(
            text = "${driver.vehicleColor} ${driver.vehicleModel} · Placa ${driver.plate}",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )
        }
      }
      HorizontalDivider(color = UberColors.Divider)
    }

    item {
      Spacer(Modifier.height(24.dp))
      Text(
        text = "Corridas Cadastradas / Recentes (${uiState.pastTrips.size})",
        style = MaterialTheme.typography.titleLarge,
        color = UberColors.Black,
      )
      Spacer(Modifier.height(10.dp))
    }

    items(uiState.pastTrips, key = { it.id }) { trip ->
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(UberColors.SelectedRow),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(trip.destinationName, style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
          Text("${trip.destinationAddress} · ${trip.carLabel}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
        }
        Text(trip.priceFormatted, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
      }
      HorizontalDivider(color = UberColors.Divider)
    }
  }
}
