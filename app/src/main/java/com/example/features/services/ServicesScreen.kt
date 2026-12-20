package com.example.features.services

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.CommercePhoto
import com.example.components.PaymentIntermediaryNotice
import com.example.features.commerce.commerceCategoryLabel
import com.example.features.commerce.formatBrl
import com.example.firebase.FirestoreCommerce
import com.example.firebase.FirestoreCommerceItem
import com.example.model.ActiveSheetModal
import com.example.model.AppServiceSection
import com.example.model.CommerceCategoryFilter
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.util.Locale

@Composable
fun ServicesScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
) {
  val haptics = LocalHapticFeedback.current
  val section = uiState.selectedServiceSection

  val deliveryCommerces = uiState.filteredCommerces.filter { it.category != "hotel" }
  val hotelCommerces = uiState.commerces.filter { store ->
    val q = uiState.commerceSearchQuery.trim()
    store.category == "hotel" && (
      q.isEmpty() ||
        store.name.contains(q, ignoreCase = true) ||
        store.neighborhood.contains(q, ignoreCase = true) ||
        store.description.contains(q, ignoreCase = true)
      )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().background(UberColors.White).padding(contentPadding),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Top location bar & Separated 3-Pillar Service Switcher
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            Icons.Filled.LocationOn,
            contentDescription = null,
            tint = when (section) {
              AppServiceSection.Delivery -> UberColors.FoodRed
              AppServiceSection.Hotels -> UberColors.HotelIndigo
              AppServiceSection.Rides -> UberColors.Black
            },
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = if (uiState.userCurrentLocationName.startsWith("Localização atual")) {
              "Matinhos · PR"
            } else {
              uiState.userCurrentLocationName
            },
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable { viewModel.openCommerceEntry() },
        ) {
          Text(
            text = if (uiState.myCommerceProfile != null && uiState.isAuthorizedCommerce) "Minha Loja" else "Sou Parceiro",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      // Clean 3-pillar service separator: Delivery | Hotéis | Corridas
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          AppServiceSection.entries.forEach { tab ->
            val selected = section == tab
            val pillColor = when {
              !selected -> Color.Transparent
              tab == AppServiceSection.Delivery -> UberColors.FoodRed
              tab == AppServiceSection.Hotels -> UberColors.HotelIndigo
              else -> UberColors.Black
            }
            Surface(
              color = pillColor,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  viewModel.setServiceSection(tab)
                }
                .testTag("service_section_${tab.key}"),
            ) {
              Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text(
                  text = when (tab) {
                    AppServiceSection.Delivery -> "Delivery"
                    AppServiceSection.Hotels -> "Hotéis"
                    AppServiceSection.Rides -> "Corridas"
                  },
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = if (selected) UberColors.White else UberColors.SecondaryText,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }

    when (section) {
      AppServiceSection.Delivery -> {
        item {
          OutlinedTextField(
            value = uiState.commerceSearchQuery,
            onValueChange = { viewModel.setCommerceSearchQuery(it) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = UberColors.FoodRed) },
            placeholder = { Text("Buscar em restaurantes, bebidas, lojas...") },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().testTag("commerce_search_input"),
          )

          Spacer(Modifier.height(12.dp))

          // iFood-style visual story category shortcuts (Delivery categories only!)
          val deliveryCategories = listOf(
            CommerceCategoryFilter.All,
            CommerceCategoryFilter.Food,
            CommerceCategoryFilter.Drinks,
            CommerceCategoryFilter.Market,
            CommerceCategoryFilter.Stores,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            deliveryCategories.forEach { filter ->
              val selected = uiState.selectedCommerceCategory == filter
              val tileBg = when {
                selected -> UberColors.FoodRed
                filter == CommerceCategoryFilter.Food -> UberColors.FoodRedSoft
                filter == CommerceCategoryFilter.Drinks -> UberColors.AmberSoft
                filter == CommerceCategoryFilter.Market -> UberColors.EcoGreen.copy(alpha = 0.12f)
                filter == CommerceCategoryFilter.Stores -> UberColors.HotelIndigoSoft
                else -> UberColors.SelectedRow
              }
              val iconTint = if (selected) UberColors.White else when (filter) {
                CommerceCategoryFilter.Food -> UberColors.FoodRed
                CommerceCategoryFilter.Drinks -> UberColors.Black
                CommerceCategoryFilter.Market -> UberColors.EcoGreen
                CommerceCategoryFilter.Stores -> UberColors.HotelIndigo
                else -> UberColors.Black
              }
              val icon = when (filter) {
                CommerceCategoryFilter.Food -> Icons.Filled.Restaurant
                CommerceCategoryFilter.Drinks -> Icons.Filled.LocalBar
                CommerceCategoryFilter.Market -> Icons.Filled.LocalGroceryStore
                CommerceCategoryFilter.Stores -> Icons.Filled.ShoppingBag
                else -> Icons.Filled.Fastfood
              }
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { viewModel.setCommerceCategoryFilter(filter) }
                  .testTag("commerce_filter_${filter.key}"),
              ) {
                Box(
                  modifier = Modifier.size(62.dp).clip(RoundedCornerShape(16.dp)).background(tileBg),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(icon, contentDescription = filter.label, tint = iconTint, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                  text = filter.label,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  ),
                  color = if (selected) UberColors.FoodRed else UberColors.Black,
                )
              }
            }
          }
        }

        if (deliveryCommerces.isEmpty()) {
          item {
            EmptyCommerceStateCard(
              title = "Nenhuma loja encontrada nesta categoria",
              subtitle = "Tem restaurante, lanchonete, bebidas, mercearia ou loja em Matinhos? Cadastre seu negócio no plano R$ 50/mês.",
              buttonLabel = "Cadastrar Minha Loja",
              accentColor = UberColors.FoodRed,
              onClick = { viewModel.openCommerceEntry() },
            )
          }
        } else {
          val featured = deliveryCommerces.filter { it.isActive }.take(5)
          if (featured.isNotEmpty() && uiState.commerceSearchQuery.isBlank()) {
            item {
              Text(
                text = "Lojas em Destaque",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Spacer(Modifier.height(8.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(featured, key = { "feat_" + it.commerceId.ifBlank { it.id } }) { store ->
                  FeaturedDeliveryStoreCard(
                    store = store,
                    onClick = {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      viewModel.openModal(ActiveSheetModal.CommerceStoreDetail(store))
                    },
                  )
                }
              }
            }
          }

          item {
            Text(
              text = "Estabelecimentos em Matinhos",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = UberColors.Black,
            )
          }

          items(deliveryCommerces, key = { it.commerceId.ifBlank { it.id } }) { store ->
            val storeId = store.commerceId.ifBlank { store.id }
            val storeItems = uiState.itemsForCommerce(storeId)
            IfoodStyleStoreRowCard(
              store = store,
              previewItems = storeItems.take(4),
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.openModal(ActiveSheetModal.CommerceStoreDetail(store))
              },
            )
          }
        }
      }

      AppServiceSection.Hotels -> {
        item {
          OutlinedTextField(
            value = uiState.commerceSearchQuery,
            onValueChange = { viewModel.setCommerceSearchQuery(it) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = UberColors.HotelIndigo) },
            placeholder = { Text("Buscar hotel, pousada ou bairro em Matinhos...") },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().testTag("hotel_search_input"),
          )
          Spacer(Modifier.height(8.dp))
          Surface(
            color = UberColors.HotelIndigoSoft,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.Hotel, contentDescription = null, tint = UberColors.HotelIndigo, modifier = Modifier.size(22.dp))
              Spacer(Modifier.width(10.dp))
              Text(
                text = "Hospedagem direta em Matinhos e Caiobá. Escolha seu quarto e solicite a reserva direto com o hotel.",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.Black,
              )
            }
          }
        }

        if (hotelCommerces.isEmpty()) {
          item {
            EmptyCommerceStateCard(
              title = "Nenhum hotel ou pousada cadastrado ainda",
              subtitle = "Possui hotel ou pousada no litoral? Publique seus quartos e receba solicitações de diárias sem comissão por reserva.",
              buttonLabel = "Cadastrar Hotel / Pousada",
              accentColor = UberColors.HotelIndigo,
              onClick = { viewModel.openCommerceEntry() },
            )
          }
        } else {
          items(hotelCommerces, key = { "hotel_" + it.commerceId.ifBlank { it.id } }) { hotel ->
            val hotelId = hotel.commerceId.ifBlank { hotel.id }
            val rooms = uiState.itemsForCommerce(hotelId)
            HotelShowcaseCard(
              hotel = hotel,
              rooms = rooms,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.openModal(ActiveSheetModal.CommerceStoreDetail(hotel))
              },
            )
          }
        }
      }

      AppServiceSection.Rides -> {
        item {
          Text(
            text = "Mobilidade · Corridas com Amigos",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Peça corridas apenas com motoristas amigos vinculados pelo QR Code ou código em Matinhos.",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )
          Spacer(Modifier.height(12.dp))

          Surface(
            color = UberColors.Black,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.openWhereTo()
              }
              .testTag("service_tile_svc_ride"),
          ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.DirectionsCar, contentDescription = "Corrida", tint = UberColors.White, modifier = Modifier.size(30.dp))
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("Chamar Corrida Agora", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.White)
                Text(
                  text = if (uiState.hasAcceptedFriend || !uiState.requiresAcceptedFriendGate) {
                    "Com ${uiState.selectedProduct.driver.name} (${uiState.selectedProduct.driver.vehicleModel})"
                  } else {
                    "Vincule um motorista amigo para liberar"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = UberColors.White.copy(alpha = 0.8f),
                )
              }
            }
          }

          Spacer(Modifier.height(10.dp))

          OutlinedButton(
            onClick = { viewModel.openModal(ActiveSheetModal.ManageFriends) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
          ) {
            Icon(Icons.Filled.Group, contentDescription = null, tint = UberColors.Black)
            Spacer(Modifier.width(8.dp))
            Text("Gerenciar Motoristas Amigos / QR Code", color = UberColors.Black)
          }

          Spacer(Modifier.height(18.dp))
          Text(
            text = "Área de Parceiros (R$ 50/mês)",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
          Spacer(Modifier.height(8.dp))

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
              color = UberColors.SelectedRow,
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.openModal(ActiveSheetModal.BecomeDriverCheckout)
                  }
                  .testTag("service_tile_svc_become_driver"),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Icon(Icons.Filled.TwoWheeler, contentDescription = "Ser Motorista", tint = UberColors.Black, modifier = Modifier.size(26.dp))
                Spacer(Modifier.height(8.dp))
                Text("Ser Motorista", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text("Plano R$ 50/mês", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
              }
            }

            Surface(
              color = UberColors.SelectedRow,
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.openCommerceEntry()
                  }
                  .testTag("service_tile_svc_become_commerce"),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Icon(Icons.Filled.Storefront, contentDescription = "Sou Lojista", tint = UberColors.FoodRed, modifier = Modifier.size(26.dp))
                Spacer(Modifier.height(8.dp))
                Text("Sou Lojista / Hotel", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(
                  text = if (uiState.myCommerceProfile != null && uiState.isAuthorizedCommerce) "Abrir meu painel" else "Plano R$ 50/mês",
                  style = MaterialTheme.typography.bodySmall,
                  color = UberColors.SecondaryText,
                )
              }
            }
          }
        }
      }
    }

    item {
      Spacer(Modifier.height(6.dp))
      PaymentIntermediaryNotice(compact = false)
    }
  }
}

