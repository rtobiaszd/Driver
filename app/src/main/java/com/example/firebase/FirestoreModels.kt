package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val phone: String = "",
  val role: String = "passenger",
  val linkedDriverId: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = buildMap {
    put("userId", userId)
    put("displayName", displayName)
    put("phone", phone)
    put("role", role)
    if (linkedDriverId.isNotBlank()) put("linkedDriverId", linkedDriverId)
    put("createdAt", FieldValue.serverTimestamp())
    put("updatedAt", FieldValue.serverTimestamp())
  }

  fun toUpdateMap(existingCreatedAt: Any): Map<String, Any> = buildMap {
    put("userId", userId)
    put("displayName", displayName)
    put("phone", phone)
    put("role", role)
    if (linkedDriverId.isNotBlank()) put("linkedDriverId", linkedDriverId)
    put("createdAt", existingCreatedAt)
    put("updatedAt", FieldValue.serverTimestamp())
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreAuthorizedDriver(
  @DocumentId val id: String = "",
  val email: String = "",
  val phone: String = "",
  val addedByEmail: String = "",
  @get:PropertyName("isActive")
  @set:PropertyName("isActive")
  var isActive: Boolean = true,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "email" to email.trim().lowercase(),
    "phone" to phone.filter { it.isDigit() }.take(30),
    "addedByEmail" to addedByEmail.trim().lowercase(),
    "isActive" to isActive,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )

  fun toUpdateMap(existingCreatedAt: Any): Map<String, Any> = mapOf(
    "email" to email.trim().lowercase(),
    "phone" to phone.filter { it.isDigit() }.take(30),
    "addedByEmail" to addedByEmail.trim().lowercase(),
    "isActive" to isActive,
    "createdAt" to existingCreatedAt,
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class FirestoreDriver(
  @DocumentId val id: String = "",
  val driverId: String = "",
  val email: String = "",
  val name: String = "",
  val phone: String = "",
  val vehicleModel: String = "",
  val vehicleColor: String = "Branco",
  val plate: String = "",
  val inviteCode: String = "",
  @get:PropertyName("isActive")
  @set:PropertyName("isActive")
  var isActive: Boolean = true,
  val rating: Double = 5.0,
  val pricePerKm: Double = 2.80,
  val apkDownloadUrl: String = "",
  val lat: Double = -25.8285,
  val lon: Double = -48.5283,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "driverId" to driverId,
    "email" to email.trim().lowercase(),
    "name" to name,
    "phone" to phone,
    "vehicleModel" to vehicleModel,
    "vehicleColor" to vehicleColor,
    "plate" to plate,
    "inviteCode" to inviteCode,
    "isActive" to isActive,
    "rating" to rating,
    "pricePerKm" to pricePerKm.coerceIn(0.5, 50.0),
    "apkDownloadUrl" to apkDownloadUrl.trim().take(400),
    "lat" to lat.coerceIn(-90.0, 90.0),
    "lon" to lon.coerceIn(-180.0, 180.0),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )

  fun toUpdateMap(existingCreatedAt: Any): Map<String, Any> = mapOf(
    "driverId" to driverId,
    "email" to email.trim().lowercase(),
    "name" to name,
    "phone" to phone,
    "vehicleModel" to vehicleModel,
    "vehicleColor" to vehicleColor,
    "plate" to plate,
    "inviteCode" to inviteCode,
    "isActive" to isActive,
    "rating" to rating,
    "pricePerKm" to pricePerKm.coerceIn(0.5, 50.0),
    "apkDownloadUrl" to apkDownloadUrl.trim().take(400),
    "lat" to lat.coerceIn(-90.0, 90.0),
    "lon" to lon.coerceIn(-180.0, 180.0),
    "createdAt" to existingCreatedAt,
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class FirestoreFriendship(
  @DocumentId val id: String = "",
  val friendshipId: String = "",
  val driverId: String = "",
  val driverName: String = "",
  val driverPhone: String = "",
  val driverVehicle: String = "",
  val driverInviteCode: String = "",
  val passengerId: String = "",
  val passengerName: String = "",
  val passengerEmail: String = "",
  val addedVia: String = "qrcode",
  val status: String = "pending",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "friendshipId" to friendshipId,
    "driverId" to driverId,
    "driverName" to driverName.take(100),
    "driverPhone" to driverPhone.take(30),
    "driverVehicle" to driverVehicle.take(100),
    "driverInviteCode" to driverInviteCode.take(16),
    "passengerId" to passengerId,
    "passengerName" to passengerName.ifBlank { "Cliente" }.take(100),
    "passengerEmail" to passengerEmail.trim().lowercase().take(160),
    "addedVia" to addedVia,
    "status" to "pending",
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class FirestoreRide(
  @DocumentId val id: String = "",
  val passengerId: String = "",
  val passengerName: String = "",
  val passengerPhone: String = "",
  val driverId: String = "",
  val driverName: String = "",
  val vehicleLabel: String = "",
  val originName: String = "",
  val originLat: Double = 0.0,
  val originLon: Double = 0.0,
  val destinationName: String = "",
  val destinationAddress: String = "",
  val destLat: Double = 0.0,
  val destLon: Double = 0.0,
  val priceBrl: Double = 0.0,
  val paymentMethod: String = "Pix / Dinheiro",
  val seatOption: String = "1 lugar",
  val status: String = "pending",
  val rating: Double = 0.0,
  val tipBrl: Double = 0.0,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "passengerId" to passengerId,
    "passengerName" to passengerName,
    "passengerPhone" to passengerPhone,
    "driverId" to driverId,
    "driverName" to driverName,
    "vehicleLabel" to vehicleLabel,
    "originName" to originName,
    "originLat" to originLat,
    "originLon" to originLon,
    "destinationName" to destinationName,
    "destinationAddress" to destinationAddress,
    "destLat" to destLat,
    "destLon" to destLon,
    "priceBrl" to priceBrl,
    "paymentMethod" to paymentMethod,
    "seatOption" to seatOption,
    "status" to "pending",
    "rating" to 0.0,
    "tipBrl" to 0.0,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class FirestoreAppRelease(
  @DocumentId val id: String = "latest",
  val versionCode: Int = 1,
  val versionName: String = "1.0",
  val apkUrl: String = "",
  val gitRepo: String = "",
  val releaseNotes: String = "",
  val autoUpdateEnabled: Boolean = true,
  val updatedByEmail: String = "",
  val updatedAt: Timestamp? = null,
) {
  fun toWriteMap(): Map<String, Any> = mapOf(
    "versionCode" to versionCode.coerceAtLeast(1),
    "versionName" to versionName.trim().ifBlank { "1.0" }.take(40),
    "apkUrl" to apkUrl.trim().take(500),
    "gitRepo" to gitRepo.trim().take(160),
    "releaseNotes" to releaseNotes.trim().take(400),
    "autoUpdateEnabled" to autoUpdateEnabled,
    "updatedByEmail" to updatedByEmail.trim().lowercase().take(160),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

