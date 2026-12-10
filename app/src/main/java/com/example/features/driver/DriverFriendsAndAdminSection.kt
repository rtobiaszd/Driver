package com.example.features.driver

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.components.QrCodeImage
import com.example.firebase.FirestoreFriendship
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

@Composable
fun DriverQrCodeDialog(
  driverName: String,
  inviteCode: String,
  onDismiss: () -> Unit,
) {
  val payload = if (inviteCode.isNotBlank()) "ubertinho://driver/$inviteCode" else ""
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      color = UberColors.White,
      shape = RoundedCornerShape(22.dp),
      shadowElevation = 12.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "QR Code do Motorista",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "O cliente escaneia para pedir amizade com $driverName",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )
        Spacer(Modifier.height(16.dp))
        if (payload.isNotEmpty()) {
          Surface(
            color = UberColors.White,
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 2.dp,
          ) {
            QrCodeImage(
              content = payload,
              sizePx = 560,
              modifier = Modifier.size(220.dp).padding(10.dp),
            )
          }
          Spacer(Modifier.height(12.dp))
          Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(10.dp)) {
            Text(
              text = "Código: $inviteCode",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = UberColors.Black,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
          }
        } else {
          Text(
            text = "Salve seu perfil em Configurações para gerar seu QR Code.",
            style = MaterialTheme.typography.bodyMedium,
            color = UberColors.ErrorRed,
          )
        }
        Spacer(Modifier.height(18.dp))
        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("driver_qr_dialog_close"),
        ) {
          Text("Fechar", style = MaterialTheme.typography.titleMedium)
        }
      }
    }
  }
}

@Composable
fun DriverFriendRequestsBanner(
  pendingRequests: List<FirestoreFriendship>,
  onAccept: (FirestoreFriendship) -> Unit,
  onReject: (FirestoreFriendship) -> Unit,
) {
  val first = pendingRequests.firstOrNull() ?: return
  val viaLabel = when (first.addedVia) {
    "qrcode" -> "via QR Code"
    "nearby" -> "Motorista próximo"
    else -> "via Código"
  }
  Surface(
    color = UberColors.UberBlue.copy(alpha = 0.12f),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth().testTag("driver_pending_friend_banner"),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Novo pedido de amizade (${pendingRequests.size})",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
          Text(
            text = "${first.passengerName} ($viaLabel)",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )
        }
      }
      Spacer(Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { onReject(first) },
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("driver_reject_friend_button"),
        ) {
          Icon(Icons.Filled.Close, contentDescription = null, tint = UberColors.ErrorRed, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Recusar", style = MaterialTheme.typography.labelLarge, color = UberColors.ErrorRed)
        }
        Button(
          onClick = { onAccept(first) },
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1.3f).height(48.dp).testTag("driver_accept_friend_button"),
        ) {
          Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Aceitar Amigo", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
fun DriverClientsFriendsCard(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val pending = uiState.incomingFriendRequestsForDriver
  val accepted = uiState.acceptedClientsForDriver

  Surface(
    color = UberColors.SelectedRow,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().testTag("driver_friends_management_card"),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Group, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          text = "Clientes Amigos (${accepted.size})",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
        )
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = "Clientes só conseguem pedir corrida depois que você aceitar o pedido de amizade.",
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.SecondaryText,
      )

      if (pending.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        Text("Solicitações pendentes", style = MaterialTheme.typography.labelLarge, color = UberColors.UberBlue)
        Spacer(Modifier.height(6.dp))
        pending.forEach { req ->
          Surface(
            color = UberColors.White,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(req.passengerName, style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
              if (req.passengerEmail.isNotBlank()) {
                Text(req.passengerEmail, style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
              }
              Spacer(Modifier.height(8.dp))
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = { viewModel.rejectFriendRequest(req) },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.weight(1f).height(48.dp),
                ) {
                  Text("Recusar", color = UberColors.ErrorRed)
                }
                Button(
                  onClick = { viewModel.acceptFriendRequest(req) },
                  colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.weight(1.3f).height(48.dp),
                ) {
                  Text("Aceitar Amigo")
                }
              }
            }
          }
        }
      }

      if (accepted.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        accepted.forEach { friend ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier.size(34.dp).clip(CircleShape).background(UberColors.Black),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = friend.passengerName.firstOrNull()?.uppercase() ?: "C",
                style = MaterialTheme.typography.labelLarge,
                color = UberColors.White,
              )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(friend.passengerName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = UberColors.Black)
              Text(friend.passengerEmail.ifBlank { "Cliente amigo ativo" }, style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
            }
            Text("Amigo", style = MaterialTheme.typography.labelMedium, color = UberColors.EcoGreen)
          }
          HorizontalDivider(color = UberColors.Divider)
        }
      } else if (pending.isEmpty()) {
        Spacer(Modifier.height(10.dp))
        Text(
          text = "Nenhum cliente amigo ainda. Mostre seu QR Code acima para um cliente.",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )
      }
    }
  }
}

