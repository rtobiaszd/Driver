package com.example.features.commerce

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.components.CommercePhoto
import com.example.components.PaymentIntermediaryNotice
import com.example.data.ImagePickerUtils
import com.example.firebase.FirestoreCommerceItem
import com.example.firebase.FirestoreCommerceOrder
import com.example.model.CommerceTab
import com.example.model.UserRole
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.net.URLEncoder
import kotlinx.coroutines.launch

fun commerceOrderStatusLabel(status: String): String = when (status) {
  "pending" -> "Pendente"
  "confirmed" -> "Confirmado"
  "preparing" -> "Em Preparo"
  "out_for_delivery" -> "Saiu p/ Entrega"
  "completed" -> "Concluído"
  "cancelled" -> "Cancelado"
  else -> status
}

@Composable
fun CommerceAdminScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
  onSignOutClick: () -> Unit = {},
) {
  BackHandler {
    if (uiState.myCommerceProfile != null && uiState.commerceTab != CommerceTab.Orders) {
      viewModel.selectCommerceTab(CommerceTab.Orders)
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
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Filled.Storefront, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = uiState.myCommerceProfile?.name ?: "Painel da Loja / Hotel",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = UberColors.White,
            maxLines = 1,
          )
          Text(
            text = if (uiState.myCommerceProfile != null) "Visível no app Mytinhos" else "Passo 1: cadastre sua loja",
            style = MaterialTheme.typography.labelSmall,
            color = if (uiState.myCommerceProfile != null) UberColors.EcoGreen else UberColors.StarGold,
          )
        }
        if (uiState.isSuperAdmin) {
          Surface(
            color = UberColors.White.copy(alpha = 0.14f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(14.dp))
              .clickable { viewModel.chooseSuperAdminMode() }
              .testTag("commerce_top_admin_button"),
          ) {
            Text(
              text = "Adm Geral",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = UberColors.StarGold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            )
          }
          Spacer(Modifier.width(6.dp))
        }
        Surface(
          color = UberColors.White.copy(alpha = 0.14f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable { viewModel.setUserRole(UserRole.Client) }
            .testTag("commerce_top_client_button"),
        ) {
          Text(
            text = "Modo Cliente",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = UberColors.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          )
        }
      }
    }

    if (uiState.commerceNotice != null) {
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
      ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
          Text(uiState.commerceNotice, style = MaterialTheme.typography.bodySmall, color = UberColors.Black, modifier = Modifier.weight(1f))
          IconButton(onClick = { viewModel.clearCommerceNotice() }) {
            Icon(Icons.Filled.Close, contentDescription = "Fechar aviso", modifier = Modifier.size(18.dp))
          }
        }
      }
    }

    when (uiState.commerceTab) {
      CommerceTab.Orders -> CommerceOrdersTab(uiState = uiState, viewModel = viewModel)
      CommerceTab.Catalog -> CommerceCatalogTab(uiState = uiState, viewModel = viewModel)
      CommerceTab.Profile -> CommerceProfileTab(uiState = uiState, viewModel = viewModel, onSignOutClick = onSignOutClick)
    }
  }
}

