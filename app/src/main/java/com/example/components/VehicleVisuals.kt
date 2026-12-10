package com.example.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CarVisualType
import com.example.model.MapCarStyle
import com.example.theme.UberColors
import kotlin.math.roundToInt

@Composable
fun ProductCarImage(
  carVisual: CarVisualType,
  isSelected: Boolean,
  nudgeOnSelect: Boolean = true,
  modifier: Modifier = Modifier,
  width: Dp = 74.dp,
  height: Dp = 52.dp,
) {
  val nudgeX = remember { Animatable(0f) }

  LaunchedEffect(isSelected) {
    if (isSelected && nudgeOnSelect) {
      nudgeX.snapTo(0f)
      nudgeX.animateTo(10f, animationSpec = tween(durationMillis = 120))
      nudgeX.animateTo(0f, animationSpec = tween(durationMillis = 160))
    }
  }

  val resId =
    when (carVisual) {
      CarVisualType.WhiteSedan,
      CarVisualType.WhiteNewerSedan,
      CarVisualType.WhitePetSedan,
      CarVisualType.WhiteElectricSedan -> R.drawable.img_car_white_sedan
      CarVisualType.WhiteSuv -> R.drawable.img_car_white_suv
      CarVisualType.BlackSuv -> R.drawable.img_car_black_suv
    }

  val tintFilter =
    if (carVisual == CarVisualType.WhiteNewerSedan) {
      ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.9f) })
    } else null

  Box(
    modifier =
      modifier
        .size(width, height)
        .offset { IntOffset(nudgeX.value.dp.toPx().roundToInt(), 0) },
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = resId),
      contentDescription = carVisual.name,
      contentScale = ContentScale.Fit,
      colorFilter = tintFilter,
      modifier = Modifier.size(width, height).clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)),
    )

    if (carVisual == CarVisualType.WhitePetSedan) {
      Box(
        modifier =
          Modifier
            .align(Alignment.BottomEnd)
            .padding(2.dp)
            .size(20.dp)
            .clip(CircleShape)
            .background(UberColors.StarGold)
            .border(1.5.dp, UberColors.White, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Pets,
          contentDescription = "Pet friendly",
          tint = UberColors.Black,
          modifier = Modifier.size(12.dp),
        )
      }
    } else if (carVisual == CarVisualType.WhiteElectricSedan) {
      Box(
        modifier =
          Modifier
            .align(Alignment.BottomEnd)
            .padding(2.dp)
            .size(20.dp)
            .clip(CircleShape)
            .background(UberColors.EcoGreen)
            .border(1.5.dp, UberColors.White, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Eco,
          contentDescription = "Electric eco-friendly",
          tint = UberColors.White,
          modifier = Modifier.size(12.dp),
        )
      }
    }
  }
}

@Composable
fun DriverAvatar(
  usesMarcusPhoto: Boolean,
  name: String,
  size: Dp = 56.dp,
  modifier: Modifier = Modifier,
) {
  if (usesMarcusPhoto) {
    Image(
      painter = painterResource(id = R.drawable.img_driver_marcus),
      contentDescription = name,
      contentScale = ContentScale.Crop,
      modifier =
        modifier
          .size(size)
          .clip(CircleShape)
          .border(1.5.dp, UberColors.White, CircleShape),
    )
  } else {
    // Bespoke crisp studio portrait avatar for Daniel, Elena, Sora, Mia Chen
    val suitColor =
      when (name) {
        "Daniel" -> Color(0xFF1A1A1A)
        "Mia Chen" -> Color(0xFF276EF1)
        "Elena" -> Color(0xFF2C3E50)
        else -> Color(0xFF1B4332)
      }
    val skinColor =
      when (name) {
        "Daniel" -> Color(0xFFD9A679)
        "Mia Chen" -> Color(0xFFF0C6A0)
        "Elena" -> Color(0xFFE7B892)
        else -> Color(0xFFEFC5A5)
      }
    val hairColor =
      when (name) {
        "Daniel" -> Color(0xFF2B2118)
        "Mia Chen" -> Color(0xFF1A1715)
        "Elena" -> Color(0xFF4A2E1B)
        else -> Color(0xFF1F1D1C)
      }

    Canvas(
      modifier =
        modifier
          .size(size)
          .clip(CircleShape)
          .background(UberColors.SelectedRow)
          .border(1.5.dp, UberColors.White, CircleShape),
    ) {
      val w = this.size.width
      val h = this.size.height

      // Shoulders / blazer
      drawOval(
        color = suitColor,
        topLeft = Offset(w * 0.14f, h * 0.60f),
        size = Size(w * 0.72f, h * 0.56f),
      )
      // White shirt V-collar for chauffeur Daniel
      val collar =
        Path().apply {
          moveTo(w * 0.40f, h * 0.62f)
          lineTo(w * 0.50f, h * 0.78f)
          lineTo(w * 0.60f, h * 0.62f)
          close()
        }
      drawPath(collar, color = UberColors.White)

      // Neck
      drawRect(
        color = skinColor,
        topLeft = Offset(w * 0.43f, h * 0.50f),
        size = Size(w * 0.14f, h * 0.16f),
      )
      // Head
      drawOval(
        color = skinColor,
        topLeft = Offset(w * 0.31f, h * 0.21f),
        size = Size(w * 0.38f, h * 0.38f),
      )
      // Hair cap
      drawArc(
        color = hairColor,
        startAngle = 185f,
        sweepAngle = 170f,
        useCenter = true,
        topLeft = Offset(w * 0.29f, h * 0.17f),
        size = Size(w * 0.42f, h * 0.26f),
      )
      // Subtle friendly eyes & smile
      drawCircle(color = Color(0xFF222222), radius = w * 0.025f, center = Offset(w * 0.43f, h * 0.39f))
      drawCircle(color = Color(0xFF222222), radius = w * 0.025f, center = Offset(w * 0.57f, h * 0.39f))
      drawArc(
        color = Color(0xFF7D4E38),
        startAngle = 20f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(w * 0.43f, h * 0.43f),
        size = Size(w * 0.14f, h * 0.07f),
        style = Stroke(width = w * 0.022f),
      )
    }
  }
}

