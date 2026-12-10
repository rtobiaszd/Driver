package com.example.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.theme.Brand
import com.example.theme.UberColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UberWordmark(
  modifier: Modifier = Modifier,
  fontSize: TextUnit = 36.sp,
  onLongPressReset: (() -> Unit)? = null,
) {
  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }

  val clickModifier =
    if (onLongPressReset != null) {
      Modifier.combinedClickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = {},
        onLongClick = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          onLongPressReset()
        },
      )
    } else {
      Modifier
    }

  Text(
    text = Brand.WORDMARK,
    style =
      MaterialTheme.typography.displaySmall.copy(
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.6).sp,
      ),
    color = UberColors.Black,
    modifier = modifier.then(clickModifier).testTag("uber_wordmark"),
  )
}