@Composable
private fun CommerceOrdersTab(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val context = LocalContext.current
  val store = uiState.myCommerceProfile

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = store?.name ?: "Painel da Loja / Hotel",
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
      )
      Text(
        text = store?.let {
          "${commerceCategoryLabel(it.category)} · ${it.neighborhood}"
        } ?: "Configure seu perfil na aba Minha Loja",
        style = MaterialTheme.typography.bodyMedium,
        color = UberColors.SecondaryText,
      )
      Spacer(Modifier.height(10.dp))

      if (store == null) {
        Surface(
          color = UberColors.EcoGreen.copy(alpha = 0.14f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("commerce_orders_setup_prompt"),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = "Sua loja ainda não aparece para os clientes!",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = UberColors.Black,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Cadastre nome, categoria e WhatsApp na aba Minha Loja para aparecer no catálogo de Matinhos.",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
            )
            Spacer(Modifier.height(10.dp))
            Button(
              onClick = { viewModel.selectCommerceTab(CommerceTab.Profile) },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("commerce_orders_goto_profile_btn"),
            ) {
              Text("Cadastrar Minha Loja Agora")
            }
          }
        }
        Spacer(Modifier.height(10.dp))
      } else {
        Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (store.isActive) "Loja Aberta no App" else "Loja Fechada no App",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              )
              Text("Alterne quando estiver atendendo pedidos", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
            }
            Switch(
              checked = store.isActive,
              onCheckedChange = { active ->
                viewModel.saveCommerceProfile(
                  name = store.name,
                  category = store.category,
                  description = store.description,
                  neighborhood = store.neighborhood,
                  address = store.address,
                  phone = store.phone,
                  pixKey = store.pixKey,
                  deliveryFeeBrl = store.deliveryFeeBrl,
                  etaMinutes = store.etaMinutes,
                  isActive = active,
                  imageUrl = store.imageUrl,
                  bannerUrl = store.bannerUrl,
                )
              },
              modifier = Modifier.testTag("commerce_open_switch"),
            )
          }
        }
        Spacer(Modifier.height(10.dp))
      }

      Surface(
        color = UberColors.UberBlue.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("commerce_self_fulfillment_note"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Filled.Storefront, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (store?.category == "hotel") {
              "Reservas e atendimento de hóspedes são gerenciados diretamente pelo hotel/pousada."
            } else {
              "Pedidos e entregas são gerenciados e entregues por conta da sua loja."
            },
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.Black,
          )
        }
      }
    }

    if (uiState.liveCommerceOrders.isEmpty()) {
      item {
        Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Storefront, contentDescription = null, tint = UberColors.SecondaryText, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(8.dp))
            Text("Nenhum pedido ou reserva recebido ainda", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
              "Adicione pratos com fotos ou importe do iFood/99Food na aba Catálogo.",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
            )
          }
        }
      }
    }

    items(uiState.liveCommerceOrders, key = { it.id }) { order ->
      CommerceOrderManagementCard(
        order = order,
        onStatusChange = { status -> viewModel.updateCommerceOrderStatus(order.id, status) },
        onWhatsAppCustomer = {
          if (order.customerPhone.isNotBlank()) {
            val msg = "Olá ${order.customerName}! Sobre seu pedido em ${order.commerceName}: ${order.itemsSummary}"
            val url = "https://api.whatsapp.com/send?phone=${order.customerPhone}&text=${URLEncoder.encode(msg, "UTF-8")}"
            try {
              context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {}
          }
        },
      )
    }
  }
}