fun DrawScope.drawTopDownMapCar(
  center: Offset,
  headingDeg: Float,
  style: MapCarStyle,
  scale: Float = 1f,
) {
  if (scale <= 0.01f) return
  val carLengthPx = 40.dp.toPx() * scale
  val carWidthPx =
    when (style) {
      MapCarStyle.WhiteSedan -> 19.dp.toPx() * scale
      MapCarStyle.WhiteSuv,
      MapCarStyle.BlackSuv -> 21.5.dp.toPx() * scale
    }

  val bodyColor =
    when (style) {
      MapCarStyle.WhiteSedan,
      MapCarStyle.WhiteSuv -> Color(0xFFFFFFFF)
      MapCarStyle.BlackSuv -> Color(0xFF151517)
    }
  val borderColor =
    when (style) {
      MapCarStyle.WhiteSedan,
      MapCarStyle.WhiteSuv -> Color(0xFFCBCBC8)
      MapCarStyle.BlackSuv -> Color(0xFF000000)
    }
  val glassColor =
    when (style) {
      MapCarStyle.WhiteSedan,
      MapCarStyle.WhiteSuv -> Color(0xFF2A2E33)
      MapCarStyle.BlackSuv -> Color(0xFF2B313B)
    }
  val roofColor =
    when (style) {
      MapCarStyle.WhiteSedan,
      MapCarStyle.WhiteSuv -> Color(0xFFF4F4F2)
      MapCarStyle.BlackSuv -> Color(0xFF232327)
    }

  withTransform({
    translate(left = center.x, top = center.y)
    rotate(degrees = headingDeg, pivot = Offset.Zero)
  }) {
    val halfW = carWidthPx / 2f
    val halfL = carLengthPx / 2f
    val corner = carWidthPx * 0.28f

    // Soft drop shadow (black 30%, y offset 1dp)
    drawRoundRect(
      color = Color.Black.copy(alpha = 0.28f),
      topLeft = Offset(-halfW + 0.5.dp.toPx(), -halfL + 1.5.dp.toPx()),
      size = Size(carWidthPx, carLengthPx),
      cornerRadius = CornerRadius(corner, corner),
    )

    // Side mirrors
    val mirrorW = 2.2.dp.toPx() * scale
    val mirrorH = 3.8.dp.toPx() * scale
    drawRoundRect(
      color = bodyColor,
      topLeft = Offset(-halfW - mirrorW * 0.7f, -halfL * 0.36f),
      size = Size(mirrorW, mirrorH),
      cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
    )
    drawRoundRect(
      color = bodyColor,
      topLeft = Offset(halfW - mirrorW * 0.3f, -halfL * 0.36f),
      size = Size(mirrorW, mirrorH),
      cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
    )

    // Main car body
    drawRoundRect(
      color = bodyColor,
      topLeft = Offset(-halfW, -halfL),
      size = Size(carWidthPx, carLengthPx),
      cornerRadius = CornerRadius(corner, corner),
    )
    drawRoundRect(
      color = borderColor,
      topLeft = Offset(-halfW, -halfL),
      size = Size(carWidthPx, carLengthPx),
      cornerRadius = CornerRadius(corner, corner),
      style = Stroke(width = 1.dp.toPx()),
    )

    // Windshield + rear glass
    val glassMarginX = carWidthPx * 0.14f
    val glassW = carWidthPx - glassMarginX * 2f
    drawRoundRect(
      color = glassColor,
      topLeft = Offset(-halfW + glassMarginX, -halfL * 0.56f),
      size = Size(glassW, carLengthPx * 0.58f),
      cornerRadius = CornerRadius(corner * 0.6f, corner * 0.6f),
    )

    // Roof panel (longer for SUVs)
    val roofLen =
      if (style == MapCarStyle.WhiteSedan) carLengthPx * 0.28f else carLengthPx * 0.36f
    val roofTop =
      if (style == MapCarStyle.WhiteSedan) -halfL * 0.24f else -halfL * 0.28f
    drawRoundRect(
      color = roofColor,
      topLeft = Offset(-halfW + glassMarginX * 1.35f, roofTop),
      size = Size(carWidthPx - glassMarginX * 2.7f, roofLen),
      cornerRadius = CornerRadius(corner * 0.4f, corner * 0.4f),
    )

    // Headlights at front (top)
    val lightW = carWidthPx * 0.20f
    val lightH = 2.dp.toPx() * scale
    drawRoundRect(
      color = Color(0xFFFFF6D6),
      topLeft = Offset(-halfW + carWidthPx * 0.14f, -halfL + 1.2.dp.toPx()),
      size = Size(lightW, lightH),
      cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
    )
    drawRoundRect(
      color = Color(0xFFFFF6D6),
      topLeft = Offset(halfW - carWidthPx * 0.14f - lightW, -halfL + 1.2.dp.toPx()),
      size = Size(lightW, lightH),
      cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
    )
  }
}
