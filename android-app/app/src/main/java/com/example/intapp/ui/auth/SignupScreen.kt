package com.example.intapp.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.intapp.R
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.ui.localizedServerMessage

private enum class SignupStep { DETAILS, VERIFY_EMAIL, COMPLETE }

@Composable
fun SignupScreen(
    onNavigateToLogin: () -> Unit,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit,
    viewModel: AuthViewModel
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf("") }
    var verificationCode by remember { mutableStateOf("") }
    var developmentCode by remember { mutableStateOf<String?>(null) }
    var verificationMessage by remember { mutableStateOf<String?>(null) }
    var step by remember { mutableStateOf(SignupStep.DETAILS) }
    val uiState by viewModel.uiState.collectAsState()
    val isLoading = uiState is AuthUiState.Loading

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is AuthUiState.SignupCodeSent -> {
                verificationId = state.details.verificationId.orEmpty()
                developmentCode = state.details.devCode
                verificationMessage = state.details.message
                verificationCode = ""
                step = SignupStep.VERIFY_EMAIL
            }
            is AuthUiState.SignupPending -> {
                password = ""
                confirmPassword = ""
                verificationCode = ""
                developmentCode = null
                step = SignupStep.COMPLETE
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
            if (step == SignupStep.VERIFY_EMAIL) {
                TextButton(
                    onClick = {
                        viewModel.resetState()
                        step = SignupStep.DETAILS
                        verificationId = ""
                        verificationCode = ""
                        developmentCode = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.edit_signup_details))
                }
            }
            Text(
                text = stringResource(when (step) {
                    SignupStep.DETAILS -> R.string.create_account
                    SignupStep.VERIFY_EMAIL -> R.string.verify_your_email
                    SignupStep.COMPLETE -> R.string.account_created
                }),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = stringResource(if (step == SignupStep.COMPLETE) R.string.email_verified_pending else R.string.signup_student_only),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            when (step) {
                SignupStep.DETAILS -> {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.full_name)) },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(stringResource(R.string.email_address)) },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.password)) },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text(stringResource(R.string.confirm_password)) },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true
                    )
                }
                SignupStep.VERIFY_EMAIL -> {
                    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.MarkEmailRead, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.code_sent_to, email), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (!verificationMessage.isNullOrBlank()) {
                        Text(
                            localizedServerMessage(verificationMessage.orEmpty(), currentLanguage),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                    if (!developmentCode.isNullOrBlank()) {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.development_code), style = MaterialTheme.typography.labelMedium)
                                Text(developmentCode.orEmpty(), style = MaterialTheme.typography.headlineSmall)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = verificationCode,
                        onValueChange = { value -> verificationCode = value.filter(Char::isDigit).take(6) },
                        label = { Text(stringResource(R.string.verification_code)) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                SignupStep.COMPLETE -> {
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Text(
                            stringResource(R.string.email_verified_pending),
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (uiState is AuthUiState.Error) {
                Text(
                    localizedServerMessage((uiState as AuthUiState.Error).message, currentLanguage),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                )
            }

            when (step) {
                SignupStep.DETAILS -> Button(
                    onClick = { viewModel.requestSignupCode(name, email, password, confirmPassword) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled = !isLoading
                ) {
                    if (isLoading) CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                    else Text(stringResource(R.string.send_verification_code))
                }
                SignupStep.VERIFY_EMAIL -> {
                    Button(
                        onClick = { viewModel.verifySignupCode(name, email, password, verificationId, verificationCode) },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        enabled = !isLoading
                    ) {
                        if (isLoading) CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                        else Text(stringResource(R.string.verify_and_create_account))
                    }
                    TextButton(
                        onClick = { viewModel.requestSignupCode(name, email, password, confirmPassword) },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.send_another_code)) }
                    TextButton(
                        onClick = {
                            viewModel.resetState()
                            step = SignupStep.DETAILS
                            verificationId = ""
                            verificationCode = ""
                            developmentCode = null
                        },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.edit_signup_details)) }
                }
                SignupStep.COMPLETE -> Button(
                    onClick = {
                        viewModel.resetState()
                        onNavigateToLogin()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(stringResource(R.string.back_to_login)) }
            }

            if (step != SignupStep.COMPLETE) {
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(onClick = {
                    viewModel.resetState()
                    onNavigateToLogin()
                }) {
                    Text(stringResource(R.string.have_account_prompt))
                }
            }
    }
}
