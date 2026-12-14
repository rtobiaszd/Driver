package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ImagePickerUtils {
  private const val MAX_BASE64_CHARS = 56_000

  suspend fun uriToCompressedDataUri(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = 360,
  ): String? = withContext(Dispatchers.IO) {
    try {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
      }
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

      var sampleSize = 1
      val largestSide = maxOf(bounds.outWidth, bounds.outHeight)
      while (largestSide / sampleSize > maxDimensionPx * 2) {
        sampleSize *= 2
      }

      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: return@withContext null

      val ratio = minOf(
        maxDimensionPx.toFloat() / decoded.width.toFloat(),
        maxDimensionPx.toFloat() / decoded.height.toFloat(),
        1f,
      )
      val scaled = if (ratio < 1f) {
        val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
          if (it !== decoded) decoded.recycle()
        }
      } else {
        decoded
      }

      var quality = 76
      var encodedBytes: ByteArray
      do {
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        encodedBytes = out.toByteArray()
        quality -= 12
      } while (encodedBytes.size > (MAX_BASE64_CHARS * 3 / 4) && quality >= 30)

      scaled.recycle()
      val base64 = Base64.encodeToString(encodedBytes, Base64.NO_WRAP)
      if (base64.length > MAX_BASE64_CHARS) null else "data:image/jpeg;base64,$base64"
    } catch (_: Exception) {
      null
    }
  }

  fun decodeDataUriBitmap(dataUri: String): ImageBitmap? {
    if (!dataUri.startsWith("data:image", ignoreCase = true)) return null
    val commaIdx = dataUri.indexOf(',')
    if (commaIdx <= 0 || commaIdx >= dataUri.lastIndex) return null
    return try {
      val b64 = dataUri.substring(commaIdx + 1)
      val bytes = Base64.decode(b64, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
      null
    }
  }
}
