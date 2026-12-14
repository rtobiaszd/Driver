package com.example.features.driver

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Wifi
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.components.QrCodeImage
import com.example.data.LocalApkHttpServer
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
  val payload = if (inviteCode.isNotBlank()) "mytinhos://driver/$inviteCode" else ""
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
          textAlign = TextAlign.Center,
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
            textAlign = TextAlign.Center,
          )
        }
        Spacer(Modifier.height(18.dp))
        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("driver_qr_dialog_close"),
        ) {
          Text("Fechar", style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
      }
    }
  }
}

@Composable
fun DriverApkDownloadQrDialog(
  driverName: String,
  inviteCode: String,
  customApkUrl: String,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var localUrl by remember { mutableStateOf<String?>(null) }
  var useWebLink by remember(customApkUrl) { mutableStateOf(false) }
  var copied by remember { mutableStateOf(false) }

  DisposableEffect(context) {
    val server = LocalApkHttpServer(context.applicationContext)
    localUrl = server.start()
    onDispose {
      server.stop()
    }
  }

  val hasCustomWeb = customApkUrl.trim().startsWith("http", ignoreCase = true)
  val activeUrl = when {
    useWebLink && hasCustomWeb -> customApkUrl.trim()
    !localUrl.isNullOrBlank() -> localUrl!!
    hasCustomWeb -> customApkUrl.trim()
    else -> ""
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      color = UberColors.White,
      shape = RoundedCornerShape(22.dp),
      shadowElevation = 12.dp,
      modifier = Modifier.fillMaxWidth().testTag("driver_apk_download_qr_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Download, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(22.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = "QR Code para Baixar APK",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
        }
        Spacer(Modifier.height(6.dp))
        Text(
          text = "O passageiro aponta a câmera do celular para baixar o Mytinhos.",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
          textAlign = TextAlign.Center,
        )

        if (!localUrl.isNullOrBlank() && hasCustomWeb) {
          Spacer(Modifier.height(12.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              color = if (!useWebLink) UberColors.Black else UberColors.SelectedRow,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable {
                useWebLink = false
                copied = false
              },
            ) {
              Text(
                text = "Wi-Fi Direto",
                style = MaterialTheme.typography.labelLarge,
                color = if (!useWebLink) UberColors.White else UberColors.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 10.dp),
              )
            }
            Surface(
              color = if (useWebLink) UberColors.Black else UberColors.SelectedRow,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable {
                useWebLink = true
                copied = false
              },
            ) {
              Text(
                text = "Link Web",
                style = MaterialTheme.typography.labelLarge,
                color = if (useWebLink) UberColors.White else UberColors.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 10.dp),
              )
            }
          }
        }

        Spacer(Modifier.height(14.dp))
        if (activeUrl.isNotEmpty()) {
          Surface(
            color = UberColors.White,
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 2.dp,
          ) {
            QrCodeImage(
              content = activeUrl,
              sizePx = 560,
              modifier = Modifier.size(210.dp).padding(10.dp).testTag("apk_download_qr_image"),
            )
          }
          Spacer(Modifier.height(10.dp))
          Surface(
            color = UberColors.SelectedRow,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .clickable {
                clipboard.setText(AnnotatedString(activeUrl))
                copied = true
              },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (useWebLink) Icons.Filled.Download else Icons.Filled.Wifi,
                contentDescription = null,
                tint = UberColors.UberBlue,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = if (copied) "Link copiado!" else activeUrl,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = UberColors.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Spacer(Modifier.width(6.dp))
              Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar URL", tint = UberColors.UberBlue, modifier = Modifier.size(16.dp))
            }
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text =
              if (!useWebLink && localUrl == activeUrl)
                "Mantenha ambos celulares no mesmo Wi-Fi ou no Roteador deste celular enquanto o cliente baixa."
              else
                "Link web ativo! Qualquer cliente com internet pode baixar.",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
            textAlign = TextAlign.Center,
          )
        } else {
          Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(Icons.Filled.Wifi, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(28.dp))
              Spacer(Modifier.height(8.dp))
              Text(
                text = "Conecte-se a um Wi-Fi ou ative o Roteador Wi-Fi do celular para servir o APK direto, ou cole um link web em Configurações.",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.Black,
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        if (inviteCode.isNotBlank()) {
          Spacer(Modifier.height(8.dp))
          Text(
            text = "Após instalar, o cliente adiciona $driverName com o código $inviteCode",
            style = MaterialTheme.typography.labelMedium,
            color = UberColors.UberBlue,
            textAlign = TextAlign.Center,
          )
        }

        Spacer(Modifier.height(16.dp))
        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("apk_qr_dialog_close"),
        ) {
          Text("Fechar", style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
      }
    }
  }
}

