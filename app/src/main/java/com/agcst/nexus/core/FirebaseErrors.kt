package com.agcst.nexus.core

import androidx.annotation.StringRes
import com.agcst.nexus.R
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException

@StringRes
fun authErrorRes(throwable: Throwable?): Int {
    val code = (throwable as? FirebaseAuthException)?.errorCode
    return when (code) {
        "ERROR_INVALID_EMAIL" -> R.string.email_invalid
        "ERROR_WRONG_PASSWORD",
        "ERROR_INVALID_CREDENTIAL",
        "ERROR_INVALID_LOGIN_CREDENTIALS",
        -> R.string.error_wrong_password
        "ERROR_USER_NOT_FOUND" -> R.string.error_user_not_found
        "ERROR_EMAIL_ALREADY_IN_USE" -> R.string.error_email_in_use
        "ERROR_WEAK_PASSWORD" -> R.string.error_weak_password
        "ERROR_TOO_MANY_REQUESTS" -> R.string.error_too_many_requests
        "ERROR_USER_DISABLED" -> R.string.error_user_disabled
        "ERROR_OPERATION_NOT_ALLOWED" -> R.string.error_operation_not_allowed
        "ERROR_REQUIRES_RECENT_LOGIN" -> R.string.error_recent_login
        "ERROR_NETWORK_REQUEST_FAILED" -> R.string.error_network
        else -> if (throwable is FirebaseNetworkException) {
            R.string.error_network
        } else {
            R.string.error_generic
        }
    }
}

@StringRes
fun firestoreErrorRes(throwable: Throwable?): Int = when {
    throwable is FirebaseNetworkException -> R.string.error_network
    throwable is FirebaseFirestoreException &&
        throwable.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
        R.string.error_permission
    throwable is FirebaseFirestoreException &&
        throwable.code in setOf(
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
        ) -> R.string.error_network
    throwable?.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true ->
        R.string.error_permission
    else -> R.string.error_generic
}
