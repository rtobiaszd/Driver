package com.example.features.admin

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.features.commerce.commerceCategoryLabel
import com.example.features.commerce.formatBrl
import com.example.features.driver.SuperAdminAuthorizeCommercesCard
import com.example.features.driver.SuperAdminAuthorizeDriversCard
import com.example.firebase.FirestoreCommerce
import com.example.firebase.FirestorePixRequest
import com.example.model.AdminTab
import com.example.model.UserRole
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.net.URLEncoder

@Composable
fun SuperAdminScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
  onSignOutClick: () -> Unit = {},
) {
  BackHandler {
    if (uiState.adminTab != AdminTab.Overview) {
      viewModel.selectAdminTab(AdminTab.Overview)
    } else {
      viewModel.setUserRole(UserRole.Client)
    }
  }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(UberColors.White)
        .statusBarsPadding()
        .padding(contentPadding),
  ) {
    Surface(
      color = UberColors.Black,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Adm Geral", tint = UberColors.StarGold, modifier = Modifier.size(24.dp))
          Spacer(Modifier.width(8.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Mytinhos · Adm Geral",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = UberColors.White,
            )
            Text(
              text = "PIX R$ 50: r.tobias@hotmail.com.br · v${BuildConfig.VERSION_NAME}",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.White.copy(alpha = 0.78f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AdminModeChip(
            label = "Cliente",
            icon = Icons.Filled.Person,
            tag = "admin_switch_client",
            onClick = { viewModel.setUserRole(UserRole.Client) },
          )
          AdminModeChip(
            label = "Motorista",
            icon = Icons.Filled.DirectionsCar,
            tag = "admin_switch_driver",
            onClick = { viewModel.chooseDriverMode() },
          )
          AdminModeChip(
            label = "Loja / Hotel",
            icon = Icons.Filled.Storefront,
            tag = "admin_switch_commerce",
            onClick = { viewModel.chooseCommerceMode() },
          )
        }
      }
    }

    when (uiState.adminTab) {
      AdminTab.Overview -> AdminOverviewTab(uiState = uiState, viewModel = viewModel)
      AdminTab.Drivers -> AdminDriversTab(uiState = uiState, viewModel = viewModel)
      AdminTab.Commerces -> AdminCommercesTab(uiState = uiState, viewModel = viewModel)
      AdminTab.Config -> AdminConfigTab(uiState = uiState, viewModel = viewModel, onSignOutClick = onSignOutClick)
    }
  }
}

