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
data class FirestoreAuthorizedCommerce(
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

@Keep
@IgnoreExtraProperties
data class FirestoreCommerce(
  @DocumentId val id: String = "",
  val commerceId: String = "",
  val ownerEmail: String = "",
  val name: String = "",
  val category: String = "food", // food, drinks, market, hotel, service
  val description: String = "",
  val neighborhood: String = "Matinhos",
  val address: String = "",
  val phone: String = "",
  val pixKey: String = "",
  val imageUrl: String = "",
  val bannerUrl: String = "",
  val deliveryFeeBrl: Double = 5.0,
  val etaMinutes: Int = 30,
  val rating: Double = 5.0,
  @get:PropertyName("isActive")
  @set:PropertyName("isActive")
  var isActive: Boolean = true,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "commerceId" to commerceId,
    "ownerEmail" to ownerEmail.trim().lowercase().take(160),
    "name" to name.trim().ifBlank { "Comércio Matinhos" }.take(100),
    "category" to if (category in listOf("food", "drinks", "market", "hotel", "service")) category else "food",
    "description" to description.trim().take(300),
    "neighborhood" to neighborhood.trim().ifBlank { "Matinhos" }.take(80),
    "address" to address.trim().take(160),
    "phone" to phone.filter { it.isDigit() }.take(30),
    "pixKey" to pixKey.trim().take(160),
    "imageUrl" to imageUrl.trim().take(65000),
    "bannerUrl" to bannerUrl.trim().take(65000),
    "deliveryFeeBrl" to deliveryFeeBrl.coerceIn(0.0, 200.0),
    "etaMinutes" to etaMinutes.coerceIn(1, 240),
    "rating" to rating.coerceIn(1.0, 5.0),
    "isActive" to isActive,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )

  fun toUpdateMap(existingCreatedAt: Any): Map<String, Any> = mapOf(
    "commerceId" to commerceId,
    "ownerEmail" to ownerEmail.trim().lowercase().take(160),
    "name" to name.trim().ifBlank { "Comércio Matinhos" }.take(100),
    "category" to if (category in listOf("food", "drinks", "market", "hotel", "service")) category else "food",
    "description" to description.trim().take(300),
    "neighborhood" to neighborhood.trim().ifBlank { "Matinhos" }.take(80),
    "address" to address.trim().take(160),
    "phone" to phone.filter { it.isDigit() }.take(30),
    "pixKey" to pixKey.trim().take(160),
    "imageUrl" to imageUrl.trim().take(65000),
    "bannerUrl" to bannerUrl.trim().take(65000),
    "deliveryFeeBrl" to deliveryFeeBrl.coerceIn(0.0, 200.0),
    "etaMinutes" to etaMinutes.coerceIn(1, 240),
    "rating" to rating.coerceIn(1.0, 5.0),
    "isActive" to isActive,
    "createdAt" to existingCreatedAt,
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class FirestoreCommerceItem(
  @DocumentId val id: String = "",
  val commerceId: String = "",
  val commerceName: String = "",
  val itemType: String = "menu", // menu, drink, grocery, room, service
  val categoryName: String = "",
  val name: String = "",
  val description: String = "",
  val imageUrl: String = "",
  val priceBrl: Double = 0.0,
  @get:PropertyName("isAvailable")
  @set:PropertyName("isAvailable")
  var isAvailable: Boolean = true,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "commerceId" to commerceId,
    "commerceName" to commerceName.trim().take(100),
    "itemType" to if (itemType in listOf("menu", "drink", "grocery", "room", "service")) itemType else "menu",
    "categoryName" to categoryName.trim().take(60),
    "name" to name.trim().ifBlank { "Item" }.take(100),
    "description" to description.trim().take(240),
    "imageUrl" to imageUrl.trim().take(65000),
    "priceBrl" to priceBrl.coerceIn(0.0, 50000.0),
    "isAvailable" to isAvailable,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class FirestoreCommerceOrder(
  @DocumentId val id: String = "",
  val customerId: String = "",
  val customerName: String = "",
  val customerPhone: String = "",
  val commerceId: String = "",
  val commerceName: String = "",
  val commerceCategory: String = "food",
  val orderType: String = "delivery", // delivery, pickup, reservation
  val itemsSummary: String = "",
  val totalBrl: Double = 0.0,
  val deliveryAddress: String = "",
  val checkInDate: String = "",
  val checkOutDate: String = "",
  val guestsCount: Int = 1,
  val notes: String = "",
  val paymentMethod: String = "Pix Direto",
  val needsDriverDelivery: Boolean = false,
  val status: String = "pending", // pending, confirmed, preparing, out_for_delivery, completed, cancelled
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "customerId" to customerId,
    "customerName" to customerName.ifBlank { "Cliente" }.take(100),
    "customerPhone" to customerPhone.filter { it.isDigit() }.take(30),
    "commerceId" to commerceId,
    "commerceName" to commerceName.take(100),
    "commerceCategory" to if (commerceCategory in listOf("food", "drinks", "market", "hotel", "service")) commerceCategory else "food",
    "orderType" to if (orderType in listOf("delivery", "pickup", "reservation")) orderType else "delivery",
    "itemsSummary" to itemsSummary.take(500),
    "totalBrl" to totalBrl.coerceAtLeast(0.0),
    "deliveryAddress" to deliveryAddress.take(200),
    "checkInDate" to checkInDate.take(40),
    "checkOutDate" to checkOutDate.take(40),
    "guestsCount" to guestsCount.coerceIn(1, 20),
    "notes" to notes.take(300),
    "paymentMethod" to paymentMethod.take(60),
    "needsDriverDelivery" to needsDriverDelivery,
    "status" to "pending",
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class FirestorePixRequest(
  @DocumentId val id: String = "",
  val userId: String = "",
  val email: String = "",
  val userName: String = "",
  val phone: String = "",
  val requestType: String = "driver", // "driver" or "commerce"
  val storeName: String = "",
  val storeCategory: String = "food",
  val amountBrl: Double = 50.0,
  val pixKey: String = "r.tobias@hotmail.com.br",
  val status: String = "pending", // "pending", "approved", "rejected"
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "email" to email.trim().lowercase().take(160),
    "userName" to userName.trim().ifBlank { "Cliente Mytinhos" }.take(100),
    "phone" to phone.filter { it.isDigit() }.take(30),
    "requestType" to if (requestType == "commerce") "commerce" else "driver",
    "storeName" to storeName.trim().take(100),
    "storeCategory" to if (storeCategory in listOf("food", "drinks", "market", "hotel", "service")) storeCategory else "food",
    "amountBrl" to amountBrl.coerceIn(1.0, 5000.0),
    "pixKey" to pixKey.trim().ifBlank { "r.tobias@hotmail.com.br" }.take(160),
    "status" to "pending",
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )

  fun toUpdateMap(existingCreatedAt: Any): Map<String, Any> = mapOf(
    "userId" to userId,
    "email" to email.trim().lowercase().take(160),
    "userName" to userName.trim().ifBlank { "Cliente Mytinhos" }.take(100),
    "phone" to phone.filter { it.isDigit() }.take(30),
    "requestType" to if (requestType == "commerce") "commerce" else "driver",
    "storeName" to storeName.trim().take(100),
    "storeCategory" to if (storeCategory in listOf("food", "drinks", "market", "hotel", "service")) storeCategory else "food",
    "amountBrl" to amountBrl.coerceIn(1.0, 5000.0),
    "pixKey" to pixKey.trim().ifBlank { "r.tobias@hotmail.com.br" }.take(160),
    "status" to if (status in listOf("pending", "approved", "rejected")) status else "pending",
    "createdAt" to existingCreatedAt,
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}


