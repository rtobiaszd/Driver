package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.DriverInfo

object DriverPreferences {
  private const val PREFS_NAME = "ubertinho_driver_prefs"
  private const val KEY_PHONE = "driver_phone"
  private const val KEY_NAME = "driver_name"
  private const val KEY_VEHICLE = "driver_vehicle"
  private const val KEY_PLATE = "driver_plate"

  fun getPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  fun getDriverPhone(context: Context): String {
    return getPrefs(context).getString(KEY_PHONE, "5541999990191") ?: "5541999990191"
  }

  fun getDriverName(context: Context): String {
    return getPrefs(context).getString(KEY_NAME, "Sabrina Mengarda") ?: "Sabrina Mengarda"
  }

  fun getDriverVehicle(context: Context): String {
    return getPrefs(context).getString(KEY_VEHICLE, "Renault Kwid Intense") ?: "Renault Kwid Intense"
  }

  fun getDriverPlate(context: Context): String {
    return getPrefs(context).getString(KEY_PLATE, "BDB3C56") ?: "BDB3C56"
  }

  fun saveDriver(context: Context, name: String, phone: String, vehicle: String, plate: String) {
    val cleanPhone = phone.filter { it.isDigit() }
    getPrefs(context).edit()
      .putString(KEY_NAME, name.trim())
      .putString(KEY_PHONE, cleanPhone)
      .putString(KEY_VEHICLE, vehicle.trim())
      .putString(KEY_PLATE, plate.trim())
      .apply()
  }

  fun getDriverInfo(context: Context): DriverInfo {
    return DriverInfo(
      id = "drv_active",
      name = getDriverName(context),
      rating = 5.0,
      vehicleModel = getDriverVehicle(context),
      vehicleColor = "Branco",
      plate = getDriverPlate(context),
      isTopRated = true,
      usesMarcusPhoto = false,
    )
  }
}
