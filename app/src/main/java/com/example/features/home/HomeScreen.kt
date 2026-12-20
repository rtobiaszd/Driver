package com.example.features.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.CommercePhoto
import com.example.components.UberWordmark
import com.example.features.commerce.formatBrl
import com.example.model.ActiveSheetModal
import com.example.model.CommerceCategoryFilter
import com.example.model.MainTab
import com.example.model.ServiceIconKey
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.util.Locale

@Composable
fun HomeScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
) {
  val haptics = LocalHapticFeedback.current
  val topSuggestions = uiState.services.take(4)
  val activeDriver = uiState.selectedProduct.driver
  val activeDeliveryStores = uiState.commerces.filter { it.category != "hotel" && it.isActive }.take(6)
  val hotelsCount = uiState.commerces.count { it.category == "hotel" }

  LazyColumn(
    modifier =
      Modifier
        .fillMaxSize()
        .background(UberColors.White)
        .padding(contentPadding),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
  ) {
    item {
      Spacer(Modifier.height(6.dp))
      UberWordmark(onLongPressReset = { viewModel.resetToLaunch() })
      Spacer(Modifier.height(10.dp))

      val hasFriend = uiState.hasAcceptedFriend || !uiState.requiresAcceptedFriendGate
      val activeRateStr = String.format(Locale("pt", "BR"), "%.2f", activeDriver.pricePerKm)

      // Active Driver Friend Banner
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(14.dp),
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { viewModel.openModal(ActiveSheetModal.ManageFriends) }
            .testTag("home_linked_driver_banner"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(UberColors.White),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(19.dp))
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (hasFriend) "Motorista Amigo: ${activeDriver.name}" else "Adicionar Motorista Amigo",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = UberColors.Black,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = if (hasFriend) {
                "${activeDriver.vehicleModel} · ${activeDriver.plate} · R$ $activeRateStr/km"
              } else {
                "Toque para vincular QR Code ou código e pedir corridas"
              },
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (hasFriend) "Amigos" else "Adicionar",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.UberBlue,
          )
        }
      }

      if (uiState.isSuperAdmin) {
        Spacer(Modifier.height(10.dp))
        val pendingPix = uiState.pendingAdminPixRequests.size
        Surface(
          color = UberColors.Black,
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { viewModel.chooseSuperAdminMode() }
              .testTag("home_super_admin_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier.size(36.dp).clip(CircleShape).background(UberColors.White.copy(alpha = 0.14f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = UberColors.StarGold, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Painel Admin Geral",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = UberColors.White,
              )
              Text(
                text = if (pendingPix > 0) "$pendingPix PIX pendente(s) · ${uiState.commerces.size} loja(s) no app"
                else "Gerenciar PIX, motoristas, lojas (${uiState.commerces.size}) e versão",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.White.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Abrir Painel Admin Geral", tint = UberColors.StarGold)
          }
        }
      }

      if (uiState.isAuthorizedCommerce && uiState.myCommerceProfile == null) {
        Spacer(Modifier.height(10.dp))
        Surface(
          color = UberColors.EcoGreen.copy(alpha = 0.14f),
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { viewModel.openCommerceEntry() }
              .testTag("home_setup_commerce_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.Storefront, contentDescription = null, tint = UberColors.EcoGreen, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Plano Lojista Liberado!",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Text(
                text = "Cadastre os dados da sua loja/hotel para aparecer para os clientes.",
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.SecondaryText,
              )
            }
            Text("Cadastrar", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UberColors.EcoGreen)
          }
        }
      }

      if (uiState.myPendingDriverPix || uiState.myPendingCommercePix) {
        Spacer(Modifier.height(10.dp))
        Surface(
          color = UberColors.UberBlue.copy(alpha = 0.10f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("home_pending_pix_banner"),
        ) {
          Text(
            text = "Solicitação PIX de R$ 50 em análise pelo Admin (r.tobias@hotmail.com.br). Assim que conferido no banco, seu acesso libera automaticamente.",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.UberBlue,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
          )
        }
      }

      val bannerMsg = uiState.firebaseSyncError ?: uiState.rideStatusNotice ?: uiState.commerceNotice
      val isErrBanner = uiState.firebaseSyncError != null
      if (bannerMsg != null) {
        Spacer(Modifier.height(10.dp))
        Surface(
          color = if (isErrBanner) UberColors.ErrorRed.copy(alpha = 0.12f) else UberColors.SelectedRow,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = bannerMsg,
              style = MaterialTheme.typography.bodySmall,
              color = if (isErrBanner) UberColors.ErrorRed else UberColors.Black,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = {
                viewModel.clearFirebaseError()
                viewModel.clearCommerceNotice()
              },
              modifier = Modifier.size(32.dp),
            ) {
              Icon(
                Icons.Filled.Close,
                contentDescription = "Fechar aviso",
                tint = if (isErrBanner) UberColors.ErrorRed else UberColors.SecondaryText,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      // Section 1: Mobilidade (Corridas com Amigos)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "1. Mobilidade · Corridas",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
        )
        Text(
          text = Brand.Copy.SEE_ALL,
          style = MaterialTheme.typography.labelLarge,
          color = UberColors.SecondaryText,
          modifier =
            Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable { viewModel.openRidesServicesSection() }
              .padding(horizontal = 8.dp, vertical = 4.dp)
              .testTag("home_see_all"),
        )
      }
      Spacer(Modifier.height(8.dp))

      // Big grey "Where to?" bar with white "Now" pill
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(UberColors.SelectedRow)
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              viewModel.openWhereTo()
            }
            .padding(start = 18.dp, end = 10.dp)
            .testTag("home_where_to_bar"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.Search,
          contentDescription = Brand.Copy.WHERE_TO,
          tint = UberColors.Black,
          modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
          text = Brand.Copy.WHERE_TO,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
          color = UberColors.Black,
          modifier = Modifier.weight(1f),
        )
        Surface(
          color = UberColors.White,
          shape = RoundedCornerShape(22.dp),
          modifier =
            Modifier
              .clip(RoundedCornerShape(22.dp))
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.openModal(ActiveSheetModal.PickupTime)
              }
              .testTag("home_now_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.Schedule,
              contentDescription = null,
              tint = UberColors.Black,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = uiState.pickupTimeLabel,
              style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
              color = UberColors.Black,
            )
            Spacer(Modifier.width(2.dp))
            Icon(
              imageVector = Icons.Filled.KeyboardArrowDown,
              contentDescription = null,
              tint = UberColors.Black,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        topSuggestions.forEach { svc ->
          val icon =
            when (svc.iconKey) {
              ServiceIconKey.Ride -> Icons.Filled.DirectionsCar
              ServiceIconKey.Reserve -> Icons.Filled.CalendarMonth
              ServiceIconKey.Courier -> Icons.Filled.Inventory2
              else -> Icons.Filled.Hotel
            }
          Column(
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  if (svc.opensRideFlow) viewModel.openWhereTo()
                  else viewModel.openModal(ActiveSheetModal.ServiceDetail(svc))
                }
                .testTag("suggestion_${svc.id}"),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(60.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(UberColors.SelectedRow),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = svc.title,
                tint = UberColors.Black,
                modifier = Modifier.size(26.dp),
              )
            }
            Spacer(Modifier.height(4.dp))
            Text(
              text = svc.title,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp),
              color = UberColors.Black,
            )
          }
        }
      }

      Spacer(Modifier.height(22.dp))

      // Section 2: Delivery Matinhos (estilo iFood)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "2. Delivery · Comida e Lojas",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = UberColors.Black,
        )
        Text(
          text = "Abrir catálogo",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = UberColors.FoodRed,
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { viewModel.openCommerceDirectory(CommerceCategoryFilter.All) }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        )
      }
      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val deliveryTiles = listOf(
          Triple("Comida", Icons.Filled.Restaurant, "home_hub_food") to Triple(UberColors.FoodRedSoft, UberColors.FoodRed, CommerceCategoryFilter.Food),
          Triple("Bebidas", Icons.Filled.LocalBar, "home_hub_drinks") to Triple(UberColors.AmberSoft, UberColors.Black, CommerceCategoryFilter.Drinks),
          Triple("Mercearias", Icons.Filled.LocalGroceryStore, "home_hub_market") to Triple(UberColors.EcoGreen.copy(alpha = 0.14f), UberColors.EcoGreen, CommerceCategoryFilter.Market),
          Triple("Lojas", Icons.Filled.ShoppingBag, "home_hub_stores") to Triple(UberColors.HotelIndigoSoft, UberColors.HotelIndigo, CommerceCategoryFilter.Stores),
        )
        deliveryTiles.forEach { (meta, styleMeta) ->
          val (title, icon, tag) = meta
          val (bgColor, iconColor, filter) = styleMeta
          Column(
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  viewModel.openCommerceDirectory(filter)
                }
                .testTag(tag),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(60.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(bgColor),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconColor,
                modifier = Modifier.size(26.dp),
              )
            }
            Spacer(Modifier.height(4.dp))
            Text(
              text = title,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
              color = UberColors.Black,
              textAlign = TextAlign.Center,
              maxLines = 1,
            )
          }
        }
      }

      if (activeDeliveryStores.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(activeDeliveryStores, key = { "home_store_" + it.commerceId.ifBlank { it.id } }) { store ->
            Surface(
              color = UberColors.White,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, UberColors.Divider),
              modifier = Modifier
                .width(156.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { viewModel.openModal(ActiveSheetModal.CommerceStoreDetail(store)) },
            ) {
              Column {
                CommercePhoto(
                  imageUrl = store.bannerUrl.ifBlank { store.imageUrl },
                  contentDescription = store.name,
                  modifier = Modifier.fillMaxWidth().height(74.dp).background(UberColors.FoodRedSoft),
                  fallback = {
                    Icon(Icons.Filled.Restaurant, contentDescription = store.name, tint = UberColors.FoodRed, modifier = Modifier.size(26.dp))
                  },
                )
                Column(modifier = Modifier.padding(8.dp)) {
                  Text(
                    text = store.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${store.etaMinutes} min · ${if (store.deliveryFeeBrl <= 0.0) "Entrega grátis" else formatBrl(store.deliveryFeeBrl)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = UberColors.EcoGreen,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(20.dp))

      // Section 3: Hospedagem (Hotéis & Pousadas)
      Text(
        text = "3. Hospedagem · Hotéis & Pousadas",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = UberColors.Black,
      )
      Spacer(Modifier.height(8.dp))
      Surface(
        color = UberColors.HotelIndigoSoft,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .clickable {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.openCommerceDirectory(CommerceCategoryFilter.Hotel)
          }
          .testTag("home_hub_hotel"),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(UberColors.HotelIndigo),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Filled.Hotel, contentDescription = "Hotéis e Pousadas", tint = UberColors.White, modifier = Modifier.size(26.dp))
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Reservar Diárias em Matinhos",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = UberColors.Black,
            )
            Text(
              text = if (hotelsCount > 0) "$hotelsCount hotel/pousada disponível para reserva direta" else "Veja pousadas e hotéis disponíveis no litoral",
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
            )
          }
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = UberColors.HotelIndigo)
        }
      }

      Spacer(Modifier.height(22.dp))
    }

    items(uiState.recentPlaces, key = { it.id }) { place ->
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              viewModel.selectDestination(place)
            }
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .testTag("recent_place_${place.id}"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(UberColors.SelectedRow),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Schedule,
            contentDescription = null,
            tint = UberColors.Black,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = place.name,
            style = MaterialTheme.typography.titleMedium,
            color = UberColors.Black,
          )
          Text(
            text = place.address.substringBefore(","),
            style = MaterialTheme.typography.bodyMedium,
            color = UberColors.SecondaryText,
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = null,
          tint = UberColors.SecondaryText,
        )
      }
      HorizontalDivider(color = UberColors.Divider)
    }

    item {
      val hasFriend = uiState.hasAcceptedFriend || !uiState.requiresAcceptedFriendGate
      Spacer(Modifier.height(18.dp))
      Surface(
        color = UberColors.Black,
        shape = RoundedCornerShape(18.dp),
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              if (hasFriend) viewModel.openWhereTo() else viewModel.openModal(ActiveSheetModal.ManageFriends)
            }
            .testTag("home_uber_one_card"),
      ) {
        Row(
          modifier = Modifier.padding(18.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = UberColors.StarGold,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (hasFriend) "Corrida Direta com ${activeDriver.name}" else "Adicione 1 Motorista Amigo",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = UberColors.White,
              )
            }
            Spacer(Modifier.height(4.dp))
            Text(
              text = if (hasFriend) {
                "${activeDriver.vehicleModel} · Placa ${activeDriver.plate} · R$ ${String.format(Locale("pt", "BR"), "%.2f", activeDriver.pricePerKm)}/km"
              } else {
                "Vincule um motorista pelo QR Code ou código para liberar corridas."
              },
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.White.copy(alpha = 0.82f),
            )
          }
        }
      }

      Spacer(Modifier.height(14.dp))
      Text(
        text = "Área de Parceiros (R$ 50/mês)",
        style = MaterialTheme.typography.labelLarge,
        color = UberColors.SecondaryText,
      )
      Spacer(Modifier.height(8.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable { viewModel.openModal(ActiveSheetModal.BecomeDriverCheckout) }
            .testTag("home_partner_driver"),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.TwoWheeler, contentDescription = "Sou Motorista", tint = UberColors.Black, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sou Motorista", style = MaterialTheme.typography.labelLarge, color = UberColors.Black)
          }
        }
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable { viewModel.openCommerceEntry() }
            .testTag("home_hub_partner"),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Storefront, contentDescription = "Sou Lojista", tint = UberColors.FoodRed, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sou Lojista / Hotel", style = MaterialTheme.typography.labelLarge, color = UberColors.Black)
          }
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}
