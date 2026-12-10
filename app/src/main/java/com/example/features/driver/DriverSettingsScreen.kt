package com.example.features.driver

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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.components.QrCodeImage
import com.example.model.UserRole
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

@Composable
fun DriverSettingsScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
  onSignOutClick: () -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val activeDriver = uiState.selectedProduct.driver
  val myProfile = uiState.myDriverProfile
  val inviteCode = myProfile?.inviteCode.orEmpty()

  LazyColumn(
    modifier =
      Modifier
        .fillMaxSize()
        .background(UberColors.White)
        .padding(contentPadding),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
  ) {
    item {
      Text(
        text = "Configurações do Motorista",
        style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp, letterSpacing = (-0.6).sp),
        color = UberColors.Black,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "QR Code exclusivo, aprovação de clientes amigos e dados do veículo.",
        style = MaterialTheme.typography.bodyMedium,
        color = UberColors.SecondaryText,
      )
      Spacer(Modifier.height(16.dp))

      // Per-driver QR code & invite card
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
                text = "Seu QR Code e Código para Clientes",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Text(
                text = if (inviteCode.isNotEmpty()) "Código exclusivo: $inviteCode" else "Salve seu perfil abaixo para gerar seu QR Code",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.UberBlue,
              )
            }
          }

          if (inviteCode.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
              Surface(color = UberColors.White, shape = RoundedCornerShape(14.dp)) {
                QrCodeImage(
                  content = "ubertinho://driver/$inviteCode",
                  sizePx = 480,
                  modifier = Modifier.size(180.dp).padding(10.dp).testTag("driver_settings_qr_image"),
                )
              }
            }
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
              modifier = Modifier.weight(1f).height(48.dp).testTag("btn_export_bluetooth_apk"),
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
              modifier = Modifier.weight(1f).height(48.dp).testTag("btn_share_invite_whatsapp"),
            ) {
              Text("Convite WhatsApp", style = MaterialTheme.typography.labelLarge, color = UberColors.Black)
            }
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      // Pending + Accepted Client Friends Card
      DriverClientsFriendsCard(uiState = uiState, viewModel = viewModel)

      if (uiState.isSuperAdmin) {
        Spacer(Modifier.height(14.dp))
        SuperAdminAuthorizeDriversCard(uiState = uiState, viewModel = viewModel)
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
            Text("Seu Perfil de Motorista", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
          }
          Spacer(Modifier.height(8.dp))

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
              saveSuccessMsg = "✓ Perfil salvo na nuvem! QR Code ativo para seus clientes."
            },
            enabled = !uiState.isSavingDriverProfile,
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_driver_profile_button"),
          ) {
            Text(
              if (uiState.isSavingDriverProfile) "Salvando..." else "Salvar Dados e Gerar QR Code",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      Spacer(Modifier.height(18.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
          onClick = { viewModel.setUserRole(UserRole.Client) },
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("admin_preview_passenger"),
        ) {
          Icon(Icons.Filled.Person, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Modo Cliente", style = MaterialTheme.typography.labelLarge, color = UberColors.Black)
        }
        OutlinedButton(
          onClick = onSignOutClick,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("driver_settings_sign_out"),
        ) {
          Icon(Icons.Filled.Logout, contentDescription = null, tint = UberColors.ErrorRed, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Sair da conta", style = MaterialTheme.typography.labelLarge, color = UberColors.ErrorRed)
        }
      }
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