@Composable
private fun FeaturedDeliveryStoreCard(
  store: FirestoreCommerce,
  onClick: () -> Unit,
) {
  val storeId = store.commerceId.ifBlank { store.id }
  Surface(
    color = UberColors.White,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, UberColors.Divider),
    modifier = Modifier
      .width(172.dp)
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("featured_commerce_$storeId"),
  ) {
    Column {
      Box(modifier = Modifier.fillMaxWidth().height(92.dp).background(UberColors.FoodRedSoft)) {
        CommercePhoto(
          imageUrl = store.bannerUrl.ifBlank { store.imageUrl },
          contentDescription = store.name,
          modifier = Modifier.fillMaxSize(),
          fallback = {
            Icon(
              imageVector = categoryIcon(store.category),
              contentDescription = store.name,
              tint = UberColors.FoodRed,
              modifier = Modifier.size(34.dp),
            )
          },
        )
        Surface(
          color = UberColors.White,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
        ) {
          Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = UberColors.StarGold, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(2.dp))
            Text(String.format(Locale.US, "%.1f", store.rating), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
          }
        }
      }
      Column(modifier = Modifier.padding(10.dp)) {
        Text(
          text = store.name,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${store.etaMinutes} min · ${if (store.deliveryFeeBrl <= 0.0) "Entrega grátis" else formatBrl(store.deliveryFeeBrl)}",
          style = MaterialTheme.typography.labelSmall,
          color = if (store.deliveryFeeBrl <= 0.0) UberColors.EcoGreen else UberColors.SecondaryText,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun IfoodStyleStoreRowCard(
  store: FirestoreCommerce,
  previewItems: List<FirestoreCommerceItem>,
  onClick: () -> Unit,
) {
  val storeId = store.commerceId.ifBlank { store.id }
  Surface(
    color = UberColors.White,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, UberColors.Divider),
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .testTag("commerce_card_$storeId"),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        CommercePhoto(
          imageUrl = store.imageUrl.ifBlank { store.bannerUrl },
          contentDescription = store.name,
          modifier = Modifier.size(76.dp).clip(RoundedCornerShape(16.dp)).background(UberColors.SelectedRow),
          fallback = {
            Icon(
              imageVector = categoryIcon(store.category),
              contentDescription = store.name,
              tint = UberColors.FoodRed,
              modifier = Modifier.size(30.dp),
            )
          },
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = store.name,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = UberColors.Black,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (!store.isActive) {
              Surface(
                color = UberColors.ErrorRed.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = "Fechado",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = UberColors.ErrorRed,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }
          Spacer(Modifier.height(2.dp))
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = UberColors.StarGold, modifier = Modifier.size(14.dp))
            Text(
              text = String.format(Locale.US, "%.1f", store.rating),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = UberColors.Black,
            )
            Text("·", color = UberColors.SecondaryText)
            Text(
              text = "${commerceCategoryLabel(store.category)} · ${store.neighborhood}",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (store.description.isNotBlank()) {
            Text(
              text = store.description,
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(Modifier.height(5.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "${store.etaMinutes}-${store.etaMinutes + 10} min",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
              color = UberColors.SecondaryText,
            )
            Text("·", color = UberColors.SecondaryText)
            Text(
              text = if (store.deliveryFeeBrl <= 0.0) "Entrega grátis" else "Entrega ${formatBrl(store.deliveryFeeBrl)}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = if (store.deliveryFeeBrl <= 0.0) UberColors.EcoGreen else UberColors.Black,
            )
          }
        }
      }

      if (previewItems.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          previewItems.forEach { item ->
            Surface(
              color = UberColors.SelectedRow,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.width(126.dp),
            ) {
              Row(modifier = Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                CommercePhoto(
                  imageUrl = item.imageUrl,
                  contentDescription = item.name,
                  modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(UberColors.White),
                  fallback = {
                    Icon(Icons.Filled.Fastfood, contentDescription = null, tint = UberColors.SubtleGrey, modifier = Modifier.size(18.dp))
                  },
                )
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = formatBrl(item.priceBrl),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = UberColors.EcoGreen,
                  )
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
private fun HotelShowcaseCard(
  hotel: FirestoreCommerce,
  rooms: List<FirestoreCommerceItem>,
  onClick: () -> Unit,
) {
  val hotelId = hotel.commerceId.ifBlank { hotel.id }
  val minRate = rooms.minOfOrNull { it.priceBrl }
  Surface(
    color = UberColors.White,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, UberColors.Divider),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("commerce_card_$hotelId"),
  ) {
    Column {
      Box(modifier = Modifier.fillMaxWidth().height(132.dp).background(UberColors.HotelIndigoSoft)) {
        CommercePhoto(
          imageUrl = hotel.bannerUrl.ifBlank { hotel.imageUrl },
          contentDescription = hotel.name,
          modifier = Modifier.fillMaxSize(),
          fallback = {
            Icon(Icons.Filled.Hotel, contentDescription = hotel.name, tint = UberColors.HotelIndigo, modifier = Modifier.size(44.dp))
          },
        )
        Surface(
          color = UberColors.White,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
        ) {
          Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = UberColors.StarGold, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            Text(String.format(Locale.US, "%.1f", hotel.rating), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
          }
        }
      }
      Column(modifier = Modifier.padding(14.dp)) {
        Text(hotel.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Text("${hotel.neighborhood} · Matinhos - PR", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
        if (hotel.description.isNotBlank()) {
          Spacer(Modifier.height(4.dp))
          Text(hotel.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = when {
              minRate != null -> "Diárias a partir de ${formatBrl(minRate)}"
              rooms.isNotEmpty() -> "${rooms.size} quarto(s)"
              else -> "Consultar diárias"
            },
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = UberColors.HotelIndigo,
          )
          Surface(color = UberColors.HotelIndigo, shape = RoundedCornerShape(10.dp)) {
            Text(
              text = "Ver Quartos",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = UberColors.White,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyCommerceStateCard(
  title: String,
  subtitle: String,
  buttonLabel: String,
  accentColor: Color,
  onClick: () -> Unit,
) {
  Surface(
    color = UberColors.SelectedRow,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().testTag("commerce_empty_state"),
  ) {
    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      Icon(Icons.Filled.Storefront, contentDescription = null, tint = UberColors.SecondaryText, modifier = Modifier.size(34.dp))
      Spacer(Modifier.height(8.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.SecondaryText,
      )
      Spacer(Modifier.height(12.dp))
      Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = UberColors.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("commerce_empty_register_button"),
      ) {
        Text(buttonLabel)
      }
    }
  }
}

private fun categoryIcon(category: String) = when (category) {
  "food" -> Icons.Filled.Restaurant
  "drinks" -> Icons.Filled.LocalBar
  "market" -> Icons.Filled.LocalGroceryStore
  "hotel" -> Icons.Filled.Hotel
  else -> Icons.Filled.Storefront
}
