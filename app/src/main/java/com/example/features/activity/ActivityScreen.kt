package com.example.features.activity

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.MiniRouteThumbnail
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
