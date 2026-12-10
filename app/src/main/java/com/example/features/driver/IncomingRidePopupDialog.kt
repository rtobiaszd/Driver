package com.example.features.driver

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.firebase.FirestoreRide
import com.example.theme.UberColors
import java.util.Locale

@Composable
fun IncomingRidePopupDialog(
  ride: FirestoreRide,
  onAccept: () -> Unit,
  onDecline: () -> Unit,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "incoming_ride_pulse")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.94f,
    targetValue = 1.08f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "bell_scale",
  )

  val priceStr = "R$ " + String.format(Locale("pt", "BR"), "%.2f", ride.priceBrl)
  val seatText = ride.seatOption.ifBlank { "1 lugar" }

  Dialog(
    onDismissRequest = {},
    properties =
      DialogProperties(
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        usePlatformDefaultWidth = false,
      ),
  ) {
    Surface(
      color = UberColors.White,
      shape = RoundedCornerShape(24.dp),
      shadowElevation = 18.dp,
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .testTag("incoming_ride_popup_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // High-contrast Uber black & eco green ringing header
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(UberColors.Black)
              .padding(horizontal = 20.dp, vertical = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier
                .size(44.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(UberColors.EcoGreen),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = "Nova corrida tocando",
              tint = UberColors.White,
              modifier = Modifier.size(24.dp),
            )
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "NOVA CORRIDA TOCANDO!",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
              color = UberColors.EcoGreen,
            )
            Text(
              text = ride.passengerName,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = UberColors.White,
            )
          }
          Text(
            text = priceStr,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = UberColors.White,
          )
        }

        Column(modifier = Modifier.padding(20.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(8.dp)) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Filled.Person, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(seatText, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = UberColors.Black)
              }
            }
            Surface(color = UberColors.SelectedRow, shape = RoundedCornerShape(8.dp)) {
              Text(
                text = ride.paymentMethod,
                style = MaterialTheme.typography.labelMedium,
                color = UberColors.UberBlue,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }

          Spacer(Modifier.height(14.dp))
          Row(verticalAlignment = Alignment.Top) {
            Box(
              modifier = Modifier.padding(top = 5.dp).size(10.dp).clip(CircleShape).background(UberColors.UberBlue),
            )
            Spacer(Modifier.width(10.dp))
            Column {
              Text("Embarque", style = MaterialTheme.typography.labelSmall, color = UberColors.SecondaryText)
              Text(ride.originName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = UberColors.Black)
            }
          }

          Spacer(Modifier.height(10.dp))
          Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = UberColors.Black, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Column {
              Text("Destino", style = MaterialTheme.typography.labelSmall, color = UberColors.SecondaryText)
              Text(ride.destinationName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = UberColors.Black)
            }
          }

          Spacer(Modifier.height(18.dp))
          HorizontalDivider(color = UberColors.Divider)
          Spacer(Modifier.height(16.dp))

          Button(
            onClick = onAccept,
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.EcoGreen, contentColor = UberColors.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("popup_accept_ride_button"),
          ) {
            Text("Aceitar Corrida", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
          }

          Spacer(Modifier.height(10.dp))
          OutlinedButton(
            onClick = onDecline,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("popup_decline_ride_button"),
          ) {
            Text("Recusar", style = MaterialTheme.typography.titleMedium, color = UberColors.ErrorRed)
          }
        }
      }
    }
  }
}
