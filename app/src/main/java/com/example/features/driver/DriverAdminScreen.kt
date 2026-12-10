package com.example.features.driver

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.components.DriverAvatar
import com.example.model.ActiveSheetModal
import com.example.model.DriverInfo
import com.example.model.UserRole
import com.example.model.WhatsAppRideRequest
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.io.File

fun exportApkViaBluetooth(context: Context) {
  try {
    val appInfo = context.applicationInfo
    val originalApk = File(appInfo.sourceDir)
    val cacheDir = File(context.cacheDir, "shared_apk").apply { if (!exists()) mkdirs() }
    val tempApk = File(cacheDir, "ubertinho-cliente.apk")
    if (!tempApk.exists() || tempApk.length() != originalApk.length()) {
      originalApk.copyTo(tempApk, overwrite = true)
    }
    val apkUri: Uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      tempApk
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "application/vnd.android.package-archive"
      putExtra(Intent.EXTRA_STREAM, apkUri)
      putExtra(Intent.EXTRA_SUBJECT, "Ubertinho - App do Cliente")
      putExtra(Intent.EXTRA_TEXT, "Aplicativo Ubertinho Matinhos para chamar corridas com Sabrina (Kwid BDB3C56).")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Enviar APK do Ubertinho via Bluetooth"))
  } catch (e: Exception) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      action = Intent.ACTION_SEND
      putExtra(Intent.EXTRA_SUBJECT, "Ubertinho Matinhos · Kwid BDB3C56")
      putExtra(Intent.EXTRA_TEXT, "Baixe o Ubertinho para chamar a Sabrina no Kwid BDB3C56 em Matinhos via WhatsApp!")
      type = "text/plain"
    }
    context.startActivity(Intent.createChooser(shareIntent, "Compartilhar Ubertinho via Bluetooth / WhatsApp"))
  }
}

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
      val activeDriver = uiState.selectedProduct.driver

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Ubertinho Matinhos",
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp, letterSpacing = (-0.6).sp),
            color = UberColors.Black,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = "Modo Motorista · ${activeDriver.name} (${activeDriver.vehicleModel} · ${activeDriver.plate})",
            style = MaterialTheme.typography.bodyMedium,
            color = UberColors.SecondaryText,
          )
        }
        Surface(
          color = UberColors.Black,
          shape = RoundedCornerShape(20.dp),
          modifier =
            Modifier
              .clip(RoundedCornerShape(20.dp))
              .clickable { viewModel.setUserRole(UserRole.Client) }
              .testTag("admin_logout"),
        ) {
          Text(
            text = "Ver Modo Passageiro",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.White,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          )
        }
      }

      Spacer(Modifier.height(18.dp))

      // HERO CARD: Export App via Bluetooth to Customer
      val context = LocalContext.current
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("bluetooth_export_card"),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(UberColors.Black),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, tint = UberColors.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Exportar via Bluetooth para o Cliente",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Text(
                text = "Sem custo de infraestrutura ou lojas",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.SecondaryText,
              )
            }
          }

          Spacer(Modifier.height(10.dp))
          Text(
            text = "Transfira o arquivo instalador (.apk) via Bluetooth direto para o celular do passageiro. O app já vai pré-configurado com seu WhatsApp (${uiState.driverWhatsAppNumber}) para receber as corridas sem cadastro!",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.Black,
          )
          Spacer(Modifier.height(14.dp))

          Button(
            onClick = { exportApkViaBluetooth(context) },
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_export_bluetooth_apk"),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Enviar APK via Bluetooth para Cliente", style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      // Driver Profile & WhatsApp Configuration Card
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Configurações do Motorista & WhatsApp", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Configure seu nome, veículo e WhatsApp que receberá os pedidos dos passageiros:",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )
          Spacer(Modifier.height(12.dp))

          var driverNameInput by remember(activeDriver.name) { mutableStateOf(activeDriver.name) }
          var waNumberInput by remember(uiState.driverWhatsAppNumber) { mutableStateOf(uiState.driverWhatsAppNumber) }
          var vehicleInput by remember(activeDriver.vehicleModel) { mutableStateOf(activeDriver.vehicleModel) }
          var plateInput by remember(activeDriver.plate) { mutableStateOf(activeDriver.plate) }
          var saveSuccessMsg by remember { mutableStateOf<String?>(null) }

          OutlinedTextField(
            value = driverNameInput,
            onValueChange = {
              driverNameInput = it
              saveSuccessMsg = null
            },
            label = { Text("Nome do Motorista") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(8.dp))

          OutlinedTextField(
            value = waNumberInput,
            onValueChange = {
              waNumberInput = it
              saveSuccessMsg = null
            },
            label = { Text("WhatsApp (com DDD, ex: 5541999990191)") },
            placeholder = { Text("5541999990191") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(8.dp))

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = vehicleInput,
              onValueChange = {
                vehicleInput = it
                saveSuccessMsg = null
              },
              label = { Text("Veículo") },
              singleLine = true,
              modifier = Modifier.weight(1.3f),
            )
            OutlinedTextField(
              value = plateInput,
              onValueChange = {
                plateInput = it
                saveSuccessMsg = null
              },
              label = { Text("Placa") },
              singleLine = true,
              modifier = Modifier.weight(0.9f),
            )
          }

          if (saveSuccessMsg != null) {
            Spacer(Modifier.height(8.dp))
            Text(
              text = saveSuccessMsg!!,
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.EcoGreen,
            )
          }

          Spacer(Modifier.height(12.dp))
          Button(
            onClick = {
              val cleanPhone = waNumberInput.filter { it.isDigit() }
              viewModel.updateDriverProfile(
                name = driverNameInput.ifBlank { "Motorista" },
                phone = cleanPhone,
                vehicle = vehicleInput.ifBlank { "Carro" },
                plate = plateInput.ifBlank { "---" },
              )
              saveSuccessMsg = "✓ Salvo! WhatsApp Ativo: $cleanPhone (${driverNameInput})"
            },
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Text("Salvar Dados do Motorista & WhatsApp", style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      // Action buttons row: Add Driver & Add Ride
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = { viewModel.openModal(ActiveSheetModal.AddDriver) },
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(44.dp).testTag("admin_add_driver_btn"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Novo Motorista", style = MaterialTheme.typography.labelLarge)
        }

        Button(
          onClick = { viewModel.openModal(ActiveSheetModal.AddRide) },
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.SelectedRow, contentColor = UberColors.Black),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(44.dp).testTag("admin_add_ride_btn"),
        ) {
          Icon(Icons.Filled.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Nova Corrida", style = MaterialTheme.typography.labelLarge)
        }
      }

      Spacer(Modifier.height(24.dp))
      Text(
        text = "💬 Corridas Recebidas do WhatsApp (${uiState.whatsAppRequests.size})",
        style = MaterialTheme.typography.titleLarge,
        color = UberColors.Black,
      )
      Spacer(Modifier.height(10.dp))
    }

    if (uiState.whatsAppRequests.isEmpty()) {
      item {
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "Nenhuma corrida pendente",
              style = MaterialTheme.typography.titleMedium,
              color = UberColors.Black,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Quando um passageiro solicitar uma corrida via WhatsApp, o pedido aparecerá aqui com origem, destino e valor para você aceitar.",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
            )
            Spacer(Modifier.height(12.dp))
            Button(
              onClick = { viewModel.simulateTestWhatsAppRequest() },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.height(38.dp),
            ) {
              Text("🧪 Simular Pedido de Teste", style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }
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
