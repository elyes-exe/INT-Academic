package com.example.intapp.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginRequest(val email: String, val password: String)

@JsonClass(generateAdapter = true)
data class GoogleSignInRequest(val idToken: String, val nonce: String)

@JsonClass(generateAdapter = true)
data class SignupRequest(val fullName: String, val email: String, val password: String)

@JsonClass(generateAdapter = true)
data class AccountExistsResponse(val exists: Boolean = false, val message: String? = null)

@JsonClass(generateAdapter = true)
data class SendVerificationCodeRequest(
    val email: String,
    val fullName: String? = null,
    val purpose: String = "signup"
)

@JsonClass(generateAdapter = true)
data class VerificationCodeResponse(
    val verificationId: String? = null,
    val devMode: Boolean = false,
    val devCode: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class VerifyCodeRequest(
    val verificationId: String,
    val email: String,
    val code: String,
    val purpose: String = "signup"
)

@JsonClass(generateAdapter = true)
data class ResetPasswordRequest(val email: String, val password: String)

@JsonClass(generateAdapter = true)
data class VerifyCodeResponse(val verified: Boolean = false, val message: String? = null)

@JsonClass(generateAdapter = true)
data class AccountDto(
    val id: String = "",
    @Json(name = "fullName") val fullName: String = "",
    val email: String = "",
    val phone: String? = null,
    val profilePicture: String? = null,
    val role: String = "student",
    val status: String = "pending",
    val className: String? = null,
    val classId: Long? = null,
    val createdAt: String? = null,
    val verifiedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class LoginResponse(val account: AccountDto? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class SignupResponse(val account: AccountDto? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class AccountResponse(val account: AccountDto? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class AccountsResponse(val accounts: List<AccountDto>? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class AccountUpdateRequest(
    val accountId: String,
    val role: String? = null,
    val status: String? = null,
    val className: String? = null
)

@JsonClass(generateAdapter = true)
data class AccountUpdateResponse(val account: AccountDto? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class ProfileUpdateRequest(val accountId: String, val fullName: String? = null, val phone: String? = null)

@JsonClass(generateAdapter = true)
data class ApiMessage(val message: String? = null, val success: Boolean? = null)
