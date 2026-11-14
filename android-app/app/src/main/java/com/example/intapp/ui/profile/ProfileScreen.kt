package com.example.intapp.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.intapp.R
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.ui.auth.AuthViewModel
import com.example.intapp.ui.components.AppHeaderActions
import com.example.intapp.ui.components.AppTopBarTitle
import com.example.intapp.ui.components.UserAvatar
import com.example.intapp.ui.localizedServerMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit,
    viewModel: AuthViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user by viewModel.currentUser.collectAsState()
    var name by remember(user?.id) { mutableStateOf(user?.name.orEmpty()) }
    var phone by remember(user?.id) { mutableStateOf(user?.phone.orEmpty()) }
    var selectedPicture by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    var pictureNotice by remember { mutableStateOf<Int?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedPicture = uri
        pictureNotice = null
        message = null
    }

    LaunchedEffect(user?.id) {
        if (user != null) viewModel.refreshAccount { result ->
            message = result.exceptionOrNull()?.localizedMessage
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { AppTopBarTitle(stringResource(R.string.profile_title)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back)) } },
            actions = { AppHeaderActions(currentTheme, currentLanguage, onThemeSelected, onLanguageSelected) }
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UserAvatar(user, size = 104.dp, imageOverride = selectedPicture)
                    Text(user?.name.orEmpty(), style = MaterialTheme.typography.titleLarge)
                    Text(user?.email.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { picker.launch("image/*") }, enabled = !busy) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.choose_picture))
                        }
                        if (selectedPicture != null) {
                            TextButton(onClick = { selectedPicture = null; message = null; pictureNotice = null }) {
                                Text(stringResource(R.string.cancel_picture_selection))
                            }
                        } else if (!user?.profilePicture.isNullOrBlank()) {
                            TextButton(onClick = {
                                busy = true; message = null; pictureNotice = null
                                viewModel.removeProfilePicture { result ->
                                    busy = false
                                    pictureNotice = if (result.isSuccess) R.string.picture_removed else null
                                    message = result.exceptionOrNull()?.localizedMessage
                                }
                            }, enabled = !busy) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(5.dp))
                                Text(stringResource(R.string.remove_picture), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    if (selectedPicture != null) {
                        Button(
                            onClick = {
                                val uri = selectedPicture ?: return@Button
                                busy = true; message = null; pictureNotice = null
                                scope.launch {
                                    val upload = runCatching {
                                        val mime = context.contentResolver.getType(uri)?.lowercase()
                                        val normalizedMime = when (mime) {
                                            "image/jpg", "image/jpeg" -> "image/jpeg"
                                            "image/png" -> "image/png"
                                            "image/webp" -> "image/webp"
                                            else -> throw IllegalArgumentException("Choose a JPG, PNG, or WEBP image.")
                                        }
                                        val bytes = withContext(Dispatchers.IO) {
                                            context.contentResolver.openInputStream(uri)?.use { it.readUpTo(2 * 1024 * 1024 + 1) }
                                                ?: throw IllegalStateException("Unable to read the selected image.")
                                        }
                                        require(bytes.size <= 2 * 1024 * 1024) { "Images must be no larger than 2 MB." }
                                        val extension = when (normalizedMime) { "image/png" -> "png"; "image/webp" -> "webp"; else -> "jpg" }
                                        viewModel.uploadProfilePicture(bytes, "profile.$extension", normalizedMime) { result ->
                                            busy = false
                                            pictureNotice = if (result.isSuccess) R.string.picture_saved else null
                                            if (result.isSuccess) selectedPicture = null
                                            message = result.exceptionOrNull()?.localizedMessage
                                        }
                                    }
                                    upload.exceptionOrNull()?.let { error ->
                                        busy = false
                                        message = error.localizedMessage
                                    }
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text(stringResource(R.string.save_picture))
                        }
                    }
                    pictureNotice?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium) }
                }
            }

            OutlinedTextField(value = name, onValueChange = { name = it; saved = false }, label = { Text(stringResource(R.string.full_name)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = user?.email.orEmpty(), onValueChange = {}, label = { Text(stringResource(R.string.email_address)) }, modifier = Modifier.fillMaxWidth(), readOnly = true, singleLine = true)
            OutlinedTextField(value = phone, onValueChange = { phone = it; saved = false }, label = { Text(stringResource(R.string.phone_number)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text(stringResource(R.string.role_label, user?.role?.let { roleLabel(it, currentLanguage) }.orEmpty()), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.account_status_label, user?.status.orEmpty()), style = MaterialTheme.typography.bodyMedium)
            if (user?.className?.isNotBlank() == true) Text(stringResource(R.string.assigned_class_label, user?.className.orEmpty()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)

            if (message != null) Text(localizedServerMessage(message.orEmpty(), currentLanguage), color = MaterialTheme.colorScheme.error)
            if (saved) Text(stringResource(R.string.profile_saved), color = MaterialTheme.colorScheme.primary)
            Button(
                onClick = {
                    busy = true
                    message = null
                    viewModel.updateProfile(name, phone) { result ->
                        busy = false
                        saved = result.isSuccess
                        message = result.exceptionOrNull()?.localizedMessage
                    }
                },
                enabled = !busy && name.isNotBlank() && user != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text(stringResource(R.string.save_changes))
            }
        }
    }
}

private fun java.io.InputStream.readUpTo(maxBytes: Int): ByteArray {
    val output = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var total = 0
    while (true) {
        val read = read(buffer)
        if (read <= 0) break
        total += read
        if (total > maxBytes) throw IllegalArgumentException("Images must be no larger than 2 MB.")
        output.write(buffer, 0, read)
    }
    return output.toByteArray()
}

private fun roleLabel(role: String, language: Language): String {
    val french = language == Language.FR
    return when (role.lowercase()) {
        "admin" -> if (french) "Administrateur" else "Administrator"
        "staff" -> if (french) "Personnel" else "Staff"
        "teacher", "prof" -> if (french) "Enseignant" else "Teacher"
        else -> if (french) "Étudiant" else "Student"
    }
}
