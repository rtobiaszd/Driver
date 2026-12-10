package com.example.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class UberFirestoreRepository(context: Context) {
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
      displayName = displayName.ifBlank { "Usuário Ubertinho" }.take(100),
      phone = phone.take(30),
      role = if (role == "driver") "driver" else "passenger",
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
    name: String,
    phone: String,
    vehicleModel: String,
    vehicleColor: String,
    plate: String,
  ): Result<FirestoreDriver> = try {
    val docRef = db.collection("drivers").document(driverId)
    val existing = docRef.get().await()
    val existingCode = existing.getString("inviteCode")?.takeIf { it.length in 4..16 }
    val inviteCode = existingCode ?: generateInviteCode(driverId)

    val driver = FirestoreDriver(
      id = driverId,
      driverId = driverId,
      name = name.trim().ifBlank { "Motorista" }.take(100),
      phone = phone.filter { it.isDigit() }.take(30),
      vehicleModel = vehicleModel.trim().ifBlank { "Carro" }.take(80),
      vehicleColor = vehicleColor.trim().ifBlank { "Branco" }.take(40),
      plate = plate.trim().uppercase().ifBlank { "---" }.take(20),
      inviteCode = inviteCode,
      isActive = true,
      rating = existing.getDouble("rating") ?: 5.0,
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
      .limit(20)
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
    db.collection("rides").document(rideId).update(
      mapOf(
        "status" to newStatus,
        "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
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
        "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
      ),
    ).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "rides/$rideId", currentUid())
    Result.failure(e)
  }
}
