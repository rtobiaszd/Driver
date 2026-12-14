package com.example.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class UberFirestoreRepository(context: Context) {
  companion object {
    const val SUPER_ADMIN_EMAIL = "sb4fun88@gmail.com"
  }

  private val db: FirebaseFirestore =
    FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

  private fun currentUid(): String? = Firebase.auth.currentUser?.uid

  fun generateInviteCode(uid: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray())
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val code = buildString {
      append("UB")
      for (i in 0 until 4) {
        val idx = (digest[i].toInt() and 0xFF) % chars.length
        append(chars[idx])
      }
    }
    return code
  }

  fun observeUserProfile(uid: String): Flow<FirestoreUserProfile?> = callbackFlow {
    val ref = db.collection("users").document(uid)
    val reg = ref.addSnapshotListener { snap, error ->
      if (error != null) {
        FirestoreErrorHandler.handleFirestoreError(error, OperationType.GET, "users/$uid", currentUid())
        return@addSnapshotListener
      }
      trySend(snap?.toObject(FirestoreUserProfile::class.java))
    }
    awaitClose { reg.remove() }
  }

  suspend fun saveUserProfile(
    uid: String,
    displayName: String,
    phone: String,
    role: String,
    linkedDriverId: String = "",
  ): Result<Unit> = try {
    val docRef = db.collection("users").document(uid)
    val existing = docRef.get().await()
    val profile = FirestoreUserProfile(
      id = uid,
      userId = uid,
      displayName = displayName.ifBlank { "Usuário Mytinhos" }.take(100),
      phone = phone.take(30),
      role = if (role in listOf("driver", "commerce", "passenger_pending_pix", "commerce_pending_pix")) role else "passenger",
      linkedDriverId = linkedDriverId.take(128),
    )
    if (existing.exists()) {
      val createdAt = existing.getTimestamp("createdAt")
      if (createdAt != null) {
        docRef.set(profile.toUpdateMap(createdAt)).await()
      } else {
        docRef.set(profile.toCreateMap()).await()
      }
    } else {
      docRef.set(profile.toCreateMap()).await()
    }
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid", currentUid())
    Result.failure(e)
  }

  // =====================================================================
  // Super-Admin Driver Authorization (/authorized_drivers/{emailLower})
  // =====================================================================

  fun observeAuthorizedDriverByEmail(email: String): Flow<FirestoreAuthorizedDriver?> = callbackFlow {
    val normalized = email.trim().lowercase()
    if (normalized.isBlank()) {
      trySend(null)
      awaitClose {}
      return@callbackFlow
    }
    val ref = db.collection("authorized_drivers").document(normalized)
    val reg = ref.addSnapshotListener { snap, error ->
      if (error != null) {
        FirestoreErrorHandler.handleFirestoreError(error, OperationType.GET, "authorized_drivers/$normalized", currentUid())
        trySend(null)
        return@addSnapshotListener
      }
      trySend(snap?.toObject(FirestoreAuthorizedDriver::class.java))
    }
    awaitClose { reg.remove() }
  }

  fun observeAllAuthorizedDrivers(): Flow<List<FirestoreAuthorizedDriver>> = callbackFlow {
    val reg = db.collection("authorized_drivers").addSnapshotListener { snap, error ->
      if (error != null) {
        FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "authorized_drivers", currentUid())
        return@addSnapshotListener
      }
      val list = snap?.documents
        ?.mapNotNull { it.toObject(FirestoreAuthorizedDriver::class.java) }
        ?.sortedBy { it.email }
        ?: emptyList()
      trySend(list)
    }
    awaitClose { reg.remove() }
  }

  suspend fun addAuthorizedDriver(email: String, phone: String): Result<Unit> = try {
    val normalizedEmail = email.trim().lowercase()
    val cleanPhone = phone.filter { it.isDigit() }.take(30)
    require(normalizedEmail.contains("@") && normalizedEmail.contains(".")) {
      "Informe um e-mail válido."
    }
    require(cleanPhone.length >= 10) {
      "Informe um número de telefone/WhatsApp válido com DDD (mín. 10 dígitos)."
    }
    val docRef = db.collection("authorized_drivers").document(normalizedEmail)
    val existing = docRef.get().await()
    val entry = FirestoreAuthorizedDriver(
      id = normalizedEmail,
      email = normalizedEmail,
      phone = cleanPhone,
      addedByEmail = SUPER_ADMIN_EMAIL,
      isActive = true,
    )
    if (existing.exists()) {
      val createdAt = existing.getTimestamp("createdAt")
      if (createdAt != null) {
        docRef.set(entry.toUpdateMap(createdAt)).await()
      } else {
        docRef.set(entry.toCreateMap()).await()
      }
    } else {
      docRef.set(entry.toCreateMap()).await()
    }
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "authorized_drivers", currentUid())
    Result.failure(e)
  }

  suspend fun deactivateAuthorizedDriver(email: String): Result<Unit> = try {
    val normalizedEmail = email.trim().lowercase()
    db.collection("authorized_drivers").document(normalizedEmail).delete().await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "authorized_drivers/$email", currentUid())
    Result.failure(e)
  }

  // =====================================================================
  // Super-Admin Commerce Authorization (/authorized_commerces/{emailLower})
  // =====================================================================

  fun observeAuthorizedCommerceByEmail(email: String): Flow<FirestoreAuthorizedCommerce?> = callbackFlow {
    val normalized = email.trim().lowercase()
    if (normalized.isBlank()) {
      trySend(null)
      awaitClose {}
      return@callbackFlow
    }
    val ref = db.collection("authorized_commerces").document(normalized)
    val reg = ref.addSnapshotListener { snap, error ->
      if (error != null) {
        FirestoreErrorHandler.handleFirestoreError(error, OperationType.GET, "authorized_commerces/$normalized", currentUid())
        trySend(null)
        return@addSnapshotListener
      }
      trySend(snap?.toObject(FirestoreAuthorizedCommerce::class.java))
    }
    awaitClose { reg.remove() }
  }

  fun observeAllAuthorizedCommerces(): Flow<List<FirestoreAuthorizedCommerce>> = callbackFlow {
    val reg = db.collection("authorized_commerces").addSnapshotListener { snap, error ->
      if (error != null) {
        FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "authorized_commerces", currentUid())
        return@addSnapshotListener
      }
      val list = snap?.documents
        ?.mapNotNull { it.toObject(FirestoreAuthorizedCommerce::class.java) }
        ?.sortedBy { it.email }
        ?: emptyList()
      trySend(list)
    }
    awaitClose { reg.remove() }
  }

  suspend fun addAuthorizedCommerce(email: String, phone: String): Result<Unit> = try {
    val normalizedEmail = email.trim().lowercase()
    val cleanPhone = phone.filter { it.isDigit() }.take(30)
    require(normalizedEmail.contains("@") && normalizedEmail.contains(".")) {
      "Informe um e-mail válido."
    }
    require(cleanPhone.length >= 10) {
      "Informe um número de telefone/WhatsApp válido com DDD (mín. 10 dígitos)."
    }
    val docRef = db.collection("authorized_commerces").document(normalizedEmail)
    val existing = docRef.get().await()
    val entry = FirestoreAuthorizedCommerce(
      id = normalizedEmail,
      email = normalizedEmail,
      phone = cleanPhone,
      addedByEmail = SUPER_ADMIN_EMAIL,
      isActive = true,
    )
    if (existing.exists()) {
      val createdAt = existing.getTimestamp("createdAt")
      if (createdAt != null) {
        docRef.set(entry.toUpdateMap(createdAt)).await()
      } else {
        docRef.set(entry.toCreateMap()).await()
      }
    } else {
      docRef.set(entry.toCreateMap()).await()
    }
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "authorized_commerces", currentUid())
    Result.failure(e)
  }

  suspend fun deactivateAuthorizedCommerce(email: String): Result<Unit> = try {
    val normalizedEmail = email.trim().lowercase()
    db.collection("authorized_commerces").document(normalizedEmail).delete().await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "authorized_commerces/$email", currentUid())
    Result.failure(e)
  }

  // =====================================================================
  // Drivers (/drivers/{driverId})
  // =====================================================================

  fun observeDriver(driverId: String): Flow<FirestoreDriver?> = callbackFlow {
    val ref = db.collection("drivers").document(driverId)
    val reg = ref.addSnapshotListener { snap, error ->
      if (error != null) {
        FirestoreErrorHandler.handleFirestoreError(error, OperationType.GET, "drivers/$driverId", currentUid())
        return@addSnapshotListener
      }
      trySend(snap?.toObject(FirestoreDriver::class.java))
    }
    awaitClose { reg.remove() }
  }

  suspend fun saveDriverProfile(
    driverId: String,
    email: String,
    name: String,
    phone: String,
    vehicleModel: String,
    vehicleColor: String,
    plate: String,
    pricePerKm: Double = 2.80,
    apkDownloadUrl: String = "",
    lat: Double = -25.8285,
    lon: Double = -48.5283,
  ): Result<FirestoreDriver> = try {
    val docRef = db.collection("drivers").document(driverId)
    val existing = docRef.get().await()
    val existingCode = existing.getString("inviteCode")?.takeIf { it.length in 4..16 }
    val inviteCode = existingCode ?: generateInviteCode(driverId)

    val driver = FirestoreDriver(
      id = driverId,
      driverId = driverId,
      email = email.trim().lowercase().take(160),
      name = name.trim().ifBlank { "Motorista" }.take(100),
      phone = phone.filter { it.isDigit() }.take(30),
      vehicleModel = vehicleModel.trim().ifBlank { "Carro" }.take(80),
      vehicleColor = vehicleColor.trim().ifBlank { "Branco" }.take(40),
      plate = plate.trim().uppercase().ifBlank { "---" }.take(20),
      inviteCode = inviteCode,
      isActive = true,
      rating = existing.getDouble("rating") ?: 5.0,
      pricePerKm = pricePerKm.coerceIn(0.5, 50.0),
      apkDownloadUrl = apkDownloadUrl.trim().take(400),
      lat = lat.coerceIn(-90.0, 90.0),
      lon = lon.coerceIn(-180.0, 180.0),
    )

    if (existing.exists()) {
      val createdAt = existing.getTimestamp("createdAt")
      if (createdAt != null) {
        docRef.set(driver.toUpdateMap(createdAt)).await()
      } else {
        docRef.set(driver.toCreateMap()).await()
      }
    } else {
      docRef.set(driver.toCreateMap()).await()
    }
    Result.success(driver)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "drivers/$driverId", currentUid())
    Result.failure(e)
  }

  suspend fun updateDriverLocation(driverId: String, lat: Double, lon: Double): Result<Unit> = try {
    val docRef = db.collection("drivers").document(driverId)
    val existing = docRef.get().await()
    if (!existing.exists()) {
      Result.success(Unit)
    } else {
      val createdAt = existing.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
      val updatedMap = mapOf(
        "driverId" to driverId,
        "email" to (existing.getString("email") ?: ""),
        "name" to (existing.getString("name") ?: "Motorista"),
        "phone" to (existing.getString("phone") ?: ""),
        "vehicleModel" to (existing.getString("vehicleModel") ?: "Carro"),
        "vehicleColor" to (existing.getString("vehicleColor") ?: "Branco"),
        "plate" to (existing.getString("plate") ?: "---"),
        "inviteCode" to (existing.getString("inviteCode") ?: generateInviteCode(driverId)),
        "isActive" to (existing.getBoolean("isActive") ?: true),
        "rating" to (existing.getDouble("rating") ?: 5.0),
        "pricePerKm" to (existing.getDouble("pricePerKm") ?: 2.80),
        "apkDownloadUrl" to (existing.getString("apkDownloadUrl") ?: ""),
        "lat" to lat.coerceIn(-90.0, 90.0),
        "lon" to lon.coerceIn(-180.0, 180.0),
        "createdAt" to createdAt,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(updatedMap).await()
      Result.success(Unit)
    }
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "drivers/$driverId", currentUid())
    Result.failure(e)
  }

  suspend fun findDriverByInviteCode(code: String): Result<FirestoreDriver?> = try {
    val normalized = code.trim().uppercase()
    if (normalized.length < 4) {
      Result.success(null)
    } else {
      val snap = db.collection("drivers")
        .whereEqualTo("inviteCode", normalized)
        .whereEqualTo("isActive", true)
        .limit(1)
        .get()
        .await()
      val driver = snap.documents.firstOrNull()?.toObject(FirestoreDriver::class.java)
      Result.success(driver)
    }
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "drivers", currentUid())
    Result.failure(e)
  }

  suspend fun getDriverById(driverId: String): Result<FirestoreDriver?> = try {
    val snap = db.collection("drivers").document(driverId).get().await()
    Result.success(snap.toObject(FirestoreDriver::class.java))
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, "drivers/$driverId", currentUid())
    Result.failure(e)
  }

  suspend fun listActiveDrivers(): Result<List<FirestoreDriver>> = try {
    val snap = db.collection("drivers")
      .whereEqualTo("isActive", true)
      .limit(30)
      .get()
      .await()
    val list = snap.documents.mapNotNull { it.toObject(FirestoreDriver::class.java) }
    Result.success(list)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "drivers", currentUid())
    Result.failure(e)
  }

  // =====================================================================
  // Friendships (/friendships/{driverId}_{passengerId})
  // =====================================================================

  fun observeFriendshipsForPassenger(passengerId: String): Flow<List<FirestoreFriendship>> = callbackFlow {
    val reg = db.collection("friendships")
      .whereEqualTo("passengerId", passengerId)
      .addSnapshotListener { snap, error ->
        if (error != null) {
          FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "friendships", currentUid())
          return@addSnapshotListener
        }
        val list = snap?.documents
          ?.mapNotNull { it.toObject(FirestoreFriendship::class.java) }
          ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
          ?: emptyList()
        trySend(list)
      }
    awaitClose { reg.remove() }
  }

  fun observeFriendshipsForDriver(driverId: String): Flow<List<FirestoreFriendship>> = callbackFlow {
    val reg = db.collection("friendships")
      .whereEqualTo("driverId", driverId)
      .addSnapshotListener { snap, error ->
        if (error != null) {
          FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "friendships", currentUid())
          return@addSnapshotListener
        }
        val list = snap?.documents
          ?.mapNotNull { it.toObject(FirestoreFriendship::class.java) }
          ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
          ?: emptyList()
        trySend(list)
      }
    awaitClose { reg.remove() }
  }

  suspend fun requestDriverFriendship(
    driver: FirestoreDriver,
    passengerId: String,
    passengerName: String,
    passengerEmail: String,
    addedVia: String,
  ): Result<FirestoreFriendship> = try {
    val safeVia = if (addedVia in listOf("qrcode", "code", "nearby")) addedVia else "code"
    val fid = "${driver.driverId}_$passengerId"
    val docRef = db.collection("friendships").document(fid)
    val existing = docRef.get().await()

    if (existing.exists()) {
      val currentStatus = existing.getString("status") ?: "pending"
      if (currentStatus == "accepted" || currentStatus == "pending") {
        val currentObj = existing.toObject(FirestoreFriendship::class.java)
          ?: FirestoreFriendship(
            id = fid,
            friendshipId = fid,
            driverId = driver.driverId,
            driverName = driver.name,
            driverPhone = driver.phone,
            driverVehicle = "${driver.vehicleModel} · ${driver.plate}",
            driverInviteCode = driver.inviteCode,
            passengerId = passengerId,
            passengerName = passengerName,
            passengerEmail = passengerEmail,
            addedVia = safeVia,
            status = currentStatus,
          )
        Result.success(currentObj)
      } else {
        docRef.update(
          mapOf(
            "status" to "pending",
            "addedVia" to safeVia,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
        val updatedObj = FirestoreFriendship(
          id = fid,
          friendshipId = fid,
          driverId = driver.driverId,
          driverName = driver.name,
          driverPhone = driver.phone,
          driverVehicle = "${driver.vehicleModel} · ${driver.plate}",
          driverInviteCode = driver.inviteCode,
          passengerId = passengerId,
          passengerName = passengerName.ifBlank { "Cliente" }.take(100),
          passengerEmail = passengerEmail.trim().lowercase().take(160),
          addedVia = safeVia,
          status = "pending",
        )
        Result.success(updatedObj)
      }
    } else {
      val newFriend = FirestoreFriendship(
        id = fid,
        friendshipId = fid,
        driverId = driver.driverId,
        driverName = driver.name,
        driverPhone = driver.phone,
        driverVehicle = "${driver.vehicleModel} · ${driver.plate}",
        driverInviteCode = driver.inviteCode,
        passengerId = passengerId,
        passengerName = passengerName.ifBlank { "Cliente" }.take(100),
        passengerEmail = passengerEmail.trim().lowercase().take(160),
        addedVia = safeVia,
        status = "pending",
      )
      docRef.set(newFriend.toCreateMap()).await()
      Result.success(newFriend)
    }
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "friendships", currentUid())
    Result.failure(e)
  }

  suspend fun respondToFriendship(friendshipId: String, accept: Boolean): Result<Unit> = try {
    val cleanId = friendshipId.trim()
    require(cleanId.isNotEmpty()) { "ID da solicitação de amizade inválido." }
    db.collection("friendships").document(cleanId).update(
      mapOf(
        "status" to if (accept) "accepted" else "rejected",
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    ).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "friendships/$friendshipId", currentUid())
    Result.failure(e)
  }

  // =====================================================================
  // Rides (/rides/{rideId})
  // =====================================================================

  fun observeRidesForDriver(driverId: String): Flow<List<FirestoreRide>> = callbackFlow {
    val reg = db.collection("rides")
      .whereEqualTo("driverId", driverId)
      .addSnapshotListener { snap, error ->
        if (error != null) {
          FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "rides", currentUid())
          return@addSnapshotListener
        }
        val list = snap?.documents
          ?.mapNotNull { it.toObject(FirestoreRide::class.java) }
          ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
          ?: emptyList()
        trySend(list)
      }
    awaitClose { reg.remove() }
  }

  fun observeRidesForPassenger(passengerId: String): Flow<List<FirestoreRide>> = callbackFlow {
    val reg = db.collection("rides")
      .whereEqualTo("passengerId", passengerId)
      .addSnapshotListener { snap, error ->
        if (error != null) {
          FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "rides", currentUid())
          return@addSnapshotListener
        }
        val list = snap?.documents
          ?.mapNotNull { it.toObject(FirestoreRide::class.java) }
          ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
          ?: emptyList()
        trySend(list)
      }
    awaitClose { reg.remove() }
  }

  suspend fun createRideRequest(ride: FirestoreRide): Result<String> = try {
    val docRef = db.collection("rides").document()
    docRef.set(ride.toCreateMap()).await()
    Result.success(docRef.id)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "rides", currentUid())
    Result.failure(e)
  }

  suspend fun updateRideStatus(rideId: String, newStatus: String): Result<Unit> = try {
    val cleanId = rideId.trim()
    require(cleanId.isNotEmpty()) { "ID da corrida inválido." }
    db.collection("rides").document(cleanId).update(
      mapOf(
        "status" to newStatus,
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    ).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "rides/$rideId", currentUid())
    Result.failure(e)
  }

  suspend fun submitRideRating(rideId: String, rating: Int, tipBrl: Double): Result<Unit> = try {
    db.collection("rides").document(rideId).update(
      mapOf(
        "rating" to rating.coerceIn(1, 5).toDouble(),
        "tipBrl" to tipBrl.coerceAtLeast(0.0),
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    ).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "rides/$rideId", currentUid())
    Result.failure(e)
  }

  // =====================================================================
  // App Release Auto-Update (/app_config/latest)
  // =====================================================================

  fun observeAppReleaseConfig(): Flow<FirestoreAppRelease?> = callbackFlow {
    val reg = db.collection("app_config").document("latest").addSnapshotListener { snap, error ->
      if (error != null) {
        FirestoreErrorHandler.handleFirestoreError(error, OperationType.GET, "app_config/latest", currentUid())
        trySend(null)
        return@addSnapshotListener
      }
      trySend(snap?.toObject(FirestoreAppRelease::class.java))
    }
    awaitClose { reg.remove() }
  }

  suspend fun publishAppReleaseConfig(
    versionCode: Int,
    versionName: String,
    apkUrl: String,
    gitRepo: String,
    releaseNotes: String,
    autoUpdateEnabled: Boolean,
    updatedByEmail: String,
  ): Result<Unit> = try {
    val release = FirestoreAppRelease(
      id = "latest",
      versionCode = versionCode,
      versionName = versionName,
      apkUrl = apkUrl,
      gitRepo = gitRepo,
      releaseNotes = releaseNotes,
      autoUpdateEnabled = autoUpdateEnabled,
      updatedByEmail = updatedByEmail,
    )
    db.collection("app_config").document("latest").set(release.toWriteMap()).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "app_config/latest", currentUid())
    Result.failure(e)
  }

  // =====================================================================
  // Matinhos Central Commerce (/commerces, /commerce_items, /commerce_orders)
  // =====================================================================

  fun observeAllCommerces(): Flow<List<FirestoreCommerce>> = callbackFlow {
    val reg = db.collection("commerces").addSnapshotListener { snap, error ->
      if (error != null) {
        FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "commerces", currentUid())
        return@addSnapshotListener
      }
      val list = snap?.documents
        ?.mapNotNull { it.toObject(FirestoreCommerce::class.java) }
        ?.sortedWith(compareByDescending<FirestoreCommerce> { it.isActive }.thenBy { it.name })
        ?: emptyList()
      trySend(list)
    }
    awaitClose { reg.remove() }
  }

  fun observeAllCommerceItems(): Flow<List<FirestoreCommerceItem>> = callbackFlow {
    val reg = db.collection("commerce_items").addSnapshotListener { snap, error ->
      if (error != null) {
        FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "commerce_items", currentUid())
        return@addSnapshotListener
      }
      val list = snap?.documents
        ?.mapNotNull { it.toObject(FirestoreCommerceItem::class.java) }
        ?.sortedBy { it.name }
        ?: emptyList()
      trySend(list)
    }
    awaitClose { reg.remove() }
  }

  suspend fun saveCommerceProfile(commerce: FirestoreCommerce): Result<FirestoreCommerce> = try {
    val uid = commerce.commerceId.ifBlank { currentUid() ?: "" }
    require(uid.isNotBlank()) { "Usuário não autenticado." }
    val docRef = db.collection("commerces").document(uid)
    val existing = docRef.get().await()
    val payload = commerce.copy(id = uid, commerceId = uid)
    if (existing.exists()) {
      val createdAt = existing.getTimestamp("createdAt")
      if (createdAt != null) {
        docRef.set(payload.toUpdateMap(createdAt)).await()
      } else {
        docRef.set(payload.toCreateMap()).await()
      }
    } else {
      docRef.set(payload.toCreateMap()).await()
    }
    Result.success(payload)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "commerces", currentUid())
    Result.failure(e)
  }

  suspend fun addCommerceItem(item: FirestoreCommerceItem): Result<FirestoreCommerceItem> = try {
    val docRef = db.collection("commerce_items").document()
    val payload = item.copy(id = docRef.id)
    docRef.set(payload.toCreateMap()).await()
    Result.success(payload)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "commerce_items", currentUid())
    Result.failure(e)
  }

  suspend fun addCommerceItemsBatch(items: List<FirestoreCommerceItem>): Result<List<FirestoreCommerceItem>> = try {
    val created = mutableListOf<FirestoreCommerceItem>()
    items.chunked(200).forEach { chunk ->
      val batch = db.batch()
      chunk.forEach { item ->
        val docRef = db.collection("commerce_items").document()
        val payload = item.copy(id = docRef.id)
        batch.set(docRef, payload.toCreateMap())
        created.add(payload)
      }
      batch.commit().await()
    }
    Result.success(created)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "commerce_items", currentUid())
    Result.failure(e)
  }

  suspend fun updateCommerceItem(
    itemId: String,
    name: String,
    description: String,
    priceBrl: Double,
    categoryName: String,
    imageUrl: String,
  ): Result<Unit> = try {
    db.collection("commerce_items").document(itemId).update(
      mapOf(
        "name" to name.trim().ifBlank { "Item" }.take(100),
        "description" to description.trim().take(240),
        "priceBrl" to priceBrl.coerceIn(0.0, 50000.0),
        "categoryName" to categoryName.trim().take(60),
        "imageUrl" to imageUrl.trim().take(65000),
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    ).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "commerce_items/$itemId", currentUid())
    Result.failure(e)
  }

  suspend fun addCommerceItemsBatch(items: List<FirestoreCommerceItem>): Result<List<FirestoreCommerceItem>> = try {
    val created = mutableListOf<FirestoreCommerceItem>()
    items.chunked(200).forEach { chunk ->
      val batch = db.batch()
      chunk.forEach { item ->
        val docRef = db.collection("commerce_items").document()
        val payload = item.copy(id = docRef.id)
        batch.set(docRef, payload.toCreateMap())
        created.add(payload)
      }
      batch.commit().await()
    }
    Result.success(created)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "commerce_items", currentUid())
    Result.failure(e)
  }

  suspend fun updateCommerceItem(
    itemId: String,
    name: String,
    description: String,
    priceBrl: Double,
    categoryName: String,
    imageUrl: String,
  ): Result<Unit> = try {
    db.collection("commerce_items").document(itemId).update(
      mapOf(
        "name" to name.trim().ifBlank { "Item" }.take(100),
        "description" to description.trim().take(240),
        "priceBrl" to priceBrl.coerceIn(0.0, 50000.0),
        "categoryName" to categoryName.trim().take(60),
        "imageUrl" to imageUrl.trim().take(65000),
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    ).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "commerce_items/$itemId", currentUid())
    Result.failure(e)
  }

  suspend fun toggleCommerceItemAvailability(itemId: String, available: Boolean): Result<Unit> = try {
    db.collection("commerce_items").document(itemId).update(
      mapOf(
        "isAvailable" to available,
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    ).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "commerce_items/$itemId", currentUid())
    Result.failure(e)
  }

  suspend fun deleteCommerceItem(itemId: String): Result<Unit> = try {
    db.collection("commerce_items").document(itemId).delete().await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "commerce_items/$itemId", currentUid())
    Result.failure(e)
  }

  fun observeOrdersForCustomer(customerId: String): Flow<List<FirestoreCommerceOrder>> = callbackFlow {
    val reg = db.collection("commerce_orders")
      .whereEqualTo("customerId", customerId)
      .addSnapshotListener { snap, error ->
        if (error != null) {
          FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "commerce_orders", currentUid())
          return@addSnapshotListener
        }
        val list = snap?.documents
          ?.mapNotNull { it.toObject(FirestoreCommerceOrder::class.java) }
          ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
          ?: emptyList()
        trySend(list)
      }
    awaitClose { reg.remove() }
  }

  fun observeOrdersForCommerce(commerceId: String): Flow<List<FirestoreCommerceOrder>> = callbackFlow {
    val reg = db.collection("commerce_orders")
      .whereEqualTo("commerceId", commerceId)
      .addSnapshotListener { snap, error ->
        if (error != null) {
          FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "commerce_orders", currentUid())
          return@addSnapshotListener
        }
        val list = snap?.documents
          ?.mapNotNull { it.toObject(FirestoreCommerceOrder::class.java) }
          ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
          ?: emptyList()
        trySend(list)
      }
    awaitClose { reg.remove() }
  }

  suspend fun createCommerceOrder(order: FirestoreCommerceOrder): Result<String> = try {
    val docRef = db.collection("commerce_orders").document()
    docRef.set(order.toCreateMap()).await()
    Result.success(docRef.id)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "commerce_orders", currentUid())
    Result.failure(e)
  }

  suspend fun updateCommerceOrderStatus(orderId: String, newStatus: String): Result<Unit> = try {
    db.collection("commerce_orders").document(orderId).update(
      mapOf(
        "status" to newStatus,
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    ).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "commerce_orders/$orderId", currentUid())
    Result.failure(e)
  }

  fun commerceDocIdForEmail(email: String): String {
    val clean = email.trim().lowercase()
    val digest = MessageDigest.getInstance("SHA-256").digest(clean.toByteArray())
    return "store_" + digest.take(8).joinToString("") { "%02x".format(it) }
  }

  suspend fun setCommerceActiveStatus(commerceId: String, isActive: Boolean): Result<Unit> = try {
    db.collection("commerces").document(commerceId).update(
      mapOf(
        "isActive" to isActive,
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    ).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "commerces/$commerceId", currentUid())
    Result.failure(e)
  }

  suspend fun deleteCommerce(commerceId: String): Result<Unit> = try {
    db.collection("commerces").document(commerceId).delete().await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "commerces/$commerceId", currentUid())
    Result.failure(e)
  }

  fun observeAllDrivers(): Flow<List<FirestoreDriver>> = callbackFlow {
    val reg = db.collection("drivers").addSnapshotListener { snap, error ->
      if (error != null) {
        FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "drivers", currentUid())
        return@addSnapshotListener
      }
      val list = snap?.documents
        ?.mapNotNull { it.toObject(FirestoreDriver::class.java) }
        ?.sortedBy { it.name }
        ?: emptyList()
      trySend(list)
    }
    awaitClose { reg.remove() }
  }

  // =====================================================================
  // R$ 50/Month PIX Requests (/pix_requests/{type}_{uid})
  // =====================================================================

  suspend fun submitPixRequest(req: FirestorePixRequest): Result<FirestorePixRequest> = try {
    val uid = req.userId.ifBlank { currentUid() ?: "" }
    require(uid.isNotBlank()) { "Usuário não autenticado." }
    val safeType = if (req.requestType == "commerce") "commerce" else "driver"
    val docId = "${safeType}_$uid"
    val docRef = db.collection("pix_requests").document(docId)
    val existing = docRef.get().await()
    val payload = req.copy(id = docId, userId = uid, requestType = safeType, status = "pending")
    if (existing.exists()) {
      val createdAt = existing.getTimestamp("createdAt")
      if (createdAt != null) {
        docRef.set(payload.toUpdateMap(createdAt)).await()
      } else {
        docRef.set(payload.toCreateMap()).await()
      }
    } else {
      docRef.set(payload.toCreateMap()).await()
    }
    Result.success(payload)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "pix_requests", currentUid())
    Result.failure(e)
  }

  fun observePixRequestsForUser(uid: String): Flow<List<FirestorePixRequest>> = callbackFlow {
    val reg = db.collection("pix_requests")
      .whereEqualTo("userId", uid)
      .addSnapshotListener { snap, error ->
        if (error != null) {
          FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "pix_requests", currentUid())
          return@addSnapshotListener
        }
        val list = snap?.documents
          ?.mapNotNull { it.toObject(FirestorePixRequest::class.java) }
          ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
          ?: emptyList()
        trySend(list)
      }
    awaitClose { reg.remove() }
  }

  fun observeAllPixRequests(): Flow<List<FirestorePixRequest>> = callbackFlow {
    val reg = db.collection("pix_requests")
      .addSnapshotListener { snap, error ->
        if (error != null) {
          FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "pix_requests", currentUid())
          return@addSnapshotListener
        }
        val list = snap?.documents
          ?.mapNotNull { it.toObject(FirestorePixRequest::class.java) }
          ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
          ?: emptyList()
        trySend(list)
      }
    awaitClose { reg.remove() }
  }

  suspend fun resolvePixRequest(reqId: String, status: String): Result<Unit> = try {
    val cleanStatus = if (status in listOf("approved", "rejected", "pending")) status else "approved"
    db.collection("pix_requests").document(reqId).update(
      mapOf(
        "status" to cleanStatus,
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    ).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "pix_requests/$reqId", currentUid())
    Result.failure(e)
  }
}
