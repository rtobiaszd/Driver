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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OsmTileCache
import com.example.data.Routes
import com.example.data.TileKey
import com.example.model.LatLng
import com.example.model.MapCarStyle
import com.example.model.RidePhase
import com.example.theme.Brand
import com.example.theme.UberColors
import kotlinx.coroutines.launch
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
    return MapBounds(-25.845, -25.795, -48.560, -48.515)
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
  val latSpan = (maxLat - minLat).coerceAtLeast(0.005)
  val lonSpan = (maxLon - minLon).coerceAtLeast(0.005)
  return MapBounds(
    minLat = minLat - latSpan * paddingRatio,
    maxLat = maxLat + latSpan * paddingRatio,
    minLon = minLon - lonSpan * paddingRatio,
    maxLon = maxLon + lonSpan * paddingRatio,
  )
}

private fun projectMercator(
  coord: LatLng,
  zoom: Int,
  centerTileX: Double,
  centerTileY: Double,
  viewportCenter: Offset,
  tileSizePx: Float,
): Offset {
  val tx = OsmTileCache.lonToTileX(coord.lon, zoom)
  val ty = OsmTileCache.latToTileY(coord.lat, zoom)
  return Offset(
    x = viewportCenter.x + ((tx - centerTileX) * tileSizePx).toFloat(),
    y = viewportCenter.y + ((ty - centerTileY) * tileSizePx).toFloat(),
  )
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
  pickupLabel: String = Brand.Copy.DOLORES_PICKUP_LABEL,
  driverOnlineRadar: Boolean = false,
  showDriverRoute: Boolean = false,
) {
  val context = LocalContext.current
  val density = LocalDensity.current

  val carPopScale = remember { Animatable(1f) }
  LaunchedEffect(carPopGeneration) {
    carPopScale.snapTo(0.7f)
    carPopScale.animateTo(
      targetValue = 1.0f,
      animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
    )
  }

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

  val pickupRef = tripRoute.firstOrNull() ?: Routes.doloresPickup

  val framedPoints =
    remember(phase, tripRoute, pickupRef, driverOnlineRadar, showDriverRoute) {
      when {
        showDriverRoute -> tripRoute
        driverOnlineRadar || phase == RidePhase.ConfirmPickup || phase == RidePhase.FindingRide || phase == RidePhase.DriverArriving ->
          listOf(
            LatLng(pickupRef.lat - 0.0028, pickupRef.lon - 0.0028),
            LatLng(pickupRef.lat + 0.0028, pickupRef.lon + 0.0028),
          )
        else -> tripRoute
      }
    }

  val bounds = remember(framedPoints) { computeBounds(framedPoints, paddingRatio = 0.16) }

  var zoomDelta by remember(pickupRef, phase, showDriverRoute) { mutableIntStateOf(0) }
  var panPx by remember(pickupRef, phase, showDriverRoute) { mutableStateOf(Offset.Zero) }

  var smoothedHeading by remember(phase) { mutableFloatStateOf(0f) }
  val targetHeading =
    when (phase) {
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
      SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(cal.time)
    }

  val loadedTiles = remember { mutableStateMapOf<String, ImageBitmap>() }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(UberColors.MapLand)
        .pointerInput(Unit) {
          detectDragGestures { change, dragAmount ->
            change.consume()
            panPx += dragAmount
          }
        }
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent(PointerEventPass.Main)
              event.changes.forEach { it.consume() }
            }
          }
        },
  ) {
    val totalW = with(density) { maxWidth.toPx() }
    val totalH = with(density) { maxHeight.toPx() }
    val sheetPx = with(density) { bottomSheetHeightDp.toPx() }
    val marginPx = with(density) { 28.dp.toPx() }
    val topBarSafePx = with(density) { 58.dp.toPx() }

    val frameTopLeft = Offset(marginPx, topBarSafePx + marginPx * 0.4f)
    val frameBottom = (totalH - sheetPx - marginPx * 0.5f).coerceAtLeast(frameTopLeft.y + 160f)
    val frameAreaSize =
      Size(
        width = (totalW - marginPx * 2f).coerceAtLeast(120f),
        height = (frameBottom - frameTopLeft.y).coerceAtLeast(120f),
      )

    val tileSizePx = with(density) { 256.dp.toPx().coerceIn(256f, 640f) }
    val baseZoom = remember(bounds, frameAreaSize.width, frameAreaSize.height, tileSizePx) {
      OsmTileCache.computeBestZoom(
        minLat = bounds.minLat,
        maxLat = bounds.maxLat,
        minLon = bounds.minLon,
        maxLon = bounds.maxLon,
        areaWidthPx = frameAreaSize.width,
        areaHeightPx = frameAreaSize.height,
        tileSizePx = tileSizePx,
      )
    }
    val zoom = (baseZoom + zoomDelta).coerceIn(10, 18)

    val centerLat = (bounds.minLat + bounds.maxLat) / 2.0
    val centerLon = (bounds.minLon + bounds.maxLon) / 2.0
    val centerTileX = OsmTileCache.lonToTileX(centerLon, zoom) - (panPx.x / tileSizePx)
    val centerTileY = OsmTileCache.latToTileY(centerLat, zoom) - (panPx.y / tileSizePx)

    val viewportCenter = Offset(
      x = frameTopLeft.x + frameAreaSize.width / 2f,
      y = frameTopLeft.y + frameAreaSize.height / 2f,
    )

    // Compute visible tile grid across full screen (top to bottom)
    val minTileX = OsmTileCache.floorTile(centerTileX - viewportCenter.x / tileSizePx) - 1
    val maxTileX = OsmTileCache.floorTile(centerTileX + (totalW - viewportCenter.x) / tileSizePx) + 1
    val minTileY = OsmTileCache.floorTile(centerTileY - viewportCenter.y / tileSizePx) - 1
    val maxTileY = OsmTileCache.floorTile(centerTileY + (totalH - viewportCenter.y) / tileSizePx) + 1
    val maxValidTile = (1 shl zoom) - 1

    val visibleTiles = remember(zoom, minTileX, maxTileX, minTileY, maxTileY) {
      buildList {
        for (ty in minTileY..maxTileY) {
          if (ty < 0 || ty > maxValidTile) continue
          for (tx in minTileX..maxTileX) {
            val wrappedX = OsmTileCache.wrapTileX(tx, zoom)
            add(Triple(tx, ty, TileKey(zoom, wrappedX, ty)))
          }
        }
      }
    }

    LaunchedEffect(visibleTiles) {
      visibleTiles.forEach { (_, _, key) ->
        if (!loadedTiles.containsKey(key.cacheKey)) {
          val mem = OsmTileCache.getCachedSync(key)
          if (mem != null) {
            loadedTiles[key.cacheKey] = mem
          } else {
            launch {
              val bmp = OsmTileCache.loadTile(context, key)
              if (bmp != null) {
                loadedTiles[key.cacheKey] = bmp
              }
            }
          }
        }
      }
    }

    val pickupCoord = tripRoute.firstOrNull() ?: Routes.doloresPickup
    val destCoord = tripRoute.lastOrNull() ?: Routes.tripDoloresToFerryBuilding.last()

    val pickupPx = projectMercator(pickupCoord, zoom, centerTileX, centerTileY, viewportCenter, tileSizePx)
    val destPx = projectMercator(destCoord, zoom, centerTileX, centerTileY, viewportCenter, tileSizePx)

    Canvas(modifier = Modifier.fillMaxSize()) {
      // 1. Subtle placeholder background grid + Real OpenStreetMap raster tiles
      visibleTiles.forEach { (rawTx, rawTy, key) ->
        val left = (viewportCenter.x + (rawTx - centerTileX) * tileSizePx).toFloat()
        val top = (viewportCenter.y + (rawTy - centerTileY) * tileSizePx).toFloat()
        val tileImg = loadedTiles[key.cacheKey] ?: OsmTileCache.getCachedSync(key)
        if (tileImg != null) {
          drawImage(
            image = tileImg,
            dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
            dstSize = IntSize(tileSizePx.roundToInt() + 1, tileSizePx.roundToInt() + 1),
          )
        } else {
          drawRect(
            color = UberColors.MapLand,
            topLeft = Offset(left, top),
            size = Size(tileSizePx + 1f, tileSizePx + 1f),
          )
          drawRect(
            color = UberColors.MapRoad,
            topLeft = Offset(left, top),
            size = Size(tileSizePx, tileSizePx),
            style = Stroke(width = 1.dp.toPx()),
          )
        }
      }

      // 2. Route line (5dp solid black with crisp white outer casing for OSM contrast)
      if (phase == RidePhase.ChooseRide || phase == RidePhase.OnTrip || showDriverRoute) {
        val routePath =
          Path().apply {
            tripRoute.forEachIndexed { idx, pt ->
              val p = projectMercator(pt, zoom, centerTileX, centerTileY, viewportCenter, tileSizePx)
              if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
          }
        drawPath(
          path = routePath,
          color = UberColors.White.copy(alpha = 0.85f),
          style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
          path = routePath,
          color = UberColors.Black,
          style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      }

      // 3. Pulsing ring around pickup during FindingRide, DriverArriving, or Driver Online Radar
      if (phase == RidePhase.FindingRide || phase == RidePhase.DriverArriving || driverOnlineRadar) {
        val maxR = 72.dp.toPx()
        val r = 14.dp.toPx() + maxR * pulseFraction
        val alpha = (1f - pulseFraction) * 0.28f
        val ringColor = if (phase == RidePhase.DriverArriving) UberColors.EcoGreen else UberColors.UberBlue
        drawCircle(
          color = ringColor.copy(alpha = alpha),
          radius = r,
          center = pickupPx,
        )
        drawCircle(
          color = ringColor.copy(alpha = alpha * 1.4f),
          radius = r,
          center = pickupPx,
          style = Stroke(width = 2.dp.toPx()),
        )
      }

      // 4. Idle cars on ChooseRide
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

      // 5. Live moving vehicle on OnTrip, or driver car on Driver Radar
      if (phase == RidePhase.OnTrip) {
        val carCoord = Routes.pointAtProgress(tripRoute, tripProgress)
        val carPx = projectMercator(carCoord, zoom, centerTileX, centerTileY, viewportCenter, tileSizePx)
        drawTopDownMapCar(
          center = carPx,
          headingDeg = smoothedHeading,
          style = mapCarStyle,
          scale = 1f,
        )
      } else if (driverOnlineRadar) {
        drawTopDownMapCar(
          center = pickupPx,
          headingDeg = 0f,
          style = mapCarStyle,
          scale = 1.05f,
        )
      }

      // 6. Pickup pin & Destination pin
      if (!driverOnlineRadar) {
        drawCircle(color = UberColors.White, radius = 11.dp.toPx(), center = pickupPx)
        drawCircle(color = UberColors.Black, radius = 9.dp.toPx(), center = pickupPx)
        drawCircle(color = UberColors.White, radius = 4.dp.toPx(), center = pickupPx)
      }

      if (phase == RidePhase.ChooseRide || phase == RidePhase.OnTrip || showDriverRoute) {
        val sq = 16.dp.toPx()
        drawRect(
          color = UberColors.White,
          topLeft = Offset(destPx.x - sq / 2f - 2f, destPx.y - sq / 2f - 2f),
          size = Size(sq + 4f, sq + 4f),
        )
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

    // 7. Label chips over pins
    if (phase == RidePhase.ConfirmPickup) {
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
          text = pickupLabel,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = UberColors.White,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    } else if (phase == RidePhase.ChooseRide) {
      MapPinChip(
        label = pickupLabel,
        etaText = "${driverEtaMinutes}m",
        modifier =
          Modifier.offset {
            IntOffset(
              (pickupPx.x - 16.dp.toPx()).roundToInt().coerceIn(16, (totalW - 170.dp.toPx()).roundToInt()),
              (pickupPx.y + 14.dp.toPx()).roundToInt().coerceAtMost((frameBottom - 20.dp.toPx()).roundToInt()),
            )
          },
      )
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
        label = pickupLabel,
        etaText = if (driverEtaMinutes <= 0) "No local" else "~${driverEtaMinutes} min",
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

    // 8. Zoom controls (+ / -) on middle-right + OpenStreetMap Attribution
    Column(
      modifier =
        Modifier
          .align(Alignment.TopEnd)
          .padding(top = 112.dp, end = 12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        color = UberColors.White.copy(alpha = 0.94f),
        shape = CircleShape,
        shadowElevation = 4.dp,
        modifier =
          Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable { zoomDelta = (zoomDelta + 1).coerceAtMost(4) }
            .testTag("osm_zoom_in_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.Filled.Add, contentDescription = "Aumentar zoom", tint = UberColors.Black, modifier = Modifier.size(20.dp))
        }
      }
      Surface(
        color = UberColors.White.copy(alpha = 0.94f),
        shape = CircleShape,
        shadowElevation = 4.dp,
        modifier =
          Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable { zoomDelta = (zoomDelta - 1).coerceAtLeast(-5) }
            .testTag("osm_zoom_out_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.Filled.Remove, contentDescription = "Diminuir zoom", tint = UberColors.Black, modifier = Modifier.size(20.dp))
        }
      }
    }

    Surface(
      color = UberColors.White.copy(alpha = 0.85f),
      shape = RoundedCornerShape(6.dp),
      modifier =
        Modifier
          .align(Alignment.BottomStart)
          .padding(start = 10.dp, bottom = bottomSheetHeightDp + 10.dp),
    ) {
      Text(
        text = "© OpenStreetMap",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = UberColors.Black,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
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

private fun projectThumbnail(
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

    drawLine(UberColors.MapRoad, Offset(0f, size.height * 0.35f), Offset(size.width, size.height * 0.35f), 2.dp.toPx())
    drawLine(UberColors.MapRoad, Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), 2.dp.toPx())

    if (routePoints.size >= 2) {
      val path =
        Path().apply {
          routePoints.forEachIndexed { i, p ->
            val pt = projectThumbnail(p, bounds, tl, area)
            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
          }
        }
      drawPath(path, UberColors.Black, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
      val startPt = projectThumbnail(routePoints.first(), bounds, tl, area)
      val endPt = projectThumbnail(routePoints.last(), bounds, tl, area)
      drawCircle(UberColors.Black, radius = 3.5.dp.toPx(), center = startPt)
      drawRect(UberColors.Black, topLeft = Offset(endPt.x - 3.dp.toPx(), endPt.y - 3.dp.toPx()), size = Size(6.dp.toPx(), 6.dp.toPx()))
    }
  }
}
