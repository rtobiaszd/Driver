package com.example.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.data.RideAlertNotifier
import com.example.firebase.UberFirestoreRepository
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class DriverOnlineService : Service() {
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var listenJob: Job? = null
  private var activeDriverId: String? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      RideAlertNotifier.stopAlert(this)
      stopSelf()
      return START_NOT_STICKY
    }

    val notification = RideAlertNotifier.buildOnlineServiceNotification(this)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(
        RideAlertNotifier.ONLINE_SERVICE_NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
      )
    } else {
      startForeground(RideAlertNotifier.ONLINE_SERVICE_NOTIFICATION_ID, notification)
    }

    val driverId = intent?.getStringExtra(EXTRA_DRIVER_ID)?.trim().orEmpty()
    if (driverId.isNotEmpty() && driverId != activeDriverId) {
      activeDriverId = driverId
      startListening(driverId)
    }
    return START_STICKY
  }

  private fun startListening(driverId: String) {
    listenJob?.cancel()
    listenJob = serviceScope.launch {
      try {
        if (FirebaseApp.getApps(applicationContext).isEmpty()) return@launch
        val repo = UberFirestoreRepository(applicationContext)
        repo.observeRidesForDriver(driverId).collect { rides ->
          val pending = rides.firstOrNull { it.status == "pending" }
          if (pending != null) {
            RideAlertNotifier.startContinuousRideAlert(
              context = applicationContext,
              ride = pending,
              inForeground = RideAlertNotifier.isAppForeground,
            )
          } else if (RideAlertNotifier.isAlertActive) {
            RideAlertNotifier.stopAlert(applicationContext)
          }
        }
      } catch (_: Exception) {
      }
    }
  }

  override fun onDestroy() {
    listenJob?.cancel()
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    private const val EXTRA_DRIVER_ID = "extra_driver_id"
    private const val ACTION_STOP = "com.example.action.STOP_DRIVER_ONLINE_SERVICE"

    fun start(context: Context, driverId: String) {
      if (driverId.isBlank()) return
      try {
        val intent = Intent(context, DriverOnlineService::class.java).apply {
          putExtra(EXTRA_DRIVER_ID, driverId)
        }
        ContextCompat.startForegroundService(context, intent)
      } catch (_: Exception) {
      }
    }

    fun stop(context: Context) {
      try {
        context.stopService(Intent(context, DriverOnlineService::class.java))
      } catch (_: Exception) {
      }
    }
  }
}
