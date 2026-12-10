package com.example.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Routes
import com.example.model.LatLng
import com.example.model.MapCarStyle
import com.example.model.RidePhase
import com.example.theme.Brand
import com.example.theme.UberColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class MapBounds(
  val minLat: Double,
  val maxLat: Double,
  val minLon: Double,
  val maxLon: Double,
)

private fun computeBounds(points: List<LatLng>, paddingRatio: Double = 0.22): MapBounds {
  if (points.isEmpty()) {
    return MapBounds(37.752, 37.800, -122.432, -122.382)
  }
  var minLat = Double.MAX_VALUE
  var maxLat = -Double.MAX_VALUE
  var minLon = Double.MAX_VALUE
  var maxLon = -Double.MAX_VALUE
  for (p in points) {
    minLat = min(minLat, p.lat)
    maxLat = max(maxLat, p.lat)
    minLon = min(minLon, p.lon)
    maxLon = max(maxLon, p.lon)
  }
  val latSpan = (maxLat - minLat).coerceAtLeast(0.008)
  val lonSpan = (maxLon - minLon).coerceAtLeast(0.008)
  return MapBounds(
    minLat = minLat - latSpan * paddingRatio,
    maxLat = maxLat + latSpan * paddingRatio,
    minLon = minLon - lonSpan * paddingRatio,
    maxLon = maxLon + lonSpan * paddingRatio,
  )
}

private fun project(
  coord: LatLng,
  bounds: MapBounds,
  topLeft: Offset,
  areaSize: Size,
): Offset {
  val cosLat = cos(Math.toRadians((bounds.minLat + bounds.maxLat) / 2.0))
  val worldW = (bounds.maxLon - bounds.minLon) * cosLat
  val worldH = bounds.maxLat - bounds.minLat
  val scale = min(areaSize.width / worldW.toFloat(), areaSize.height / worldH.toFloat())
  val renderedW = worldW.toFloat() * scale
  val renderedH = worldH.toFloat() * scale
  val originX = topLeft.x + (areaSize.width - renderedW) / 2f
  val originY = topLeft.y + (areaSize.height - renderedH) / 2f
  val x = originX + ((coord.lon - bounds.minLon) * cosLat).toFloat() * scale
  val y = originY + (bounds.maxLat - coord.lat).toFloat() * scale
  return Offset(x, y)
}

