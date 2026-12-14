package com.example.features.commerce

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.components.CommercePhoto
import com.example.components.PaymentIntermediaryNotice
import com.example.data.ImagePickerUtils
import com.example.firebase.FirestoreCommerce
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.net.URLEncoder
import java.util.Locale
import kotlinx.coroutines.launch

fun formatBrl(amount: Double): String =
  "R$ " + String.format(Locale("pt", "BR"), "%.2f", amount)

fun commerceCategoryLabel(category: String): String = when (category) {
  "food" -> "Comida & Lanchonete"
  "drinks" -> "Bebidas & Conveniência"
  "market" -> "Mercearia & Mercado"
  "hotel" -> "Hotel & Pousada"
  "service" -> "Loja & Produtos"
  else -> "Comércio Local"
}

@Composable
fun CommerceStoreDetailSheet(
  commerce: FirestoreCommerce,
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val items = uiState.itemsForCommerce(commerce.commerceId.ifBlank { commerce.id })
  val isHotel = commerce.category == "hotel"

  var pixCopied by remember { mutableStateOf(false) }
  var notes by remember { mutableStateOf("") }
  var paymentMethod by remember(isHotel) { mutableStateOf("Pix Direto") }
  var selectedSectionFilter by remember(commerce.commerceId) { mutableStateOf("Tudo") }

  // Food / market cart state
  val cartQuantities = remember(commerce.commerceId) { mutableStateMapOf<String, Int>() }
  var orderType by remember { mutableStateOf("delivery") }
  var deliveryAddress by remember(uiState.userCurrentLocationName) {
    mutableStateOf(
      if (uiState.userCurrentLocationName.startsWith("Localização atual")) "Matinhos - PR"
      else uiState.userCurrentLocationName,
    )
  }
  var customOrderText by remember { mutableStateOf("") }

  // Hotel reservation state
  var selectedRoomId by remember(items) { mutableStateOf(items.firstOrNull()?.id ?: "") }
  var checkInDate by remember { mutableStateOf("Hoje") }
  var checkOutDate by remember { mutableStateOf("Amanhã") }
  var nightsCount by remember { mutableIntStateOf(1) }
  var guestsCount by remember { mutableIntStateOf(2) }

  val selectedRoom = items.firstOrNull { it.id == selectedRoomId } ?: items.firstOrNull()
  val itemsSubtotal = items.sumOf { (cartQuantities[it.id] ?: 0) * it.priceBrl }
  val totalCartCount = items.sumOf { cartQuantities[it.id] ?: 0 }
  val deliveryFee = if (!isHotel && orderType == "delivery") commerce.deliveryFeeBrl else 0.0
  val totalBrl = if (isHotel) {
    (selectedRoom?.priceBrl ?: 0.0) * nightsCount
  } else {
    itemsSubtotal + deliveryFee
  }

  val sectionTitles = remember(items) {
    listOf("Tudo") + items.map { it.categoryName.ifBlank { "Cardápio" } }.distinct()
  }
  val visibleItems = remember(items, selectedSectionFilter) {
    if (selectedSectionFilter == "Tudo") items
    else items.filter { it.categoryName.ifBlank { "Cardápio" } == selectedSectionFilter }
  }
  val groupedItems = remember(visibleItems) {
    visibleItems.groupBy { it.categoryName.ifBlank { "Destaques" } }
  }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .heightIn(max = 600.dp)
        .verticalScroll(rememberScrollState()),
  ) {
    // iFood-style Cover Banner + Overlapping Logo Header
    Box(modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(126.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(
            Brush.linearGradient(
              colors = if (isHotel) {
                listOf(UberColors.HotelIndigo, UberColors.Black)
              } else {
                listOf(UberColors.FoodRed, UberColors.Black)
              },
            ),
          ),
      ) {
        CommercePhoto(
          imageUrl = commerce.bannerUrl.ifBlank { commerce.imageUrl },
          contentDescription = commerce.name,
          modifier = Modifier.fillMaxSize(),
          fallback = {
            Icon(
              imageVector = when (commerce.category) {
                "food" -> Icons.Filled.Restaurant
                "drinks" -> Icons.Filled.LocalBar
                "market" -> Icons.Filled.LocalGroceryStore
                "hotel" -> Icons.Filled.Hotel
                else -> Icons.Filled.Storefront
              },
              contentDescription = commerce.name,
              tint = UberColors.White.copy(alpha = 0.35f),
              modifier = Modifier.size(56.dp),
            )
          },
        )
        Surface(
          color = if (commerce.isActive) UberColors.EcoGreen else UberColors.ErrorRed,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
        ) {
          Text(
            text = if (commerce.isActive) "Aberto" else "Fechado",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = UberColors.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      // Circular store logo overlapping banner
      Surface(
        shape = CircleShape,
        color = UberColors.White,
        shadowElevation = 4.dp,
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(start = 14.dp)
          .offset(y = 26.dp)
          .size(64.dp)
          .border(2.5.dp, UberColors.White, CircleShape),
      ) {
        CommercePhoto(
          imageUrl = commerce.imageUrl.ifBlank { commerce.bannerUrl },
          contentDescription = commerce.name,
          modifier = Modifier.fillMaxSize().clip(CircleShape),
          fallback = {
            Box(
              modifier = Modifier.fillMaxSize().background(UberColors.SelectedRow),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = when (commerce.category) {
                  "food" -> Icons.Filled.Restaurant
                  "drinks" -> Icons.Filled.LocalBar
                  "market" -> Icons.Filled.LocalGroceryStore
                  "hotel" -> Icons.Filled.Hotel
                  else -> Icons.Filled.Storefront
                },
                contentDescription = commerce.name,
                tint = UberColors.Black,
                modifier = Modifier.size(28.dp),
              )
            }
          },
        )
      }
    }

    Spacer(Modifier.height(34.dp))

    Text(commerce.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
    Spacer(Modifier.height(2.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Star, contentDescription = null, tint = UberColors.StarGold, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(3.dp))
        Text(
          String.format(Locale.US, "%.1f", commerce.rating),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        )
      }
      Text("·", color = UberColors.SecondaryText)
      Text(
        text = "${commerceCategoryLabel(commerce.category)} · ${commerce.neighborhood}",
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.SecondaryText,
      )
    }

    if (!isHotel) {
      Spacer(Modifier.height(6.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(8.dp)) {
          Text(
            text = "${commerce.etaMinutes}-${commerce.etaMinutes + 10} min",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = UberColors.Black,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Surface(
          color = if (commerce.deliveryFeeBrl <= 0.0) UberColors.EcoGreen.copy(alpha = 0.14f) else UberColors.SelectedRow,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = if (commerce.deliveryFeeBrl <= 0.0) "Entrega grátis" else "Entrega ${formatBrl(commerce.deliveryFeeBrl)}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (commerce.deliveryFeeBrl <= 0.0) UberColors.EcoGreen else UberColors.Black,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }

    if (commerce.description.isNotBlank() || commerce.address.isNotBlank()) {
      Spacer(Modifier.height(8.dp))
      if (commerce.description.isNotBlank()) {
        Text(commerce.description, style = MaterialTheme.typography.bodyMedium, color = UberColors.Black)
      }
      if (commerce.address.isNotBlank()) {
        Text("Endereço: ${commerce.address}", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
      }
    }

    if (commerce.pixKey.isNotBlank() || commerce.phone.isNotBlank()) {
      Spacer(Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (commerce.phone.isNotBlank()) {
          OutlinedButton(
            onClick = {
              val msg = "Olá ${commerce.name}! Vi seu espaço no app Mytinhos."
              val url = "https://api.whatsapp.com/send?phone=${commerce.phone}&text=${URLEncoder.encode(msg, "UTF-8")}"
              try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
              } catch (_: Exception) {}
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
          ) {
            Text("WhatsApp", color = UberColors.Black)
          }
        }
        if (commerce.pixKey.isNotBlank()) {
          OutlinedButton(
            onClick = {
              clipboard.setText(AnnotatedString(commerce.pixKey))
              pixCopied = true
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp), tint = UberColors.Black)
            Spacer(Modifier.width(4.dp))
            Text(if (pixCopied) "PIX Copiado" else "Copiar PIX", color = UberColors.Black)
          }
        }
      }
    }

    Spacer(Modifier.height(14.dp))
    HorizontalDivider(color = UberColors.Divider)
    Spacer(Modifier.height(12.dp))

    if (isHotel) {
      Text("Quartos & Acomodações", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
      Spacer(Modifier.height(8.dp))
      if (items.isEmpty()) {
        Text(
          "Este hotel ainda não cadastrou diárias fixas. Envie sua solicitação de reserva abaixo para confirmação.",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )
      } else {
        items.forEach { room ->
          val isSelected = selectedRoom?.id == room.id
          Surface(
            color = if (isSelected) UberColors.HotelIndigo else UberColors.SelectedRow,
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { selectedRoomId = room.id }
                .testTag("commerce_room_${room.id}"),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CommercePhoto(
                imageUrl = room.imageUrl,
                contentDescription = room.name,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)).background(UberColors.White),
                fallback = {
                  Icon(
                    Icons.Filled.Hotel,
                    contentDescription = null,
                    tint = if (isSelected) UberColors.HotelIndigo else UberColors.SecondaryText,
                    modifier = Modifier.size(26.dp),
                  )
                },
              )
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = room.name,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (isSelected) UberColors.White else UberColors.Black,
                )
                if (room.description.isNotBlank()) {
                  Text(
                    text = room.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) UberColors.White.copy(alpha = 0.85f) else UberColors.SecondaryText,
                    maxLines = 2,
                  )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                  text = "${formatBrl(room.priceBrl)}/noite",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = if (isSelected) UberColors.StarGold else UberColors.EcoGreen,
                )
              }
            }
          }
        }
      }

      Spacer(Modifier.height(12.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = checkInDate,
          onValueChange = { checkInDate = it },
          label = { Text("Check-in") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("hotel_checkin_input"),
        )
        OutlinedTextField(
          value = checkOutDate,
          onValueChange = { checkOutDate = it },
          label = { Text("Check-out") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("hotel_checkout_input"),
        )
      }
      Spacer(Modifier.height(10.dp))

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
          Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Diárias", style = MaterialTheme.typography.labelSmall, color = UberColors.SecondaryText)
              Text("$nightsCount", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            IconButton(onClick = { if (nightsCount > 1) nightsCount-- }, modifier = Modifier.size(36.dp)) {
              Icon(Icons.Filled.Remove, contentDescription = "Diminuir diárias")
            }
            IconButton(onClick = { if (nightsCount < 30) nightsCount++ }, modifier = Modifier.size(36.dp)) {
              Icon(Icons.Filled.Add, contentDescription = "Aumentar diárias")
            }
          }
        }
        Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
          Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Hóspedes", style = MaterialTheme.typography.labelSmall, color = UberColors.SecondaryText)
              Text("$guestsCount", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            IconButton(onClick = { if (guestsCount > 1) guestsCount-- }, modifier = Modifier.size(36.dp)) {
              Icon(Icons.Filled.Remove, contentDescription = "Diminuir hóspedes")
            }
            IconButton(onClick = { if (guestsCount < 15) guestsCount++ }, modifier = Modifier.size(36.dp)) {
              Icon(Icons.Filled.Add, contentDescription = "Aumentar hóspedes")
            }
          }
        }
      }
    } else {
      // iFood-style Section Filter Pills
      if (sectionTitles.size > 2) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          sectionTitles.forEach { sec ->
            val selected = selectedSectionFilter == sec
            Surface(
              color = if (selected) UberColors.FoodRed else UberColors.SelectedRow,
              shape = RoundedCornerShape(20.dp),
              modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable { selectedSectionFilter = sec },
            ) {
              Text(
                text = sec,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) UberColors.White else UberColors.Black,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              )
            }
          }
        }
        Spacer(Modifier.height(12.dp))
      }

      if (items.isEmpty()) {
        OutlinedTextField(
          value = customOrderText,
          onValueChange = { customOrderText = it },
          label = { Text("Descreva seu pedido para ${commerce.name}") },
          placeholder = { Text("Ex: 2 X-Salada, 1 Coca-Cola 2L...") },
          modifier = Modifier.fillMaxWidth().testTag("commerce_custom_order_input"),
        )
      } else {
        groupedItems.forEach { (sectionName, sectionItems) ->
          Text(
            text = sectionName,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
            modifier = Modifier.padding(vertical = 6.dp),
          )
          sectionItems.forEach { item ->
            val qty = cartQuantities[item.id] ?: 0
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { cartQuantities[item.id] = qty + 1 }
                .padding(vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              // Left column: name, 2-line description, price
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                  text = item.name,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = UberColors.Black,
                )
                if (item.description.isNotBlank()) {
                  Spacer(Modifier.height(3.dp))
                  Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = UberColors.SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                  text = formatBrl(item.priceBrl),
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = UberColors.EcoGreen,
                )
              }

              // Right column: iFood-style product photo + floating + / - qty + controls
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(86.dp)) {
                  CommercePhoto(
                    imageUrl = item.imageUrl,
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(UberColors.SelectedRow),
                    fallback = {
                      Icon(
                        imageVector = when (commerce.category) {
                          "drinks" -> Icons.Filled.LocalBar
                          "market" -> Icons.Filled.LocalGroceryStore
                          "service" -> Icons.Filled.ShoppingBag
                          else -> Icons.Filled.Fastfood
                        },
                        contentDescription = null,
                        tint = UberColors.SubtleGrey,
                        modifier = Modifier.size(30.dp),
                      )
                    },
                  )
                  if (qty == 0) {
                    Surface(
                      color = UberColors.White,
                      shape = CircleShape,
                      shadowElevation = 3.dp,
                      modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { cartQuantities[item.id] = 1 }
                        .testTag("commerce_item_add_${item.id}"),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Add, contentDescription = "Adicionar ${item.name}", tint = UberColors.FoodRed, modifier = Modifier.size(20.dp))
                      }
                    }
                  }
                }
                if (qty > 0) {
                  Spacer(Modifier.height(6.dp))
                  Surface(
                    color = UberColors.FoodRed,
                    shape = RoundedCornerShape(18.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                      IconButton(
                        onClick = {
                          val next = qty - 1
                          if (next <= 0) cartQuantities.remove(item.id) else cartQuantities[item.id] = next
                        },
                        modifier = Modifier.size(28.dp).testTag("commerce_item_remove_${item.id}"),
                      ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Remover ${item.name}", tint = UberColors.White, modifier = Modifier.size(16.dp))
                      }
                      Text(
                        text = "$qty",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = UberColors.White,
                        modifier = Modifier.padding(horizontal = 6.dp),
                      )
                      IconButton(
                        onClick = { cartQuantities[item.id] = qty + 1 },
                        modifier = Modifier.size(28.dp).testTag("commerce_item_add_${item.id}"),
                      ) {
                        Icon(Icons.Filled.Add, contentDescription = "Adicionar ${item.name}", tint = UberColors.White, modifier = Modifier.size(16.dp))
                      }
                    }
                  }
                }
              }
            }
            HorizontalDivider(color = UberColors.Divider)
          }
        }
      }

      if (totalCartCount > 0) {
        Spacer(Modifier.height(10.dp))
        Surface(
          color = UberColors.FoodRedSoft,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("commerce_cart_summary_bar"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = UberColors.FoodRed, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Sacola · $totalCartCount ${if (totalCartCount == 1) "item" else "itens"}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
            }
            Text(
              text = formatBrl(itemsSubtotal),
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = UberColors.FoodRed,
            )
          }
        }
      }

      Spacer(Modifier.height(12.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("delivery" to "Entrega", "pickup" to "Retirar no Local").forEach { (typeKey, label) ->
          val selected = orderType == typeKey
          Surface(
            color = if (selected) UberColors.Black else UberColors.SelectedRow,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { orderType = typeKey },
          ) {
            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
              Text(label, color = if (selected) UberColors.White else UberColors.Black, style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }

      if (orderType == "delivery") {
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = deliveryAddress,
          onValueChange = { deliveryAddress = it },
          label = { Text("Endereço de entrega em Matinhos") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("commerce_delivery_address_input"),
        )
      }
    }

    Spacer(Modifier.height(10.dp))
    PaymentIntermediaryNotice(compact = true)

    Spacer(Modifier.height(8.dp))
    Text("Pagamento", style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(6.dp))
    val paymentOptions = if (isHotel) listOf("Pix Direto", "Pagar no Check-in", "Cartão na Pousada") else listOf("Pix Direto", "Dinheiro", "Cartão na Entrega")
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      paymentOptions.forEach { option ->
        val selected = paymentMethod == option
        Surface(
          color = if (selected) UberColors.Black else UberColors.SelectedRow,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { paymentMethod = option },
        ) {
          Text(
            text = option,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) UberColors.White else UberColors.Black,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it },
      label = { Text("Observações (troco, ponto de referência, etc.)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    if (!commerce.isActive) {
      Spacer(Modifier.height(10.dp))
      Surface(color = UberColors.ErrorRed.copy(alpha = 0.1f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "Este estabelecimento está fechado no momento. Você ainda pode consultar ou falar no WhatsApp.",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.ErrorRed,
          modifier = Modifier.padding(10.dp),
        )
      }
    }

    Spacer(Modifier.height(14.dp))
    if (isHotel) {
      val roomSummary = selectedRoom?.let { "${it.name} (${nightsCount} diária(s))" } ?: "Solicitação de hospedagem (${nightsCount} diária(s))"
      Button(
        onClick = {
          viewModel.placeCommerceOrder(
            commerce = commerce,
            orderType = "reservation",
            itemsSummary = roomSummary,
            totalBrl = totalBrl,
            deliveryAddress = commerce.address.ifBlank { commerce.neighborhood },
            checkInDate = checkInDate,
            checkOutDate = checkOutDate,
            guestsCount = guestsCount,
            notes = notes,
            paymentMethod = paymentMethod,
            needsDriverDelivery = false,
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.HotelIndigo, contentColor = UberColors.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("commerce_submit_reservation_button"),
      ) {
        Text(
          text = if (totalBrl > 0.0) "Solicitar Reserva · ${formatBrl(totalBrl)}" else "Solicitar Reserva",
          style = MaterialTheme.typography.titleMedium,
        )
      }
    } else {
      val cartSummary = items
        .mapNotNull { item ->
          val qty = cartQuantities[item.id] ?: 0
          if (qty > 0) "${qty}x ${item.name}" else null
        }
        .joinToString(", ")
      val finalSummary = cartSummary.ifBlank { customOrderText.trim() }
      Button(
        onClick = {
          if (finalSummary.isNotBlank()) {
            viewModel.placeCommerceOrder(
              commerce = commerce,
              orderType = orderType,
              itemsSummary = finalSummary,
              totalBrl = totalBrl,
              deliveryAddress = if (orderType == "pickup") "Retirada em ${commerce.name}" else deliveryAddress,
              notes = notes,
              paymentMethod = paymentMethod,
              needsDriverDelivery = false,
            )
          }
        },
        enabled = finalSummary.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.FoodRed, contentColor = UberColors.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("commerce_submit_order_button"),
      ) {
        Text(
          text = if (totalBrl > 0.0) "Enviar Pedido · ${formatBrl(totalBrl)}" else "Enviar Pedido",
          style = MaterialTheme.typography.titleMedium,
        )
      }
    }
    Spacer(Modifier.height(8.dp))
  }
}

@Composable
fun BecomeCommerceCheckoutSheet(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val pixKey = "r.tobias@hotmail.com.br"
  var userPhoneInput by remember(uiState.rider.phone) { mutableStateOf(uiState.rider.phone) }
  var storeNameInput by remember { mutableStateOf("") }
  var storeCategory by remember { mutableStateOf("food") }
  var copiedToast by remember { mutableStateOf(false) }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .heightIn(max = 560.dp)
        .verticalScroll(rememberScrollState()),
  ) {
    Text(
      text = "Ser Lojista ou Hotel (30 Dias)",
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = "Plano mensal de R$ 50,00 sem comissão por venda. Os pedidos e entregas são por conta da loja. Como não usamos gateway, o PIX vai direto ao administrador que confere no banco e libera seu painel no Mytinhos.",
      style = MaterialTheme.typography.bodyMedium,
      color = UberColors.SecondaryText,
    )
    Spacer(Modifier.height(14.dp))

    Surface(
      color = UberColors.SelectedRow,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Check, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(6.dp))
          Text("Plano Lojista / Hotel: R$ 50,00 / 30 dias", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Text(
          "• Painel estilo iFood para comida, bebidas, lojas e hotéis\n• Catálogo com fotos e importação rápida do iFood / 99Food\n• Pedidos e reservas em tempo real (entrega por conta da loja)",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )
      }
    }

    Spacer(Modifier.height(14.dp))
    Text("Dados para Pagamento PIX", style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(6.dp))

    Surface(
      color = UberColors.SelectedRow,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Chave PIX (E-mail):", style = MaterialTheme.typography.labelSmall, color = UberColors.SecondaryText)
            Text(pixKey, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
            Spacer(Modifier.height(2.dp))
            Text("Titular: Raul Tobias", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
          }
          Button(
            onClick = {
              clipboard.setText(AnnotatedString(pixKey))
              copiedToast = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (copiedToast) "Copiado!" else "Copiar", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }

    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
      value = userPhoneInput,
      onValueChange = { userPhoneInput = it },
      label = { Text("WhatsApp da loja / hotel com DDD * (obrigatório)") },
      placeholder = { Text("Ex: 41999990000") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("become_commerce_phone_input"),
    )
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
      value = storeNameInput,
      onValueChange = { storeNameInput = it },
      label = { Text("Nome da sua loja ou hotel (opcional)") },
      placeholder = { Text("Ex: Lanchonete Caiobá / Pousada Sol") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("become_commerce_store_name_input"),
    )
    Spacer(Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(
        "food" to "Comida",
        "drinks" to "Bebidas",
        "market" to "Mercearia",
        "service" to "Loja",
        "hotel" to "Hotel / Pousada",
      ).forEach { (key, label) ->
        val selected = storeCategory == key
        Surface(
          color = if (selected) UberColors.Black else UberColors.SelectedRow,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { storeCategory = key },
        ) {
          Text(
            text = label,
            color = if (selected) UberColors.White else UberColors.Black,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          )
        }
      }
    }

    if (uiState.commercePixRequestNotice != null || uiState.myPendingCommercePix) {
      val noticeText = uiState.commercePixRequestNotice
        ?: "✓ Sua solicitação PIX de R$ 50 já foi enviada e está aguardando conferência do administrador."
      val isError = noticeText.startsWith("Obrigatório")
      Spacer(Modifier.height(10.dp))
      Surface(
        color = (if (isError) UberColors.ErrorRed else UberColors.EcoGreen).copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = noticeText,
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = if (isError) UberColors.ErrorRed else UberColors.EcoGreen,
          modifier = Modifier.padding(12.dp),
        )
      }
    }

    Spacer(Modifier.height(12.dp))
    PaymentIntermediaryNotice(compact = true)
    Spacer(Modifier.height(12.dp))

    OutlinedButton(
      onClick = {
        val userEmail = uiState.rider.email.ifBlank { uiState.currentUserEmail }
        val userName = uiState.rider.name.ifBlank { "Lojista" }
        val storeLine = if (storeNameInput.isNotBlank()) "\n• Loja: ${storeNameInput.trim()} (${commerceCategoryLabel(storeCategory)})" else ""
        val msg = "Olá Raul! Realizei o PIX de R$ 50,00 para ativar o plano de lojista/hotel no Mytinhos (30 dias).\n\n• Minha Conta/E-mail: $userEmail\n• Nome: $userName\n• WhatsApp: $userPhoneInput$storeLine\n\nSegue o comprovante para conferência e liberação do painel!"
        val encoded = URLEncoder.encode(msg, "UTF-8")
        val url = "https://api.whatsapp.com/send?text=$encoded"
        try {
          context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {}
      },
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_send_commerce_pix_whatsapp"),
    ) {
      Text("📱 Enviar Comprovante no WhatsApp do Admin", style = MaterialTheme.typography.labelLarge, color = UberColors.Black)
    }

    Spacer(Modifier.height(8.dp))

    Button(
      onClick = { viewModel.requestCommerceActivationViaPix(userPhoneInput, storeNameInput, storeCategory) },
      colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_become_commerce_button"),
    ) {
      Text("Já Fiz o PIX - Solicitar Liberação no App", style = MaterialTheme.typography.labelLarge)
    }
    Spacer(Modifier.height(8.dp))
  }
}

@Composable
fun BecomeCommerceSetupSheet(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val existing = uiState.myCommerceProfile
  var category by remember(existing) { mutableStateOf(existing?.category ?: "food") }
  var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
  var neighborhood by remember(existing) { mutableStateOf(existing?.neighborhood ?: "Caiobá") }
  var address by remember(existing) { mutableStateOf(existing?.address ?: "") }
  var phone by remember(existing) { mutableStateOf(existing?.phone ?: uiState.rider.phone) }
  var pixKey by remember(existing) { mutableStateOf(existing?.pixKey ?: "") }
  var deliveryFeeStr by remember(existing) { mutableStateOf((existing?.deliveryFeeBrl ?: 5.0).toString()) }
  var etaStr by remember(existing) { mutableStateOf((existing?.etaMinutes ?: 30).toString()) }
  var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
  var logoUrl by remember(existing) { mutableStateOf(existing?.imageUrl ?: "") }

  val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      scope.launch {
        ImagePickerUtils.uriToCompressedDataUri(context, uri, 260)?.let { logoUrl = it }
      }
    }
  }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .heightIn(max = 560.dp)
        .verticalScroll(rememberScrollState()),
  ) {
    Text(
      text = if (existing != null) "Minha Loja / Hotel no Mytinhos" else "Cadastrar Loja, Comércio ou Hotel",
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = "Receba pedidos de comida, bebidas, produtos de lojas ou reservas de quartos. Os pedidos e entregas são por conta da loja.",
      style = MaterialTheme.typography.bodySmall,
      color = UberColors.SecondaryText,
    )

    if (existing != null) {
      Spacer(Modifier.height(10.dp))
      Button(
        onClick = { viewModel.chooseCommerceMode() },
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.UberBlue, contentColor = UberColors.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_existing_commerce_dashboard"),
      ) {
        Text("Abrir Painel de ${existing.name}")
      }
    }

    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      CommercePhoto(
        imageUrl = logoUrl,
        contentDescription = "Logo",
        modifier = Modifier.size(52.dp).clip(CircleShape).background(UberColors.SelectedRow),
        fallback = { Icon(Icons.Filled.Storefront, contentDescription = null, tint = UberColors.Black) },
      )
      OutlinedButton(onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
        Text(if (logoUrl.isBlank()) "Escolher Logo" else "Trocar Logo", color = UberColors.Black)
      }
    }

    Spacer(Modifier.height(10.dp))
    Text("Tipo de negócio", style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(
        "food" to "Comida / Lanche",
        "drinks" to "Bebidas",
        "market" to "Mercearia",
        "service" to "Loja / Produtos",
        "hotel" to "Hotel / Pousada",
      ).forEach { (key, label) ->
        val selected = category == key
        Surface(
          color = if (selected) UberColors.Black else UberColors.SelectedRow,
          shape = RoundedCornerShape(16.dp),
          border = if (selected) null else BorderStroke(1.dp, UberColors.ChipBorder),
          modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { category = key }.testTag("commerce_category_$key"),
        ) {
          Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selected) {
              Icon(Icons.Filled.Check, contentDescription = null, tint = UberColors.White, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) UberColors.White else UberColors.Black)
          }
        }
      }
    }

    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
      value = name,
      onValueChange = { name = it },
      label = { Text("Nome do estabelecimento") },
      placeholder = { Text("Ex: Lanchonete Caiobá / Pousada Sol") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("commerce_setup_name_input"),
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedTextField(
        value = neighborhood,
        onValueChange = { neighborhood = it },
        label = { Text("Bairro") },
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
      OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("WhatsApp com DDD *") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("commerce_setup_phone_input"),
      )
    }
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
      value = address,
      onValueChange = { address = it },
      label = { Text("Endereço completo em Matinhos") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
      value = pixKey,
      onValueChange = { pixKey = it },
      label = { Text("Chave PIX para receber direto (opcional)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    if (category != "hotel") {
      Spacer(Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
          value = deliveryFeeStr,
          onValueChange = { deliveryFeeStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
          label = { Text("Taxa entrega (R$)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = etaStr,
          onValueChange = { etaStr = it.filter { ch -> ch.isDigit() } },
          label = { Text("Tempo médio (min)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }
    }
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
      value = description,
      onValueChange = { description = it },
      label = { Text("Descrição / Especialidade") },
      placeholder = { Text("Ex: Lanches artesanais, porções e entrega rápida") },
      modifier = Modifier.fillMaxWidth(),
    )

    if (uiState.commerceNotice != null) {
      Spacer(Modifier.height(8.dp))
      Text(uiState.commerceNotice, style = MaterialTheme.typography.bodySmall, color = UberColors.UberBlue)
    }

    Spacer(Modifier.height(14.dp))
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
        )
      },
      colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("commerce_setup_save_button"),
    ) {
      Text(if (existing != null) "Salvar e Abrir Painel" else "Cadastrar e Abrir Painel", style = MaterialTheme.typography.titleMedium)
    }
    Spacer(Modifier.height(8.dp))
  }
}
