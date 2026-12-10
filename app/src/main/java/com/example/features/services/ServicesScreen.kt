package com.example.features.services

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirportShuttle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveSheetModal
import com.example.model.ServiceIconKey
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

@Composable
fun ServicesScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
  contentPadding: PaddingValues,
) {
  val haptics = LocalHapticFeedback.current

  LazyVerticalGrid(
    columns = GridCells.Fixed(2),
    modifier = Modifier.fillMaxSize().background(UberColors.White).padding(contentPadding),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(span = { GridItemSpan(2) }) {
      Column {
        Text(
          text = Brand.Copy.TAB_SERVICES,
          style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, letterSpacing = (-0.8).sp),
          color = UberColors.Black,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = Brand.Copy.SERVICES_HEADER,
          style = MaterialTheme.typography.titleMedium,
          color = UberColors.SecondaryText,
        )
        Spacer(Modifier.height(10.dp))
      }
    }

    items(uiState.services, key = { it.id }) { svc ->
      val icon =
        when (svc.iconKey) {
          ServiceIconKey.Ride -> Icons.Filled.DirectionsCar
          ServiceIconKey.Reserve -> Icons.Filled.CalendarMonth
          ServiceIconKey.Courier -> Icons.Filled.Inventory2
          ServiceIconKey.Hotel -> Icons.Filled.Hotel
          ServiceIconKey.Transit -> Icons.Filled.DirectionsTransit
          ServiceIconKey.Hourly -> Icons.Filled.Schedule
          ServiceIconKey.Shuttle -> Icons.Filled.AirportShuttle
          ServiceIconKey.TwoWheels -> Icons.Filled.DirectionsBike
        }

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(116.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(UberColors.SelectedRow)
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              if (svc.id == "svc_become_driver") {
                viewModel.openModal(ActiveSheetModal.BecomeDriverCheckout)
              } else if (svc.opensRideFlow) viewModel.openWhereTo()
              else viewModel.openModal(ActiveSheetModal.ServiceDetail(svc))
            }
            .padding(14.dp)
            .testTag("service_tile_${svc.id}"),
      ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = svc.title,
              tint = UberColors.Black,
              modifier = Modifier.size(30.dp),
            )
            if (svc.badge != null) {
              Surface(
                color = if (svc.badge == "Promo") UberColors.EcoGreen else UberColors.UberBlue,
                shape = RoundedCornerShape(12.dp),
              ) {
                Text(
                  text = svc.badge,
                  color = UberColors.White,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }
          Column {
            Text(
              text = svc.title,
              style = MaterialTheme.typography.titleMedium,
              color = UberColors.Black,
            )
            Text(
              text = svc.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}