@Composable
fun SfRouteMap(
  phase: RidePhase,
  tripRoute: List<LatLng>,
  destinationName: String,
  tripEtaMinutes: Int,
  driverEtaMinutes: Int,
  mapCarStyle: MapCarStyle,
  carPopGeneration: Int,
  approachProgress: Float,
  tripProgress: Float,
  bottomSheetHeightDp: Dp,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current

  // Car pop animation (0.7 -> 1.0 over 250ms, never above 1.0)
  val carPopScale = remember { Animatable(1f) }
  LaunchedEffect(carPopGeneration) {
    carPopScale.snapTo(0.7f)
    carPopScale.animateTo(
      targetValue = 1.0f,
      animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
    )
  }

  // Finding ride pulsing ring
  val infinitePulse = rememberInfiniteTransition(label = "finding_pulse")
  val pulseFraction by
    infinitePulse.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "pulse_ring",
    )

  // Determine which points to frame above the bottom sheet
  val framedPoints =
    remember(phase, tripRoute) {
      when (phase) {
        RidePhase.ConfirmPickup ->
          listOf(
            LatLng(37.7565, -122.4285),
            LatLng(37.7615, -122.4230),
          )
        RidePhase.FindingRide ->
          listOf(
            LatLng(37.7545, -122.4295),
            LatLng(37.7630, -122.4205),
          )
        RidePhase.DriverArriving -> Routes.approachToDoloresPickup
        else -> tripRoute
      }
    }

  val bounds = remember(framedPoints) { computeBounds(framedPoints, paddingRatio = 0.14) }

  // Smooth car rotation clamped <= 15 deg per frame
  var smoothedHeading by remember(phase) { mutableFloatStateOf(0f) }
  val targetHeading =
    when (phase) {
      RidePhase.DriverArriving ->
        Routes.headingAtProgress(Routes.approachToDoloresPickup, approachProgress)
      RidePhase.OnTrip -> Routes.headingAtProgress(tripRoute, tripProgress)
      else -> 0f
    }
  LaunchedEffect(targetHeading, phase) {
    smoothedHeading = Routes.smoothAngleStep(smoothedHeading, targetHeading, maxDeltaDeg = 15f)
  }

  val dropOffTimeText =
    remember(tripEtaMinutes) {
      val cal = Calendar.getInstance()
      cal.add(Calendar.MINUTE, tripEtaMinutes)
      SimpleDateFormat("h:mm", Locale.US).format(cal.time)
    }

  BoxWithConstraints(modifier = modifier.fillMaxSize().background(UberColors.MapLand)) {
    val totalW = with(density) { maxWidth.toPx() }
    val totalH = with(density) { maxHeight.toPx() }
    val sheetPx = with(density) { bottomSheetHeightDp.toPx() }
    val marginPx = with(density) { 40.dp.toPx() }
    val topBarSafePx = with(density) { 54.dp.toPx() }

    val frameTopLeft = Offset(marginPx, topBarSafePx + marginPx * 0.45f)
    val frameBottom = (totalH - sheetPx - marginPx * 0.7f).coerceAtLeast(frameTopLeft.y + 160f)
    val frameAreaSize =
      Size(
        width = (totalW - marginPx * 2f).coerceAtLeast(120f),
        height = (frameBottom - frameTopLeft.y).coerceAtLeast(120f),
      )

    val pickupCoord = tripRoute.firstOrNull() ?: Routes.doloresPickup
    val destCoord = tripRoute.lastOrNull() ?: Routes.tripDoloresToFerryBuilding.last()

    val pickupPx = project(pickupCoord, bounds, frameTopLeft, frameAreaSize)
    val destPx = project(destCoord, bounds, frameTopLeft, frameAreaSize)

    Canvas(modifier = Modifier.fillMaxSize()) {
      // 1. SF Bay water along northeast / Embarcadero
      val bayShore =
        listOf(
          LatLng(37.810, -122.405),
          LatLng(37.798, -122.392),
          LatLng(37.788, -122.384),
          LatLng(37.768, -122.380),
          LatLng(37.745, -122.375),
          LatLng(37.745, -122.340),
          LatLng(37.815, -122.340),
        )
      val waterPath =
        Path().apply {
          bayShore.forEachIndexed { i, coord ->
            val pt = project(coord, bounds, frameTopLeft, frameAreaSize)
            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
          }
          close()
        }
      drawPath(waterPath, color = UberColors.MapWater)

      // 2. SF Parks (Dolores Park, Yerba Buena, South Park, Mission Creek)
      val parks =
        listOf(
          Pair(LatLng(37.7602, -122.4278), LatLng(37.7581, -122.4259)),
          Pair(LatLng(37.7856, -122.4030), LatLng(37.7836, -122.4002)),
          Pair(LatLng(37.7820, -122.3948), LatLng(37.7812, -122.3926)),
          Pair(LatLng(37.7958, -122.3962), LatLng(37.7942, -122.3946)),
        )
      parks.forEach { (nw, se) ->
        val p1 = project(nw, bounds, frameTopLeft, frameAreaSize)
        val p2 = project(se, bounds, frameTopLeft, frameAreaSize)
        drawRect(
          color = UberColors.MapPark,
          topLeft = Offset(min(p1.x, p2.x), min(p1.y, p2.y)),
          size = Size((p2.x - p1.x).coerceAtLeast(10f), (p2.y - p1.y).coerceAtLeast(10f)),
        )
      }

      // 3. Muted SF street grid (Mission/SoMa/Embarcadero)
      val roadStrokeMajor = 6.dp.toPx()
      val roadStrokeMinor = 3.dp.toPx()
      val casingStroke = 8.dp.toPx()

      // Mission / Dolores North-South grid streets
      val nsLons = listOf(-122.4280, -122.4258, -122.4215, -122.4175, -122.4135, -122.4092)
      nsLons.forEach { lon ->
        val s = project(LatLng(37.746, lon), bounds, frameTopLeft, frameAreaSize)
        val e = project(LatLng(37.772, lon), bounds, frameTopLeft, frameAreaSize)
        drawLine(UberColors.MapRoadCasing, s, e, strokeWidth = roadStrokeMinor + 2f)
        drawLine(UberColors.MapRoad, s, e, strokeWidth = roadStrokeMinor)
      }
      val ewLats = listOf(37.7520, 37.7551, 37.7590, 37.7634, 37.7665, 37.7694)
      ewLats.forEach { lat ->
        val s = project(LatLng(lat, -122.434), bounds, frameTopLeft, frameAreaSize)
        val e = project(LatLng(lat, -122.402), bounds, frameTopLeft, frameAreaSize)
        drawLine(UberColors.MapRoadCasing, s, e, strokeWidth = roadStrokeMinor + 2f)
        drawLine(UberColors.MapRoad, s, e, strokeWidth = roadStrokeMinor)
      }

      // Major SF arterials: Market St, Mission St, Howard St, Folsom St, Embarcadero
      val arterials =
        listOf(
          listOf(LatLng(37.7640, -122.4340), LatLng(37.7955, -122.3935)), // Market St
          listOf(LatLng(37.7600, -122.4195), LatLng(37.7935, -122.3920)), // Mission St
          listOf(LatLng(37.7710, -122.4130), LatLng(37.7910, -122.3895)), // Howard St
          listOf(LatLng(37.7690, -122.4070), LatLng(37.7895, -122.3875)), // Folsom St
          listOf(LatLng(37.7810, -122.3880), LatLng(37.8040, -122.3990)), // Embarcadero
          listOf(LatLng(37.7860, -122.3940), LatLng(37.7950, -122.3740)), // Bay Bridge
        )
      arterials.forEach { seg ->
        val p1 = project(seg[0], bounds, frameTopLeft, frameAreaSize)
        val p2 = project(seg[1], bounds, frameTopLeft, frameAreaSize)
        drawLine(UberColors.MapRoadCasing, p1, p2, strokeWidth = casingStroke, cap = StrokeCap.Round)
        drawLine(UberColors.MapRoadMajor, p1, p2, strokeWidth = roadStrokeMajor, cap = StrokeCap.Round)
      }

      // 4. Route line (5dp solid black)
      if (phase == RidePhase.ChooseRide || phase == RidePhase.OnTrip) {
        val routePath =
          Path().apply {
            tripRoute.forEachIndexed { idx, pt ->
              val p = project(pt, bounds, frameTopLeft, frameAreaSize)
              if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
          }
        drawPath(
          path = routePath,
          color = UberColors.Black,
          style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      } else if (phase == RidePhase.DriverArriving) {
        val rem = Routes.remainingSegment(Routes.approachToDoloresPickup, approachProgress)
        if (rem.size >= 2) {
          val remPath =
            Path().apply {
              rem.forEachIndexed { idx, pt ->
                val p = project(pt, bounds, frameTopLeft, frameAreaSize)
                if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
              }
            }
          drawPath(
            path = remPath,
            color = UberColors.Black,
            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
        }
      }

      // 5. Pulsing ring around pickup during FindingRide
      if (phase == RidePhase.FindingRide) {
        val maxR = 76.dp.toPx()
        val r = 14.dp.toPx() + maxR * pulseFraction
        val alpha = (1f - pulseFraction) * 0.30f
        drawCircle(
          color = UberColors.UberBlue.copy(alpha = alpha),
          radius = r,
          center = pickupPx,
        )
        drawCircle(
          color = UberColors.UberBlue.copy(alpha = alpha * 1.3f),
          radius = r,
          center = pickupPx,
          style = Stroke(width = 2.dp.toPx()),
        )
      }

      // 6. Idle cars on ChooseRide (4 cars, 40-90dp from pickup, never under pins or chips)
      if (phase == RidePhase.ChooseRide) {
        val idleSpecs =
          listOf(
            Triple(Offset(-62.dp.toPx(), 48.dp.toPx()), 15f, mapCarStyle),
            Triple(Offset(58.dp.toPx(), 46.dp.toPx()), -75f, mapCarStyle),
            Triple(Offset(-54.dp.toPx(), -66.dp.toPx()), 92f, mapCarStyle),
            Triple(Offset(72.dp.toPx(), -42.dp.toPx()), 195f, mapCarStyle),
          )
        idleSpecs.forEach { (offset, heading, style) ->
          drawTopDownMapCar(
            center = pickupPx + offset,
            headingDeg = heading,
            style = style,
            scale = carPopScale.value,
          )
        }
      }

      // 7. Live moving vehicle on DriverArriving and OnTrip
      if (phase == RidePhase.DriverArriving) {
        val carCoord = Routes.pointAtProgress(Routes.approachToDoloresPickup, approachProgress)
        val carPx = project(carCoord, bounds, frameTopLeft, frameAreaSize)
        drawTopDownMapCar(
          center = carPx,
          headingDeg = smoothedHeading,
          style = mapCarStyle,
          scale = 1f,
        )
      } else if (phase == RidePhase.OnTrip) {
        val carCoord = Routes.pointAtProgress(tripRoute, tripProgress)
        val carPx = project(carCoord, bounds, frameTopLeft, frameAreaSize)
        drawTopDownMapCar(
          center = carPx,
          headingDeg = smoothedHeading,
          style = mapCarStyle,
          scale = 1f,
        )
      }

      // 8. Pickup pin (white dot in black ring) & Destination pin (black square)
      drawCircle(color = UberColors.Black, radius = 9.dp.toPx(), center = pickupPx)
      drawCircle(color = UberColors.White, radius = 4.dp.toPx(), center = pickupPx)

      if (phase == RidePhase.ChooseRide || phase == RidePhase.OnTrip) {
        val sq = 16.dp.toPx()
        drawRect(
          color = UberColors.Black,
          topLeft = Offset(destPx.x - sq / 2f, destPx.y - sq / 2f),
          size = Size(sq, sq),
        )
        val innerSq = 6.dp.toPx()
        drawRect(
          color = UberColors.White,
          topLeft = Offset(destPx.x - innerSq / 2f, destPx.y - innerSq / 2f),
          size = Size(innerSq, innerSq),
        )
      }
    }

    // 9. Label chips over pins
    if (phase == RidePhase.ConfirmPickup) {
      // Blue bubble "Dolores St Pickup" directly above pickup pin
      Surface(
        color = UberColors.UberBlue,
        shape = RoundedCornerShape(8.dp),
        shadowElevation = 4.dp,
        modifier =
          Modifier
            .offset {
              IntOffset(
                (pickupPx.x - 68.dp.toPx()).roundToInt().coerceIn(16, (totalW - 150.dp.toPx()).roundToInt()),
                (pickupPx.y - 52.dp.toPx()).roundToInt().coerceAtLeast(56),
              )
            },
      ) {
        Text(
          text = Brand.Copy.DOLORES_PICKUP_LABEL,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = UberColors.White,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    } else if (phase == RidePhase.ChooseRide) {
      // Pickup chip
      MapPinChip(
        label = Brand.Copy.DOLORES_PICKUP_LABEL,
        etaText = "${driverEtaMinutes}m",
        modifier =
          Modifier.offset {
            IntOffset(
              (pickupPx.x - 16.dp.toPx()).roundToInt().coerceIn(16, (totalW - 170.dp.toPx()).roundToInt()),
              (pickupPx.y + 14.dp.toPx()).roundToInt().coerceAtMost((frameBottom - 20.dp.toPx()).roundToInt()),
            )
          },
      )
      // Destination chip with black ETA box
      MapPinChip(
        label = destinationName,
        etaText = dropOffTimeText,
        modifier =
          Modifier.offset {
            IntOffset(
              (destPx.x - 140.dp.toPx()).roundToInt().coerceIn(16, (totalW - 170.dp.toPx()).roundToInt()),
              (destPx.y - 44.dp.toPx()).roundToInt().coerceAtLeast(60),
            )
          },
      )
    } else if (phase == RidePhase.DriverArriving) {
      MapPinChip(
        label = Brand.Copy.DOLORES_PICKUP_LABEL,
        etaText = if (driverEtaMinutes <= 0) "Here" else "${driverEtaMinutes}m",
        modifier =
          Modifier.offset {
            IntOffset(
              (pickupPx.x - 75.dp.toPx()).roundToInt().coerceIn(16, (totalW - 170.dp.toPx()).roundToInt()),
              (pickupPx.y - 46.dp.toPx()).roundToInt().coerceAtLeast(60),
            )
          },
      )
    } else if (phase == RidePhase.OnTrip) {
      MapPinChip(
        label = destinationName,
        etaText = dropOffTimeText,
        modifier =
          Modifier.offset {
            IntOffset(
              (destPx.x - 130.dp.toPx()).roundToInt().coerceIn(16, (totalW - 170.dp.toPx()).roundToInt()),
              (destPx.y - 44.dp.toPx()).roundToInt().coerceAtLeast(60),
            )
          },
      )
    }
  }
}

@Composable
private fun MapPinChip(
  label: String,
  etaText: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = UberColors.White,
    shape = RoundedCornerShape(6.dp),
    modifier =
      modifier
        .shadow(elevation = 4.dp, shape = RoundedCornerShape(6.dp))
        .border(0.5.dp, UberColors.Divider, RoundedCornerShape(6.dp)),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier.background(UberColors.Black).padding(horizontal = 7.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = etaText,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
          color = UberColors.White,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = UberColors.Black,
        maxLines = 1,
        modifier = Modifier.padding(end = 8.dp),
      )
    }
  }
}

@Composable
fun MiniRouteThumbnail(
  routePoints: List<LatLng>,
  modifier: Modifier = Modifier,
) {
  val bounds = remember(routePoints) { computeBounds(routePoints, paddingRatio = 0.25) }
  Canvas(
    modifier =
      modifier
        .background(UberColors.MapLand, RoundedCornerShape(10.dp))
        .border(1.dp, UberColors.Divider, RoundedCornerShape(10.dp)),
  ) {
    val pad = 8.dp.toPx()
    val area = Size((size.width - pad * 2).coerceAtLeast(10f), (size.height - pad * 2).coerceAtLeast(10f))
    val tl = Offset(pad, pad)

    // Subtle grid lines
    drawLine(UberColors.MapRoad, Offset(0f, size.height * 0.35f), Offset(size.width, size.height * 0.35f), 2.dp.toPx())
    drawLine(UberColors.MapRoad, Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), 2.dp.toPx())

    if (routePoints.size >= 2) {
      val path =
        Path().apply {
          routePoints.forEachIndexed { i, p ->
            val pt = project(p, bounds, tl, area)
            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
          }
        }
      drawPath(path, UberColors.Black, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
      val startPt = project(routePoints.first(), bounds, tl, area)
      val endPt = project(routePoints.last(), bounds, tl, area)
      drawCircle(UberColors.Black, radius = 3.5.dp.toPx(), center = startPt)
      drawRect(UberColors.Black, topLeft = Offset(endPt.x - 3.dp.toPx(), endPt.y - 3.dp.toPx()), size = Size(6.dp.toPx(), 6.dp.toPx()))
    }
  }
}
