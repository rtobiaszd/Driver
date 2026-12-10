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
data class FirestoreDriver(
  @DocumentId val id: String = "",
  val driverId: String = "",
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
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "driverId" to driverId,
    "name" to name,
    "phone" to phone,
    "vehicleModel" to vehicleModel,
    "vehicleColor" to vehicleColor,
    "plate" to plate,
    "inviteCode" to inviteCode,
    "isActive" to isActive,
    "rating" to rating,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )

  fun toUpdateMap(existingCreatedAt: Any): Map<String, Any> = mapOf(
    "driverId" to driverId,
    "name" to name,
    "phone" to phone,
    "vehicleModel" to vehicleModel,
    "vehicleColor" to vehicleColor,
    "plate" to plate,
    "inviteCode" to inviteCode,
    "isActive" to isActive,
    "rating" to rating,
    "createdAt" to existingCreatedAt,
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
    "status" to "pending",
    "rating" to 0.0,
    "tipBrl" to 0.0,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}
