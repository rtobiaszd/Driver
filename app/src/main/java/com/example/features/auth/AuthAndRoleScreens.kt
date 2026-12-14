package com.example.features.auth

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.components.PaymentIntermediaryNotice
import com.example.components.QrCodeScannerDialog
import com.example.data.Routes
import com.example.model.LatLng
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.util.Locale

@Composable
fun GoogleSignInScreen(
  isLoading: Boolean,
  errorMessage: String?,
  onSignInClick: () -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(UberColors.White)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp, vertical = 32.dp),
    verticalArrangement = Arrangement.SpaceBetween,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(UberColors.Black),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Person,
          contentDescription = "Mytinhos",
          tint = UberColors.White,
          modifier = Modifier.size(30.dp),
        )
      }
      Spacer(Modifier.height(22.dp))
      Text(
        text = "Mytinhos",
        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
        color = UberColors.Black,
      )
      Spacer(Modifier.height(8.dp))
      Text(
        text = "Peça comida, bebidas, produtos de lojas, reserve hotéis e pousadas ou chame corridas com seu motorista amigo em Matinhos.",
        style = MaterialTheme.typography.bodyLarge,
        color = UberColors.SecondaryText,
      )
    }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
      if (errorMessage != null) {
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
        ) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.ErrorRed,
            modifier = Modifier.padding(14.dp),
          )
        }
      }

      Button(
        onClick = onSignInClick,
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("google_sign_in_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(color = UberColors.White, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
        } else {
          Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(22.dp))
          Spacer(Modifier.width(10.dp))
          Text("Entrar com Google", style = MaterialTheme.typography.titleMedium)
        }
      }

      Spacer(Modifier.height(12.dp))
      Text(
        text = "Motoristas e lojistas liberados acessam seus painéis diretamente após entrar com o Google.",
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.SecondaryText,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(14.dp))
      PaymentIntermediaryNotice(compact = true)
    }
  }
}

