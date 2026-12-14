package com.example.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.theme.UberColors
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

fun extractCodeFromQrPayload(raw: String): String {
  val trimmed = raw.trim()
  if (trimmed.isEmpty()) return ""
  for (marker in listOf("mytinhos://driver/", "ubertinho://driver/")) {
    val idx = trimmed.indexOf(marker, ignoreCase = true)
    if (idx >= 0) {
      val tail = trimmed.substring(idx + marker.length)
      val cleanTail = tail.substringBefore("?").substringBefore("/").trim()
      if (cleanTail.isNotEmpty()) return cleanTail.uppercase()
    }
  }
  return trimmed.uppercase()
}

@Composable
fun QrCodeImage(
  content: String,
  modifier: Modifier = Modifier,
  sizePx: Int = 512,
) {
  val bitmap = remember(content, sizePx) {
    if (content.isBlank()) null
    else {
      try {
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
        val pixels = IntArray(sizePx * sizePx)
        val black = android.graphics.Color.BLACK
        val white = android.graphics.Color.WHITE
        for (y in 0 until sizePx) {
          val offset = y * sizePx
          for (x in 0 until sizePx) {
            pixels[offset + x] = if (matrix.get(x, y)) black else white
          }
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
          setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
      } catch (_: Exception) {
        null
      }
    }
  }

  if (bitmap != null) {
    Image(
      bitmap = bitmap.asImageBitmap(),
      contentDescription = "QR Code $content",
      contentScale = ContentScale.Fit,
      modifier = modifier,
    )
  }
}

@Composable
fun QrCodeScannerDialog(
  onCodeScanned: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
    )
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    BackHandler { onDismiss() }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black),
    ) {
      if (hasCameraPermission) {
        val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
        val handledOnce = remember { AtomicBoolean(false) }

        DisposableEffect(Unit) {
          onDispose { analysisExecutor.shutdown() }
        }

        AndroidView(
          factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener(
              {
                try {
                  val cameraProvider = cameraProviderFuture.get()
                  val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                  }
                  val reader = MultiFormatReader().apply {
                    setHints(
                      mapOf(
                        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                        DecodeHintType.TRY_HARDER to true,
                      ),
                    )
                  }
                  val analyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                      analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        decodeQrFromImageProxy(imageProxy, reader)?.let { decodedText ->
                          if (handledOnce.compareAndSet(false, true)) {
                            val code = extractCodeFromQrPayload(decodedText)
                            previewView.post {
                              onCodeScanned(code)
                            }
                          }
                        }
                      }
                    }

                  cameraProvider.unbindAll()
                  cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analyzer,
                  )
                } catch (_: Exception) {
                }
              },
              ContextCompat.getMainExecutor(ctx),
            )
            previewView
          },
          modifier = Modifier.fillMaxSize(),
        )

        // Targeting frame overlay
        Box(
          modifier = Modifier
            .align(Alignment.Center)
            .fillMaxWidth(0.7f)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Transparent),
        ) {
          Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(24.dp),
            border = androidx.compose.foundation.BorderStroke(3.dp, UberColors.White),
            modifier = Modifier.fillMaxSize(),
          ) {}
        }
      } else {
        Column(
          modifier = Modifier
            .align(Alignment.Center)
            .padding(28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(
            Icons.Filled.QrCodeScanner,
            contentDescription = null,
            tint = UberColors.White,
            modifier = Modifier.size(64.dp),
          )
          Spacer(Modifier.height(16.dp))
          Text(
            text = "Permita o acesso à câmera para ler o QR Code do motorista.",
            style = MaterialTheme.typography.titleMedium,
            color = UberColors.White,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(16.dp))
          Button(
            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            colors = ButtonDefaults.buttonColors(containerColor = UberColors.White, contentColor = UberColors.Black),
            modifier = Modifier.height(48.dp),
          ) {
            Text("Permitir Câmera", style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      // Top bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(color = Color.Black.copy(alpha = 0.65f), shape = RoundedCornerShape(20.dp)) {
          Text(
            text = "Aponte para o QR Code do motorista",
            style = MaterialTheme.typography.labelLarge,
            color = UberColors.White,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.65f))
            .testTag("qr_scanner_close_button"),
        ) {
          Icon(Icons.Filled.Close, contentDescription = "Fechar câmera", tint = UberColors.White)
        }
      }

      // Bottom Cancel button
      OutlinedButton(
        onClick = onDismiss,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(horizontal = 24.dp, vertical = 20.dp)
          .fillMaxWidth()
          .height(50.dp),
      ) {
        Text("Digitar código manualmente", color = UberColors.White, style = MaterialTheme.typography.titleMedium)
      }
    }
  }
}

private fun decodeQrFromImageProxy(
  imageProxy: ImageProxy,
  reader: MultiFormatReader,
): String? {
  return try {
    val plane = imageProxy.planes.firstOrNull() ?: return null
    val buffer = plane.buffer
    val data = ByteArray(buffer.remaining())
    buffer.get(data)

    val source = PlanarYUVLuminanceSource(
      data,
      plane.rowStride,
      imageProxy.height,
      0,
      0,
      imageProxy.width,
      imageProxy.height,
      false,
    )
    val bitmap = BinaryBitmap(HybridBinarizer(source))
    val result = reader.decodeWithState(bitmap)
    result?.text
  } catch (_: Exception) {
    null
  } finally {
    reader.reset()
    imageProxy.close()
  }
}
