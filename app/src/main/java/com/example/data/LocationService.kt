package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import com.example.model.LatLng
import com.example.model.Place
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume

data class GpsLocationResult(
  val coordinate: LatLng,
  val accuracyMeters: Float? = null,
  val isFreshFix: Boolean = true,
)

data class ReverseGeocodeResult(
  val displayAddress: String,
  val hasHouseNumber: Boolean,
  val formattedCoords: String,
)

object LocationService {

  fun formatCoordinates(lat: Double, lon: Double): String =
    String.format(Locale.US, "%.6f, %.6f", lat, lon)

  fun hasLocationPermission(context: Context): Boolean {
    val fineGranted = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    return fineGranted || coarseGranted
  }

  suspend fun getCurrentLocation(context: Context): LatLng? =
    getCurrentLocationDetails(context)?.coordinate

  suspend fun getCurrentLocationDetails(context: Context): GpsLocationResult? = withContext(Dispatchers.IO) {
    if (!hasLocationPermission(context)) return@withContext null

    // 1. Prefer Google Play Services FusedLocation high-accuracy fresh fix
    val fused = requestFusedCurrentLocation(context)
    if (fused != null) {
      return@withContext GpsLocationResult(
        coordinate = LatLng(fused.latitude, fused.longitude),
        accuracyMeters = if (fused.hasAccuracy()) fused.accuracy else null,
        isFreshFix = true,
      )
    }

    // 2. Fallback to Android LocationManagerCompat active current location request
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
      ?: return@withContext null

    val gpsFresh = if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
      requestPlatformCurrentLocation(context, lm, LocationManager.GPS_PROVIDER, timeoutMs = 4500L)
    } else null
    if (gpsFresh != null) {
      return@withContext GpsLocationResult(
        coordinate = LatLng(gpsFresh.latitude, gpsFresh.longitude),
        accuracyMeters = if (gpsFresh.hasAccuracy()) gpsFresh.accuracy else null,
        isFreshFix = true,
      )
    }

