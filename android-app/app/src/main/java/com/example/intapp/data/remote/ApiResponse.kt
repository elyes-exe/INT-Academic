package com.example.intapp.data.remote

import org.json.JSONObject
import retrofit2.Response

fun serverMessage(body: String?): String? = try {
    body?.let { JSONObject(it).optString("message").takeIf(String::isNotBlank) }
} catch (_: Exception) { null }

fun <T, R> Response<T>.requireData(label: String, select: (T) -> R?): R {
    if (!isSuccessful) {
        throw IllegalStateException(serverMessage(errorBody()?.string()) ?: "Server request failed (HTTP ${code()}).")
    }
    val responseBody = body() ?: throw IllegalStateException("The server returned an empty response.")
    return select(responseBody) ?: throw IllegalStateException("The server response did not include $label.")
}

fun <T> Response<T>.requireSuccess(): T {
    if (!isSuccessful) {
        throw IllegalStateException(serverMessage(errorBody()?.string()) ?: "Server request failed (HTTP ${code()}).")
    }
    return body() ?: throw IllegalStateException("The server returned an empty response.")
}
