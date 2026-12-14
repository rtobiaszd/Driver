package com.example.features.driver

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.data.AppUpdater
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.components.PaymentIntermediaryNotice
import com.example.data.Routes
import com.example.model.LatLng
import com.example.model.UserRole
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverSettingsScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
  onSignOutClick: () -> Unit,
) {
  val activeDriver = uiState.selectedProduct.driver
  val myProfile = uiState.myDriverProfile
  var selectedSubTab by remember { mutableIntStateOf(0) }
  val maxTabIndex = if (uiState.isSuperAdmin) 2 else 1
  if (selectedSubTab > maxTabIndex) selectedSubTab = 0

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(UberColors.White)
        .padding(contentPadding),
  ) {
    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
      Text(
        text = "Configurações do Motorista",
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        color = UberColors.Black,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "Perfil do veículo, tarifa por km, atualizações e conta.",
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.SecondaryText,
      )
    }

    PrimaryTabRow(
      selectedTabIndex = selectedSubTab,
      containerColor = UberColors.White,
      contentColor = UberColors.Black,
    ) {
      Tab(
        selected = selectedSubTab == 0,
        onClick = { selectedSubTab = 0 },
        text = { Text("Perfil e Tarifa", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.testTag("driver_settings_tab_profile"),
      )
      Tab(
        selected = selectedSubTab == 1,
        onClick = { selectedSubTab = 1 },
        text = { Text("Atualizações", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.testTag("driver_settings_tab_updates"),
      )
      if (uiState.isSuperAdmin) {
        Tab(
          selected = selectedSubTab == 2,
          onClick = { selectedSubTab = 2 },
          text = { Text("Admin", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.testTag("driver_settings_tab_admin"),
        )
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      when (selectedSubTab) {
        0 -> {
          item {
            Surface(
              color = UberColors.SelectedRow,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(20.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Seu Perfil e Tarifa", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
                }
                Spacer(Modifier.height(10.dp))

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
                  label = { Text("Seu WhatsApp com DDD * (obrigatório)") },
                  placeholder = { Text("Ex: 41999990000") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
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
                    saveSuccessMsg = if (cleanPhone.length >= 10) {
                      "✓ Perfil e tarifa salvos! QR Code atualizado para seus clientes."
                    } else null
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
                Spacer(Modifier.height(12.dp))
                PaymentIntermediaryNotice(compact = true)
              }
            }
          }

          item {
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
        }

        1 -> {
          item {
            AutoUpdateSettingsCard(uiState = uiState, viewModel = viewModel)
          }
        }

        2 -> {
          if (uiState.isSuperAdmin) {
            item {
              Button(
                onClick = { viewModel.chooseSuperAdminMode() },
                colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("driver_settings_open_super_admin"),
              ) {
                Text("Abrir Painel Adm Geral (PIX, Lojas & Resumo)")
              }
            }
            item {
              SuperAdminAuthorizeDriversCard(uiState = uiState, viewModel = viewModel)
            }
            item {
              SuperAdminAuthorizeCommercesCard(uiState = uiState, viewModel = viewModel)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AutoUpdateSettingsCard(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  Surface(
    color = UberColors.SelectedRow,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text("Atualizações", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
          Text(
            text = "Versão atual: v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )
        }
      }

      if (uiState.updateStatusNotice != null) {
        Spacer(Modifier.height(10.dp))
        Surface(
          color = UberColors.UberBlue.copy(alpha = 0.08f),
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, UberColors.UberBlue.copy(alpha = 0.3f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = uiState.updateStatusNotice,
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.UberBlue,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      Spacer(Modifier.height(12.dp))
      if (uiState.availableAppUpdate != null) {
        Button(
          onClick = { viewModel.downloadAndInstallUpdate() },
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_install_available_update"),
        ) {
          Text(
            text = "Atualizar Agora (v${uiState.availableAppUpdate.versionName})",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
          )
        }
      } else {
        OutlinedButton(
          onClick = { viewModel.checkForAppUpdate(manual = true) },
          enabled = !uiState.isCheckingUpdate,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_check_app_update"),
        ) {
          Text(
            text = if (uiState.isCheckingUpdate) "Verificando..." else "Atualizar",
            style = MaterialTheme.typography.labelLarge,
            color = UberColors.Black,
            maxLines = 1,
          )
        }
      }

      if (uiState.isSuperAdmin) {
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = UberColors.Divider)
        Spacer(Modifier.height(14.dp))

        Button(
          onClick = { viewModel.publishNextAppRelease() },
          enabled = !uiState.isSavingAppRelease,
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("btn_publish_app_release"),
        ) {
          Text(
            text = if (uiState.isSavingAppRelease) "Publicando..." else "Publicar Nova Versão",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
          )
        }
      }
    }
  }
}
