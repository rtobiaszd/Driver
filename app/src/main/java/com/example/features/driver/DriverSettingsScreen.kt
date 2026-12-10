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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.components.QrCodeImage
import com.example.data.Routes
import com.example.model.LatLng
import com.example.model.UserRole
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.util.Locale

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
  var showApkDownloadQrDialog by remember { mutableStateOf(false) }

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
        text = "QR Code exclusivo, download do app, tarifa por km e clientes amigos.",
        style = MaterialTheme.typography.bodyMedium,
        color = UberColors.SecondaryText,
      )
      Spacer(Modifier.height(16.dp))

      // Per-driver QR code, invite & APK Download QR card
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
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_export_bluetooth_apk"),
            ) {
              Text("Enviar APK", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_share_invite_whatsapp"),
            ) {
              Text("WhatsApp", style = MaterialTheme.typography.labelLarge, color = UberColors.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }

          Spacer(Modifier.height(8.dp))
          OutlinedButton(
            onClick = { showApkDownloadQrDialog = true },
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_show_apk_download_qr"),
          ) {
            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = "QR Code para Cliente Baixar o APK",
              style = MaterialTheme.typography.labelLarge,
              color = UberColors.Black,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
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

      // Driver Profile, Tariff & Firebase Registration Card
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Seu Perfil e Tarifa", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
          }
          Spacer(Modifier.height(8.dp))

          val initialName = remember(myProfile, uiState.currentUserName) {
            myProfile?.name?.takeIf { it.isNotBlank() }
              ?: activeDriver.name.takeIf { it != "Motorista Parceiro" }
              ?: uiState.currentUserName
          }
          val initialRateStr = remember(myProfile?.pricePerKm, activeDriver.pricePerKm) {
            val rate = myProfile?.pricePerKm ?: activeDriver.pricePerKm
            String.format(Locale.US, "%.2f", rate)
          }
          val initialApkUrl = remember(myProfile?.apkDownloadUrl, uiState.apkDownloadUrl) {
            myProfile?.apkDownloadUrl?.ifBlank { uiState.apkDownloadUrl } ?: uiState.apkDownloadUrl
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
          var pricePerKmInput by remember(initialRateStr) { mutableStateOf(initialRateStr) }
          var apkUrlInput by remember(initialApkUrl) { mutableStateOf(initialApkUrl) }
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

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = colorInput,
              onValueChange = {
                colorInput = it
                saveSuccessMsg = null
              },
              label = { Text("Cor") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = pricePerKmInput,
              onValueChange = { raw ->
                pricePerKmInput = raw.filter { it.isDigit() || it == '.' || it == ',' }
                saveSuccessMsg = null
              },
              label = { Text("Valor por km") },
              prefix = { Text("R$ ") },
              suffix = { Text("/km") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(1.1f).testTag("driver_price_per_km_input"),
            )
          }

          val parsedRatePreview = pricePerKmInput.replace(',', '.').toDoubleOrNull()?.coerceIn(0.5, 50.0) ?: 2.80
          val sample5Km = Routes.estimateFareBrl(
            from = LatLng(-25.8200, -48.5380),
            to = LatLng(-25.7750, -48.5380),
            pricePerKm = parsedRatePreview,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Simulação (~5 km): R$ ${String.format(Locale("pt", "BR"), "%.2f", sample5Km)} (bandeirada R$ 5,00 + R$ ${String.format(Locale("pt", "BR"), "%.2f", parsedRatePreview)}/km)",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )

          Spacer(Modifier.height(8.dp))
          OutlinedTextField(
            value = apkUrlInput,
            onValueChange = {
              apkUrlInput = it
              saveSuccessMsg = null
            },
            label = { Text("Link Web do APK (opcional, para QR com internet)") },
            placeholder = { Text("https://...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("driver_apk_url_input"),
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
              val parsedRate = pricePerKmInput.replace(',', '.').toDoubleOrNull() ?: 2.80
              viewModel.updateDriverProfile(
                name = driverNameInput,
                phone = cleanPhone,
                vehicle = vehicleInput,
                plate = plateInput,
                color = colorInput,
                pricePerKm = parsedRate,
                apkDownloadUrl = apkUrlInput,
              )
              saveSuccessMsg = "✓ Perfil e tarifa salvos! QR Code atualizado para seus clientes."
            },
            enabled = !uiState.isSavingDriverProfile,
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_driver_profile_button"),
          ) {
            Text(
              if (uiState.isSavingDriverProfile) "Salvando..." else "Salvar Dados e Gerar QR Code",
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Spacer(Modifier.height(14.dp))
      AutoUpdateSettingsCard(uiState = uiState, viewModel = viewModel)

      Spacer(Modifier.height(18.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
          onClick = { viewModel.setUserRole(UserRole.Client) },
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_preview_passenger"),
        ) {
          Icon(Icons.Filled.Person, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Modo Cliente", style = MaterialTheme.typography.labelLarge, color = UberColors.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = onSignOutClick,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("driver_settings_sign_out"),
        ) {
          Icon(Icons.Filled.Logout, contentDescription = null, tint = UberColors.ErrorRed, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Sair da conta", style = MaterialTheme.typography.labelLarge, color = UberColors.ErrorRed, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

  if (showApkDownloadQrDialog) {
    DriverApkDownloadQrDialog(
      driverName = activeDriver.name,
      inviteCode = inviteCode,
      customApkUrl = uiState.apkDownloadUrl,
      onDismiss = { showApkDownloadQrDialog = false },
    )
  }
}

@Composable
private fun AutoUpdateSettingsCard(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val config = uiState.appReleaseConfig
  var versionCodeInput by remember(config?.versionCode) {
    mutableStateOf((config?.versionCode ?: (BuildConfig.VERSION_CODE + 1)).toString())
  }
  var versionNameInput by remember(config?.versionName) {
    mutableStateOf(config?.versionName?.ifBlank { "1.1" } ?: "1.1")
  }
  var gitRepoInput by remember(config?.gitRepo) {
    mutableStateOf(config?.gitRepo.orEmpty())
  }
  var apkUrlInput by remember(config?.apkUrl) {
    mutableStateOf(config?.apkUrl.orEmpty())
  }
  var notesInput by remember(config?.releaseNotes) {
    mutableStateOf(config?.releaseNotes.orEmpty())
  }
  var autoDownloadEnabled by remember(config?.autoUpdateEnabled) {
    mutableStateOf(config?.autoUpdateEnabled ?: true)
  }

  Surface(
    color = UberColors.SelectedRow,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text("Atualização Automática (Git / Firebase)", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
          Text(
            text = "Versão atual: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )
        }
      }

      if (uiState.updateStatusNotice != null) {
        Spacer(Modifier.height(8.dp))
        Text(uiState.updateStatusNotice, style = MaterialTheme.typography.bodySmall, color = UberColors.UberBlue)
      }

      Spacer(Modifier.height(10.dp))
      OutlinedButton(
        onClick = { viewModel.checkForAppUpdate(manual = true) },
        enabled = !uiState.isCheckingUpdate,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_check_app_update"),
      ) {
        Text(
          text = if (uiState.isCheckingUpdate) "Verificando..." else "Verificar Nova Build Agora",
          style = MaterialTheme.typography.labelLarge,
          color = UberColors.Black,
          maxLines = 1,
        )
      }

      if (uiState.availableAppUpdate != null) {
        Spacer(Modifier.height(8.dp))
        Button(
          onClick = { viewModel.downloadAndInstallUpdate() },
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_install_available_update"),
        ) {
          Text(
            text = "Baixar v${uiState.availableAppUpdate.versionName}",
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
          )
        }
      }

      if (uiState.isSuperAdmin) {
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = UberColors.Divider)
        Spacer(Modifier.height(12.dp))
        Text(
          text = "Publicar Nova Build para Clientes e Motoristas",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
        )
        Spacer(Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = versionCodeInput,
            onValueChange = { raw -> versionCodeInput = raw.filter { it.isDigit() } },
            label = { Text("Build (nº)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.9f).testTag("release_version_code_input"),
          )
          OutlinedTextField(
            value = versionNameInput,
            onValueChange = { versionNameInput = it },
            label = { Text("Versão (ex: 1.2)") },
            singleLine = true,
            modifier = Modifier.weight(1.1f).testTag("release_version_name_input"),
          )
        }
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
          value = gitRepoInput,
          onValueChange = { gitRepoInput = it },
          label = { Text("GitHub Repo (usuario/repo)") },
          placeholder = { Text("sb4fun88/ubertinho") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("release_git_repo_input"),
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
          value = apkUrlInput,
          onValueChange = { apkUrlInput = it },
          label = { Text("URL Direta do APK (opcional se usar GitHub Releases)") },
          placeholder = { Text("https://.../ubertinho.apk") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("release_apk_url_input"),
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
          value = notesInput,
          onValueChange = { notesInput = it },
          label = { Text("Novidades da versão") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("release_notes_input"),
        )
        Spacer(Modifier.height(8.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Baixar automaticamente ao abrir app",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.Black,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = autoDownloadEnabled,
            onCheckedChange = { autoDownloadEnabled = it },
          )
        }

        Spacer(Modifier.height(10.dp))
        Button(
          onClick = {
            viewModel.publishAppReleaseConfig(
              versionCode = versionCodeInput.toIntOrNull() ?: (BuildConfig.VERSION_CODE + 1),
              versionName = versionNameInput.ifBlank { "1.1" },
              apkUrl = apkUrlInput,
              gitRepo = gitRepoInput,
              releaseNotes = notesInput,
              autoUpdateEnabled = autoDownloadEnabled,
            )
          },
          enabled = !uiState.isSavingAppRelease,
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.UberBlue, contentColor = UberColors.White),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_publish_app_release"),
        ) {
          Text(
            text = if (uiState.isSavingAppRelease) "Publicando..." else "Publicar Nova Build",
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
          )
        }
      }
    }
  }
}
