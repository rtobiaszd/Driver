package com.example.features.ride

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.components.SfRouteMap
import com.example.model.RidePhase
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

@Composable
fun RideFlowOverlay(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val phase = uiState.ridePhase
  if (phase == RidePhase.None) return

  BackHandler { viewModel.goBackFromRideStep() }

  // Full-screen non-map phases with smooth fade transitions
  AnimatedVisibility(
    visible = phase == RidePhase.WhereTo,
    enter = fadeIn(tween(150)),
    exit = fadeOut(tween(120)),
  ) {
    WhereToScreen(uiState = uiState, viewModel = viewModel)
  }

  AnimatedVisibility(
    visible = phase == RidePhase.RateTrip,
    enter = fadeIn(tween(150)),
    exit = fadeOut(tween(120)),
  ) {
    RateTripScreen(uiState = uiState, viewModel = viewModel)
  }

  val isMapSheetPhase =
    phase == RidePhase.ChooseRide ||
      phase == RidePhase.ConfirmPickup ||
      phase == RidePhase.FindingRide ||
      phase == RidePhase.DriverArriving ||
      phase == RidePhase.OnTrip

  if (isMapSheetPhase) {
    val estimatedSheetHeightDp =
      when (phase) {
        RidePhase.ChooseRide -> 426.dp
        RidePhase.ConfirmPickup -> 240.dp
        RidePhase.FindingRide -> 165.dp
        RidePhase.DriverArriving -> if (uiState.driverArrived) 305.dp else 255.dp
        RidePhase.OnTrip -> 240.dp
        else -> 260.dp
      }

    val mapPickupLabel =
      uiState.userCurrentLocationName
        .takeIf { it.isNotBlank() && !it.startsWith("Localização atual") && !it.startsWith("Obtendo") && !it.startsWith("GPS indisponível") }
        ?.substringBefore(" ·")
        ?.take(26)
        ?: uiState.userCurrentCoordsLabel.takeIf { it.isNotBlank() }?.let { "GPS: ${it.take(20)}" }
        ?: "Ponto de Partida"

    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(UberColors.MapLand)
          .pointerInput(Unit) {
            awaitPointerEventScope {
              while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                event.changes.forEach { it.consume() }
              }
            }
          },
    ) {
      SfRouteMap(
        phase = phase,
        tripRoute = uiState.activeRoutePoints,
        destinationName = uiState.selectedDestination?.name ?: "Matinhos",
        tripEtaMinutes = uiState.selectedDestination?.defaultTripMinutes ?: 12,
        driverEtaMinutes =
          if (phase == RidePhase.DriverArriving) uiState.arrivingMinutesLeft
          else uiState.selectedProduct.etaMinutes,
        mapCarStyle = uiState.selectedProduct.mapCarStyle,
        carPopGeneration = uiState.carPopGeneration,
        approachProgress = uiState.approachProgress,
        tripProgress = uiState.tripProgress,
        bottomSheetHeightDp = estimatedSheetHeightDp,
        pickupLabel = mapPickupLabel,
      )

      // Floating circular back button on top-left
      IconButton(
        onClick = { viewModel.goBackFromRideStep() },
        modifier =
          Modifier
            .statusBarsPadding()
            .padding(start = 14.dp, top = 8.dp)
            .size(44.dp)
            .shadow(4.dp, CircleShape)
            .background(UberColors.White, CircleShape)
            .testTag("ride_map_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = UberColors.Black,
        )
      }

      // Bottom sheet with strict sequential fade-out (120ms) -> fade-in (150ms) so two screens' text never overlap
      Surface(
        color = UberColors.White,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        shadowElevation = 14.dp,
        modifier =
          Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 220)),
      ) {
        AnimatedContent(
          targetState = phase,
          transitionSpec = {
            fadeIn(animationSpec = tween(durationMillis = 150, delayMillis = 120)) togetherWith
              fadeOut(animationSpec = tween(durationMillis = 120))
          },
          label = "ride_sheet_transition",
        ) { targetPhase ->
          when (targetPhase) {
            RidePhase.ChooseRide -> ChooseRideSheet(uiState = uiState, viewModel = viewModel)
            RidePhase.ConfirmPickup -> ConfirmPickupSheet(uiState = uiState, viewModel = viewModel)
            RidePhase.FindingRide -> FindingRideSheet(uiState = uiState, viewModel = viewModel)
            RidePhase.DriverArriving -> DriverArrivingSheet(uiState = uiState, viewModel = viewModel)
            RidePhase.OnTrip -> OnTripSheet(uiState = uiState, viewModel = viewModel)
            else -> Unit
          }
        }
      }
    }
  }
}
