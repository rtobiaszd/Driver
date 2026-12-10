package com.example.data

import com.example.model.LatLng
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object Routes {
  val doloresPickup = LatLng(-25.8200, -48.5380)

  val tripDoloresToFerryBuilding: List<LatLng> =
    listOf(
      LatLng(-25.8200, -48.5380),
      LatLng(-25.8180, -48.5365),
      LatLng(-25.8163, -48.5369),
      LatLng(-25.8150, -48.5340),
      LatLng(-25.8180, -48.5310),
      LatLng(-25.8220, -48.5295),
      LatLng(-25.8250, -48.5288),
      LatLng(-25.8285, -48.5283),
    )

  val approachToDoloresPickup: List<LatLng> =
    listOf(
      LatLng(-25.8245, -48.5410),
      LatLng(-25.8220, -48.5395),
      LatLng(-25.8200, -48.5380),
    )

  fun routeForDestination(
    placeId: String,
    destinationCoord: LatLng,
    originCoord: LatLng = doloresPickup,
  ): List<LatLng> {
    if (placeId == "caioba" && originCoord == doloresPickup) {
      return tripDoloresToFerryBuilding
    }
    return smoothArc(originCoord, destinationCoord)
  }

  fun distanceKm(from: LatLng, to: LatLng): Double {
    val r = 6371.0
    val dLat = Math.toRadians(to.lat - from.lat)
    val dLon = Math.toRadians(to.lon - from.lon)
    val a =
      sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(from.lat)) * cos(Math.toRadians(to.lat)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    return r * c
  }

  fun estimateFareBrl(from: LatLng, to: LatLng, pricePerKm: Double = 2.80): Double {
    val km = distanceKm(from, to).coerceIn(0.5, 120.0)
    val safeRate = pricePerKm.coerceIn(0.5, 50.0)
    val raw = 5.0 + km * safeRate
    return (kotlin.math.round(raw * 2.0) / 2.0).coerceAtLeast(8.0)
  }

  fun smoothArc(from: LatLng, to: LatLng, steps: Int = 24): List<LatLng> {
    val dLat = to.lat - from.lat
    val dLon = to.lon - from.lon
    val dist = hypot(dLat, dLon).coerceAtLeast(1e-6)
    val nx = -dLon / dist
    val ny = dLat / dist
    val curve = dist * 0.16

    return (0..steps).map { idx ->
      val t = idx.toDouble() / steps
      val bulge = sin(t * PI) * curve
      LatLng(
        lat = from.lat + dLat * t + nx * bulge,
        lon = from.lon + dLon * t + ny * bulge,
      )
    }
  }

  fun cumulativeLengths(points: List<LatLng>): DoubleArray {
    if (points.isEmpty()) return DoubleArray(0)
    val lengths = DoubleArray(points.size)
    val cosLat = cos(Math.toRadians(points.first().lat))
    for (i in 1 until points.size) {
      val dLat = points[i].lat - points[i - 1].lat
      val dLon = (points[i].lon - points[i - 1].lon) * cosLat
      lengths[i] = lengths[i - 1] + hypot(dLat, dLon)
    }
    return lengths
  }

  fun pointAtProgress(points: List<LatLng>, progress: Float): LatLng {
    if (points.isEmpty()) return doloresPickup
    if (points.size == 1) return points.first()
    val clamped = progress.coerceIn(0f, 1f).toDouble()
    val lengths = cumulativeLengths(points)
    val total = lengths.last()
    if (total <= 1e-9) return points.first()
    val target = clamped * total
    for (i in 1 until points.size) {
      if (target <= lengths[i] || i == points.lastIndex) {
        val segLen = (lengths[i] - lengths[i - 1]).coerceAtLeast(1e-9)
        val localT = ((target - lengths[i - 1]) / segLen).coerceIn(0.0, 1.0)
        return LatLng(
          lat = points[i - 1].lat + (points[i].lat - points[i - 1].lat) * localT,
          lon = points[i - 1].lon + (points[i].lon - points[i - 1].lon) * localT,
        )
      }
    }
    return points.last()
  }

  fun headingAtProgress(points: List<LatLng>, progress: Float): Float {
    if (points.size < 2) return 0f
    val p1 = pointAtProgress(points, (progress - 0.01f).coerceAtLeast(0f))
    val p2 = pointAtProgress(points, (progress + 0.015f).coerceAtMost(1f))
    val cosLat = cos(Math.toRadians(p1.lat))
    val dLat = p2.lat - p1.lat
    val dLon = (p2.lon - p1.lon) * cosLat
    if (hypot(dLat, dLon) < 1e-9) return 0f
    return Math.toDegrees(atan2(dLon, dLat)).toFloat()
  }

  fun remainingSegment(points: List<LatLng>, progress: Float): List<LatLng> {
    if (points.size < 2) return points
    val clamped = progress.coerceIn(0f, 1f).toDouble()
    val lengths = cumulativeLengths(points)
    val total = lengths.last()
    if (total <= 1e-9) return points
    val target = clamped * total
    val startPoint = pointAtProgress(points, progress)
    val result = mutableListOf(startPoint)
    for (i in 1 until points.size) {
      if (lengths[i] > target) {
        result.add(points[i])
      }
    }
    if (result.size == 1) result.add(points.last())
    return result
  }

  fun smoothAngleStep(currentDeg: Float, targetDeg: Float, maxDeltaDeg: Float = 15f): Float {
    var diff = (targetDeg - currentDeg) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    val step = diff.coerceIn(-maxDeltaDeg, maxDeltaDeg)
    return currentDeg + step
  }
}
