package com.example.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.QrCodeScannerDialog
import com.example.data.Routes
import com.example.model.LatLng
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.util.Locale

@Composable
fun NearbyDriversScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
) {
  var codeInput by remember { mutableStateOf("") }
  var searchFilter by remember { mutableStateOf("") }
  var showQrScanner by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    viewModel.refreshAvailableDrivers()
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(UberColors.White)
      .padding(contentPadding),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
  ) {
    item {
      Text(
        text = "Motoristas Próximos",
        style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, letterSpacing = (-0.8).sp),
        color = UberColors.Black,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = "Encontre e pesquise motoristas na região para adicioná-los como amigos.",
        style = MaterialTheme.typography.titleMedium,
        color = UberColors.SecondaryText,
      )
      Spacer(Modifier.height(16.dp))

      Button(
        onClick = { showQrScanner = true },
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("nearby_scan_qr_button"),
      ) {
        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("Escanear QR Code de Motorista", style = MaterialTheme.typography.labelLarge)
      }

      Spacer(Modifier.height(12.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
          value = codeInput,
          onValueChange = { codeInput = it.uppercase() },
          label = { Text("Código do motorista") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedButton(
          onClick = { viewModel.validateDriverCodeOrQr(codeInput, fromQr = false) },
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier.heightIn(min = 52.dp),
        ) {
          Text("Validar", color = UberColors.Black, maxLines = 1)
        }
      }

      val validated = uiState.validatedDriverForCode
      if (validated != null) {
        val validatedRateStr = String.format(Locale("pt", "BR"), "%.2f", validated.pricePerKm)
        Spacer(Modifier.height(12.dp))
        Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(validated.name, style = MaterialTheme.typography.titleMedium)
              Text("${validated.vehicleModel} · ${validated.plate} · R$ $validatedRateStr/km", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = { viewModel.sendFriendRequest(validated, addedVia = uiState.validatedAddedVia) },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              modifier = Modifier.heightIn(min = 48.dp),
            ) {
              Text("Solicitar", maxLines = 1)
            }
          }
        }
      }

      if (uiState.friendRequestNotice != null) {
        Spacer(Modifier.height(8.dp))
        Text(uiState.friendRequestNotice, style = MaterialTheme.typography.bodySmall, color = UberColors.UberBlue)
      }
      if (uiState.driverJoinError != null) {
        Spacer(Modifier.height(8.dp))
        Text(uiState.driverJoinError, style = MaterialTheme.typography.bodySmall, color = UberColors.ErrorRed)
      }

      Spacer(Modifier.height(18.dp))
      OutlinedTextField(
        value = searchFilter,
        onValueChange = { searchFilter = it },
        label = { Text("Pesquisar motorista (nome, carro, placa...)") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = UberColors.Black) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("nearby_search_input"),
      )
      Spacer(Modifier.height(14.dp))
      Text("Lista de Motoristas Encontrados", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
      Spacer(Modifier.height(8.dp))
    }

    val unaddedNearby = uiState.availableDrivers.filter { drv ->
      val notFriend = uiState.passengerFriendships.none { it.driverId == drv.driverId && it.status == "accepted" }
      val matchesSearch = searchFilter.isBlank() ||
        drv.name.contains(searchFilter, ignoreCase = true) ||
        drv.vehicleModel.contains(searchFilter, ignoreCase = true) ||
        drv.plate.contains(searchFilter, ignoreCase = true) ||
        drv.email.contains(searchFilter, ignoreCase = true)
      notFriend && matchesSearch
    }

    if (unaddedNearby.isEmpty()) {
      item {
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Nenhum motorista encontrado com esse filtro.",
            style = MaterialTheme.typography.bodyMedium,
            color = UberColors.SecondaryText,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(unaddedNearby, key = { it.driverId }) { drv ->
        val distKm = Routes.distanceKm(uiState.userCurrentCoordinate, LatLng(drv.lat, drv.lon))
        val distStr = String.format(Locale("pt", "BR"), "%.1f km", distKm)
        val rateStr = String.format(Locale("pt", "BR"), "%.2f", drv.pricePerKm)
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("${drv.name} · $distStr", style = MaterialTheme.typography.titleMedium, color = UberColors.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text("${drv.vehicleModel} · ${drv.plate} · R$ $rateStr/km", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = { viewModel.sendFriendRequest(drv, addedVia = "nearby") },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              modifier = Modifier.heightIn(min = 44.dp),
            ) {
              Text("Adicionar", style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }
  }

  if (showQrScanner) {
    QrCodeScannerDialog(
      onCodeScanned = { scanned ->
        showQrScanner = false
        codeInput = scanned
        viewModel.validateDriverCodeOrQr(scanned, fromQr = true)
      },
      onDismiss = { showQrScanner = false },
    )
  }
}
