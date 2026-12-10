package com.example.data

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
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
import com.example.service.RideActionReceiver
import java.util.Locale

object RideAlertNotifier {
  const val CHANNEL_ID = "ubertinho_incoming_rides_v2"
  const val ONLINE_SERVICE_CHANNEL_ID = "ubertinho_driver_online_status_v1"
  const val NOTIFICATION_ID = 4091
  const val ONLINE_SERVICE_NOTIFICATION_ID = 4092
  const val EXTRA_INCOMING_RIDE_ID = "extra_incoming_ride_id"

  @Volatile
  var isAppForeground: Boolean = true

  @Volatile
  var isAlertActive: Boolean = false
    private set

  @Volatile
  var activeAlertRideId: String? = null
    private set

  @Volatile
  private var activeMediaPlayer: MediaPlayer? = null

  @Volatile
  private var activeRingtone: Ringtone? = null

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
          ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
          ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_ALARM)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build()

        val channel = NotificationChannel(
          CHANNEL_ID,
          "Chamados de Corrida (Alerta Contínuo)",
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "Toca som e vibração continuamente até o motorista aceitar ou recusar"
          enableVibration(true)
          vibrationPattern = longArrayOf(0L, 700L, 450L, 700L)
          lockscreenVisibility = Notification.VISIBILITY_PUBLIC
          setSound(soundUri, audioAttrs)
        }
        manager.createNotificationChannel(channel)
      }

      if (manager.getNotificationChannel(ONLINE_SERVICE_CHANNEL_ID) == null) {
        val serviceChannel = NotificationChannel(
          ONLINE_SERVICE_CHANNEL_ID,
          "Motorista Online",
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = "Mantém o recebimento de chamados ativo em segundo plano"
          setSound(null, null)
          enableVibration(false)
        }
        manager.createNotificationChannel(serviceChannel)
      }
    }
  }

  fun buildOnlineServiceNotification(context: Context): Notification {
    ensureChannel(context)
    val openAppIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingOpen = PendingIntent.getActivity(
      context,
      ONLINE_SERVICE_NOTIFICATION_ID,
      openAppIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    return NotificationCompat.Builder(context, ONLINE_SERVICE_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_car_notification)
      .setContentTitle("Ubertinho Motorista · Online")
      .setContentText("Aguardando novos chamados mesmo em segundo plano")
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setContentIntent(pendingOpen)
      .build()
  }

  fun startContinuousRideAlert(context: Context, ride: FirestoreRide, inForeground: Boolean = isAppForeground) {
    val alreadyAlertingSame = isAlertActive && activeAlertRideId == ride.id
    activeAlertRideId = ride.id
    isAlertActive = true

    if (!alreadyAlertingSame) {
      ensureChannel(context)
      startLoopingAlarmSound(context)
      startLoopingVibration(context)
    }

    if (!inForeground) {
      postIncomingRideFullScreenNotification(context, ride)
      bringAppToForegroundIfPermitted(context, ride.id)
    }
  }

  fun playForegroundAlertSound(context: Context) {
    startLoopingAlarmSound(context)
    startLoopingVibration(context)
    isAlertActive = true
  }

  fun notifyBackgroundIncomingRide(context: Context, ride: FirestoreRide) {
    startContinuousRideAlert(context, ride, inForeground = false)
  }

  private fun bringAppToForegroundIfPermitted(context: Context, rideId: String) {
    try {
      val launchIntent = Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        putExtra(EXTRA_INCOMING_RIDE_ID, rideId)
      }
      context.startActivity(launchIntent)
    } catch (_: Exception) {
    }
  }

  private fun postIncomingRideFullScreenNotification(context: Context, ride: FirestoreRide) {
    val hasPermission =
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    if (!hasPermission) return

    try {
      val fullScreenIntent = Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        putExtra(EXTRA_INCOMING_RIDE_ID, ride.id)
      }
      val fullScreenPendingIntent = PendingIntent.getActivity(
        context,
        NOTIFICATION_ID,
        fullScreenIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val acceptIntent = Intent(context, RideActionReceiver::class.java).apply {
        action = RideActionReceiver.ACTION_ACCEPT_RIDE
        putExtra(RideActionReceiver.EXTRA_RIDE_ID, ride.id)
      }
      val acceptPending = PendingIntent.getBroadcast(
        context,
        NOTIFICATION_ID + 1,
        acceptIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val declineIntent = Intent(context, RideActionReceiver::class.java).apply {
        action = RideActionReceiver.ACTION_DECLINE_RIDE
        putExtra(RideActionReceiver.EXTRA_RIDE_ID, ride.id)
      }
      val declinePending = PendingIntent.getBroadcast(
        context,
        NOTIFICATION_ID + 2,
        declineIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val priceStr = "R$ " + String.format(Locale("pt", "BR"), "%.2f", ride.priceBrl)
      val seatText = ride.seatOption.ifBlank { "1 lugar" }
      val summary = "${ride.originName} → ${ride.destinationName} · $priceStr ($seatText)"

      val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_car_notification)
        .setContentTitle("NOVA CORRIDA: ${ride.passengerName} ($priceStr)")
        .setContentText(summary)
        .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setCategory(NotificationCompat.CATEGORY_CALL)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setOngoing(true)
        .setAutoCancel(false)
        .setVibrate(longArrayOf(0L, 700L, 450L, 700L))
        .setContentIntent(fullScreenPendingIntent)
        .setFullScreenIntent(fullScreenPendingIntent, true)
        .addAction(0, "Aceitar", acceptPending)
        .addAction(0, "Recusar", declinePending)
        .build()

      notification.flags = notification.flags or Notification.FLAG_INSISTENT or Notification.FLAG_NO_CLEAR

      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      manager?.notify(NOTIFICATION_ID, notification)
    } catch (_: Exception) {
    }
  }

  fun stopAlert(context: Context) {
    isAlertActive = false
    activeAlertRideId = null
    try {
      activeMediaPlayer?.apply {
        if (isPlaying) stop()
        reset()
        release()
      }
    } catch (_: Exception) {
    } finally {
      activeMediaPlayer = null
    }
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

  private fun startLoopingAlarmSound(context: Context) {
    try {
      activeMediaPlayer?.apply {
        if (isPlaying) stop()
        release()
      }
      activeMediaPlayer = null
      activeRingtone?.stop()
      activeRingtone = null

      val uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
          ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
          ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
          ?: return

      val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

      try {
        val player = MediaPlayer().apply {
          setAudioAttributes(attrs)
          setDataSource(context.applicationContext, uri)
          isLooping = true
          prepare()
          start()
        }
        activeMediaPlayer = player
        return
      } catch (_: Exception) {
      }

      val ringtone = RingtoneManager.getRingtone(context.applicationContext, uri) ?: return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ringtone.isLooping = true
      }
      ringtone.audioAttributes = attrs
      ringtone.play()
      activeRingtone = ringtone
    } catch (_: Exception) {
    }
  }

  private fun startLoopingVibration(context: Context) {
    try {
      val vibrator = resolveVibrator(context) ?: return
      if (!vibrator.hasVibrator()) return
      val pattern = longArrayOf(0L, 650L, 350L)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val effect = VibrationEffect.createWaveform(pattern, 0)
        @Suppress("DEPRECATION")
        vibrator.vibrate(
          effect,
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        )
      } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(pattern, 0)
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
