package com.flashpoint.customer.core

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ValidationException(message: String) : Exception(message)
class ProductUnavailableException : Exception("This product is currently unavailable.")

fun Throwable.toUserMessage(): String = when {
    this is ValidationException -> message ?: "Please complete all required fields."
    this is ProductUnavailableException -> "This product is currently unavailable."
    this is FirebaseNetworkException || this is UnknownHostException ->
        "No internet connection. Please check your network."
    this is SocketTimeoutException -> "Connection timed out. Please try again."
    this is FirebaseAuthUserCollisionException -> "This email is already registered."
    this is FirebaseAuthWeakPasswordException -> "Please choose a stronger password."
    this is FirebaseAuthInvalidCredentialsException || this is FirebaseAuthInvalidUserException ->
        "Incorrect email or password."
    this is FirebaseTooManyRequestsException -> "Service temporarily unavailable."
    this.javaClass.simpleName == "NoCredentialException" -> "No Google account found on this device."
    message?.contains("permission", ignoreCase = true) == true ->
        "You do not have permission to perform this action."
    else -> "Service temporarily unavailable."
}
