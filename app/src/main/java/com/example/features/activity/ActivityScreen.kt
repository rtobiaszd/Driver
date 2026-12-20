package com.example.features.activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.MiniRouteThumbnail
import com.example.features.commerce.commerceOrderStatusLabel
import com.example.features.commerce.formatBrl
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

@Composable
fun ActivityScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize().background(UberColors.White).padding(contentPadding),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
  ) {
    item {
      Text(
        text = Brand.Copy.TAB_ACTIVITY,
        style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, letterSpacing = (-0.8).sp),
        color = UberColors.Black,
      )

      if (uiState.commerceNotice != null) {
        Spacer(Modifier.height(12.dp))
        Surface(color = UberColors.EcoGreen.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(uiState.commerceNotice, style = MaterialTheme.typography.bodySmall, color = UberColors.Black, modifier = Modifier.weight(1f))
            IconButton(onClick = { viewModel.clearCommerceNotice() }) {
              Icon(Icons.Filled.Close, contentDescription = "Fechar aviso", modifier = Modifier.size(18.dp))
            }
          }
        }
      }

      if (uiState.liveCustomerOrders.isNotEmpty()) {
        Spacer(Modifier.height(20.dp))
        Text(
          text = "Pedidos & Reservas em Matinhos",
          style = MaterialTheme.typography.titleLarge,
          color = UberColors.Black,
        )
        Spacer(Modifier.height(10.dp))
      }
    }

    items(uiState.liveCustomerOrders, key = { it.id }) { order ->
      Surface(
        color = UberColors.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, UberColors.Divider),
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).testTag("customer_order_${order.id}"),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(order.commerceName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
              Text(
                text = when (order.orderType) {
                  "reservation" -> "Reserva · ${order.checkInDate} até ${order.checkOutDate} · ${order.guestsCount} hóspede(s)"
                  "pickup" -> "Retirada no local"
                  else -> "Entrega por conta da loja · ${order.deliveryAddress}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = UberColors.SecondaryText,
              )
            }
            val statusBg = when (order.status) {
              "completed" -> UberColors.EcoGreen.copy(alpha = 0.14f)
              "cancelled" -> UberColors.FoodRedSoft
              else -> UberColors.UberBlue.copy(alpha = 0.12f)
            }
            val statusFg = when (order.status) {
              "completed" -> UberColors.EcoGreen
              "cancelled" -> UberColors.ErrorRed
              else -> UberColors.UberBlue
            }
            Surface(color = statusBg, shape = RoundedCornerShape(12.dp)) {
              Text(
                text = commerceOrderStatusLabel(order.status),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = statusFg,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }

          Spacer(Modifier.height(6.dp))
          Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
          Spacer(Modifier.height(6.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(order.paymentMethod, style = MaterialTheme.typography.bodySmall, color = UberColors.SecondaryText)
            Text(formatBrl(order.totalBrl), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = UberColors.EcoGreen)
          }

          if (order.status == "pending" || order.orderType == "reservation") {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              if (order.status == "pending") {
                OutlinedButton(
                  onClick = { viewModel.updateCommerceOrderStatus(order.id, "cancelled") },
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("customer_cancel_order_${order.id}"),
                ) {
                  Text("Cancelar", color = UberColors.ErrorRed, maxLines = 1)
                }
              }
              if (order.orderType == "reservation") {
                OutlinedButton(
                  onClick = { viewModel.openWhereTo() },
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                  Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = UberColors.UberBlue, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Chamar Motorista", color = UberColors.Black, maxLines = 1)
                }
              }
            }
          }
        }
      }
    }

    item {
      Spacer(Modifier.height(20.dp))

      Text(
        text = Brand.Copy.UPCOMING,
        style = MaterialTheme.typography.titleLarge,
        color = UberColors.Black,
      )
      Spacer(Modifier.height(10.dp))
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, UberColors.Divider, RoundedCornerShape(16.dp))
            .clickable { viewModel.openWhereTo() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Nenhuma corrida agendada", style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
          Spacer(Modifier.height(4.dp))
          Text("Chame seu motorista na hora que precisar", style = MaterialTheme.typography.bodyMedium, color = UberColors.SecondaryText)
        }
        Spacer(Modifier.width(12.dp))
        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(28.dp))
      }

      Spacer(Modifier.height(26.dp))
      Text(
        text = Brand.Copy.PAST,
        style = MaterialTheme.typography.titleLarge,
        color = UberColors.Black,
      )
      Spacer(Modifier.height(10.dp))
    }

    items(uiState.pastTrips, key = { it.id }) { trip ->
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .testTag("past_trip_${trip.id}"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        MiniRouteThumbnail(
          routePoints = trip.routePoints,
          modifier = Modifier.size(72.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = trip.destinationName,
            style = MaterialTheme.typography.titleMedium,
            color = UberColors.Black,
          )
          Text(
            text = "${trip.dateLabel} · ${trip.carLabel}",
            style = MaterialTheme.typography.bodySmall,
            color = UberColors.SecondaryText,
          )
          Text(
            text = trip.priceFormatted,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
        }
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(20.dp),
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(20.dp))
              .clickable { viewModel.rebookPastTrip(trip) }
              .testTag("rebook_${trip.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.Replay, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(Brand.Copy.REBOOK, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = UberColors.Black)
          }
        }
      }
      HorizontalDivider(color = UberColors.Divider)
    }
  }
}
