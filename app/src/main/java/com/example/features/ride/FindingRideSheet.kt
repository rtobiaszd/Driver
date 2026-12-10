package com.example.features.ride

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.theme.UberColors
import com.example.viewmodel.UberUiState
import com.example.viewmodel.UberViewModel

@Composable
fun FindingRideSheet(uiState: UberUiState, viewModel: UberViewModel) {
  val driver = uiState.selectedProduct.driver
  val transition = rememberInfiniteTransition(label = "finding_bar")
  val sweepProgress by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 950, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "sweep_x",
    )

  Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
    Canvas(modifier = Modifier.fillMaxWidth().height(3.5.dp)) {
      drawRect(color = UberColors.Divider, size = size)
      val barW = size.width * 0.34f
      val startX = -barW + (size.width + barW) * sweepProgress
      drawRect(
        color = UberColors.Black,
        topLeft = Offset(startX, 0f),
        size = Size(barW, size.height),
      )
    }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
      Text(
        text = "Chamando ${driver.name}...",
        style = MaterialTheme.typography.headlineSmall,
        color = UberColors.Black,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = "${driver.vehicleModel} (${driver.plate}) · Aguardando confirmação em tempo real",
        style = MaterialTheme.typography.bodyMedium,
        color = UberColors.SecondaryText,
      )
      if (uiState.firebaseSyncError != null) {
        Spacer(Modifier.height(8.dp))
        Text(
          text = uiState.firebaseSyncError,
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.ErrorRed,
        )
      }
      Spacer(Modifier.height(18.dp))
      OutlinedButton(
        onClick = { viewModel.cancelRideAsPassenger() },
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cancel_finding_button"),
      ) {
        Icon(Icons.Filled.Close, contentDescription = null, tint = UberColors.ErrorRed, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Cancelar Corrida", style = MaterialTheme.typography.titleMedium, color = UberColors.ErrorRed, maxLines = 1)
      }
    }
  }
}