@Composable
private fun AdminModeChip(
  label: String,
  icon: ImageVector,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    color = UberColors.White.copy(alpha = 0.14f),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(icon, contentDescription = null, tint = UberColors.StarGold, modifier = Modifier.size(16.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = UberColors.White,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun AdminOverviewTab(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val pendingPix = uiState.pendingAdminPixRequests

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminKpiCard(
          title = "PIX Pendentes",
          value = "${pendingPix.size}",
          icon = Icons.Filled.Payments,
          accent = if (pendingPix.isNotEmpty()) UberColors.ErrorRed else UberColors.EcoGreen,
          modifier = Modifier.weight(1f).testTag("admin_kpi_pix"),
          onClick = {},
        )
        AdminKpiCard(
          title = "Lojas no App",
          value = "${uiState.commerces.size}",
          icon = Icons.Filled.Storefront,
          accent = UberColors.EcoGreen,
          modifier = Modifier.weight(1f).testTag("admin_kpi_stores"),
          onClick = { viewModel.selectAdminTab(AdminTab.Commerces) },
        )
      }
      Spacer(Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminKpiCard(
          title = "Motoristas Ativos",
          value = "${uiState.authorizedDriversList.size}",
          icon = Icons.Filled.DirectionsCar,
          accent = UberColors.UberBlue,
          modifier = Modifier.weight(1f).testTag("admin_kpi_drivers"),
          onClick = { viewModel.selectAdminTab(AdminTab.Drivers) },
        )
        AdminKpiCard(
          title = "Lojistas Ativos",
          value = "${uiState.authorizedCommercesList.size}",
          icon = Icons.Filled.VerifiedUser,
          accent = UberColors.Black,
          modifier = Modifier.weight(1f).testTag("admin_kpi_merchants"),
          onClick = { viewModel.selectAdminTab(AdminTab.Commerces) },
        )
      }
    }

    val notice = uiState.adminAuthNotice ?: uiState.adminCommerceAuthNotice ?: uiState.updateStatusNotice
    if (notice != null) {
      item {
        Surface(
          color = if (notice.startsWith("✓")) UberColors.EcoGreen.copy(alpha = 0.12f) else UberColors.SelectedRow,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = notice,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = if (notice.startsWith("✓")) UberColors.EcoGreen else UberColors.Black,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }

    item {
      Text(
        text = "Solicitações de PIX (R$ 50,00 / mês)",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = UberColors.Black,
      )
      Text(
        text = "Quando alguém toca em \"Já Fiz o PIX\", o pedido aparece aqui em tempo real para você conferir no banco e liberar.",
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.SecondaryText,
      )
    }

    if (pendingPix.isEmpty()) {
      item {
        Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text("Nenhuma solicitação pendente agora", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(4.dp))
            Text(
              "Você também pode liberar motoristas ou lojistas manualmente pelas abas Motoristas e Lojas.",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
            )
          }
        }
      }
    } else {
      items(pendingPix, key = { it.id }) { req ->
        AdminPixRequestCard(
          req = req,
          isBusy = uiState.isResolvingPixId == req.id,
          onApprove = { viewModel.approvePixRequest(req) },
          onReject = { viewModel.rejectPixRequest(req) },
        )
      }
    }

    item {
      Spacer(Modifier.height(4.dp))
      Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text("Atualização do App (APK)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
          Spacer(Modifier.height(4.dp))
          val remoteVer = uiState.appReleaseConfig?.versionName ?: BuildConfig.VERSION_NAME
          Text("Versão publicada atual: v$remoteVer", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = { viewModel.publishNextAppRelease() },
            enabled = !uiState.isSavingAppRelease,
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_overview_publish_release_button"),
          ) {
            Text(if (uiState.isSavingAppRelease) "Publicando..." else "Publicar Nova Versão")
          }
        }
      }
    }
  }
}

