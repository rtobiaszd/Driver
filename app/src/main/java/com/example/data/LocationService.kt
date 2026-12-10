package com.example.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.model.LatLng
import com.example.model.Place
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object LocationService {

  suspend fun getCurrentLocation(context: Context): LatLng? = withContext(Dispatchers.IO) {
    val fineGranted = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    if (!fineGranted && !coarseGranted) return@withContext null

    try {
      val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        ?: return@withContext null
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
          if (loc != null && (bestLocation == null || loc.accuracy < bestLocation.accuracy)) {
            bestLocation = loc
          }
        }
      }
      bestLocation?.let { LatLng(it.latitude, it.longitude) }
    } catch (_: Exception) {
      null
    }
  }

  suspend fun reverseGeocode(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
    try {
      val endpoint = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&addressdetails=1"
      val jsonText = httpGet(endpoint) ?: return@withContext ""
      val obj = JSONObject(jsonText)
      val addr = obj.optJSONObject("address")
      val road = addr?.optString("road").orEmpty()
      val house = addr?.optString("house_number").orEmpty()
      val suburb = addr?.optString("suburb").orEmpty().ifBlank { addr?.optString("neighbourhood").orEmpty() }
      val city = addr?.optString("city").orEmpty()
        .ifBlank { addr?.optString("town").orEmpty() }
        .ifBlank { addr?.optString("municipality").orEmpty() }

      val primary = listOf(road, house).filter { it.isNotBlank() }.joinToString(", ")
      val secondary = listOf(suburb, city).filter { it.isNotBlank() }.joinToString(" - ")
      listOf(primary, secondary).filter { it.isNotBlank() }.joinToString(" · ")
        .ifBlank { obj.optString("display_name", "").take(70) }
    } catch (_: Exception) {
      ""
    }
  }

  suspend fun searchAddresses(query: String): List<Place> = withContext(Dispatchers.IO) {
    val trimmed = query.trim()
    if (trimmed.length < 2) return@withContext emptyList()
    try {
      val encoded = URLEncoder.encode(trimmed, "UTF-8")
      val endpoint = "https://nominatim.openstreetmap.org/search?format=jsonv2&q=$encoded&countrycodes=br&limit=8&addressdetails=1"
      val jsonText = httpGet(endpoint) ?: return@withContext emptyList()
      val arr = JSONArray(jsonText)
      val results = mutableListOf<Place>()
      for (i in 0 until arr.length()) {
        val item = arr.optJSONObject(i) ?: continue
        val lat = item.optString("lat").toDoubleOrNull() ?: continue
        val lon = item.optString("lon").toDoubleOrNull() ?: continue
        val displayName = item.optString("display_name").ifBlank { trimmed }
        val shortName = item.optString("name").ifBlank { displayName.substringBefore(",") }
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
