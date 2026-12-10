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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.components.DriverAvatar
import com.example.firebase.FirestoreRide
import com.example.model.UserRole
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.io.File
import java.net.URLEncoder
import java.util.Locale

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
    val tempApk = File(cacheDir, "ubertinho-cliente.apk")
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
      putExtra(Intent.EXTRA_SUBJECT, "Ubertinho - App do Cliente ($driverName)")
      putExtra(
        Intent.EXTRA_TEXT,
        "Instale o app Ubertinho, entre com Google, escolha \"Sou Passageiro\" e digite o código $inviteCode para chamar corridas com $driverName ($vehicleLabel).$codeHint",
      )
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Enviar APK do Ubertinho para Cliente"))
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
    "🚗 *Ubertinho — Motorista $driverName*\n\n" +
      "Veículo: $vehicleLabel\n" +
      "1️⃣ Instale o aplicativo Ubertinho enviado\n" +
      "2️⃣ Entre com sua conta Google e toque em *Sou Passageiro*\n" +
      "3️⃣ Use meu Código Exclusivo: *$inviteCode*\n\n" +
      "Link direto (se já instalado): ubertinho://driver/$inviteCode"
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

@Composable
fun DriverAdminScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
  onSignOutClick: () -> Unit = {},
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val activeDriver = uiState.selectedProduct.driver
  val myProfile = uiState.myDriverProfile
  val inviteCode = myProfile?.inviteCode.orEmpty()
  val activeRides = uiState.liveDriverRides.filter { it.status in listOf("pending", "accepted", "arriving", "in_progress") }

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
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Painel do Motorista",
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp, letterSpacing = (-0.6).sp),
            color = UberColors.Black,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = "${activeDriver.name} · ${activeDriver.vehicleModel} (${activeDriver.plate})",
            style = MaterialTheme.typography.bodyMedium,
            color = UberColors.SecondaryText,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            color = UberColors.Black,
            shape = RoundedCornerShape(20.dp),
            modifier =
              Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable { viewModel.setUserRole(UserRole.Client) }
                .testTag("admin_preview_passenger"),
          ) {
            Text(
              text = "Modo Cliente",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = UberColors.White,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
          IconButton(onClick = onSignOutClick, modifier = Modifier.size(44.dp)) {
            Icon(Icons.Filled.Logout, contentDescription = "Sair", tint = UberColors.Black)
          }
        }
      }

      Spacer(Modifier.height(16.dp))

      // PER-DRIVER CLIENT DISTRIBUTION CARD
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("bluetooth_export_card"),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier.size(40.dp).clip(CircleShape).background(UberColors.Black),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, tint = UberColors.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "App Exclusivo para Seus Clientes",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Text(
                text = if (inviteCode.isNotEmpty()) "Seu código exclusivo: $inviteCode" else "Salve seu perfil abaixo para gerar seu código",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.UberBlue,
              )
            }
          }

          Spacer(Modifier.height(10.dp))
          Text(
            text = "O arquivo .apk é igual para todos os celulares; o que vincula o passageiro apenas a você é o seu Código Exclusivo ao abrir como Passageiro.",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )

          if (inviteCode.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            var copied by remember(inviteCode) { mutableStateOf(false) }
            Surface(
              color = UberColors.White,
              shape = RoundedCornerShape(10.dp),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    clipboard.setText(AnnotatedString(inviteCode))
                    copied = true
                  },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text("Código do Motorista", style = MaterialTheme.typography.labelSmall, color = UberColors.SecondaryText)
                  Text(
                    inviteCode,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 2.sp),
                    color = UberColors.Black,
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar código", tint = UberColors.UberBlue, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = if (copied) "Copiado!" else "Copiar",
                    style = MaterialTheme.typography.labelLarge,
                    color = UberColors.UberBlue,
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(12.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = {
                exportApkViaBluetooth(
                  context = context,
                  driverName = activeDriver.name,
                  inviteCode = inviteCode.ifBlank { "SALVE-O-PERFIL" },
                  vehicleLabel = "${activeDriver.vehicleModel} · ${activeDriver.plate}",
                )
              },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).height(46.dp).testTag("btn_export_bluetooth_apk"),
            ) {
              Text("Enviar APK", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
              enabled = inviteCode.isNotEmpty(),
              onClick = {
                shareInviteViaWhatsApp(
                  context = context,
                  driverName = activeDriver.name,
                  inviteCode = inviteCode,
                  vehicleLabel = "${activeDriver.vehicleModel} · ${activeDriver.plate}",
                )
              },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).height(46.dp).testTag("btn_share_invite_whatsapp"),
            ) {
              Text("Convite WhatsApp", style = MaterialTheme.typography.labelLarge, color = UberColors.Black)
            }
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      // Driver Profile & Firebase Registration Card
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Seu Perfil de Motorista (Firebase)", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
          }
          Spacer(Modifier.height(6.dp))

          val initialName = remember(myProfile, uiState.currentUserName) {
            myProfile?.name?.takeIf { it.isNotBlank() }
              ?: activeDriver.name.takeIf { it != "Motorista Parceiro" }
              ?: uiState.currentUserName
          }
          var driverNameInput by remember(initialName) { mutableStateOf(initialName) }
          var waNumberInput by remember(uiState.driverWhatsAppNumber) { mutableStateOf(uiState.driverWhatsAppNumber) }
          var vehicleInput by remember(activeDriver.vehicleModel) {
            mutableStateOf(activeDriver.vehicleModel.takeIf { it != "Veículo Particular" } ?: "")
          }
          var colorInput by remember(activeDriver.vehicleColor) { mutableStateOf(activeDriver.vehicleColor) }
          var plateInput by remember(activeDriver.plate) {
            mutableStateOf(activeDriver.plate.takeIf { it != "---" } ?: "")
          }
          var saveSuccessMsg by remember { mutableStateOf<String?>(null) }

          OutlinedTextField(
            value = driverNameInput,
            onValueChange = {
              driverNameInput = it
              saveSuccessMsg = null
            },
            label = { Text("Seu Nome") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("driver_name_input"),
          )
          Spacer(Modifier.height(8.dp))

          OutlinedTextField(
            value = waNumberInput,
            onValueChange = {
              waNumberInput = it
              saveSuccessMsg = null
            },
            label = { Text("Seu WhatsApp (com DDD, ex: 5541999990000)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("driver_phone_input"),
          )
          Spacer(Modifier.height(8.dp))

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = vehicleInput,
              onValueChange = {
                vehicleInput = it
                saveSuccessMsg = null
              },
              label = { Text("Modelo do Carro") },
              singleLine = true,
              modifier = Modifier.weight(1.3f),
            )
            OutlinedTextField(
              value = plateInput,
              onValueChange = {
                plateInput = it.uppercase()
                saveSuccessMsg = null
              },
              label = { Text("Placa") },
              singleLine = true,
              modifier = Modifier.weight(0.9f),
            )
          }
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(
            value = colorInput,
            onValueChange = {
              colorInput = it
              saveSuccessMsg = null
            },
            label = { Text("Cor do Veículo") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          if (uiState.firebaseSyncError != null) {
            Spacer(Modifier.height(8.dp))
            Text(uiState.firebaseSyncError, style = MaterialTheme.typography.bodySmall, color = UberColors.ErrorRed)
          } else if (saveSuccessMsg != null) {
            Spacer(Modifier.height(8.dp))
            Text(saveSuccessMsg!!, style = MaterialTheme.typography.bodySmall, color = UberColors.EcoGreen)
          }

          Spacer(Modifier.height(12.dp))
          Button(
            onClick = {
              val cleanPhone = waNumberInput.filter { it.isDigit() }
              viewModel.updateDriverProfile(
                name = driverNameInput,
                phone = cleanPhone,
                vehicle = vehicleInput,
                plate = plateInput,
                color = colorInput,
              )
              saveSuccessMsg = "✓ Perfil salvo na nuvem! Seus clientes agora veem seus dados."
            },
            enabled = !uiState.isSavingDriverProfile,
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_driver_profile_button"),
          ) {
            Text(
              if (uiState.isSavingDriverProfile) "Salvando..." else "Salvar Dados e Gerar Código",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      Spacer(Modifier.height(22.dp))
      Text(
        text = "Corridas em Tempo Real (${activeRides.size})",
        style = MaterialTheme.typography.titleLarge,
        color = UberColors.Black,
      )
      Spacer(Modifier.height(10.dp))
    }

    if (activeRides.isEmpty()) {
      item {
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "Aguardando chamados dos seus passageiros",
              style = MaterialTheme.typography.titleMedium,
              color = UberColors.Black,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Quando um passageiro conectado ao seu código ($inviteCode) pedir uma corrida, ela aparecerá aqui instantaneamente.",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
            )
          }
        }
      }
    }

    items(activeRides, key = { it.id }) { ride ->
      DriverLiveRideCard(
        ride = ride,
        onAdvanceStatus = { next -> viewModel.advanceRideAsDriver(ride, next) },
      )
    }

    item {
      Spacer(Modifier.height(22.dp))
      Text(
        text = "Motorista Ativo",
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
                Text(String.format(Locale.US, "%.2f", driver.rating), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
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

    if (uiState.pastTrips.isNotEmpty()) {
      item {
        Spacer(Modifier.height(22.dp))
        Text(
          text = "Histórico Concluído (${uiState.pastTrips.size})",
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
            modifier = Modifier.size(40.dp).clip(CircleShape).background(UberColors.SelectedRow),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(20.dp))
          }
          Spacer(Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(trip.destinationName, style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
            Text("${trip.destinationAddress} · ${trip.dateLabel}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
          }
          Text(trip.priceFormatted, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
        }
        HorizontalDivider(color = UberColors.Divider)
      }
    }
  }
}

@Composable
private fun DriverLiveRideCard(
  ride: FirestoreRide,
  onAdvanceStatus: (String) -> Unit,
) {
  val priceStr = "R$ " + String.format(Locale("pt", "BR"), "%.2f", ride.priceBrl)
  Surface(
    color = UberColors.SelectedRow,
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(ride.passengerName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
        Text(priceStr, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
      }
      Spacer(Modifier.height(4.dp))
      Text("Embarque: ${ride.originName}", style = MaterialTheme.typography.bodySmall, color = UberColors.Black)
      Text("Destino: ${ride.destinationName}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
      Text("Pagamento: ${ride.paymentMethod}", style = MaterialTheme.typography.labelSmall, color = UberColors.UberBlue)
      Spacer(Modifier.height(10.dp))

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        when (ride.status) {
          "pending" -> {
            Button(
              onClick = { onAdvanceStatus("accepted") },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.weight(1f).height(40.dp),
            ) {
              Text("Aceitar Corrida", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
              onClick = { onAdvanceStatus("cancelled") },
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.height(40.dp),
            ) {
              Text("Recusar", style = MaterialTheme.typography.labelLarge, color = UberColors.ErrorRed)
            }
          }
          "accepted" -> {
            Button(
              onClick = { onAdvanceStatus("arriving") },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.UberBlue, contentColor = UberColors.White),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth().height(40.dp),
            ) {
              Text("Cheguei no Embarque", style = MaterialTheme.typography.labelLarge)
            }
          }
          "arriving" -> {
            Button(
              onClick = { onAdvanceStatus("in_progress") },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth().height(40.dp),
            ) {
              Text("Iniciar Corrida", style = MaterialTheme.typography.labelLarge)
            }
          }
          "in_progress" -> {
            Button(
              onClick = { onAdvanceStatus("completed") },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth().height(40.dp),
            ) {
              Text("Finalizar Corrida", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }
  }
}
