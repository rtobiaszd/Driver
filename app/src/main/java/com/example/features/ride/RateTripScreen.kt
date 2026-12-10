package com.example.features.ride

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.DriverAvatar
import com.example.model.ActiveSheetModal
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

@Composable
fun RateTripScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val haptics = LocalHapticFeedback.current
  val product = uiState.selectedProduct
  val driver = product.driver
  val destName = uiState.selectedDestination?.name ?: "Matinhos"

  BackHandler { viewModel.submitRating() }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(UberColors.White)
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent(PointerEventPass.Main)
              event.changes.forEach { it.consume() }
            }
          }
        }
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
      horizontalArrangement = Arrangement.Start,
    ) {
      IconButton(
        onClick = { viewModel.submitRating() },
        modifier = Modifier.size(48.dp).testTag("rate_trip_close"),
      ) {
        Icon(Icons.Filled.Close, contentDescription = "Close", tint = UberColors.Black)
      }
    }

    Spacer(Modifier.height(14.dp))
    DriverAvatar(usesMarcusPhoto = driver.usesMarcusPhoto, name = driver.name, size = 84.dp)
    Spacer(Modifier.height(16.dp))

    Text(
      text = Brand.Copy.RATE_YOUR_TRIP,
      style = MaterialTheme.typography.headlineMedium,
      color = UberColors.Black,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = "Corrida até $destName",
      style = MaterialTheme.typography.bodyLarge,
      color = UberColors.SecondaryText,
    )

    Spacer(Modifier.height(22.dp))

    // 5 stars that fill gold left to right as one tap lands
    Row(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      for (starIndex in 1..5) {
        val filled = starIndex <= uiState.starRating
        val starColor by
          animateColorAsState(
            targetValue = if (filled) UberColors.StarGold else UberColors.Divider,
            animationSpec =
              tween(
                durationMillis = 150,
                delayMillis = if (filled) (starIndex - 1) * 45 else 0,
              ),
            label = "star_color_$starIndex",
          )
        Icon(
          imageVector = Icons.Filled.Star,
          contentDescription = "$starIndex stars",
          tint = starColor,
          modifier =
            Modifier
              .size(46.dp)
              .clip(RoundedCornerShape(8.dp))
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.setStarRating(starIndex)
              }
              .testTag("rate_star_$starIndex"),
        )
      }
    }

    Spacer(Modifier.height(28.dp))
    HorizontalDivider(color = UberColors.Divider)
    Spacer(Modifier.height(22.dp))

    Text(
      text = Brand.Copy.ADD_A_TIP,
      style = MaterialTheme.typography.titleLarge,
      color = UberColors.Black,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = "${Brand.Copy.YOUR_TRIP_WAS_PREFIX}${product.priceFormatted}",
      style = MaterialTheme.typography.bodyMedium,
      color = UberColors.SecondaryText,
    )

    Spacer(Modifier.height(18.dp))

    // $1 $3 $5 pills (black when chosen)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
      listOf(1, 3, 5).forEach { amount ->
        val selected = uiState.selectedTipPreset == amount
        Surface(
          color = if (selected) UberColors.Black else UberColors.SelectedRow,
          shape = RoundedCornerShape(24.dp),
          modifier =
            Modifier
              .weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(24.dp))
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.selectTipPreset(amount)
              }
              .testTag("tip_pill_$amount"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "R$ $amount",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = if (selected) UberColors.White else UberColors.Black,
            )
          }
        }
      }
    }

    Spacer(Modifier.height(14.dp))

    // Enter Custom Amount
    Surface(
      color = if (uiState.customTipAmount != null) UberColors.Black else UberColors.White,
      shape = RoundedCornerShape(24.dp),
      modifier =
        Modifier
          .clip(RoundedCornerShape(24.dp))
          .clickable { viewModel.openModal(ActiveSheetModal.CustomTip) }
          .padding(horizontal = 4.dp)
          .testTag("enter_custom_tip_button"),
    ) {
      val label =
        if (uiState.customTipAmount != null) {
          "Gorjeta: R$ " + String.format(java.util.Locale("pt", "BR"), "%.2f", uiState.customTipAmount)
        } else {
          Brand.Copy.ENTER_CUSTOM_AMOUNT
        }
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
        color = if (uiState.customTipAmount != null) UberColors.White else UberColors.UberBlue,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      )
    }

    Spacer(Modifier.weight(1f))

    Button(
      onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.submitRating()
      },
      colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
      shape = RoundedCornerShape(12.dp),
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(bottom = 24.dp)
          .height(54.dp)
          .testTag("rate_trip_submit_button"),
    ) {
      Text(Brand.Copy.SUBMIT, style = MaterialTheme.typography.titleMedium)
    }
  }
}
