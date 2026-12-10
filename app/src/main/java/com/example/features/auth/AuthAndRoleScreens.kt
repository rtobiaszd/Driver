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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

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
          imageVector = Icons.Filled.DirectionsCar,
          contentDescription = "Ubertinho",
          tint = UberColors.White,
          modifier = Modifier.size(32.dp),
        )
      }
      Spacer(Modifier.height(22.dp))
      Text(
        text = "Ubertinho",
        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
        color = UberColors.Black,
      )
      Spacer(Modifier.height(8.dp))
      Text(
        text = "Corridas diretas com seu motorista de confiança, sem taxas e com acompanhamento em tempo real.",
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
        text = "Cada motorista possui seu código exclusivo para seus clientes se conectarem.",
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.SecondaryText,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
fun RoleSelectionScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  onSignOutClick: () -> Unit,
) {
  var codeInput by remember(uiState.pendingDeepLinkCode) { mutableStateOf(uiState.pendingDeepLinkCode) }

  LaunchedEffect(Unit) {
    viewModel.refreshAvailableDrivers()
  }

  LazyColumn(
    modifier =
      Modifier
        .fillMaxSize()
        .background(UberColors.White)
        .statusBarsPadding()
        .navigationBarsPadding(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Como deseja usar o app?",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
          if (uiState.currentUserName.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Conectado como ${uiState.currentUserName}",
              style = MaterialTheme.typography.bodyMedium,
              color = UberColors.SecondaryText,
            )
          }
        }
        IconButton(
          onClick = onSignOutClick,
          modifier = Modifier.size(48.dp).testTag("role_sign_out_button"),
        ) {
          Icon(Icons.Filled.Logout, contentDescription = "Sair da conta", tint = UberColors.Black)
        }
      }
    }

    // Option 1: Passenger connecting to a specific driver
    item {
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("role_passenger_card"),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier.size(44.dp).clip(CircleShape).background(UberColors.Black),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Person, contentDescription = null, tint = UberColors.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Sou Passageiro",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Text(
                text = "Conectar ao app do seu motorista",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.SecondaryText,
              )
            }
          }

          Spacer(Modifier.height(14.dp))
          OutlinedTextField(
            value = codeInput,
            onValueChange = { codeInput = it.uppercase() },
            label = { Text("Código do Motorista (ex: UB12AB)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("driver_code_input"),
          )

          if (uiState.driverJoinError != null) {
            Spacer(Modifier.height(8.dp))
            Text(
              text = uiState.driverJoinError,
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.ErrorRed,
            )
          }

          Spacer(Modifier.height(12.dp))
          Button(
            onClick = { viewModel.linkPassengerToDriverByCode(codeInput) },
            enabled = !uiState.isLinkingDriver,
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("connect_driver_button"),
          ) {
            if (uiState.isLinkingDriver) {
              CircularProgressIndicator(color = UberColors.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
              Text("Conectar e Pedir Corrida", style = MaterialTheme.typography.titleMedium)
            }
          }

          if (uiState.availableDrivers.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(
              text = "Ou toque em um motorista ativo:",
              style = MaterialTheme.typography.labelLarge,
              color = UberColors.SecondaryText,
            )
            Spacer(Modifier.height(8.dp))
            uiState.availableDrivers.forEach { drv ->
              Surface(
                color = UberColors.White,
                shape = RoundedCornerShape(12.dp),
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { viewModel.bindClientToDriver(drv) }
                    .testTag("pick_driver_${drv.inviteCode}"),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = drv.name,
                      style = MaterialTheme.typography.titleMedium,
                      color = UberColors.Black,
                    )
                    Text(
                      text = "${drv.vehicleModel} · ${drv.plate}",
                      style = MaterialTheme.typography.bodySmall,
                      color = UberColors.SecondaryText,
                    )
                  }
                  Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(8.dp)) {
                    Text(
                      text = drv.inviteCode,
                      style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                      color = UberColors.Black,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // Option 2: Driver panel
    item {
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("role_driver_card"),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier.size(44.dp).clip(CircleShape).background(UberColors.Black),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = UberColors.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Sou Motorista",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Text(
                text = "Configurar seu perfil, receber pedidos em tempo real e gerar código para seus clientes",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.SecondaryText,
              )
            }
          }
          Spacer(Modifier.height(14.dp))
          OutlinedButton(
            onClick = { viewModel.chooseDriverMode() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("choose_driver_mode_button"),
          ) {
            Text("Entrar como Motorista", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
          }
        }
      }
    }
  }
}
