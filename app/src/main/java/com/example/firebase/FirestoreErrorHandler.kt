package com.example.firebase

import android.util.Log

enum class OperationType {
  CREATE,
  UPDATE,
  DELETE,
  GET,
  LIST,
  WRITE,
}

object FirestoreErrorHandler {
  private const val TAG = "UbertinhoFirestore"

  fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String,
    uid: String?,
  ) {
    Log.e(
      TAG,
      "Firestore error [$operationType] path=$path uid=${uid ?: "unauthenticated"} message=${error.message}",
      error,
    )
  }
}