@Composable
private fun AdminKpiCard(
  title: String,
  value: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    color = UberColors.White,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, UberColors.Divider),
    modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = accent)
        Surface(color = accent.copy(alpha = 0.1f), shape = RoundedCornerShape(10.dp)) {
          Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(6.dp).size(18.dp))
        }
      }
      Spacer(Modifier.height(4.dp))
      Text(title, style = MaterialTheme.typography.labelMedium, color = UberColors.SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun AdminPixRequestCard(
  req: FirestorePixRequest,
  isBusy: Boolean,
  onApprove: () -> Unit,
  onReject: () -> Unit,
) {
  val context = LocalContext.current
  val isCommerce = req.requestType == "commerce"
  Surface(
    color = UberColors.White,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, UberColors.UberBlue.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth().testTag("admin_pix_req_${req.id}"),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
          color = if (isCommerce) UberColors.EcoGreen.copy(alpha = 0.14f) else UberColors.UberBlue.copy(alpha = 0.14f),
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = if (isCommerce) "LOJISTA · R$ 50" else "MOTORISTA · R$ 50",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isCommerce) UberColors.EcoGreen else UberColors.UberBlue,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Spacer(Modifier.width(8.dp))
        Text(
          text = req.userName.ifBlank { "Usuário Mytinhos" },
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.height(6.dp))
      Text("E-mail: ${req.email}", style = MaterialTheme.typography.bodySmall, color = UberColors.Black)
      if (req.phone.isNotBlank()) {
        Text("WhatsApp: ${req.phone}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
      }
      if (isCommerce && req.storeName.isNotBlank()) {
        Text(
          text = "Loja: ${req.storeName} (${commerceCategoryLabel(req.storeCategory)})",
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
          color = UberColors.EcoGreen,
        )
      }
      Spacer(Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (req.phone.isNotBlank()) {
          OutlinedButton(
            onClick = {
              val msg = "Olá ${req.userName}! Recebemos sua solicitação de PIX no Mytinhos."
              val url = "https://api.whatsapp.com/send?phone=${req.phone}&text=${URLEncoder.encode(msg, "UTF-8")}"
              try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
              } catch (_: Exception) {}
            },
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("WhatsApp", style = MaterialTheme.typography.labelMedium, color = UberColors.Black)
          }
        }
        OutlinedButton(
          onClick = onReject,
          enabled = !isBusy,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.heightIn(min = 48.dp).testTag("admin_reject_pix_${req.id}"),
        ) {
          Text("Recusar", style = MaterialTheme.typography.labelMedium, color = UberColors.ErrorRed)
        }
        Button(
          onClick = onApprove,
          enabled = !isBusy,
          colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_approve_pix_${req.id}"),
        ) {
          if (isBusy) {
            CircularProgressIndicator(color = UberColors.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          } else {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Liberar 30 Dias", style = MaterialTheme.typography.labelMedium, maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
private fun AdminDriversTab(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SuperAdminAuthorizeDriversCard(uiState = uiState, viewModel = viewModel)
    }

    item {
      Text(
        text = "Perfis de Motoristas Cadastrados (${uiState.allDriversForAdmin.size})",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      )
    }

    if (uiState.allDriversForAdmin.isEmpty()) {
      item {
        Text(
          text = "Nenhum motorista salvou perfil de veículo ainda.",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )
      }
    } else {
      items(uiState.allDriversForAdmin, key = { it.driverId.ifBlank { it.id } }) { drv ->
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(drv.name.ifBlank { "Motorista" }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
              Text(
                text = "${drv.vehicleModel} · ${drv.plate} · ${formatBrl(drv.pricePerKm)}/km",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.SecondaryText,
              )
              if (drv.email.isNotBlank()) {
                Text("${drv.email} · Cód: ${drv.inviteCode}", style = MaterialTheme.typography.labelSmall, color = UberColors.UberBlue)
              }
            }
            Text(
              text = if (drv.isActive) "Online" else "Offline",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = if (drv.isActive) UberColors.EcoGreen else UberColors.SecondaryText,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AdminCommercesTab(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  var quickPublishEmail by remember { mutableStateOf<String?>(null) }
  var quickPublishPhone by remember { mutableStateOf("") }
  var quickPublishName by remember { mutableStateOf("") }
  var quickPublishCategory by remember { mutableStateOf("food") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SuperAdminAuthorizeCommercesCard(
        uiState = uiState,
        viewModel = viewModel,
        onQuickPublishMerchant = { email, phone ->
          quickPublishEmail = email
          quickPublishPhone = phone
          quickPublishName = ""
          quickPublishCategory = "food"
        },
      )
    }

    if (quickPublishEmail != null) {
      item {
        Surface(
          color = UberColors.EcoGreen.copy(alpha = 0.08f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, UberColors.EcoGreen.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth().testTag("admin_quick_publish_card"),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = "Publicar loja de ${quickPublishEmail!!} p/ Clientes",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf("food" to "Comida", "drinks" to "Bebidas", "market" to "Mercearia", "service" to "Loja", "hotel" to "Hotel").forEach { (key, label) ->
                val selected = quickPublishCategory == key
                Surface(
                  color = if (selected) UberColors.Black else UberColors.White,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { quickPublishCategory = key },
                ) {
                  Text(label, color = if (selected) UberColors.White else UberColors.Black, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
              }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
              value = quickPublishName,
              onValueChange = { quickPublishName = it },
              label = { Text("Nome da loja / hotel no app") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("admin_quick_publish_name_input"),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = { quickPublishEmail = null },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
              ) { Text("Cancelar", color = UberColors.Black) }
              Button(
                onClick = {
                  viewModel.authorizeCommerceByAdmin(
                    email = quickPublishEmail!!,
                    phone = quickPublishPhone,
                    storeName = quickPublishName,
                    storeCategory = quickPublishCategory,
                  )
                  quickPublishEmail = null
                },
                enabled = quickPublishName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_quick_publish_submit"),
              ) { Text("Publicar Agora") }
            }
          }
        }
      }
    }

    item {
      Text(
        text = "Lojas Visíveis aos Clientes (${uiState.commerces.size})",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      )
      Text(
        text = "Apenas lojas listadas aqui aparecem na aba Serviços e Categorias dos clientes.",
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.SecondaryText,
      )
    }

    if (uiState.commerces.isEmpty()) {
      item {
        Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "Nenhuma loja publicada no catálogo de clientes ainda. Preencha o nome da loja acima ao liberar ou peça para o lojista salvar em Minha Loja.",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
            modifier = Modifier.padding(14.dp),
          )
        }
      }
    } else {
      items(uiState.commerces, key = { it.commerceId.ifBlank { it.id } }) { store ->
        AdminLiveStoreRow(
          store = store,
          onToggleActive = { active -> viewModel.toggleCommerceActiveByAdmin(store, active) },
          onDelete = { viewModel.deleteCommerceByAdmin(store) },
        )
      }
    }
  }
}

@Composable
private fun AdminLiveStoreRow(
  store: FirestoreCommerce,
  onToggleActive: (Boolean) -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    color = UberColors.White,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, UberColors.Divider),
    modifier = Modifier.fillMaxWidth().testTag("admin_live_store_${store.commerceId.ifBlank { store.id }}"),
  ) {
    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Filled.Storefront, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(22.dp))
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(store.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
        Text(
          text = "${commerceCategoryLabel(store.category)} · ${store.neighborhood}",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )
        if (store.ownerEmail.isNotBlank()) {
          Text(store.ownerEmail, style = MaterialTheme.typography.labelSmall, color = UberColors.UberBlue)
        }
      }
      Switch(checked = store.isActive, onCheckedChange = onToggleActive)
      IconButton(onClick = onDelete) {
        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remover ${store.name}", tint = UberColors.ErrorRed)
      }
    }
  }
}

@Composable
private fun AdminConfigTab(
  uiState: UberUiState,
  viewModel: UberViewModel,
  onSignOutClick: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column {
              Text("Atualizações do Mytinhos", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
              Text("Versão instalada: v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
            }
          }
          if (uiState.updateStatusNotice != null) {
            Spacer(Modifier.height(8.dp))
            Text(uiState.updateStatusNotice, style = MaterialTheme.typography.bodySmall, color = UberColors.UberBlue)
          }
          Spacer(Modifier.height(12.dp))
          Button(
            onClick = { viewModel.publishNextAppRelease() },
            enabled = !uiState.isSavingAppRelease,
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_config_publish_release_button"),
          ) {
            Text(if (uiState.isSavingAppRelease) "Publicando..." else "Publicar Nova Versão")
          }
          Spacer(Modifier.height(8.dp))
          OutlinedButton(
            onClick = { viewModel.checkForAppUpdate(manual = true) },
            enabled = !uiState.isCheckingUpdate,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
          ) {
            Text(if (uiState.isCheckingUpdate) "Verificando..." else "Verificar Atualização", color = UberColors.Black)
          }
        }
      }
    }

    item {
      OutlinedButton(
        onClick = { viewModel.setUserRole(UserRole.Client) },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
      ) {
        Icon(Icons.Filled.Person, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Ver como Cliente", color = UberColors.Black)
      }
    }

    item {
      OutlinedButton(
        onClick = onSignOutClick,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
      ) {
        Icon(Icons.Filled.Logout, contentDescription = null, tint = UberColors.ErrorRed, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Sair da Conta Google", color = UberColors.ErrorRed)
      }
    }
  }
}
