package com.example.intapp.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.intapp.data.local.UserEntity
import com.example.intapp.data.remote.AccountDto
import com.example.intapp.data.remote.VerificationCodeResponse
import com.example.intapp.data.repository.AuthRepository
import com.example.intapp.data.repository.GoogleAccountPendingApprovalException
import com.example.intapp.data.repository.SessionInvalidException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Restoring : AuthUiState
    data object Loading : AuthUiState
    data class Success(val user: UserEntity) : AuthUiState
    data class GooglePendingApproval(val account: AccountDto) : AuthUiState
    data class SessionRestored(val user: UserEntity?) : AuthUiState
    data class SignupCodeSent(val details: VerificationCodeResponse) : AuthUiState
    data class SignupPending(val account: AccountDto) : AuthUiState
    data class PasswordResetCodeSent(val details: VerificationCodeResponse) : AuthUiState
    data object PasswordResetComplete : AuthUiState
    data class Error(val message: String) : AuthUiState
}

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val currentUser: StateFlow<UserEntity?> = authRepository.currentUserFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun restoreSession() {
        if (_uiState.value is AuthUiState.Restoring || _uiState.value is AuthUiState.SessionRestored) return
        viewModelScope.launch {
            _uiState.value = AuthUiState.Restoring
            val user = authRepository.restoreSession().getOrNull()
            _uiState.value = AuthUiState.SessionRestored(user)
        }
    }

    fun clearSavedSession() {
        viewModelScope.launch {
            authRepository.clearSavedSession()
            _uiState.value = AuthUiState.SessionRestored(null)
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            authRepository.login(email, password).fold(
                onSuccess = { _uiState.value = AuthUiState.Success(it) },
                onFailure = { _uiState.value = AuthUiState.Error(it.localizedMessage ?: "Sign in failed.") }
            )
        }
    }

    fun loginWithGoogle(idToken: String, nonce: String) {
        if (idToken.isBlank() || nonce.isBlank()) {
            _uiState.value = AuthUiState.Error("Google did not return a valid sign-in token.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            authRepository.loginWithGoogle(idToken, nonce).fold(
                onSuccess = { _uiState.value = AuthUiState.Success(it) },
                onFailure = { error ->
                    _uiState.value = if (error is GoogleAccountPendingApprovalException) {
                        AuthUiState.GooglePendingApproval(error.account)
                    } else {
                        AuthUiState.Error(error.localizedMessage ?: "Unable to sign in with Google.")
                    }
                }
            )
        }
    }

    fun requestPasswordResetCode(email: String) {
        val normalizedEmail = email.trim()
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches()) {
            _uiState.value = AuthUiState.Error("Enter a valid email address.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            authRepository.requestPasswordResetCode(normalizedEmail).fold(
                onSuccess = { _uiState.value = AuthUiState.PasswordResetCodeSent(it) },
                onFailure = { _uiState.value = AuthUiState.Error(it.localizedMessage ?: "Unable to send reset code.") }
            )
        }
    }

    fun resetPassword(email: String, verificationId: String, code: String, password: String, confirmPassword: String) {
        val normalizedEmail = email.trim()
        when {
            !android.util.Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches() -> {
                _uiState.value = AuthUiState.Error("Enter a valid email address."); return
            }
            verificationId.isBlank() || !code.matches(Regex("\\d{6}")) -> {
                _uiState.value = AuthUiState.Error("Enter the 6-digit password reset code."); return
            }
            password.length < 6 -> {
                _uiState.value = AuthUiState.Error("Password must be at least 6 characters."); return
            }
            password != confirmPassword -> {
                _uiState.value = AuthUiState.Error("Passwords do not match."); return
            }
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            authRepository.resetPassword(normalizedEmail, verificationId, code, password).fold(
                onSuccess = { _uiState.value = AuthUiState.PasswordResetComplete },
                onFailure = { _uiState.value = AuthUiState.Error(it.localizedMessage ?: "Unable to reset password.") }
            )
        }
    }

    fun requestSignupCode(name: String, email: String, password: String, confirmPassword: String) {
        val normalizedEmail = email.trim()
        when {
            name.isBlank() -> { _uiState.value = AuthUiState.Error("Please enter your full name."); return }
            !android.util.Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches() -> { _uiState.value = AuthUiState.Error("Enter a valid email address."); return }
            password.length < 6 -> { _uiState.value = AuthUiState.Error("Password must be at least 6 characters."); return }
            password != confirmPassword -> { _uiState.value = AuthUiState.Error("Passwords do not match."); return }
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            authRepository.requestSignupCode(name, normalizedEmail).fold(
                onSuccess = { _uiState.value = AuthUiState.SignupCodeSent(it) },
                onFailure = { _uiState.value = AuthUiState.Error(it.localizedMessage ?: "Unable to send verification email.") }
            )
        }
    }

    fun verifySignupCode(name: String, email: String, password: String, verificationId: String, code: String) {
        if (verificationId.isBlank() || !code.matches(Regex("\\d{6}"))) {
            _uiState.value = AuthUiState.Error("Enter the 6-digit verification code sent to your email.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            authRepository.verifySignupAndCreateAccount(name, email, password, verificationId, code).fold(
                onSuccess = { _uiState.value = AuthUiState.SignupPending(it) },
                onFailure = { _uiState.value = AuthUiState.Error(it.localizedMessage ?: "Unable to verify code.") }
            )
        }
    }

    fun updateProfile(name: String, phone: String, onComplete: (Result<UserEntity>) -> Unit) {
        val user = currentUser.value ?: return onComplete(Result.failure(IllegalStateException("Sign in again to update your profile.")))
        viewModelScope.launch { onComplete(authRepository.updateProfile(user, name, phone)) }
    }

    fun uploadProfilePicture(bytes: ByteArray, fileName: String, mimeType: String, onComplete: (Result<UserEntity>) -> Unit) {
        if (currentUser.value == null) return onComplete(Result.failure(IllegalStateException("Sign in again to update your profile picture.")))
        viewModelScope.launch { onComplete(authRepository.uploadProfilePicture(bytes, fileName, mimeType)) }
    }

    fun removeProfilePicture(onComplete: (Result<UserEntity>) -> Unit) {
        if (currentUser.value == null) return onComplete(Result.failure(IllegalStateException("Sign in again to update your profile picture.")))
        viewModelScope.launch { onComplete(authRepository.removeProfilePicture()) }
    }

    fun refreshAccount(onComplete: (Result<UserEntity>) -> Unit = {}) {
        val userId = currentUser.value?.id ?: return
        viewModelScope.launch {
            val refreshed = authRepository.refreshAccount(userId)
            refreshed.onFailure {
                if (it is SessionInvalidException) {
                    _uiState.value = AuthUiState.SessionRestored(null)
                }
            }
            onComplete(refreshed)
        }
    }

    fun logout(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.value = AuthUiState.Idle
            onComplete()
        }
    }

    fun reportError(message: String) {
        _uiState.value = AuthUiState.Error(message)
    }

    fun resetState() { _uiState.value = AuthUiState.Idle }
}
