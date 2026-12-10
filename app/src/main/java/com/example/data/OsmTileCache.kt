package com.example.data

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sinh
import kotlin.math.tan

data class TileKey(val z: Int, val x: Int, val y: Int) {
  val cacheKey: String get() = "$z/$x/$y"
}

object OsmTileCache {
  private val memoryCache = object : LruCache<String, ImageBitmap>(140) {}
  private val failedRecently = LruCache<String, Long>(200)
  private val inFlightMutex = Mutex()
  private val inFlightKeys = HashSet<String>()

  fun getCachedSync(key: TileKey): ImageBitmap? = memoryCache.get(key.cacheKey)

  suspend fun loadTile(context: Context, key: TileKey): ImageBitmap? {
    memoryCache.get(key.cacheKey)?.let { return it }

    val lastFail = failedRecently.get(key.cacheKey)
    if (lastFail != null && System.currentTimeMillis() - lastFail < 20_000L) {
      return null
    }

    val alreadyLoading = inFlightMutex.withLock {
      if (inFlightKeys.contains(key.cacheKey)) {
        true
      } else {
        inFlightKeys.add(key.cacheKey)
        false
      }
    }
    if (alreadyLoading) return null

    return try {
      withContext(Dispatchers.IO) {
        val tileDir = File(context.cacheDir, "osm_tiles/${key.z}/${key.x}")
        val tileFile = File(tileDir, "${key.y}.png")

        if (tileFile.exists() && tileFile.length() > 100L) {
          val bmp = BitmapFactory.decodeFile(tileFile.absolutePath)?.asImageBitmap()
          if (bmp != null) {
            memoryCache.put(key.cacheKey, bmp)
            return@withContext bmp
          }
        }

        val bytes = fetchTileBytes(key)
        if (bytes != null && bytes.size > 100) {
          val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
          if (bmp != null) {
            memoryCache.put(key.cacheKey, bmp)
            try {
              if (!tileDir.exists()) tileDir.mkdirs()
              tileFile.writeBytes(bytes)
            } catch (_: Exception) {
            }
            return@withContext bmp
          }
        }

        failedRecently.put(key.cacheKey, System.currentTimeMillis())
        null
      }
    } finally {
      inFlightMutex.withLock {
        inFlightKeys.remove(key.cacheKey)
      }
    }
  }

  private fun fetchTileBytes(key: TileKey): ByteArray? {
    val urlStr = "https://tile.openstreetmap.org/${key.z}/${key.x}/${key.y}.png"
    val conn = (URL(urlStr).openConnection() as? HttpURLConnection) ?: return null
    return try {
      conn.requestMethod = "GET"
      conn.connectTimeout = 6000
      conn.readTimeout = 6000
      conn.setRequestProperty("User-Agent", "UbertinhoAndroid/1.0 (https://github.com/sb4fun88)")
      conn.setRequestProperty("Accept", "image/png,image/*;q=0.8")
      if (conn.responseCode in 200..299) {
        conn.inputStream.use { it.readBytes() }
      } else {
        null
      }
    } catch (_: Exception) {
      null
    } finally {
      conn.disconnect()
    }
  }

  fun latToTileY(lat: Double, zoom: Int): Double {
    val clamped = lat.coerceIn(-85.05112878, 85.05112878)
    val rad = Math.toRadians(clamped)
    val n = (1 shl zoom).toDouble()
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * n
  }

  fun lonToTileX(lon: Double, zoom: Int): Double {
    val n = (1 shl zoom).toDouble()
    return (lon + 180.0) / 360.0 * n
  }

  fun tileXToLon(tileX: Double, zoom: Int): Double {
    val n = (1 shl zoom).toDouble()
    return tileX / n * 360.0 - 180.0
  }

  fun tileYToLat(tileY: Double, zoom: Int): Double {
    val n = (1 shl zoom).toDouble()
    val rad = kotlin.math.atan(sinh(PI * (1.0 - 2.0 * tileY / n)))
    return Math.toDegrees(rad)
  }

  fun wrapTileX(x: Int, zoom: Int): Int {
    val n = 1 shl zoom
    val mod = x % n
    return if (mod < 0) mod + n else mod
  }

  fun computeBestZoom(
    minLat: Double,
    maxLat: Double,
    minLon: Double,
    maxLon: Double,
    areaWidthPx: Float,
    areaHeightPx: Float,
    tileSizePx: Float,
  ): Int {
    if (areaWidthPx <= 0f || areaHeightPx <= 0f || tileSizePx <= 0f) return 15
    for (z in 17 downTo 10) {
      val dx = (lonToTileX(maxLon, z) - lonToTileX(minLon, z)) * tileSizePx
      val dy = (latToTileY(minLat, z) - latToTileY(maxLat, z)) * tileSizePx
      if (dx <= areaWidthPx * 0.86f && dy <= areaHeightPx * 0.86f) {
        return z
      }
    }
    return 10
  }

  fun floorTile(value: Double): Int = floor(value).toInt()
}
