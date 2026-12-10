package com.example.features.ride

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.ProductCarImage
import com.example.data.DemoScript
import com.example.model.ActiveSheetModal
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ChooseRideSheet(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val haptics = LocalHapticFeedback.current
  val listState = rememberLazyListState()
  val density = LocalDensity.current
  val tripMinutes = uiState.selectedDestination?.defaultTripMinutes ?: 18

  // Smooth HOOK MODE scroll (3 rows over 350ms ease-out)
  LaunchedEffect(uiState.hookScrollTrigger) {
    val targetIdx = uiState.hookScrollToIndex
    if (targetIdx != null) {
      if (targetIdx == 0) {
        listState.scrollToItem(0)
      } else {
        val rowPx = with(density) { 80.dp.toPx() }
        listState.animateScrollBy(
          value = rowPx * 3f,
          animationSpec = tween(durationMillis = DemoScript.SCROLL_DURATION_MS, easing = EaseOutCubic),
        )
      }
    }
  }

  Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
    // Grab handle
    Box(
      modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier
            .width(38.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(UberColors.ChipBorder),
      )
    }

    Text(
      text = Brand.Copy.CHOOSE_A_RIDE,
      style = MaterialTheme.typography.titleLarge,
      color = UberColors.Black,
      modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
    )
    HorizontalDivider(color = UberColors.Divider)

    // Scrollable product list showing 3 rows cleanly at default height
    LazyColumn(
      state = listState,
      modifier = Modifier.fillMaxWidth().height(242.dp),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      items(uiState.products, key = { it.id }) { product ->
        val isSelected = product.id == uiState.selectedProductId
        val rowBg by
          animateColorAsState(
            targetValue = if (isSelected) UberColors.SelectedRow else UberColors.White,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
            label = "row_bg_${product.id}",
          )

        val dropOffTime =
          remember(tripMinutes, product.etaMinutes) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.MINUTE, tripMinutes)
            SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(cal.time)
          }

        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(78.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(rowBg)
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.selectProduct(product.id)
              }
              .padding(horizontal = 10.dp, vertical = 8.dp)
              .testTag("ride_product_${product.id}"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ProductCarImage(
            carVisual = product.carVisual,
            isSelected = isSelected,
            nudgeOnSelect = true,
          )
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = UberColors.Black,
              )
              Spacer(Modifier.width(6.dp))
              Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = "${product.seats} lugares",
                tint = UberColors.Black,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = "${product.seats}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = UberColors.Black,
              )
            }
            Text(
              text = "$dropOffTime · a ${product.etaMinutes} min · ${product.driver.name}",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = UberColors.Black,
              maxLines = 1,
            )
            Text(
              text = product.blurb,
              style = MaterialTheme.typography.bodySmall,
              color = UberColors.SecondaryText,
              maxLines = 1,
            )
          }
          Spacer(Modifier.width(8.dp))
          Text(
            text = product.priceFormatted,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
        }
      }
    }

    HorizontalDivider(color = UberColors.Divider)

    // Payment chip + Seat ("Lugar") chip + Primary "Chamar <name>" button
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier
              .weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { viewModel.openModal(ActiveSheetModal.PaymentMethod) }
              .testTag("choose_ride_payment_chip"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.CreditCard, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = uiState.paymentMethodLabel,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = UberColors.Black,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(16.dp))
          }
        }

        Surface(
          color = UberColors.SelectedRow,
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier
              .height(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { viewModel.openModal(ActiveSheetModal.SeatOption) }
              .testTag("choose_ride_seats_chip"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.Person, contentDescription = "Lugares", tint = UberColors.Black, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (uiState.selectedSeats == 1) "1 lugar" else "${uiState.selectedSeats} lugares",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = UberColors.Black,
              maxLines = 1,
            )
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(16.dp))
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val isAll = uiState.dispatchMode == com.example.model.DispatchMode.AllFriends
        Surface(
          color = if (isAll) UberColors.Black else UberColors.SelectedRow,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { viewModel.setDispatchMode(if (isAll) com.example.model.DispatchMode.SingleFriend else com.example.model.DispatchMode.AllFriends) }
            .testTag("choose_ride_dispatch_toggle"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Text(
              text = if (isAll) "📢 Chamar: Todos os Motoristas Amigos" else "👤 Chamar: 1 Amigo Selecionado",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = if (isAll) UberColors.White else UberColors.Black,
            )
          }
        }
      }

      Button(
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          viewModel.proceedToConfirmPickup()
        },
        colors = ButtonDefaults.buttonColors(containerColor = UberColors.Black, contentColor = UberColors.White),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("choose_ride_confirm_button"),
      ) {
        Text(
          text = "${Brand.Copy.CHOOSE_PREFIX}${uiState.selectedProduct.name} · ${uiState.selectedProduct.priceFormatted}",
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