    val networkFresh = if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
      requestPlatformCurrentLocation(context, lm, LocationManager.NETWORK_PROVIDER, timeoutMs = 3000L)
    } else null
    if (networkFresh != null) {
      return@withContext GpsLocationResult(
        coordinate = LatLng(networkFresh.latitude, networkFresh.longitude),
        accuracyMeters = if (networkFresh.hasAccuracy()) networkFresh.accuracy else null,
        isFreshFix = true,
      )
    }

    // 3. Last resort: pick freshest recent getLastKnownLocation (avoiding ancient stale coordinates when fresher exists)
    val providers = listOf(
      LocationManager.GPS_PROVIDER,
      LocationManager.NETWORK_PROVIDER,
      LocationManager.PASSIVE_PROVIDER,
    )
    var bestLocation: Location? = null
    for (provider in providers) {
      if (lm.isProviderEnabled(provider)) {
        val loc = try {
          @Suppress("MissingPermission")
          lm.getLastKnownLocation(provider)
        } catch (_: SecurityException) {
          null
        }
        if (loc != null && isBetterLocation(loc, bestLocation)) {
          bestLocation = loc
        }
      }
    }
    bestLocation?.let {
      GpsLocationResult(
        coordinate = LatLng(it.latitude, it.longitude),
        accuracyMeters = if (it.hasAccuracy()) it.accuracy else null,
        isFreshFix = locationAgeMillis(it) < 120_000L,
      )
    }
  }

  @SuppressLint("MissingPermission")
  private suspend fun requestFusedCurrentLocation(context: Context): Location? {
    return try {
      val client = LocationServices.getFusedLocationProviderClient(context)
      val req = CurrentLocationRequest.Builder()
        .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
        .setMaxUpdateAgeMillis(0L)
        .setDurationMillis(5000L)
        .build()
      withTimeoutOrNull(5500L) {
        suspendCancellableCoroutine { cont ->
          val cts = CancellationTokenSource()
          cont.invokeOnCancellation { cts.cancel() }
          client.getCurrentLocation(req, cts.token)
            .addOnSuccessListener { loc ->
              if (cont.isActive) cont.resume(loc)
            }
            .addOnFailureListener {
              if (cont.isActive) cont.resume(null)
            }
            .addOnCanceledListener {
              if (cont.isActive) cont.resume(null)
            }
        }
      }
    } catch (_: Throwable) {
      null
    }
  }

  @SuppressLint("MissingPermission")
  private suspend fun requestPlatformCurrentLocation(
    context: Context,
    lm: LocationManager,
    provider: String,
    timeoutMs: Long,
  ): Location? {
    return try {
      withTimeoutOrNull(timeoutMs) {
        suspendCancellableCoroutine { cont ->
          val cs = CancellationSignal()
          cont.invokeOnCancellation { cs.cancel() }
          LocationManagerCompat.getCurrentLocation(
            lm,
            provider,
            cs,
            ContextCompat.getMainExecutor(context),
          ) { loc ->
            if (cont.isActive) cont.resume(loc)
          }
        }
      }
    } catch (_: Throwable) {
      null
    }
  }

  private fun locationAgeMillis(loc: Location): Long {
    val elapsedNowMs = SystemClock.elapsedRealtime()
    val locElapsedMs = loc.elapsedRealtimeNanos / 1_000_000L
    return if (locElapsedMs > 0L && elapsedNowMs >= locElapsedMs) {
      elapsedNowMs - locElapsedMs
    } else {
      (System.currentTimeMillis() - loc.time).coerceAtLeast(0L)
    }
  }

  private fun isBetterLocation(candidate: Location, currentBest: Location?): Boolean {
    if (currentBest == null) return true
    val ageDelta = locationAgeMillis(currentBest) - locationAgeMillis(candidate)
    if (ageDelta > 120_000L) return true
    if (ageDelta < -120_000L) return false
    val accDelta = candidate.accuracy - currentBest.accuracy
    if (accDelta < -15f) return true
    if (accDelta <= 15f && ageDelta > 0L) return true
    return false
  }

  suspend fun reverseGeocode(lat: Double, lon: Double): String =
    reverseGeocodeWithDetails(context = null, lat = lat, lon = lon).displayAddress

  suspend fun reverseGeocodeWithDetails(
    context: Context?,
    lat: Double,
    lon: Double,
  ): ReverseGeocodeResult = withContext(Dispatchers.IO) {
    val coords = formatCoordinates(lat, lon)
    var road = ""
    var house = ""
    var suburb = ""
    var city = ""
    var fallbackDisplay = ""

    // 1. Query Nominatim at building zoom (zoom=18)
    try {
      val endpoint = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&zoom=18&addressdetails=1"
      val jsonText = httpGet(endpoint)
      if (jsonText != null) {
        val obj = JSONObject(jsonText)
        val addr = obj.optJSONObject("address")
        road = addr?.optString("road").orEmpty()
          .ifBlank { addr?.optString("pedestrian").orEmpty() }
          .ifBlank { addr?.optString("residential").orEmpty() }
        house = addr?.optString("house_number").orEmpty()
        suburb = addr?.optString("suburb").orEmpty().ifBlank { addr?.optString("neighbourhood").orEmpty() }
        city = addr?.optString("city").orEmpty()
          .ifBlank { addr?.optString("town").orEmpty() }
          .ifBlank { addr?.optString("municipality").orEmpty() }
        fallbackDisplay = obj.optString("display_name", "").take(70)
      }
    } catch (_: Exception) {
    }

    // 2. Supplement missing street/house number using Android Geocoder if available
    if (context != null && (house.isBlank() || road.isBlank()) && Geocoder.isPresent()) {
      try {
        val geocoder = Geocoder(context, Locale("pt", "BR"))
        @Suppress("DEPRECATION")
        val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          suspendCancellableCoroutine { cont ->
            geocoder.getFromLocation(lat, lon, 1) { addresses ->
              if (cont.isActive) cont.resume(addresses)
            }
          }
        } else {
          geocoder.getFromLocation(lat, lon, 1)
        }
        val first = list?.firstOrNull()
        if (first != null) {
          if (road.isBlank()) road = first.thoroughfare.orEmpty()
          if (house.isBlank()) house = first.subThoroughfare.orEmpty()
          if (suburb.isBlank()) suburb = first.subLocality.orEmpty()
          if (city.isBlank()) city = first.locality.orEmpty().ifBlank { first.subAdminArea.orEmpty() }
        }
      } catch (_: Exception) {
      }
    }

    buildReverseGeocodeResult(
      road = road,
      house = house,
      suburb = suburb,
      city = city,
      fallbackDisplay = fallbackDisplay,
      coords = coords,
    )
  }

  internal fun buildReverseGeocodeResult(
    road: String,
    house: String,
    suburb: String,
    city: String,
    fallbackDisplay: String,
    coords: String,
  ): ReverseGeocodeResult {
    val cleanRoad = road.trim()
    val cleanHouse = house.trim()
    val cleanSuburb = suburb.trim()
    val cleanCity = city.trim()
    val hasNumber = cleanHouse.isNotBlank()

    val primary = if (cleanRoad.isNotBlank() && hasNumber) {
      "$cleanRoad, $cleanHouse"
    } else {
      cleanRoad
    }
    val secondary = listOf(cleanSuburb, cleanCity).filter { it.isNotBlank() }.joinToString(" - ")
    val baseAddress = listOf(primary, secondary).filter { it.isNotBlank() }.joinToString(" · ")
      .ifBlank { fallbackDisplay.trim() }

    val finalDisplay = when {
      baseAddress.isBlank() -> "GPS: $coords"
      hasNumber -> baseAddress
      else -> "$baseAddress (sem nº) · GPS $coords"
    }

    return ReverseGeocodeResult(
      displayAddress = finalDisplay,
      hasHouseNumber = hasNumber,
      formattedCoords = coords,
    )
  }

  suspend fun searchAddresses(query: String, biasCoord: LatLng? = null): List<Place> = withContext(Dispatchers.IO) {
    val trimmed = query.trim()
    if (trimmed.length < 2) return@withContext emptyList()
    try {
      val encoded = URLEncoder.encode(trimmed, "UTF-8")
      val viewboxParam = if (biasCoord != null) {
        val left = biasCoord.lon - 0.35
        val right = biasCoord.lon + 0.35
        val top = biasCoord.lat + 0.35
        val bottom = biasCoord.lat - 0.35
        "&viewbox=$left,$top,$right,$bottom"
      } else {
        ""
      }
      val endpoint = "https://nominatim.openstreetmap.org/search?format=jsonv2&q=$encoded&countrycodes=br&limit=8&addressdetails=1$viewboxParam"
      val jsonText = httpGet(endpoint) ?: return@withContext emptyList()
      val arr = JSONArray(jsonText)
      val results = mutableListOf<Place>()
      for (i in 0 until arr.length()) {
        val item = arr.optJSONObject(i) ?: continue
        val lat = item.optString("lat").toDoubleOrNull() ?: continue
        val lon = item.optString("lon").toDoubleOrNull() ?: continue
        val addr = item.optJSONObject("address")
        val road = addr?.optString("road").orEmpty()
        val house = addr?.optString("house_number").orEmpty()
        val displayName = item.optString("display_name").ifBlank { trimmed }
        val streetWithNumber = listOf(road, house).filter { it.isNotBlank() }.joinToString(", ")
        val shortName = item.optString("name").ifBlank {
          streetWithNumber.ifBlank { displayName.substringBefore(",") }
        }.let { base ->
          if (house.isNotBlank() && !base.contains(house)) "$base, $house" else base
        }
        val placeId = "osm_${item.optString("place_id", "$i")}"
        results.add(
          Place(
            id = placeId,
            name = shortName,
            address = displayName,
            coordinate = LatLng(lat, lon),
            isRecent = false,
            category = item.optString("type", "Endereço"),
            defaultTripMinutes = 12,
          ),
        )
      }
      results
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun httpGet(urlString: String): String? {
    val conn = (URL(urlString).openConnection() as? HttpURLConnection) ?: return null
    return try {
      conn.requestMethod = "GET"
      conn.connectTimeout = 5000
      conn.readTimeout = 5000
      conn.setRequestProperty("User-Agent", "UbertinhoAndroid/1.0")
      conn.setRequestProperty("Accept-Language", "pt-BR,pt;q=0.9")
      if (conn.responseCode in 200..299) {
        conn.inputStream.bufferedReader().use { it.readText() }
      } else {
        null
      }
    } finally {
      conn.disconnect()
    }
  }
}
