package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.DriverInfo

object DriverPreferences {
  private const val PREFS_NAME = "ubertinho_driver_prefs"
  private const val KEY_APP_MODE = "app_mode" // "driver", "passenger", or null
  private const val KEY_LINKED_DRIVER_ID = "linked_driver_id"
  private const val KEY_LINKED_INVITE_CODE = "linked_invite_code"
  private const val KEY_PHONE = "driver_phone"
  private const val KEY_NAME = "driver_name"
  private const val KEY_VEHICLE = "driver_vehicle"
  private const val KEY_COLOR = "driver_color"
  private const val KEY_PLATE = "driver_plate"
  private const val KEY_PRICE_PER_KM = "driver_price_per_km"
  private const val KEY_APK_DOWNLOAD_URL = "driver_apk_download_url"
  private const val KEY_HIDE_DRIVER_EARNINGS = "driver_hide_earnings"
  private const val KEY_DRIVER_PLAN_EXPIRES_AT = "driver_plan_expires_at"
  private const val KEY_COMMERCE_PLAN_EXPIRES_AT = "commerce_plan_expires_at"
  private const val KEY_LAST_INSTALLED_UPDATE_SHA = "last_installed_update_sha"
  private const val KEY_CLIENT_PHONE = "client_phone"

  fun getClientPhone(context: Context): String {
    return getPrefs(context).getString(KEY_CLIENT_PHONE, "") ?: ""
  }

  fun setClientPhone(context: Context, phone: String) {
    val cleanPhone = phone.filter { it.isDigit() }
    getPrefs(context).edit().putString(KEY_CLIENT_PHONE, cleanPhone).apply()
  }

  fun getLastInstalledUpdateSha(context: Context): String {
    return getPrefs(context).getString(KEY_LAST_INSTALLED_UPDATE_SHA, "") ?: ""
  }

  fun setLastInstalledUpdateSha(context: Context, sha: String) {
    getPrefs(context).edit().putString(KEY_LAST_INSTALLED_UPDATE_SHA, sha.trim()).apply()
  }

  fun getDriverPlanExpiresAt(context: Context): Long {
    return getPrefs(context).getLong(KEY_DRIVER_PLAN_EXPIRES_AT, 0L)
  }

  fun setDriverPlanExpiresAt(context: Context, expiresAt: Long) {
    getPrefs(context).edit().putLong(KEY_DRIVER_PLAN_EXPIRES_AT, expiresAt).apply()
  }

  fun isDriverPlanActive(context: Context): Boolean {
    return System.currentTimeMillis() < getDriverPlanExpiresAt(context)
  }

  fun getCommercePlanExpiresAt(context: Context): Long {
    return getPrefs(context).getLong(KEY_COMMERCE_PLAN_EXPIRES_AT, 0L)
  }

  fun setCommercePlanExpiresAt(context: Context, expiresAt: Long) {
    getPrefs(context).edit().putLong(KEY_COMMERCE_PLAN_EXPIRES_AT, expiresAt).apply()
  }

  fun isCommercePlanActive(context: Context): Boolean {
    return System.currentTimeMillis() < getCommercePlanExpiresAt(context)
  }

  fun isDriverEarningsHidden(context: Context): Boolean {
    return getPrefs(context).getBoolean(KEY_HIDE_DRIVER_EARNINGS, false)
  }

  fun setDriverEarningsHidden(context: Context, hidden: Boolean) {
    getPrefs(context).edit().putBoolean(KEY_HIDE_DRIVER_EARNINGS, hidden).apply()
  }

  fun getPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  fun getAppMode(context: Context): String? {
    return getPrefs(context).getString(KEY_APP_MODE, null)
  }

  fun saveAppMode(context: Context, mode: String?) {
    getPrefs(context).edit().apply {
      if (mode == null) remove(KEY_APP_MODE) else putString(KEY_APP_MODE, mode)
    }.apply()
  }

  fun getLinkedDriverId(context: Context): String? {
    return getPrefs(context).getString(KEY_LINKED_DRIVER_ID, null)?.takeIf { it.isNotBlank() }
  }

  fun getLinkedInviteCode(context: Context): String? {
    return getPrefs(context).getString(KEY_LINKED_INVITE_CODE, null)?.takeIf { it.isNotBlank() }
  }

  fun saveLinkedDriver(context: Context, driverId: String?, inviteCode: String?) {
    getPrefs(context).edit().apply {
      if (driverId.isNullOrBlank()) remove(KEY_LINKED_DRIVER_ID) else putString(KEY_LINKED_DRIVER_ID, driverId)
      if (inviteCode.isNullOrBlank()) remove(KEY_LINKED_INVITE_CODE) else putString(KEY_LINKED_INVITE_CODE, inviteCode.trim().uppercase())
    }.apply()
  }

  fun hasConfiguredDriver(context: Context): Boolean {
    return !getPrefs(context).getString(KEY_NAME, null).isNullOrBlank()
  }

  fun getDriverPhone(context: Context): String {
    return getPrefs(context).getString(KEY_PHONE, "") ?: ""
  }

  fun getDriverName(context: Context): String {
    return getPrefs(context).getString(KEY_NAME, "Motorista Parceiro") ?: "Motorista Parceiro"
  }

  fun getDriverVehicle(context: Context): String {
    return getPrefs(context).getString(KEY_VEHICLE, "Veículo Particular") ?: "Veículo Particular"
  }

  fun getDriverColor(context: Context): String {
    return getPrefs(context).getString(KEY_COLOR, "Branco") ?: "Branco"
  }

  fun getDriverPlate(context: Context): String {
    return getPrefs(context).getString(KEY_PLATE, "---") ?: "---"
  }

  fun getDriverPricePerKm(context: Context): Double {
    val raw = getPrefs(context).getFloat(KEY_PRICE_PER_KM, 2.80f).toDouble()
    return raw.coerceIn(0.5, 50.0)
  }

  fun getApkDownloadUrl(context: Context): String {
    return getPrefs(context).getString(KEY_APK_DOWNLOAD_URL, "") ?: ""
  }

  fun saveDriver(
    context: Context,
    name: String,
    phone: String,
    vehicle: String,
    plate: String,
    color: String = "Branco",
    pricePerKm: Double = 2.80,
    apkDownloadUrl: String = getApkDownloadUrl(context),
  ) {
    val cleanPhone = phone.filter { it.isDigit() }
    val safeRate = pricePerKm.coerceIn(0.5, 50.0).toFloat()
    getPrefs(context).edit()
      .putString(KEY_NAME, name.trim())
      .putString(KEY_PHONE, cleanPhone)
      .putString(KEY_VEHICLE, vehicle.trim())
      .putString(KEY_COLOR, color.trim().ifBlank { "Branco" })
      .putString(KEY_PLATE, plate.trim().uppercase())
      .putFloat(KEY_PRICE_PER_KM, safeRate)
      .putString(KEY_APK_DOWNLOAD_URL, apkDownloadUrl.trim())
      .apply()
  }

  fun getDriverInfo(context: Context, driverId: String = "local_driver"): DriverInfo {
    return DriverInfo(
      id = driverId,
      name = getDriverName(context),
      rating = 5.0,
      vehicleModel = getDriverVehicle(context),
      vehicleColor = getDriverColor(context),
      plate = getDriverPlate(context),
      isTopRated = true,
      usesMarcusPhoto = false,
      pricePerKm = getDriverPricePerKm(context),
    )
  }
}
