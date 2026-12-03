package com.example.data.remote

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONObject

enum class OperationType {
    CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

fun handleFirestoreError(
    error: Exception,
    operationType: OperationType,
    path: String?
): Exception {
    val auth = Firebase.auth
    val user = auth.currentUser
    val payload = JSONObject().apply {
        put("error", error.localizedMessage ?: error.toString())
        put("operationType", operationType.name.lowercase())
        put("path", path ?: "")
        put("authInfo", JSONObject().apply {
            put("userId", user?.uid ?: "unauthenticated")
            put("email", user?.email ?: "")
            put("emailVerified", user?.isEmailVerified ?: false)
            put("isAnonymous", user?.isAnonymous ?: false)
        })
    }
    Log.e("FirestoreError", payload.toString(), error)
    return IllegalStateException(
        "Firestore ${operationType.name.lowercase()} error at $path: ${error.localizedMessage ?: "Permission or network error"}",
        error
    )
}
