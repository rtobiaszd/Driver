package com.example.features.ride

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.model.ActiveSheetModal
import com.example.theme.Brand
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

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

  LaunchedEffect(Unit) {
    val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (fineGranted || coarseGranted) {
      if (!uiState.hasRealGpsLocation) {
        viewModel.fetchDeviceLocation(context)
      }
    }
  }

  BackHandler { viewModel.goBackFromRideStep() }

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
              .height(if (uiState.stops.isEmpty()) 34.dp else (34 + uiState.stops.size * 44).dp)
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
        // Current location (interactive GPS chip)
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(42.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(UberColors.SelectedRow)
              .clickable {
                locationPermissionLauncher.launch(
                  arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                  )
                )
                viewModel.fetchDeviceLocation(context)
              }
              .padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.MyLocation,
            contentDescription = null,
            tint = UberColors.UberBlue,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = uiState.userCurrentLocationName,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = UberColors.Black,
            maxLines = 1,
            modifier = Modifier.weight(1f),
          )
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

    if (uiState.isSearchingPublicApi) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "🌐 Consultando API pública (OpenStreetMap / Matinhos)...",
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )
      }
    }

    Spacer(Modifier.height(10.dp))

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
    HorizontalDivider(color = UberColors.Divider)

    // 8 SF places filtered live as user types
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
    ) {
      items(uiState.filteredPlaces, key = { it.id }) { place ->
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
              .testTag("place_result_${place.id}"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(UberColors.SelectedRow),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (place.isRecent) Icons.Filled.Schedule else Icons.Filled.LocationOn,
              contentDescription = null,
              tint = UberColors.Black,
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
