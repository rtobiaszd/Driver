package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.MainActivity
import com.example.data.RideAlertNotifier
import com.example.firebase.UberFirestoreRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RideActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val rideId = intent.getStringExtra(EXTRA_RIDE_ID)?.trim().orEmpty()
    val action = intent.action ?: return
    if (rideId.isEmpty()) return

    RideAlertNotifier.stopAlert(context)

    val newStatus = when (action) {
      ACTION_ACCEPT_RIDE -> "accepted"
      ACTION_DECLINE_RIDE -> "cancelled"
      else -> return
    }

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        UberFirestoreRepository(context.applicationContext).updateRideStatus(rideId, newStatus)
      } catch (_: Exception) {
      } finally {
        if (newStatus == "accepted") {
          try {
            val openIntent = Intent(context, MainActivity::class.java).apply {
              flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                  Intent.FLAG_ACTIVITY_SINGLE_TOP or
                  Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            context.startActivity(openIntent)
          } catch (_: Exception) {
          }
        }
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_ACCEPT_RIDE = "com.example.action.ACCEPT_RIDE"
    const val ACTION_DECLINE_RIDE = "com.example.action.DECLINE_RIDE"
    const val EXTRA_RIDE_ID = "extra_ride_id"
  }
}
