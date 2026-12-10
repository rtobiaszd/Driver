package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.firebase.FirestoreRide
import java.util.Locale

object RideAlertNotifier {
  private const val CHANNEL_ID = "ubertinho_incoming_rides_v1"
  private const val NOTIFICATION_ID = 4091

  @Volatile
  private var activeRingtone: Ringtone? = null

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) != null) return

      val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val audioAttrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

      val channel = NotificationChannel(
        CHANNEL_ID,
        "Novas Corridas",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "Alertas sonoros, vibração e notificações de novos chamados"
        enableVibration(true)
        vibrationPattern = longArrayOf(0L, 450L, 220L, 450L, 220L, 450L)
        setSound(soundUri, audioAttrs)
      }
      manager.createNotificationChannel(channel)
    }
  }

  fun playForegroundAlertSound(context: Context) {
    playAlertTone(context, isRingtone = true)
    vibratePattern(context, longArrayOf(0L, 220L, 120L, 220L))
  }

  fun notifyBackgroundIncomingRide(context: Context, ride: FirestoreRide) {
    ensureChannel(context)
    playAlertTone(context, isRingtone = true)
    vibratePattern(context, longArrayOf(0L, 500L, 200L, 500L, 200L, 500L))

    val hasPermission =
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    if (!hasPermission) return

    try {
      val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
      val pendingIntent = PendingIntent.getActivity(
        context,
        NOTIFICATION_ID,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val priceStr = "R$ " + String.format(Locale("pt", "BR"), "%.2f", ride.priceBrl)
      val seatText = ride.seatOption.ifBlank { "1 lugar" }
      val summary = "${ride.originName} → ${ride.destinationName} · $priceStr ($seatText)"

      val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_car_notification)
        .setContentTitle("Nova corrida de ${ride.passengerName}!")
        .setContentText(summary)
        .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_CALL)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setVibrate(longArrayOf(0L, 500L, 200L, 500L, 200L, 500L))
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      manager?.notify(NOTIFICATION_ID, notification)
    } catch (_: Exception) {
    }
  }

  fun stopAlert(context: Context) {
    try {
      activeRingtone?.stop()
    } catch (_: Exception) {
    } finally {
      activeRingtone = null
    }
    try {
      val vibrator = resolveVibrator(context)
      vibrator?.cancel()
    } catch (_: Exception) {
    }
    try {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      manager?.cancel(NOTIFICATION_ID)
    } catch (_: Exception) {
    }
  }

  private fun playAlertTone(context: Context, isRingtone: Boolean) {
    try {
      activeRingtone?.stop()
      val uri =
        (if (isRingtone) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) else null)
          ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
          ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
          ?: return
      val ringtone = RingtoneManager.getRingtone(context.applicationContext, uri) ?: return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ringtone.isLooping = false
      }
      ringtone.play()
      activeRingtone = ringtone
    } catch (_: Exception) {
    }
  }

  private fun vibratePattern(context: Context, pattern: LongArray) {
    try {
      val vibrator = resolveVibrator(context) ?: return
      if (!vibrator.hasVibrator()) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
      } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(pattern, -1)
      }
    } catch (_: Exception) {
    }
  }

  private fun resolveVibrator(context: Context): Vibrator? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      manager?.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
  }
}
