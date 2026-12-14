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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.PaymentIntermediaryNotice
import com.example.features.commerce.commerceCategoryLabel
import com.example.features.commerce.formatBrl
import com.example.model.ActiveSheetModal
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
  val commerces = uiState.filteredCommerces

  LazyColumn(
    modifier = Modifier.fillMaxSize().background(UberColors.White).padding(contentPadding),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = "Mytinhos · Matinhos",
        style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, letterSpacing = (-0.8).sp),
        color = UberColors.Black,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "Corridas com amigos, comida, bebidas, lojas e pousadas.",
        style = MaterialTheme.typography.bodyMedium,
        color = UberColors.SecondaryText,
      )
      Spacer(Modifier.height(14.dp))

      // Quick actions: Ride, Become Driver, Become Commerce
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
                viewModel.openWhereTo()
              }
              .testTag("service_tile_svc_ride"),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Icon(Icons.Filled.DirectionsCar, contentDescription = "Corrida", tint = UberColors.Black, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(8.dp))
            Text("Corrida", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text("Chamar motorista", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText, maxLines = 1)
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
                viewModel.openModal(ActiveSheetModal.BecomeDriverCheckout)
              }
              .testTag("service_tile_svc_become_driver"),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Icon(Icons.Filled.TwoWheeler, contentDescription = "Ser Motorista", tint = UberColors.Black, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(8.dp))
            Text("Motorista", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text("Plano R$ 50/mês", style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText, maxLines = 1)
          }
        }

        Surface(
          color = UberColors.Black,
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
          Column(modifier = Modifier.padding(12.dp)) {
            Icon(Icons.Filled.Storefront, contentDescription = "Sou Lojista", tint = UberColors.White, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(8.dp))
            Text("Lojista", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = UberColors.White)
            Text(
              text = if (uiState.myCommerceProfile != null && uiState.isAuthorizedCommerce) "Meu painel" else "Plano R$ 50/mês",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.White.copy(alpha = 0.78f),
              maxLines = 1,
            )
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      OutlinedTextField(
        value = uiState.commerceSearchQuery,
        onValueChange = { viewModel.setCommerceSearchQuery(it) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        placeholder = { Text("Buscar comida, bebida, loja, mercearia ou pousada...") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("commerce_search_input"),
      )

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CommerceCategoryFilter.entries.forEach { filter ->
          val selected = uiState.selectedCommerceCategory == filter
          Surface(
            color = if (selected) UberColors.Black else UberColors.SelectedRow,
            shape = RoundedCornerShape(20.dp),
            modifier =
              Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable { viewModel.setCommerceCategoryFilter(filter) }
                .testTag("commerce_filter_${filter.key}"),
          ) {
            Text(
              text = filter.label,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) UberColors.White else UberColors.Black,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            )
          }
        }
      }
    }

    if (commerces.isEmpty()) {
      item {
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("commerce_empty_state"),
        ) {
          Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Storefront, contentDescription = null, tint = UberColors.SecondaryText, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(8.dp))
            Text(
              text = "Nenhum estabelecimento encontrado",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Tem lanchonete, bebidas, loja, mercearia ou hotel em Matinhos? Assine o plano Lojista (R$ 50/mês) e receba pedidos direto.",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
            )
            Spacer(Modifier.height(12.dp))
            Button(
              onClick = { viewModel.openCommerceEntry() },
              colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("commerce_empty_register_button"),
            ) {
              Text("Cadastrar Minha Loja / Hotel")
            }
          }
        }
      }
    } else {
      items(commerces, key = { it.commerceId.ifBlank { it.id } }) { store ->
        val storeId = store.commerceId.ifBlank { store.id }
        val itemCount = uiState.itemsForCommerce(storeId).size
        Surface(
          color = UberColors.White,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, UberColors.Divider),
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.openModal(ActiveSheetModal.CommerceStoreDetail(store))
              }
              .testTag("commerce_card_$storeId"),
        ) {
          Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier.size(52.dp).clip(CircleShape).background(UberColors.SelectedRow),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = when (store.category) {
                  "food" -> Icons.Filled.Restaurant
                  "drinks" -> Icons.Filled.LocalBar
                  "market" -> Icons.Filled.LocalGroceryStore
                  "hotel" -> Icons.Filled.Hotel
                  else -> Icons.Filled.Storefront
                },
                contentDescription = store.name,
                tint = UberColors.Black,
                modifier = Modifier.size(26.dp),
              )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = store.name,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = UberColors.Black,
                  modifier = Modifier.weight(1f, fill = false),
                )
                Surface(
                  color = if (store.isActive) UberColors.EcoGreen.copy(alpha = 0.14f) else UberColors.ErrorRed.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text(
                    text = if (store.isActive) "Aberto" else "Fechado",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (store.isActive) UberColors.EcoGreen else UberColors.ErrorRed,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                  )
                }
              }
              Text(
                text = "${commerceCategoryLabel(store.category)} · ${store.neighborhood}",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.SecondaryText,
              )
              if (store.description.isNotBlank()) {
                Text(
                  text = store.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = UberColors.Black,
                  maxLines = 1,
                )
              }
              Spacer(Modifier.height(4.dp))
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.Star, contentDescription = null, tint = UberColors.StarGold, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(3.dp))
                  Text(String.format(Locale.US, "%.1f", store.rating), style = MaterialTheme.typography.labelSmall)
                }
                if (store.category == "hotel") {
                  Text(
                    text = if (itemCount > 0) "$itemCount quarto(s)" else "Sob consulta",
                    style = MaterialTheme.typography.labelSmall,
                    color = UberColors.UberBlue,
                  )
                } else {
                  Text("${store.etaMinutes} min", style = MaterialTheme.typography.labelSmall, color = UberColors.SecondaryText)
                  Text(
                    text = if (store.deliveryFeeBrl <= 0.0) "Entrega loja grátis" else "Entrega loja ${formatBrl(store.deliveryFeeBrl)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = UberColors.EcoGreen,
                  )
                }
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
