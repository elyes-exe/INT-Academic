package com.example.intapp.data.repository

import com.example.intapp.data.local.UserDao
import com.example.intapp.data.local.UserEntity
import com.example.intapp.data.remote.*
import kotlinx.coroutines.flow.Flow
import java.io.IOException
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType

class SessionInvalidException(message: String) : IllegalStateException(message)
class GoogleAccountPendingApprovalException(val account: AccountDto) :
    IllegalStateException("Your INT account is waiting for administrator approval.")

class AuthRepository(
    private val userDao: UserDao,
    private val apiService: IntApiService = RetrofitClient.apiService
) {
    val currentUserFlow: Flow<UserEntity?> = userDao.getCurrentUser()

    suspend fun login(email: String, password: String): Result<UserEntity> = runCatching {
        val normalizedEmail = email.trim()
        // Do not let an old device cookie or cached user leak into this sign-in attempt.
        clearLocalSession()
        val response = apiService.login(LoginRequest(normalizedEmail, password))
        val account = response.requireData("account") { it.account }
        if (!account.email.equals(normalizedEmail, ignoreCase = true)) {
            clearLocalSession()
            throw IllegalStateException("The server returned a different account than the email you entered.")
        }
        if (account.status != "verified") {
            clearLocalSession()
            throw IllegalStateException(account.statusMessage())
        }
        saveAccount(account, active = true)
    }

    suspend fun loginWithGoogle(idToken: String, nonce: String): Result<UserEntity> = runCatching {
        clearLocalSession()
        val account = apiService.loginWithGoogle(GoogleSignInRequest(idToken, nonce))
            .requireData("account") { it.account }
        if (account.status == "pending") {
            clearLocalSession()
            throw GoogleAccountPendingApprovalException(account)
        }
        if (account.status != "verified") {
            clearLocalSession()
            throw IllegalStateException(account.statusMessage())
        }
        saveAccount(account, active = true)
    }

    suspend fun requestPasswordResetCode(email: String): Result<VerificationCodeResponse> = runCatching {
        val normalizedEmail = email.trim().lowercase()
        apiService.sendVerificationCode(
            SendVerificationCodeRequest(email = normalizedEmail, purpose = "password-reset")
        ).requireData("verificationId") { result ->
            result.takeIf { !it.verificationId.isNullOrBlank() }
        }
    }

    suspend fun resetPassword(
        email: String,
        verificationId: String,
        code: String,
        password: String
    ): Result<AccountDto> = runCatching {
        val normalizedEmail = email.trim().lowercase()
        val verification = apiService.verifyCode(
            VerifyCodeRequest(
                verificationId = verificationId,
                email = normalizedEmail,
                code = code.trim(),
                purpose = "password-reset"
            )
        ).requireSuccess()
        if (!verification.verified) throw IllegalStateException(verification.message ?: "Invalid reset code.")
        apiService.resetPassword(ResetPasswordRequest(normalizedEmail, password))
            .requireData("account") { it.account }
    }

    suspend fun clearSavedSession() {
        clearLocalSession()
    }

    suspend fun requestSignupCode(name: String, email: String): Result<VerificationCodeResponse> = runCatching {
        val exists = apiService.accountExists(email.trim()).requireSuccess().exists
        if (exists) throw IllegalStateException("An account with this email already exists.")
        apiService.sendVerificationCode(
            SendVerificationCodeRequest(email = email.trim(), fullName = name.trim(), purpose = "signup")
        ).requireData("verificationId") { result ->
            result.takeIf { !it.verificationId.isNullOrBlank() }
        }
    }

    suspend fun verifySignupAndCreateAccount(
        name: String,
        email: String,
        password: String,
        verificationId: String,
        code: String
    ): Result<AccountDto> = runCatching {
        val result = apiService.verifyCode(
            VerifyCodeRequest(verificationId = verificationId, email = email.trim(), code = code.trim(), purpose = "signup")
        ).requireSuccess()
        if (!result.verified) throw IllegalStateException(result.message ?: "Invalid verification code.")

        val response = apiService.signup(SignupRequest(name.trim(), email.trim(), password))
        response.requireData("account") { it.account }
            .also { saveAccount(it, active = false) }
    }

    suspend fun restoreSession(): Result<UserEntity?> = runCatching {
        val cached = userDao.getCurrentUserSync() ?: return@runCatching null
        val response = try {
            apiService.getAccount(cached.id)
        } catch (error: IOException) {
            return@runCatching cached
        }
        if (response.code() in 401..403) {
            RetrofitClient.clearSession()
            userDao.clearActiveSession()
            return@runCatching null
        }
        if (!response.isSuccessful) {
            return@runCatching cached
        }
        val serverAccount = response.body()?.account
        if (serverAccount == null || serverAccount.status != "verified") {
            RetrofitClient.clearSession()
            userDao.clearActiveSession()
            return@runCatching null
        }
        saveAccount(serverAccount, active = true)
    }

    suspend fun refreshAccount(userId: String): Result<UserEntity> = runCatching {
        val response = apiService.getAccount(userId)
        if (response.code() in 401..404) {
            clearLocalSession()
            throw SessionInvalidException("Your server session is no longer valid. Sign in again.")
        }
        if (!response.isSuccessful) {
            throw IllegalStateException(serverMessage(response.errorBody()?.string()) ?: "Server request failed (HTTP ${response.code()}).")
        }
        val account = response.body()?.account
        if (account == null) {
            clearLocalSession()
            throw SessionInvalidException("Your server session is no longer valid. Sign in again.")
        }
        if (account.status != "verified") {
            clearLocalSession()
            throw SessionInvalidException(account.statusMessage())
        }
        saveAccount(account, active = true)
    }

    suspend fun updateProfile(user: UserEntity, name: String, phone: String): Result<UserEntity> = runCatching {
        val response = apiService.updateProfile(ProfileUpdateRequest(user.id, name.trim(), phone.trim()))
        val account = response.requireData("account") { it.account }
            ?: throw IllegalStateException("The server did not return the updated account.")
        saveAccount(account, active = true)
    }

    suspend fun uploadProfilePicture(bytes: ByteArray, fileName: String, mimeType: String): Result<UserEntity> = runCatching {
        require(bytes.isNotEmpty() && bytes.size <= 2 * 1024 * 1024) { "Images must be no larger than 2 MB." }
        require(mimeType in setOf("image/jpeg", "image/png", "image/webp")) { "Choose a JPG, PNG, or WEBP image." }
        val requestBody = bytes.toRequestBody(mimeType.toMediaType())
        val part = MultipartBody.Part.createFormData("file", fileName, requestBody)
        val account = apiService.uploadProfilePicture(part).requireData("account") { it.account }
        saveAccount(account, active = true)
    }

    suspend fun removeProfilePicture(): Result<UserEntity> = runCatching {
        val account = apiService.deleteProfilePicture().requireData("account") { it.account }
        saveAccount(account, active = true)
    }

    suspend fun logout() {
        try { apiService.logout() } catch (_: Exception) { /* Clear the local session even while offline. */ }
        clearLocalSession()
    }

    private suspend fun clearLocalSession() {
        RetrofitClient.clearSession()
        userDao.clearActiveSession()
    }

    private suspend fun saveAccount(account: AccountDto, active: Boolean): UserEntity {
        if (active) userDao.clearActiveSession()
        val local = UserEntity(
            id = account.id,
            email = account.email,
            name = account.fullName,
            role = account.role.lowercase(),
            phone = account.phone,
            profilePicture = account.profilePicture,
            isVerified = account.status == "verified",
            className = account.className,
            isActiveSession = active,
            status = account.status
        )
        userDao.insertUser(local)
        return local
    }
}

private fun AccountDto.statusMessage(): String = when (status) {
    "pending" -> "Your account is waiting for administrator approval."
    "rejected" -> "This account was rejected. Please contact the administrator."
    else -> "This account is not verified."
}