@Composable
fun DriverFriendRequestsBanner(
  pendingRequests: List<FirestoreFriendship>,
  busyFriendshipIds: Set<String> = emptySet(),
  onAccept: (FirestoreFriendship) -> Unit,
  onReject: (FirestoreFriendship) -> Unit,
) {
  val first = pendingRequests.firstOrNull() ?: return
  val reqId = first.id.ifBlank { first.friendshipId }.ifBlank { "${first.driverId}_${first.passengerId}" }
  val isBusy = busyFriendshipIds.contains(reqId)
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
          enabled = !isBusy,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("driver_reject_friend_button"),
        ) {
          Icon(Icons.Filled.Close, contentDescription = null, tint = UberColors.ErrorRed, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(
            text = "Recusar",
            style = MaterialTheme.typography.labelLarge,
            color = UberColors.ErrorRed,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Button(
          onClick = { onAccept(first) },
          enabled = !isBusy,
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("driver_accept_friend_button"),
        ) {
          if (isBusy) {
            CircularProgressIndicator(color = UberColors.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          } else {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
              text = "Aceitar",
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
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
          val reqId = req.id.ifBlank { req.friendshipId }.ifBlank { "${req.driverId}_${req.passengerId}" }
          val isBusy = uiState.busyFriendshipIds.contains(reqId)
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
                  enabled = !isBusy,
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                  Text("Recusar", color = UberColors.ErrorRed, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                  onClick = { viewModel.acceptFriendRequest(req) },
                  enabled = !isBusy,
                  colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                  modifier = Modifier.weight(1.3f).heightIn(min = 48.dp),
                ) {
                  if (isBusy) {
                    CircularProgressIndicator(color = UberColors.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                  } else {
                    Text("Aceitar Amigo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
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

  val context = LocalContext.current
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
          text = "Admin: Conferir PIX e Liberar Motoristas",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
        )
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = "Chave PIX: r.tobias@hotmail.com.br (Raul Tobias)\nConfira o PIX de R$ 50 no seu extrato bancário e libere os 30 dias de acesso de cada motorista.",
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
        label = { Text("Telefone / WhatsApp com DDD * (obrigatório)") },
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
          if (driverEmailInput.contains("@") && driverPhoneInput.filter { it.isDigit() }.length >= 10) {
            driverEmailInput = ""
            driverPhoneInput = ""
          }
        },
        enabled = !uiState.isSavingAuthorizedDriver,
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_authorize_driver_button"),
      ) {
        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          if (uiState.isSavingAuthorizedDriver) "Autorizando..." else "Confirmar PIX e Liberar 30 Dias",
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
        )
      }

      if (uiState.authorizedDriversList.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        Text(
          text = "Motoristas Liberados no Sistema (${uiState.authorizedDriversList.size})",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
        )
        Spacer(Modifier.height(6.dp))
        uiState.authorizedDriversList.forEach { authDriver ->
          Surface(
            color = UberColors.White,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(authDriver.email, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = UberColors.Black)
                  Text("WhatsApp: ${authDriver.phone}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
                }
                Surface(
                  color = UberColors.EcoGreen.copy(alpha = 0.12f),
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = "Ativo · 30 dias",
                    color = UberColors.EcoGreen,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (authDriver.phone.isNotBlank()) {
                  OutlinedButton(
                    onClick = {
                      val text = "Olá! Seu PIX de R$ 50 para o plano de motorista Mytinhos foi conferido com sucesso e seus 30 dias de acesso foram liberados!"
                      val encoded = java.net.URLEncoder.encode(text, "UTF-8")
                      val url = "https://api.whatsapp.com/send?phone=${authDriver.phone}&text=$encoded"
                      try {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                      } catch (_: Exception) {}
                    },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 36.dp),
                  ) {
                    Text("WhatsApp", style = MaterialTheme.typography.labelSmall, color = UberColors.Black)
                  }
                  Spacer(Modifier.width(6.dp))
                }
                OutlinedButton(
                  onClick = { viewModel.authorizeDriverByAdmin(authDriver.email, authDriver.phone) },
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 36.dp),
                ) {
                  Text("Renovar +30d", style = MaterialTheme.typography.labelSmall, color = UberColors.EcoGreen)
                }
                Spacer(Modifier.width(6.dp))
                IconButton(
                  onClick = { viewModel.removeAuthorizedDriverByAdmin(authDriver.email) },
                  modifier = Modifier.size(36.dp),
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
}

@Composable
fun SuperAdminAuthorizeCommercesCard(
  uiState: UberUiState,
  viewModel: UberViewModel,
  onQuickPublishMerchant: ((String, String) -> Unit)? = null,
) {
  if (!uiState.isSuperAdmin) return

  val context = LocalContext.current
  var commerceEmailInput by remember { mutableStateOf("") }
  var commercePhoneInput by remember { mutableStateOf("") }
  var commerceStoreNameInput by remember { mutableStateOf("") }
  var commerceCategoryInput by remember { mutableStateOf("food") }
  var commerceNeighborhoodInput by remember { mutableStateOf("Matinhos") }

  Surface(
    color = UberColors.SelectedRow,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().testTag("super_admin_authorize_commerces_card"),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          text = "Admin: Conferir PIX e Liberar Lojistas",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
        )
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = "Chave PIX: r.tobias@hotmail.com.br (Raul Tobias)\nConfira o PIX de R$ 50,00 no banco e libere os 30 dias de painel. Informe o nome da loja abaixo se quiser que ela já apareça aos clientes na hora!",
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.SecondaryText,
      )
      Spacer(Modifier.height(12.dp))

      OutlinedTextField(
        value = commerceEmailInput,
        onValueChange = { commerceEmailInput = it },
        label = { Text("E-mail Google do lojista / hotel") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("admin_commerce_email_input"),
      )
      Spacer(Modifier.height(8.dp))
      OutlinedTextField(
        value = commercePhoneInput,
        onValueChange = { commercePhoneInput = it },
        label = { Text("Telefone / WhatsApp com DDD * (obrigatório)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("admin_commerce_phone_input"),
      )
      Spacer(Modifier.height(8.dp))
      OutlinedTextField(
        value = commerceStoreNameInput,
        onValueChange = { commerceStoreNameInput = it },
        label = { Text("Nome da loja / hotel (opcional p/ publicar já)") },
        placeholder = { Text("Ex: Pizzaria do Porto / Hotel Caiobá") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("admin_commerce_store_name_input"),
      )
      if (commerceStoreNameInput.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(
            "food" to "Comida",
            "drinks" to "Bebidas",
            "market" to "Mercearia",
            "service" to "Loja",
            "hotel" to "Hotel",
          ).forEach { (key, label) ->
            val selected = commerceCategoryInput == key
            Surface(
              color = if (selected) UberColors.Black else UberColors.White,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { commerceCategoryInput = key },
            ) {
              Text(
                text = label,
                color = if (selected) UberColors.White else UberColors.Black,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = commerceNeighborhoodInput,
          onValueChange = { commerceNeighborhoodInput = it },
          label = { Text("Bairro em Matinhos") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      if (uiState.adminCommerceAuthNotice != null) {
        Spacer(Modifier.height(8.dp))
        Text(
          text = uiState.adminCommerceAuthNotice,
          style = MaterialTheme.typography.bodySmall,
          color = if (uiState.adminCommerceAuthNotice.startsWith("✓")) UberColors.EcoGreen else UberColors.ErrorRed,
        )
      }

      Spacer(Modifier.height(12.dp))
      Button(
        onClick = {
          viewModel.authorizeCommerceByAdmin(
            email = commerceEmailInput,
            phone = commercePhoneInput,
            storeName = commerceStoreNameInput,
            storeCategory = commerceCategoryInput,
            storeNeighborhood = commerceNeighborhoodInput,
          )
          if (commerceEmailInput.contains("@") && commercePhoneInput.filter { it.isDigit() }.length >= 10) {
            commerceEmailInput = ""
            commercePhoneInput = ""
            commerceStoreNameInput = ""
          }
        },
        enabled = !uiState.isSavingAuthorizedCommerce,
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_authorize_commerce_button"),
      ) {
        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          text = when {
            uiState.isSavingAuthorizedCommerce -> "Liberando..."
            commerceStoreNameInput.isNotBlank() -> "Liberar Lojista e Publicar Loja"
            else -> "Confirmar PIX R$ 50 e Liberar Lojista"
          },
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
        )
      }

      if (uiState.authorizedCommercesList.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        Text(
          text = "Lojistas e Hotéis Liberados (${uiState.authorizedCommercesList.size})",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
        )
        Spacer(Modifier.height(6.dp))
        uiState.authorizedCommercesList.forEach { authCommerce ->
          val publishedStore = uiState.commerces.firstOrNull {
            it.ownerEmail.equals(authCommerce.email, ignoreCase = true)
          }
          Surface(
            color = UberColors.White,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(authCommerce.email, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = UberColors.Black)
                  Text("WhatsApp: ${authCommerce.phone}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
                  Spacer(Modifier.height(2.dp))
                  Text(
                    text = if (publishedStore != null) "✓ Loja visível aos clientes: ${publishedStore.name}"
                    else "⚠ Plano liberado, mas loja ainda não publicada p/ clientes",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (publishedStore != null) UberColors.EcoGreen else UberColors.ErrorRed,
                  )
                }
                Surface(
                  color = UberColors.EcoGreen.copy(alpha = 0.12f),
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = "Ativo · 30 dias",
                    color = UberColors.EcoGreen,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (publishedStore == null && onQuickPublishMerchant != null) {
                  OutlinedButton(
                    onClick = { onQuickPublishMerchant(authCommerce.email, authCommerce.phone) },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 36.dp),
                  ) {
                    Text("Publicar p/ Clientes", style = MaterialTheme.typography.labelSmall, color = UberColors.UberBlue)
                  }
                  Spacer(Modifier.width(6.dp))
                }
                if (authCommerce.phone.isNotBlank()) {
                  OutlinedButton(
                    onClick = {
                      val text = "Olá! Seu PIX de R$ 50 para o plano de lojista Mytinhos foi conferido com sucesso e seus 30 dias de painel da loja foram liberados!"
                      val encoded = java.net.URLEncoder.encode(text, "UTF-8")
                      val url = "https://api.whatsapp.com/send?phone=${authCommerce.phone}&text=$encoded"
                      try {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                      } catch (_: Exception) {}
                    },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 36.dp),
                  ) {
                    Text("WhatsApp", style = MaterialTheme.typography.labelSmall, color = UberColors.Black)
                  }
                  Spacer(Modifier.width(6.dp))
                }
                OutlinedButton(
                  onClick = { viewModel.authorizeCommerceByAdmin(authCommerce.email, authCommerce.phone) },
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 36.dp),
                ) {
                  Text("Renovar +30d", style = MaterialTheme.typography.labelSmall, color = UberColors.EcoGreen)
                }
                Spacer(Modifier.width(6.dp))
                IconButton(
                  onClick = { viewModel.removeAuthorizedCommerceByAdmin(authCommerce.email) },
                  modifier = Modifier.size(36.dp),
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
}