@Composable
fun SuperAdminAuthorizeDriversCard(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  if (!uiState.isSuperAdmin) return

  var driverEmailInput by remember { mutableStateOf("") }
  var driverPhoneInput by remember { mutableStateOf("") }

  Surface(
    color = UberColors.SelectedRow,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().testTag("super_admin_authorize_card"),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          text = "Admin: Autorizar Novo Motorista",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
        )
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = "Por padrão todos entram como Cliente. Adicione o e-mail Google e WhatsApp para liberar o painel de motorista.",
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.SecondaryText,
      )
      Spacer(Modifier.height(12.dp))

      OutlinedTextField(
        value = driverEmailInput,
        onValueChange = { driverEmailInput = it },
        label = { Text("E-mail Google do motorista") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("admin_driver_email_input"),
      )
      Spacer(Modifier.height(8.dp))
      OutlinedTextField(
        value = driverPhoneInput,
        onValueChange = { driverPhoneInput = it },
        label = { Text("Telefone / WhatsApp com DDD") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("admin_driver_phone_input"),
      )

      if (uiState.adminAuthNotice != null) {
        Spacer(Modifier.height(8.dp))
        Text(
          text = uiState.adminAuthNotice,
          style = MaterialTheme.typography.bodySmall,
          color = if (uiState.adminAuthNotice.startsWith("✓")) UberColors.EcoGreen else UberColors.ErrorRed,
        )
      }

      Spacer(Modifier.height(12.dp))
      Button(
        onClick = {
          viewModel.authorizeDriverByAdmin(driverEmailInput, driverPhoneInput)
          if (driverEmailInput.contains("@") && driverPhoneInput.filter { it.isDigit() }.length >= 8) {
            driverEmailInput = ""
            driverPhoneInput = ""
          }
        },
        enabled = !uiState.isSavingAuthorizedDriver,
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.UberBlue, contentColor = UberColors.White),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_authorize_driver_button"),
      ) {
        Text(
          if (uiState.isSavingAuthorizedDriver) "Autorizando..." else "Autorizar Motorista",
          style = MaterialTheme.typography.labelLarge,
        )
      }

      if (uiState.authorizedDriversList.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        Text(
          text = "Motoristas Autorizados (${uiState.authorizedDriversList.size})",
          style = MaterialTheme.typography.labelLarge,
          color = UberColors.Black,
        )
        Spacer(Modifier.height(6.dp))
        uiState.authorizedDriversList.forEach { authDriver ->
          Surface(
            color = UberColors.White,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(authDriver.email, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = UberColors.Black)
                Text("Tel: ${authDriver.phone}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
              }
              IconButton(
                onClick = { viewModel.removeAuthorizedDriverByAdmin(authDriver.email) },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remover autorização", tint = UberColors.ErrorRed)
              }
            }
          }
        }
      }
    }
  }
}
