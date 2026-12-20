package com.example.features.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.components.DriverAvatar
import com.example.components.PaymentIntermediaryNotice
import com.example.model.ActiveSheetModal
import com.example.model.DriverTab
import com.example.model.MainTab
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.util.Locale

private data class AccountRowItem(
  val title: String,
  val detail: String,
  val icon: ImageVector,
)

@Composable
fun AccountScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
  onSignOutClick: () -> Unit = {},
) {
  val activeDriver = uiState.selectedProduct.driver
  val hasFriend = uiState.hasAcceptedFriend || !uiState.requiresAcceptedFriendGate
  val rows = buildList {
    add(
      AccountRowItem(
        "Motorista Amigo Ativo",
        if (hasFriend) "${activeDriver.name} (${activeDriver.vehicleModel} · ${activeDriver.plate})"
        else "Nenhum motorista amigo aceito ainda",
        Icons.Filled.DirectionsCar,
      ),
    )
    add(
      AccountRowItem(
        "Meu Telefone / WhatsApp",
        uiState.rider.phone.ifBlank { "Obrigatório cadastrar com DDD" },
        Icons.Filled.Phone,
      ),
    )
    add(AccountRowItem("Motoristas Amigos / QR Code", "Adicionar motorista amigo ou escanear QR Code", Icons.Filled.QrCode2))
    if (uiState.isAuthorizedDriver) {
      add(AccountRowItem("Painel do Motorista", "Abrir mapa do motorista, aprovar amigos e configurações", Icons.Filled.Speed))
    }
    add(
      AccountRowItem(
        "Painel da Loja / Hotel",
        when {
          uiState.myCommerceProfile != null && uiState.isAuthorizedCommerce ->
            "Gerenciar ${uiState.myCommerceProfile.name}, catálogo e pedidos"
          uiState.isAuthorizedCommerce ->
            "Plano liberado! Toque para cadastrar sua loja p/ clientes"
          uiState.myPendingCommercePix ->
            "Solicitação PIX R$ 50 enviada · Aguardando conferência do Admin"
          else ->
            "Plano R$ 50/mês · Lanchonete, bebidas, loja ou pousada"
        },
        Icons.Filled.Storefront,
      ),
    )
    if (uiState.isSuperAdmin) {
      val pendingPixCount = uiState.pendingAdminPixRequests.size
      add(
        AccountRowItem(
          "Admin Geral (PIX & Versão)",
          if (pendingPixCount > 0) "$pendingPixCount solicitação(ões) PIX pendente(s) · Liberar lojas e versão"
          else "Liberar motoristas, lojistas, ver lojas e publicar atualização",
          Icons.Filled.AdminPanelSettings,
        ),
      )
    }
    add(AccountRowItem("Verificar Atualizações", "Versão v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", Icons.Filled.SystemUpdate))
    add(AccountRowItem("Sair da Conta Google", "Encerrar sessão atual no aparelho", Icons.Filled.Logout))
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().background(UberColors.White).padding(contentPadding),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = uiState.rider.name,
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, letterSpacing = (-0.8).sp),
            color = UberColors.Black,
          )
          Spacer(Modifier.height(6.dp))
          Surface(
            color = UberColors.SelectedRow,
            shape = RoundedCornerShape(16.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Filled.Star, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
              Text(
                text = String.format(Locale.US, "%.2f", uiState.rider.rating),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = UberColors.Black,
              )
            }
          }
        }
        DriverAvatar(usesMarcusPhoto = false, name = uiState.rider.name, size = 64.dp)
      }

      Spacer(Modifier.height(22.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        AccountQuickTile(
          label = Brand.Copy.HELP,
          icon = Icons.AutoMirrored.Filled.HelpOutline,
          modifier = Modifier.weight(1f),
          onClick = {
            viewModel.openModal(
              ActiveSheetModal.AccountRowDetail(
                "Ajuda Mytinhos",
                "Suporte direto pelo WhatsApp (${uiState.driverWhatsAppNumber.ifBlank { "adicione um motorista amigo" }}).",
              ),
            )
          },
        )
        AccountQuickTile(
          label = Brand.Copy.WALLET,
          icon = Icons.Filled.AccountBalanceWallet,
          modifier = Modifier.weight(1f),
          onClick = { viewModel.openModal(ActiveSheetModal.PaymentMethod) },
        )
        AccountQuickTile(
          label = Brand.Copy.ACTIVITY,
          icon = Icons.Filled.ReceiptLong,
          modifier = Modifier.weight(1f),
          onClick = { viewModel.selectTab(MainTab.Activity) },
        )
      }

      if (uiState.availableAppUpdate != null) {
        Spacer(Modifier.height(12.dp))
        Surface(
          color = UberColors.EcoGreen.copy(alpha = 0.12f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, UberColors.EcoGreen.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth().clickable { viewModel.downloadAndInstallUpdate() }.testTag("account_update_banner"),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Nova versão v${uiState.availableAppUpdate.versionName} pronta!",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Text(
                text = "Toque em Atualizar para baixar e instalar.",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.SecondaryText,
              )
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = { viewModel.downloadAndInstallUpdate() },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              modifier = Modifier.heightIn(min = 48.dp),
            ) {
              Text("Atualizar", style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
          }
        }
      }

      if (uiState.updateStatusNotice != null) {
        Spacer(Modifier.height(12.dp))
        Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
          Text(
            text = uiState.updateStatusNotice,
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.UberBlue,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Spacer(Modifier.height(18.dp))
    }

    items(rows) { row ->
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
              when (row.title) {
                "Meu Telefone / WhatsApp" -> viewModel.openModal(ActiveSheetModal.EditClientPhone)
                "Motoristas Amigos / QR Code" -> viewModel.openModal(ActiveSheetModal.ManageFriends)
                "Painel do Motorista" -> viewModel.chooseDriverMode()
                "Painel da Loja / Hotel" -> viewModel.openCommerceEntry()
                "Admin Geral (PIX & Versão)" -> viewModel.chooseSuperAdminMode()
                "Verificar Atualizações" -> viewModel.checkForAppUpdate(manual = true)
                "Sair da Conta Google" -> onSignOutClick()
                else -> viewModel.openModal(ActiveSheetModal.AccountRowDetail(row.title, row.detail))
              }
            }
            .padding(vertical = 15.dp, horizontal = 4.dp)
            .testTag("account_row_${row.title.lowercase().replace(" ", "_")}"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val isLogout = row.title == "Sair da Conta Google"
        val isAdminRow = row.title == "Admin Geral (PIX & Versão)"
        val rowTint = when {
          isLogout -> UberColors.ErrorRed
          isAdminRow -> UberColors.UberBlue
          else -> UberColors.Black
        }
        Icon(row.icon, contentDescription = null, tint = rowTint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = row.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (isAdminRow) FontWeight.Bold else FontWeight.Medium),
            color = rowTint,
          )
          Text(
            text = row.detail,
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = if (isLogout) UberColors.ErrorRed.copy(alpha = 0.7f) else UberColors.SecondaryText)
      }
      HorizontalDivider(color = UberColors.Divider)
    }

    item {
      Spacer(Modifier.height(16.dp))
      PaymentIntermediaryNotice(compact = false)
    }
  }
}

@Composable
private fun AccountQuickTile(
  label: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Column(
    modifier =
      modifier
        .height(84.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(UberColors.SelectedRow)
        .clickable(onClick = onClick)
        .padding(12.dp)
        .testTag("account_tile_${label.lowercase()}"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(icon, contentDescription = label, tint = UberColors.Black, modifier = Modifier.size(24.dp))
    Spacer(Modifier.height(8.dp))
    Text(
      label,
      style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
      color = UberColors.Black,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