@Composable
private fun CommerceOrderManagementCard(
  order: FirestoreCommerceOrder,
  onStatusChange: (String) -> Unit,
  onWhatsAppCustomer: () -> Unit,
) {
  Surface(
    color = UberColors.White,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, UberColors.Divider),
    modifier = Modifier.fillMaxWidth().testTag("commerce_admin_order_${order.id}"),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Text(order.customerName.ifBlank { "Cliente Matinhos" }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
          Text(
            text = if (order.orderType == "reservation") "Reserva · ${order.guestsCount} hóspede(s)" else if (order.orderType == "pickup") "Retirada no local" else "Entrega",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )
        }
        Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(12.dp)) {
          Text(
            text = commerceOrderStatusLabel(order.status),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.UberBlue,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Spacer(Modifier.height(8.dp))
      Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
      if (order.orderType == "reservation") {
        Text("Check-in: ${order.checkInDate} · Check-out: ${order.checkOutDate}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
      } else if (order.deliveryAddress.isNotBlank()) {
        Text("Endereço: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
      }
      if (order.notes.isNotBlank()) {
        Text("Obs: ${order.notes}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
      }

      Spacer(Modifier.height(8.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(order.paymentMethod, style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
        Text(formatBrl(order.totalBrl), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.EcoGreen)
      }

      if (order.customerPhone.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onWhatsAppCustomer, modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)) {
          Text("Chamar ${order.customerName} no WhatsApp", color = UberColors.Black)
        }
      }

      if (order.status in listOf("pending", "confirmed", "preparing", "out_for_delivery")) {
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          when (order.status) {
            "pending" -> {
              Button(
                onClick = { onStatusChange("confirmed") },
                colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("order_confirm_${order.id}"),
              ) { Text("Confirmar") }
              OutlinedButton(
                onClick = { onStatusChange("cancelled") },
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
              ) { Text("Recusar", color = UberColors.ErrorRed) }
            }
            "confirmed" -> {
              Button(
                onClick = { onStatusChange(if (order.orderType == "reservation") "completed" else "preparing") },
                colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
              ) { Text(if (order.orderType == "reservation") "Concluir Check-in" else "Em Preparo") }
            }
            "preparing" -> {
              Button(
                onClick = { onStatusChange("out_for_delivery") },
                colors = ButtonDefaults.buttonColors(containerColor = UberColors.UberBlue, contentColor = UberColors.White),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
              ) { Text("Saiu p/ Entrega") }
            }
            "out_for_delivery" -> {
              Button(
                onClick = { onStatusChange("completed") },
                colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
              ) { Text("Concluir") }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CommerceCatalogTab(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val category = uiState.myCommerceProfile?.category ?: "food"
  val defaultType = when (category) {
    "hotel" -> "room"
    "drinks" -> "drink"
    "market" -> "grocery"
    "service" -> "service"
    else -> "menu"
  }
  val suggestedSections = remember(category) {
    when (category) {
      "hotel" -> listOf("Suítes", "Quartos", "Chalés", "Pacotes")
      "drinks" -> listOf("Cervejas", "Refrigerantes", "Água & Sucos", "Combos", "Destilados")
      "market" -> listOf("Bebidas", "Mercearia", "Hortifruti", "Padaria", "Limpeza")
      "service" -> listOf("Destaques", "Novidades", "Promoções", "Acessórios")
      else -> listOf("Lanches", "Porções", "Combos", "Bebidas", "Sobremesas")
    }
  }

  var showImporter by remember { mutableStateOf(false) }
  var itemName by remember { mutableStateOf("") }
  var itemDesc by remember { mutableStateOf("") }
  var itemPriceStr by remember { mutableStateOf("") }
  var itemSection by remember(suggestedSections) { mutableStateOf(suggestedSections.first()) }
  var itemImageUrl by remember { mutableStateOf("") }
  var editingItem by remember { mutableStateOf<FirestoreCommerceItem?>(null) }

  val itemPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      scope.launch {
        val compressed = ImagePickerUtils.uriToCompressedDataUri(context, uri, maxDimensionPx = 360)
        if (compressed != null) {
          itemImageUrl = compressed
        }
      }
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = when (category) {
            "hotel" -> "Quartos & Diárias"
            "drinks" -> "Cardápio de Bebidas"
            "market" -> "Produtos da Mercearia"
            "service" -> "Produtos da Loja"
            else -> "Cardápio & Itens"
          },
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        )
        Text(
          text = "${uiState.myCommerceItems.size} item(ns)",
          style = MaterialTheme.typography.labelLarge,
          color = UberColors.SecondaryText,
        )
      }

      if (uiState.myCommerceProfile == null) {
        Spacer(Modifier.height(8.dp))
        Surface(
          color = UberColors.EcoGreen.copy(alpha = 0.14f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "Antes de adicionar itens, salve os dados da sua loja!",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = UberColors.Black,
            )
            Spacer(Modifier.height(6.dp))
            Button(
              onClick = { viewModel.selectCommerceTab(CommerceTab.Profile) },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("Ir para Minha Loja") }
          }
        }
      }

      if (category != "hotel") {
        Spacer(Modifier.height(10.dp))
        Surface(
          color = UberColors.FoodRedSoft,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, UberColors.FoodRed.copy(alpha = 0.25f)),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { showImporter = !showImporter }
            .testTag("commerce_open_importer_button"),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier.size(40.dp).clip(CircleShape).background(UberColors.FoodRed),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = UberColors.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Importar do iFood ou 99Food",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Text(
                text = "Importe via link, texto ou JSON com fotos e preços",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.SecondaryText,
              )
            }
            Text(
              text = if (showImporter) "Fechar" else "Importar",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = UberColors.FoodRed,
            )
          }
        }
      }

      if (showImporter) {
        Spacer(Modifier.height(10.dp))
        CatalogImportPanel(
          uiState = uiState,
          viewModel = viewModel,
          defaultItemType = defaultType,
          onDismiss = { showImporter = false },
        )
      }

      Spacer(Modifier.height(10.dp))

      Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = if (category == "hotel") "Adicionar Quarto / Suíte" else "Adicionar Item com Foto",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          )
          Spacer(Modifier.height(8.dp))

          // Photo preview + gallery picker + URL field
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            CommercePhoto(
              imageUrl = itemImageUrl,
              contentDescription = "Prévia do item",
              modifier = Modifier.size(70.dp).clip(RoundedCornerShape(12.dp)).background(UberColors.White),
              fallback = {
                Icon(Icons.Filled.Fastfood, contentDescription = null, tint = UberColors.SubtleGrey, modifier = Modifier.size(28.dp))
              },
            )
            Column(modifier = Modifier.weight(1f)) {
              OutlinedButton(
                onClick = {
                  itemPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("commerce_pick_item_photo_button"),
              ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (itemImageUrl.isBlank()) "Escolher Foto" else "Trocar Foto", color = UberColors.Black)
              }
              if (itemImageUrl.isNotBlank()) {
                TextButton(
                  onClick = { itemImageUrl = "" },
                  contentPadding = PaddingValues(0.dp),
                ) {
                  Text("Remover foto", color = UberColors.ErrorRed, style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
          Spacer(Modifier.height(6.dp))
          OutlinedTextField(
            value = if (itemImageUrl.startsWith("data:image")) "" else itemImageUrl,
            onValueChange = { itemImageUrl = it },
            label = { Text("Ou URL da foto (https://...)") },
            placeholder = { Text("Opcional se já escolheu da galeria") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("commerce_item_image_url_input"),
          )

          Spacer(Modifier.height(8.dp))
          Text("Seção do cardápio", style = MaterialTheme.typography.labelMedium, color = UberColors.SecondaryText)
          Spacer(Modifier.height(4.dp))
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            suggestedSections.forEach { sec ->
              val selected = itemSection == sec
              Surface(
                color = if (selected) UberColors.Black else UberColors.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { itemSection = sec },
              ) {
                Text(
                  text = sec,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                  color = if (selected) UberColors.White else UberColors.Black,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
          Spacer(Modifier.height(6.dp))
          OutlinedTextField(
            value = itemSection,
            onValueChange = { itemSection = it },
            label = { Text("Categoria / Seção (ex: Lanches)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("commerce_item_section_input"),
          )
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(
            value = itemName,
            onValueChange = { itemName = it },
            label = { Text(if (category == "hotel") "Nome do quarto (ex: Suíte Casal Vista Mar)" else "Nome (ex: X-Tudo Artesanal)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("commerce_item_name_input"),
          )
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(
            value = itemDesc,
            onValueChange = { itemDesc = it },
            label = { Text("Descrição e ingredientes") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(
            value = itemPriceStr,
            onValueChange = { itemPriceStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text(if (category == "hotel") "Valor da diária (R$)" else "Preço (R$)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("commerce_item_price_input"),
          )
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = {
              val price = itemPriceStr.toDoubleOrNull() ?: 0.0
              viewModel.addCommerceItem(
                name = itemName,
                description = itemDesc,
                priceBrl = price,
                itemType = defaultType,
                categoryName = itemSection,
                imageUrl = itemImageUrl,
              )
              if (itemName.isNotBlank()) {
                itemName = ""
                itemDesc = ""
                itemPriceStr = ""
                itemImageUrl = ""
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("commerce_add_item_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Publicar no Catálogo")
          }
        }
      }
      Spacer(Modifier.height(8.dp))
    }

    items(uiState.myCommerceItems, key = { it.id }) { item ->
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CommercePhoto(
          imageUrl = item.imageUrl,
          contentDescription = item.name,
          modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(UberColors.SelectedRow),
          fallback = {
            Icon(Icons.Filled.Fastfood, contentDescription = null, tint = UberColors.SecondaryText, modifier = Modifier.size(24.dp))
          },
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          if (item.categoryName.isNotBlank()) {
            Text(item.categoryName, style = MaterialTheme.typography.labelSmall, color = UberColors.FoodRed)
          }
          Text(item.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
          if (item.description.isNotBlank()) {
            Text(item.description, style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText, maxLines = 2)
          }
          Text(formatBrl(item.priceBrl), style = MaterialTheme.typography.labelLarge, color = UberColors.EcoGreen)
        }
        IconButton(onClick = { editingItem = item }) {
          Icon(Icons.Filled.Edit, contentDescription = "Editar ${item.name}", tint = UberColors.UberBlue)
        }
        Switch(
          checked = item.isAvailable,
          onCheckedChange = { available -> viewModel.toggleCommerceItemAvailability(item.id, available) },
        )
        IconButton(onClick = { viewModel.deleteCommerceItem(item.id) }) {
          Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir ${item.name}", tint = UberColors.ErrorRed)
        }
      }
      HorizontalDivider(color = UberColors.Divider)
    }
  }

  val targetEdit = editingItem
  if (targetEdit != null) {
    EditCatalogItemDialog(
      item = targetEdit,
      onDismiss = { editingItem = null },
      onSave = { name, desc, price, cat, img ->
        viewModel.updateCommerceItemDetails(targetEdit.id, name, desc, price, cat, img)
        editingItem = null
      },
    )
  }
}

@Composable
private fun EditCatalogItemDialog(
  item: FirestoreCommerceItem,
  onDismiss: () -> Unit,
  onSave: (String, String, Double, String, String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var name by remember(item.id) { mutableStateOf(item.name) }
  var desc by remember(item.id) { mutableStateOf(item.description) }
  var priceStr by remember(item.id) { mutableStateOf(item.priceBrl.toString()) }
  var section by remember(item.id) { mutableStateOf(item.categoryName) }
  var imageUrl by remember(item.id) { mutableStateOf(item.imageUrl) }

  val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      scope.launch {
        ImagePickerUtils.uriToCompressedDataUri(context, uri, 360)?.let { imageUrl = it }
      }
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = UberColors.White,
    title = { Text("Editar Item", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          CommercePhoto(
            imageUrl = imageUrl,
            contentDescription = name,
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).background(UberColors.SelectedRow),
            fallback = { Icon(Icons.Filled.Fastfood, contentDescription = null, tint = UberColors.SecondaryText) },
          )
          OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
            Text("Foto da Galeria", color = UberColors.Black)
          }
        }
        OutlinedTextField(
          value = if (imageUrl.startsWith("data:image")) "" else imageUrl,
          onValueChange = { imageUrl = it },
          label = { Text("URL da foto (https://...)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Seção") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descrição") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
          value = priceStr,
          onValueChange = { priceStr = it.filter { c -> c.isDigit() || c == '.' } },
          label = { Text("Preço (R$)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, desc, priceStr.toDoubleOrNull() ?: item.priceBrl, section, imageUrl) },
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
      ) { Text("Salvar") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar", color = UberColors.Black) }
    },
  )
}

@Composable
private fun CommerceProfileTab(
  uiState: UberUiState,
  viewModel: UberViewModel,
  onSignOutClick: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val existing = uiState.myCommerceProfile
  val prefillPhone = uiState.authorizedCommerceRecord?.phone?.ifBlank { uiState.rider.phone } ?: uiState.rider.phone
  var category by remember(existing) { mutableStateOf(existing?.category ?: "food") }
  var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
  var neighborhood by remember(existing) { mutableStateOf(existing?.neighborhood ?: "Caiobá") }
  var address by remember(existing) { mutableStateOf(existing?.address ?: "") }
  var phone by remember(existing, prefillPhone) { mutableStateOf(existing?.phone ?: prefillPhone) }
  var pixKey by remember(existing) { mutableStateOf(existing?.pixKey ?: "") }
  var deliveryFeeStr by remember(existing) { mutableStateOf((existing?.deliveryFeeBrl ?: 5.0).toString()) }
  var etaStr by remember(existing) { mutableStateOf((existing?.etaMinutes ?: 30).toString()) }
  var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
  var logoUrl by remember(existing) { mutableStateOf(existing?.imageUrl ?: "") }
  var bannerUrl by remember(existing) { mutableStateOf(existing?.bannerUrl ?: "") }

  val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      scope.launch {
        ImagePickerUtils.uriToCompressedDataUri(context, uri, 260)?.let { logoUrl = it }
      }
    }
  }
  val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      scope.launch {
        ImagePickerUtils.uriToCompressedDataUri(context, uri, 420)?.let { bannerUrl = it }
      }
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Text(
        text = if (existing == null) "Publicar Loja no Mytinhos" else "Dados & Fotos da Loja",
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
      )
      if (existing == null) {
        Spacer(Modifier.height(8.dp))
        Surface(
          color = UberColors.EcoGreen.copy(alpha = 0.14f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("commerce_profile_step1_banner"),
        ) {
          Text(
            text = "Passo 1: Preencha o nome, adicione logo/capa e WhatsApp abaixo e toque em \"Salvar e Publicar Loja\" para aparecer no estilo iFood!",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = UberColors.Black,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
      Spacer(Modifier.height(10.dp))

      // Visual Store Cover & Logo Preview + Pickers
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Box(modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp)).background(UberColors.Divider)) {
            CommercePhoto(
              imageUrl = bannerUrl,
              contentDescription = "Capa da loja",
              modifier = Modifier.fillMaxSize(),
              fallback = {
                Text("Capa da loja / hotel", style = MaterialTheme.typography.labelMedium, color = UberColors.SecondaryText)
              },
            )
            CommercePhoto(
              imageUrl = logoUrl,
              contentDescription = "Logo da loja",
              modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .size(54.dp)
                .clip(CircleShape)
                .background(UberColors.White),
              fallback = {
                Icon(Icons.Filled.Storefront, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(26.dp))
              },
            )
          }
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("commerce_pick_logo_button"),
            ) {
              Text(if (logoUrl.isBlank()) "Foto Logo" else "Trocar Logo", color = UberColors.Black)
            }
            OutlinedButton(
              onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("commerce_pick_banner_button"),
            ) {
              Text(if (bannerUrl.isBlank()) "Foto Capa" else "Trocar Capa", color = UberColors.Black)
            }
          }
          Spacer(Modifier.height(6.dp))
          OutlinedTextField(
            value = if (logoUrl.startsWith("data:image")) "" else logoUrl,
            onValueChange = { logoUrl = it },
            label = { Text("Ou URL da logo (https://...)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(6.dp))
          OutlinedTextField(
            value = if (bannerUrl.startsWith("data:image")) "" else bannerUrl,
            onValueChange = { bannerUrl = it },
            label = { Text("Ou URL da capa (https://...)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("food" to "Comida", "drinks" to "Bebidas", "market" to "Mercearia", "service" to "Loja", "hotel" to "Hotel / Pousada").forEach { (key, label) ->
          val selected = category == key
          Surface(
            color = if (selected) UberColors.Black else UberColors.SelectedRow,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { category = key },
          ) {
            Text(label, color = if (selected) UberColors.White else UberColors.Black, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
          }
        }
      }

      Spacer(Modifier.height(10.dp))
      OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome do estabelecimento") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Spacer(Modifier.height(8.dp))
      OutlinedTextField(value = neighborhood, onValueChange = { neighborhood = it }, label = { Text("Bairro em Matinhos") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Spacer(Modifier.height(8.dp))
      OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Endereço") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Spacer(Modifier.height(8.dp))
      OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("WhatsApp com DDD * (obrigatório)") },
        placeholder = { Text("Ex: 41999990000") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("commerce_profile_phone_input"),
      )
      Spacer(Modifier.height(8.dp))
      OutlinedTextField(value = pixKey, onValueChange = { pixKey = it }, label = { Text("Chave PIX") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      if (category != "hotel") {
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(value = deliveryFeeStr, onValueChange = { deliveryFeeStr = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Taxa entrega (R$)") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = etaStr, onValueChange = { etaStr = it.filter { c -> c.isDigit() } }, label = { Text("Tempo (min)") }, singleLine = true, modifier = Modifier.weight(1f))
        }
      }
      Spacer(Modifier.height(8.dp))
      OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())

      if (uiState.commerceNotice != null) {
        val isSuccess = uiState.commerceNotice.startsWith("✓")
        Spacer(Modifier.height(10.dp))
        Surface(
          color = (if (isSuccess) UberColors.EcoGreen else UberColors.ErrorRed).copy(alpha = 0.12f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = uiState.commerceNotice,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = if (isSuccess) UberColors.EcoGreen else UberColors.ErrorRed,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Spacer(Modifier.height(12.dp))
      Button(
        onClick = {
          viewModel.saveCommerceProfile(
            name = name,
            category = category,
            description = description,
            neighborhood = neighborhood,
            address = address,
            phone = phone,
            pixKey = pixKey,
            deliveryFeeBrl = deliveryFeeStr.toDoubleOrNull() ?: 5.0,
            etaMinutes = etaStr.toIntOrNull() ?: 30,
            isActive = existing?.isActive ?: true,
            imageUrl = logoUrl,
            bannerUrl = bannerUrl,
          )
        },
        enabled = !uiState.isSavingCommerce,
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("commerce_profile_save_button"),
      ) {
        Text(
          when {
            uiState.isSavingCommerce -> "Salvando..."
            existing == null -> "Salvar e Publicar Loja"
            else -> "Salvar Alterações"
          },
        )
      }

      Spacer(Modifier.height(12.dp))
      PaymentIntermediaryNotice(compact = true)

      Spacer(Modifier.height(10.dp))
      OutlinedButton(
        onClick = { viewModel.setUserRole(UserRole.Client) },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("commerce_switch_to_client_button"),
      ) {
        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Voltar para Modo Cliente", color = UberColors.Black)
      }

      Spacer(Modifier.height(8.dp))
      OutlinedButton(
        onClick = onSignOutClick,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Icon(Icons.Filled.Logout, contentDescription = null, tint = UberColors.ErrorRed, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Sair da Conta Google", color = UberColors.ErrorRed)
      }
    }
  }
}