@Composable
fun MandatoryPhoneRegistrationScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  onSignOutClick: () -> Unit,
) {
  val prefillPhone = remember(
    uiState.rider.phone,
    uiState.authorizedDriverRecord?.phone,
    uiState.authorizedCommerceRecord?.phone,
  ) {
    uiState.rider.phone.ifBlank {
      uiState.authorizedDriverRecord?.phone?.ifBlank { uiState.authorizedCommerceRecord?.phone }
        ?: uiState.authorizedCommerceRecord?.phone.orEmpty()
    }
  }
  val prefillName = remember(uiState.rider.name, uiState.currentUserName) {
    uiState.currentUserName.ifBlank { uiState.rider.name.takeIf { it != "Cliente" && it != "Passageiro" } ?: "" }
  }
  var nameInput by remember(prefillName) { mutableStateOf(prefillName) }
  var phoneInput by remember(prefillPhone) { mutableStateOf(prefillPhone) }

  LazyColumn(
    modifier =
      Modifier
        .fillMaxSize()
        .background(UberColors.White)
        .statusBarsPadding()
        .navigationBarsPadding(),
    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(UberColors.Black),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.Person, contentDescription = "Mytinhos", tint = UberColors.White, modifier = Modifier.size(28.dp))
        }
        IconButton(
          onClick = onSignOutClick,
          modifier = Modifier.size(48.dp).testTag("mandatory_phone_sign_out_icon"),
        ) {
          Icon(Icons.Filled.Logout, contentDescription = "Sair da Conta Google", tint = UberColors.Black)
        }
      }

      Spacer(Modifier.height(18.dp))
      Text(
        text = "Cadastro Obrigatório",
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        color = UberColors.Black,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = "Para usar o Mytinhos como cliente, motorista ou lojista, é obrigatório cadastrar seu telefone/WhatsApp com DDD para contato direto.",
        style = MaterialTheme.typography.bodyMedium,
        color = UberColors.SecondaryText,
      )

      if (uiState.currentUserEmail.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(10.dp)) {
          Text(
            text = "Conta Google: ${uiState.currentUserEmail}",
            style = MaterialTheme.typography.labelMedium,
            color = UberColors.Black,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }

      Spacer(Modifier.height(16.dp))
      OutlinedTextField(
        value = nameInput,
        onValueChange = { nameInput = it },
        label = { Text("Seu Nome Completo *") },
        placeholder = { Text("Ex: João Silva") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("mandatory_client_name_input"),
      )

      Spacer(Modifier.height(10.dp))
      OutlinedTextField(
        value = phoneInput,
        onValueChange = { phoneInput = it.filter { ch -> ch.isDigit() || ch == ' ' || ch == '-' || ch == '(' || ch == ')' || ch == '+' } },
        label = { Text("Telefone / WhatsApp com DDD * (obrigatório)") },
        placeholder = { Text("Ex: 41999990000") },
        supportingText = { Text("Informe DDD + número (mín. 10 dígitos)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("mandatory_client_phone_input"),
      )

      if (uiState.clientPhoneNotice != null) {
        Spacer(Modifier.height(8.dp))
        Surface(
          color = UberColors.ErrorRed.copy(alpha = 0.10f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = uiState.clientPhoneNotice,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = UberColors.ErrorRed,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Spacer(Modifier.height(14.dp))
      PaymentIntermediaryNotice(compact = false)

      Spacer(Modifier.height(18.dp))
      Button(
        onClick = { viewModel.saveClientPhoneRegistration(nameInput, phoneInput) },
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("mandatory_client_phone_save_button"),
      ) {
        Text("Confirmar Telefone e Entrar", style = MaterialTheme.typography.titleMedium)
      }

      Spacer(Modifier.height(10.dp))
      OutlinedButton(
        onClick = onSignOutClick,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mandatory_phone_sign_out_button"),
      ) {
        Text("Trocar Conta Google", color = UberColors.Black)
      }
    }
  }
}

@Composable
fun ClientFriendGateScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  onSignOutClick: () -> Unit,
) {
  val context = LocalContext.current
  var codeInput by remember(uiState.pendingDeepLinkCode) { mutableStateOf(uiState.pendingDeepLinkCode) }
  var showQrScanner by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    viewModel.refreshAvailableDrivers()
    viewModel.fetchDeviceLocation(context)
  }

  val sortedNearbyDrivers = remember(uiState.availableDrivers, uiState.userCurrentCoordinate) {
    uiState.availableDrivers.sortedBy { drv ->
      Routes.distanceKm(uiState.userCurrentCoordinate, LatLng(drv.lat, drv.lon))
    }
  }

  LazyColumn(
    modifier =
      Modifier
        .fillMaxSize()
        .background(UberColors.White)
        .statusBarsPadding()
        .navigationBarsPadding(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Adicione 1 Motorista Amigo",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
          if (uiState.currentUserName.isNotBlank()) {
            Text(
              text = "Cliente: ${uiState.currentUserName}",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
            )
          }
        }
        IconButton(
          onClick = onSignOutClick,
          modifier = Modifier.size(48.dp).testTag("gate_sign_out_button"),
        ) {
          Icon(Icons.Filled.Logout, contentDescription = "Sair da conta", tint = UberColors.Black)
        }
      }

      if (uiState.isAuthorizedDriver) {
        Spacer(Modifier.height(10.dp))
        Surface(
          color = UberColors.Black,
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { viewModel.chooseDriverMode() }
              .testTag("authorized_switch_to_driver_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = UberColors.White)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Abrir Painel do Motorista",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = UberColors.White,
              )
              Text(
                text = "Seu e-mail está autorizado como motorista",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.White.copy(alpha = 0.78f),
              )
            }
          }
        }
      }

      if (uiState.firebaseSyncError != null) {
        Spacer(Modifier.height(10.dp))
        Surface(
          color = UberColors.ErrorRed.copy(alpha = 0.12f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = uiState.firebaseSyncError,
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.ErrorRed,
              modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { viewModel.clearFirebaseError() }, modifier = Modifier.size(36.dp)) {
              Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = UberColors.ErrorRed, modifier = Modifier.size(16.dp))
            }
          }
        }
      }
    }

    // Card 1: QR Scanner + Code Validation
    item {
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text(
            text = "Conecte-se pelo QR Code ou Código",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Clientes só podem chamar corridas para motoristas amigos aceitos.",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )
          Spacer(Modifier.height(14.dp))

          Button(
            onClick = { showQrScanner = true },
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("scan_driver_qr_button"),
          ) {
            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text("Escanear QR Code do Motorista", style = MaterialTheme.typography.titleMedium)
          }

          Spacer(Modifier.height(14.dp))
          OutlinedTextField(
            value = codeInput,
            onValueChange = { codeInput = it.uppercase() },
            label = { Text("Ou digite o código do motorista (ex: UB12AB)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("driver_code_input"),
          )

          if (uiState.driverJoinError != null) {
            Spacer(Modifier.height(8.dp))
            Text(uiState.driverJoinError, style = MaterialTheme.typography.bodySmall, color = UberColors.ErrorRed)
          }
          if (uiState.friendRequestNotice != null) {
            Spacer(Modifier.height(8.dp))
            Surface(color = UberColors.UberBlue.copy(alpha = 0.12f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
              Text(
                text = uiState.friendRequestNotice,
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.Black,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          Spacer(Modifier.height(10.dp))
          OutlinedButton(
            onClick = { viewModel.validateDriverCodeOrQr(codeInput, fromQr = false) },
            enabled = !uiState.isLinkingDriver,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("validate_driver_code_button"),
          ) {
            if (uiState.isLinkingDriver) {
              CircularProgressIndicator(color = UberColors.Black, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
              Text("Validar Código", style = MaterialTheme.typography.titleMedium, color = UberColors.Black, maxLines = 1)
            }
          }

          val validated = uiState.validatedDriverForCode
          if (validated != null) {
            val validatedRateStr = String.format(Locale("pt", "BR"), "%.2f", validated.pricePerKm)
            Spacer(Modifier.height(12.dp))
            Surface(color = UberColors.White, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(20.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Motorista validado: ${validated.name}", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
                }
                Text(
                  text = "${validated.vehicleModel} · Placa ${validated.plate} · R$ $validatedRateStr/km",
                  style = MaterialTheme.typography.bodySmall,
                  color = UberColors.SecondaryText,
                )
                Spacer(Modifier.height(10.dp))
                Button(
                  onClick = { viewModel.sendFriendRequest(validated, addedVia = uiState.validatedAddedVia) },
                  colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                  modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("confirm_add_friend_button"),
                ) {
                  Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Adicionar como Amigo", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }
        }
      }
    }

    // Pending Friendships waiting for Driver Approval
    if (uiState.pendingDriverFriends.isNotEmpty()) {
      item {
        Text(
          text = "Aguardando motorista aceitar",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
        )
      }
      items(uiState.pendingDriverFriends, key = { it.friendshipId }) { pending ->
        Surface(
          color = UberColors.UberBlue.copy(alpha = 0.1f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.HourglassTop, contentDescription = null, tint = UberColors.UberBlue)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(pending.driverName, style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
              Text("${pending.driverVehicle} · Pedido enviado", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
            }
            Text("Pendente", style = MaterialTheme.typography.labelMedium, color = UberColors.UberBlue)
          }
        }
      }
    }

    // Nearby Drivers list (when client has no friends and no code)
    item {
      Spacer(Modifier.height(4.dp))
      Text(
        text = "Motoristas Próximos (adicione como amigo)",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = UberColors.Black,
      )
      Text(
        text = "Sem amigos ou sem código? Envie um pedido para um motorista próximo antes da corrida.",
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.SecondaryText,
      )
    }

    if (sortedNearbyDrivers.isEmpty()) {
      item {
        Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "Nenhum motorista ativo encontrado na região no momento.",
            style = MaterialTheme.typography.bodyMedium,
            color = UberColors.SecondaryText,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(sortedNearbyDrivers, key = { it.driverId }) { drv ->
        val distKm = Routes.distanceKm(uiState.userCurrentCoordinate, LatLng(drv.lat, drv.lon))
        val distLabel = String.format(Locale("pt", "BR"), "%.1f km", distKm)
        val rateLabel = String.format(Locale("pt", "BR"), "%.2f", drv.pricePerKm)
        val existingFriendship = uiState.passengerFriendships.firstOrNull { it.driverId == drv.driverId }

        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("nearby_driver_${drv.driverId}"),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(drv.name, style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
              Text(
                text = "${drv.vehicleModel} · ${drv.plate} · $distLabel · R$ $rateLabel/km",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.SecondaryText,
              )
            }
            Spacer(Modifier.width(10.dp))
            when (existingFriendship?.status) {
              "pending" -> {
                Surface(color = UberColors.White, shape = RoundedCornerShape(10.dp)) {
                  Text(
                    text = "Aguardando",
                    style = MaterialTheme.typography.labelMedium,
                    color = UberColors.UberBlue,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  )
                }
              }
              "accepted" -> {
                Surface(color = UberColors.EcoGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp)) {
                  Text(
                    text = "Amigo ✓",
                    style = MaterialTheme.typography.labelMedium,
                    color = UberColors.EcoGreen,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  )
                }
              }
              else -> {
                Button(
                  onClick = { viewModel.sendFriendRequest(drv, addedVia = "nearby") },
                  colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("add_nearby_friend_${drv.driverId}"),
                ) {
                  Text(
                    text = if (existingFriendship?.status == "rejected") "Reenviar" else "Adicionar",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
        HorizontalDivider(color = UberColors.Divider)
      }
    }
  }

  if (showQrScanner) {
    QrCodeScannerDialog(
      onCodeScanned = { code ->
        showQrScanner = false
        codeInput = code
        viewModel.validateDriverCodeOrQr(code, fromQr = true)
      },
      onDismiss = { showQrScanner = false },
    )
  }
}
