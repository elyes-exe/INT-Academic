package com.example.intapp.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.MutableContextWrapper
import android.util.Base64
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.intapp.BuildConfig
import com.example.intapp.R
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.ui.localizedServerMessage
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.SecureRandom

private enum class PasswordResetStep { EMAIL, VERIFY, COMPLETE }

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToSignup: () -> Unit,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit,
    viewModel: AuthViewModel
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showForgotPassword by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var resetCode by remember { mutableStateOf("") }
    var resetPassword by remember { mutableStateOf("") }
    var confirmResetPassword by remember { mutableStateOf("") }
    var resetVerificationId by remember { mutableStateOf("") }
    var developmentCode by remember { mutableStateOf<String?>(null) }
    var resetStep by remember { mutableStateOf(PasswordResetStep.EMAIL) }
    var googleSignInInProgress by remember { mutableStateOf(false) }
    var googleStatus by remember { mutableStateOf<String?>(null) }

    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val coroutineScope = rememberCoroutineScope()
    val isLoading = uiState is AuthUiState.Loading || googleSignInInProgress

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is AuthUiState.Success -> {
                googleSignInInProgress = false
                googleStatus = null
                onLoginSuccess()
            }
            is AuthUiState.GooglePendingApproval -> {
                googleSignInInProgress = false
                googleStatus = null
            }
            is AuthUiState.PasswordResetCodeSent -> {
                resetVerificationId = state.details.verificationId.orEmpty()
                developmentCode = state.details.devCode
                resetCode = ""
                resetStep = PasswordResetStep.VERIFY
            }
            AuthUiState.PasswordResetComplete -> {
                resetPassword = ""
                confirmResetPassword = ""
                resetCode = ""
                developmentCode = null
                resetStep = PasswordResetStep.COMPLETE
            }
            is AuthUiState.Error -> {
                googleSignInInProgress = false
                googleStatus = null
            }
            else -> Unit
        }
    }

    AuthScreenFrame(
        currentTheme = currentTheme,
        currentLanguage = currentLanguage,
        onThemeSelected = onThemeSelected,
        onLanguageSelected = onLanguageSelected
    ) {
        if (uiState is AuthUiState.GooglePendingApproval) {
            val pendingAccount = (uiState as AuthUiState.GooglePendingApproval).account
            Text(
                text = stringResource(R.string.google_account_pending_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.google_account_pending_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp, bottom = 16.dp)
            )
            Text(
                text = stringResource(R.string.google_account_pending_email, pendingAccount.email),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)
            )
            Button(
                onClick = { viewModel.resetState() },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(stringResource(R.string.back_to_sign_in))
            }
        } else if (showForgotPassword) {
            Text(
                text = stringResource(R.string.reset_password_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (resetStep == PasswordResetStep.VERIFY) {
                Text(
                    text = stringResource(R.string.code_sent_to, resetEmail),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 18.dp)
                )
            } else if (resetStep == PasswordResetStep.EMAIL) {
                Text(
                    text = stringResource(R.string.reset_password_email_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 18.dp)
                )
            }

            when (resetStep) {
                PasswordResetStep.EMAIL -> {
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text(stringResource(R.string.email_address)) },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )
                }
                PasswordResetStep.VERIFY -> {
                    if (!developmentCode.isNullOrBlank()) {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(stringResource(R.string.development_code), style = MaterialTheme.typography.labelMedium)
                                Text(developmentCode.orEmpty(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = resetCode,
                        onValueChange = { resetCode = it.filter(Char::isDigit).take(6) },
                        label = { Text(stringResource(R.string.enter_reset_code)) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )
                    OutlinedTextField(
                        value = resetPassword,
                        onValueChange = { resetPassword = it },
                        label = { Text(stringResource(R.string.new_password)) },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )
                    OutlinedTextField(
                        value = confirmResetPassword,
                        onValueChange = { confirmResetPassword = it },
                        label = { Text(stringResource(R.string.confirm_new_password)) },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )
                }
                PasswordResetStep.COMPLETE -> {
                    Text(
                        text = stringResource(R.string.password_reset_success),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
            }

            if (uiState is AuthUiState.Error) {
                Text(
                    text = localizedServerMessage((uiState as AuthUiState.Error).message, currentLanguage),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                )
            }

            when (resetStep) {
                PasswordResetStep.EMAIL -> Button(
                    onClick = { viewModel.requestPasswordResetCode(resetEmail) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled = !isLoading && resetEmail.isNotBlank()
                ) {
                    if (isLoading) CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary)
                    else Text(stringResource(R.string.send_reset_code))
                }
                PasswordResetStep.VERIFY -> {
                    Button(
                        onClick = {
                            viewModel.resetPassword(resetEmail, resetVerificationId, resetCode, resetPassword, confirmResetPassword)
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        enabled = !isLoading && resetCode.length == 6 && resetPassword.isNotBlank() && confirmResetPassword.isNotBlank()
                    ) {
                        if (isLoading) CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary)
                        else Text(stringResource(R.string.reset_password_submit))
                    }
                    TextButton(
                        onClick = { viewModel.requestPasswordResetCode(resetEmail) },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.resend_reset_code)) }
                }
                PasswordResetStep.COMPLETE -> Button(
                    onClick = {
                        viewModel.resetState()
                        showForgotPassword = false
                        resetStep = PasswordResetStep.EMAIL
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(stringResource(R.string.back_to_sign_in)) }
            }

            if (resetStep != PasswordResetStep.COMPLETE) {
                TextButton(
                    onClick = {
                        viewModel.resetState()
                        showForgotPassword = false
                        resetStep = PasswordResetStep.EMAIL
                    },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                ) { Text(stringResource(R.string.back_to_sign_in)) }
            }
        } else {
            Text(
                text = stringResource(R.string.welcome_back),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.sign_in_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 24.dp)
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(stringResource(R.string.email_address)) },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.password)) },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )

            Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.CenterEnd) {
                TextButton(
                    onClick = {
                        viewModel.resetState()
                        resetEmail = email.trim()
                        resetStep = PasswordResetStep.EMAIL
                        showForgotPassword = true
                    },
                    enabled = !isLoading
                ) {
                    Text(stringResource(R.string.forgot_password))
                }
            }

            if (uiState is AuthUiState.Error) {
                Text(
                    text = localizedServerMessage((uiState as AuthUiState.Error).message, currentLanguage),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                )
            }

            Button(
                onClick = { viewModel.login(email, password) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = !isLoading && email.isNotBlank() && password.isNotBlank()
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                else Text(stringResource(R.string.sign_in))
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                Text(stringResource(R.string.or_continue_with), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            }

            OutlinedButton(
                onClick = {
                    if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
                        viewModel.reportError(context.getString(R.string.google_setup_missing))
                    } else {
                        viewModel.resetState()
                        googleSignInInProgress = true
                        googleStatus = context.getString(R.string.google_opening_picker)
                        coroutineScope.launch {
                            val nonce = createGoogleNoncePair()
                            try {
                                val signInOption = GetSignInWithGoogleOption.Builder(
                                    BuildConfig.GOOGLE_WEB_CLIENT_ID
                                ).setNonce(nonce.hashed).build()
                                val signInRequest = GetCredentialRequest.Builder()
                                    .addCredentialOption(signInOption)
                                    .build()
                                val activityContext = context.findActivity()
                                    ?: throw IllegalStateException(context.getString(R.string.google_activity_unavailable))
                                val credentialContext = MutableContextWrapper(activityContext)
                                val credentialResponse = try {
                                    credentialManager.getCredential(context = credentialContext, request = signInRequest)
                                } catch (_: NoCredentialException) {
                                    // Fall back to the account picker if the explicit Google button
                                    // flow cannot find a provider credential.
                                    val accountOption = GetGoogleIdOption.Builder()
                                        .setFilterByAuthorizedAccounts(false)
                                        .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                                        .setNonce(nonce.hashed)
                                        .build()
                                    val accountRequest = GetCredentialRequest.Builder()
                                        .addCredentialOption(accountOption)
                                        .build()
                                    credentialManager.getCredential(context = credentialContext, request = accountRequest)
                                }
                                val credential = credentialResponse.credential
                                if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                    try {
                                        val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                                        googleStatus = context.getString(R.string.google_checking_account)
                                        viewModel.loginWithGoogle(googleCredential.idToken, nonce.raw)
                                    } catch (_: GoogleIdTokenParsingException) {
                                        googleSignInInProgress = false
                                        googleStatus = null
                                        viewModel.reportError(context.getString(R.string.google_token_invalid))
                                    }
                                } else {
                                    googleSignInInProgress = false
                                    googleStatus = null
                                    viewModel.reportError(
                                        context.getString(
                                            R.string.google_unexpected_credential,
                                            credential.javaClass.simpleName
                                        )
                                    )
                                }
                            } catch (_: GetCredentialCancellationException) {
                                googleSignInInProgress = false
                                googleStatus = null
                                viewModel.reportError(context.getString(R.string.google_sign_in_cancelled))
                            } catch (_: NoCredentialException) {
                                googleSignInInProgress = false
                                googleStatus = null
                                viewModel.reportError(context.getString(R.string.google_no_account_available))
                            } catch (cancelled: CancellationException) {
                                googleSignInInProgress = false
                                googleStatus = null
                                throw cancelled
                            } catch (error: GetCredentialException) {
                                googleSignInInProgress = false
                                googleStatus = null
                                val details = error.localizedMessage?.takeIf(String::isNotBlank)
                                    ?: error.message?.takeIf(String::isNotBlank)
                                viewModel.reportError(
                                    details ?: context.getString(
                                        R.string.google_provider_error,
                                        error.javaClass.simpleName
                                    )
                                )
                            } catch (error: Exception) {
                                googleSignInInProgress = false
                                googleStatus = null
                                viewModel.reportError(error.localizedMessage ?: context.getString(R.string.google_sign_in_failed))
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = !isLoading,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White.copy(alpha = 0.92f),
                    contentColor = Color(0xFF273244)
                )
            ) {
                if (googleSignInInProgress) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.primary)
                } else {
                    Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.continue_with_google))
                }
            }

            if (googleSignInInProgress && googleStatus != null) {
                Text(
                    text = googleStatus.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }

            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onNavigateToSignup, enabled = !isLoading) {
                Text(stringResource(R.string.no_account_prompt))
            }
        }
    }
}

private data class GoogleNoncePair(val raw: String, val hashed: String)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun createGoogleNoncePair(): GoogleNoncePair {
    val bytes = ByteArray(32).also(SecureRandom()::nextBytes)
    val rawNonce = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    val hashedNonce = MessageDigest.getInstance("SHA-256")
        .digest(rawNonce.toByteArray(Charsets.UTF_8))
        .joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }
    return GoogleNoncePair(raw = rawNonce, hashed = hashedNonce)
}
