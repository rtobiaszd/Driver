package com.example.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.theme.Brand
import com.example.theme.UberColors

@Composable
fun PaymentIntermediaryNotice(
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  Surface(
    color = UberColors.SelectedRow,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, UberColors.Divider),
    modifier = modifier.fillMaxWidth().testTag("payment_intermediary_notice"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 11.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Filled.Info,
        contentDescription = Brand.Copy.PAYMENT_INTERMEDIARY_TITLE,
        tint = UberColors.SecondaryText,
        modifier = Modifier.padding(top = 2.dp).size(if (compact) 16.dp else 18.dp),
      )
      Spacer(Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        if (!compact) {
          Text(
            text = Brand.Copy.PAYMENT_INTERMEDIARY_TITLE,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = UberColors.Black,
          )
          Spacer(Modifier.height(2.dp))
        }
        Text(
          text = Brand.Copy.PAYMENT_INTERMEDIARY_NOTICE,
          style = MaterialTheme.typography.bodySmall,
          color = UberColors.SecondaryText,
        )
      }
    }
  }
}
