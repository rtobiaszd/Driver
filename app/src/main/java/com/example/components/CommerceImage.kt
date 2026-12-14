package com.example.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ImagePickerUtils

@Composable
fun CommercePhoto(
  imageUrl: String,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
  fallback: @Composable () -> Unit,
) {
  val trimmed = imageUrl.trim()
  if (trimmed.isBlank()) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
      fallback()
    }
    return
  }

  if (trimmed.startsWith("data:image", ignoreCase = true)) {
    val bitmap = remember(trimmed) { ImagePickerUtils.decodeDataUriBitmap(trimmed) }
    if (bitmap != null) {
      Image(
        bitmap = bitmap,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
      )
    } else {
      Box(modifier = modifier, contentAlignment = Alignment.Center) {
        fallback()
      }
    }
    return
  }

  val context = LocalContext.current
  var loadFailed by remember(trimmed) { mutableStateOf(false) }

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    if (loadFailed) {
      fallback()
    } else {
      AsyncImage(
        model = ImageRequest.Builder(context)
          .data(trimmed)
          .crossfade(true)
          .build(),
        contentDescription = contentDescription,
        contentScale = contentScale,
        onError = { loadFailed = true },
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}
