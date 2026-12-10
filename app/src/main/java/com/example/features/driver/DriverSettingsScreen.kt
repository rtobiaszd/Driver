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
              SuperAdminAuthorizeDriversCard(uiState = uiState, viewModel = viewModel)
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
  val config = uiState.appReleaseConfig
  var showAdvancedOptions by remember { mutableStateOf(false) }

  val defaultNextCode = maxOf(BuildConfig.VERSION_CODE + 1, (config?.versionCode ?: BuildConfig.VERSION_CODE) + 1)
  var versionCodeInput by remember(config?.versionCode) {
    mutableStateOf(defaultNextCode.toString())
  }
  var versionNameInput by remember(config?.versionName) {
    mutableStateOf(config?.versionName?.ifBlank { "1.$defaultNextCode" } ?: "1.$defaultNextCode")
  }
  var gitRepoInput by remember(config?.gitRepo) {
    mutableStateOf(config?.gitRepo?.ifBlank { AppUpdater.DEFAULT_GIT_REPO } ?: AppUpdater.DEFAULT_GIT_REPO)
  }
  var apkUrlInput by remember(config?.apkUrl) {
    mutableStateOf(config?.apkUrl?.ifBlank { AppUpdater.DEFAULT_APK_RAW_URL } ?: AppUpdater.DEFAULT_APK_RAW_URL)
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
        Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text("Atualizações do Aplicativo", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
          Text(
            text = "Versão instalada: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )
        }
      }

      Spacer(Modifier.height(8.dp))
      Surface(
        color = UberColors.White,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, UberColors.Divider),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text("Canal oficial: GitHub", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
          Text(AppUpdater.DEFAULT_GITHUB_REPO_URL, style = MaterialTheme.typography.bodySmall, color = UberColors.UberBlue)
          Text("Arquivo: ${AppUpdater.DEFAULT_APK_FILENAME} (main)", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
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
      OutlinedButton(
        onClick = { viewModel.checkForAppUpdate(manual = true) },
        enabled = !uiState.isCheckingUpdate,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_check_app_update"),
      ) {
        Text(
          text = if (uiState.isCheckingUpdate) "Verificando..." else "Verificar Atualizações Agora",
          style = MaterialTheme.typography.labelLarge,
          color = UberColors.Black,
          maxLines = 1,
        )
      }

      if (uiState.availableAppUpdate != null) {
        Spacer(Modifier.height(10.dp))
        Surface(
          color = UberColors.EcoGreen.copy(alpha = 0.12f),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, UberColors.EcoGreen.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "✓ Nova versão v${uiState.availableAppUpdate.versionName} pronta para download!",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = UberColors.Black,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = uiState.availableAppUpdate.releaseNotes,
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
            )
            Spacer(Modifier.height(8.dp))
            Button(
              onClick = { viewModel.downloadAndInstallUpdate() },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
              shape = RoundedCornerShape(8.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_install_available_update"),
            ) {
              Text(
                text = "Baixar e Instalar v${uiState.availableAppUpdate.versionName}",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
              )
            }
          }
        }
      }

      if (uiState.isSuperAdmin) {
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = UberColors.Divider)
        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = "Administrador Master (sb4fun88@gmail.com)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
        }
        Spacer(Modifier.height(6.dp))
        Text(
          text = "Publicação Direta: sem necessidade de configurar repo ou links. O app já está integrado ao repositório https://github.com/rtobiaszd/Driver.",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )

        Spacer(Modifier.height(10.dp))
        Surface(
          color = UberColors.White,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, UberColors.Divider),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Versão publicada na nuvem: v${config?.versionName ?: BuildConfig.VERSION_NAME} (build ${config?.versionCode ?: BuildConfig.VERSION_CODE})",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = UberColors.Black,
            )
            Text(
              text = "Próxima versão a ser enviada: v1.$defaultNextCode (build $defaultNextCode)",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.UberBlue,
            )
            Text(
              text = "Destino do download: ubertinho-motorista-cliente.apk (branch main)",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
            )
          }
        }

        Spacer(Modifier.height(12.dp))
        Button(
          onClick = {
            if (showAdvancedOptions) {
              viewModel.publishAppReleaseConfig(
                versionCode = versionCodeInput.toIntOrNull() ?: defaultNextCode,
                versionName = versionNameInput.ifBlank { "1.$defaultNextCode" },
                apkUrl = apkUrlInput.ifBlank { AppUpdater.DEFAULT_APK_RAW_URL },
                gitRepo = gitRepoInput.ifBlank { AppUpdater.DEFAULT_GIT_REPO },
                releaseNotes = notesInput.ifBlank { "Nova versão atualizada disponível no GitHub (rtobiaszd/Driver)." },
                autoUpdateEnabled = autoDownloadEnabled,
              )
            } else {
              viewModel.publishNextAppRelease()
            }
          },
          enabled = !uiState.isSavingAppRelease,
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("btn_publish_app_release"),
        ) {
          Text(
            text = if (uiState.isSavingAppRelease) "Publicando na Nuvem..." else "Publicar Nova Versão para Todos",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
          )
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Ao clicar, todos os motoristas e clientes recebem o aviso da nova versão para atualizar.",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )

        Spacer(Modifier.height(6.dp))
        TextButton(
          onClick = { showAdvancedOptions = !showAdvancedOptions },
          contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
        ) {
          Text(
            text = if (showAdvancedOptions) "▲ Ocultar configurações manuais" else "▼ Configurações manuais (opcional)",
            style = MaterialTheme.typography.labelSmall,
            color = UberColors.UberBlue,
          )
        }

        if (showAdvancedOptions) {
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
              label = { Text("Versão") },
              singleLine = true,
              modifier = Modifier.weight(1.1f).testTag("release_version_name_input"),
            )
          }
          Spacer(Modifier.height(8.dp))

          OutlinedTextField(
            value = gitRepoInput,
            onValueChange = { gitRepoInput = it },
            label = { Text("GitHub Repo") },
            placeholder = { Text(AppUpdater.DEFAULT_GIT_REPO) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("release_git_repo_input"),
          )
          Spacer(Modifier.height(8.dp))

          OutlinedTextField(
            value = apkUrlInput,
            onValueChange = { apkUrlInput = it },
            label = { Text("URL Direta do APK") },
            placeholder = { Text(AppUpdater.DEFAULT_APK_RAW_URL) },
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
        }
      }
    }
  }
}
