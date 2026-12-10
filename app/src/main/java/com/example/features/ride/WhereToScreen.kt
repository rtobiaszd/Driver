package com.example.features.ride

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocationService
import com.example.model.ActiveSheetModal
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel
import kotlin.math.roundToInt

@Composable
fun WhereToScreen(
  uiState: UberUiState,
  viewModel: UberViewModel,
) {
  val haptics = LocalHapticFeedback.current
  val context = LocalContext.current
  val locationPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
  ) { permissions ->
    val isGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (isGranted) {
      viewModel.fetchDeviceLocation(context)
    }
  }

  fun requestFreshGps() {
    if (LocationService.hasLocationPermission(context)) {
      viewModel.fetchDeviceLocation(context)
    } else {
      locationPermissionLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_FINE_LOCATION,
          Manifest.permission.ACCESS_COARSE_LOCATION,
        )
      )
    }
  }

  LaunchedEffect(Unit) {
    if (LocationService.hasLocationPermission(context) && !uiState.hasRealGpsLocation) {
      viewModel.fetchDeviceLocation(context)
    }
  }

  BackHandler {
    if (uiState.isEditingPickup) {
      viewModel.toggleEditPickup(false)
    } else {
      viewModel.goBackFromRideStep()
    }
  }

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
        .navigationBarsPadding(),
  ) {
    // Top bar: Back arrow + "For me" pill
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = { viewModel.goBackFromRideStep() },
        modifier = Modifier.size(48.dp).testTag("where_to_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = UberColors.Black,
        )
      }
      Spacer(Modifier.width(8.dp))
      Surface(
        color = UberColors.SelectedRow,
        shape = RoundedCornerShape(20.dp),
        modifier =
          Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { viewModel.openModal(ActiveSheetModal.RiderTarget) }
            .testTag("where_to_for_me_pill"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Filled.Person, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = uiState.riderTargetLabel,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = UberColors.Black,
          )
          Spacer(Modifier.width(2.dp))
          Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(16.dp))
        }
      }
    }

    // Stacked Current location / Stops / Where to? + "+" button
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Dot + line + square indicator
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(18.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(9.dp)
              .clip(CircleShape)
              .background(UberColors.UberBlue),
        )
        Box(
          modifier =
            Modifier
              .width(1.5.dp)
              .height(if (uiState.stops.isEmpty()) 44.dp else (44 + uiState.stops.size * 44).dp)
              .background(UberColors.Black),
        )
        Box(
          modifier =
            Modifier
              .size(9.dp)
              .background(UberColors.Black),
        )
      }

      Spacer(Modifier.width(12.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Pickup location row: live GPS button + exact coordinates + optional street/number edit
        if (uiState.isEditingPickup) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(UberColors.SelectedRow)
                .border(1.5.dp, UberColors.UberBlue, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            BasicTextField(
              value = uiState.pickupSearchQuery,
              onValueChange = { viewModel.updatePickupSearchQuery(it) },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyMedium.copy(color = UberColors.Black, fontWeight = FontWeight.Medium),
              cursorBrush = SolidColor(UberColors.UberBlue),
              decorationBox = { inner ->
                if (uiState.pickupSearchQuery.isEmpty()) {
                  Text(
                    "Digite rua e número de embarque...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UberColors.SecondaryText,
                  )
                }
                inner()
              },
              modifier = Modifier.weight(1f).testTag("where_to_pickup_search_input"),
            )
            Surface(
              color = UberColors.UberBlue,
              shape = RoundedCornerShape(8.dp),
              modifier =
                Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { requestFreshGps() }
                  .testTag("where_to_get_gps_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Filled.MyLocation, contentDescription = "Obter GPS", tint = UberColors.White, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("GPS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = UberColors.White)
              }
            }
            Spacer(Modifier.width(4.dp))
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Cancelar edição de embarque",
              tint = UberColors.SecondaryText,
              modifier = Modifier.size(20.dp).clickable { viewModel.toggleEditPickup(false) },
            )
          }
        } else {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(UberColors.SelectedRow)
                .clickable { requestFreshGps() }
                .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                .testTag("where_to_gps_chip"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (uiState.isFetchingGps) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = UberColors.UberBlue,
              )
            } else {
              Icon(
                imageVector = Icons.Filled.MyLocation,
                contentDescription = "Obter GPS",
                tint = UberColors.UberBlue,
                modifier = Modifier.size(16.dp),
              )
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = uiState.userCurrentLocationName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = UberColors.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (uiState.userCurrentCoordsLabel.isNotBlank()) {
                val accSuffix = uiState.userCurrentAccuracyMeters?.let { " (±${it.roundToInt()}m)" }.orEmpty()
                val prefix = if (uiState.hasRealGpsLocation) "GPS exato" else "Ponto"
                Text(
                  text = "$prefix: ${uiState.userCurrentCoordsLabel}$accSuffix",
                  style = MaterialTheme.typography.labelSmall,
                  color = UberColors.UberBlue,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Spacer(Modifier.width(6.dp))
            Surface(
              color = UberColors.UberBlue,
              shape = RoundedCornerShape(8.dp),
              modifier =
                Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { requestFreshGps() }
                  .testTag("where_to_get_gps_button"),
            ) {
              Text(
                text = if (uiState.isFetchingGps) "..." else "Obter GPS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = UberColors.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              )
            }
            IconButton(
              onClick = { viewModel.toggleEditPickup(true) },
              modifier = Modifier.size(34.dp).testTag("where_to_edit_pickup_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = "Digitar endereço de embarque",
                tint = UberColors.Black,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }

        // Optional intermediate stops
        uiState.stops.forEachIndexed { idx, stopVal ->
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(UberColors.SelectedRow)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            BasicTextField(
              value = stopVal,
              onValueChange = { viewModel.updateStop(idx, it) },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyLarge.copy(color = UberColors.Black),
              cursorBrush = SolidColor(UberColors.Black),
              decorationBox = { inner ->
                if (stopVal.isEmpty()) {
                  Text(Brand.Copy.ADD_STOP_HINT, style = MaterialTheme.typography.bodyLarge, color = UberColors.SecondaryText)
                }
                inner()
              },
              modifier = Modifier.weight(1f),
            )
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Remove stop",
              tint = UberColors.SecondaryText,
              modifier =
                Modifier
                  .size(20.dp)
                  .clickable { viewModel.removeStop(idx) },
            )
          }
        }

        // Destination "Where to?" search field
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(44.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(UberColors.SelectedRow)
              .border(1.5.dp, UberColors.Black, RoundedCornerShape(10.dp))
              .padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          BasicTextField(
            value = uiState.searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = UberColors.Black, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(UberColors.Black),
            decorationBox = { inner ->
              if (uiState.searchQuery.isEmpty()) {
                Text(Brand.Copy.WHERE_TO, style = MaterialTheme.typography.bodyLarge, color = UberColors.SecondaryText)
              }
              inner()
            },
            modifier = Modifier.weight(1f).testTag("where_to_search_input"),
          )
          if (uiState.searchQuery.isNotEmpty()) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Clear search",
              tint = UberColors.SecondaryText,
              modifier = Modifier.size(18.dp).clickable { viewModel.updateSearchQuery("") },
            )
          }
        }
      }

      Spacer(Modifier.width(10.dp))

      // "+" add stop button
      Box(
        modifier =
          Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(UberColors.SelectedRow)
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              viewModel.addStop()
            }
            .testTag("where_to_add_stop_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Add stop", tint = UberColors.Black, modifier = Modifier.size(22.dp))
      }
    }

    if (uiState.gpsErrorNotice != null) {
      Text(
        text = uiState.gpsErrorNotice,
        style = MaterialTheme.typography.bodySmall,
        color = UberColors.ErrorRed,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
      )
    }

    if (uiState.isSearchingPublicApi || uiState.isSearchingPickupApi) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Consultando endereços próximos...",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )
      }
    }

    Spacer(Modifier.height(10.dp))

    if (!uiState.isEditingPickup) {
      // Matinhos Quick Destination Chips
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val caioba = uiState.places.firstOrNull { it.id == "caioba" }
        val centro = uiState.places.firstOrNull { it.id == "centro_matinhos" }
        val florida = uiState.places.firstOrNull { it.id == "balneario_florida" }

        SavedChip("Praia de Caiobá", Icons.Filled.LocationOn) {
          if (caioba != null) viewModel.selectDestination(caioba)
        }
        SavedChip("Centro", Icons.Filled.LocationOn) {
          if (centro != null) viewModel.selectDestination(centro)
        }
        SavedChip("Balneário Flórida", Icons.Filled.LocationOn) {
          if (florida != null) viewModel.selectDestination(florida)
        }
      }
      Spacer(Modifier.height(12.dp))
    } else {
      Text(
        text = "Selecione o ponto de partida exato ou toque em GPS:",
        style = MaterialTheme.typography.labelMedium,
        color = UberColors.UberBlue,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
      )
    }

    HorizontalDivider(color = UberColors.Divider)

    val listPlaces = if (uiState.isEditingPickup) uiState.pickupSearchResults else uiState.filteredPlaces

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
    ) {
      items(listPlaces, key = { it.id }) { place ->
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (uiState.isEditingPickup) {
                  viewModel.selectPickupPlace(place)
                } else {
                  viewModel.selectDestination(place)
                }
              }
              .padding(vertical = 12.dp, horizontal = 4.dp)
              .testTag("place_result_${place.id}"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(UberColors.SelectedRow),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (place.isRecent && !uiState.isEditingPickup) Icons.Filled.Schedule else Icons.Filled.LocationOn,
              contentDescription = null,
              tint = if (uiState.isEditingPickup) UberColors.UberBlue else UberColors.Black,
              modifier = Modifier.size(20.dp),
            )
          }
          Spacer(Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(place.name, style = MaterialTheme.typography.titleMedium, color = UberColors.Black)
            Text(place.address, style = MaterialTheme.typography.bodyMedium, color = UberColors.SecondaryText)
          }
        }
        HorizontalDivider(color = UberColors.Divider)
      }
    }
  }
}

@Composable
private fun SavedChip(
  label: String,
  icon: ImageVector,
  onClick: () -> Unit,
) {
  Surface(
    color = UberColors.SelectedRow,
    shape = RoundedCornerShape(20.dp),
    modifier =
      Modifier
        .clip(RoundedCornerShape(20.dp))
        .clickable(onClick = onClick)
        .testTag("saved_chip_${label.lowercase()}"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = UberColors.Black)
    }
  }
}
