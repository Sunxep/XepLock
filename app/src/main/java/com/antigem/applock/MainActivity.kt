package com.antigem.applock

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.rememberAsyncImagePainter
import com.antigem.applock.ui.theme.AppLockTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executor

data class AppEntry(
    val label: String,
    val packageName: String,
    val icon: android.graphics.drawable.Drawable,
    val isLocked: Boolean,
)

class MainActivity : FragmentActivity() {

    private var appUnlocked by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppLockTheme {
                if (!appUnlocked) {
                    AppGate(
                        expectedPassword = Prefs.getAppPassword(this@MainActivity),
                        onUnlock = { appUnlocked = true }
                    )
                } else {
                    MainScreen(
                        onRequestFingerprintConfirm = { onSuccess, onError ->
                            confirmFingerprint(onSuccess, onError)
                        }
                    )
                }
            }
        }
    }

    private fun confirmFingerprint(onSuccess: () -> Unit, onError: (String) -> Unit) {
        val executor: Executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onError(errString.toString())
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onError("Fingerprint did not match")
            }
        })
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Confirm XepLock fingerprint")
                .setSubtitle("Touch a fingerprint to save this slot")
                .setNegativeButtonText("Cancel")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build()
        )
    }
}

@Composable
private fun AppGate(expectedPassword: String, onUnlock: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun submitAfterInput(next: String) {
        if (next.length == expectedPassword.length) {
            if (next == expectedPassword) onUnlock()
            else {
                error = "Wrong app password"
                input = ""
            }
        }
    }

    Scaffold { inner ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("🔒", fontSize = 48.sp)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "XepLock",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Enter app password",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(expectedPassword.length) { i ->
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(
                                    if (i < input.length) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                } else {
                    Spacer(Modifier.height(20.dp))
                }
                Spacer(Modifier.height(20.dp))

                val keys = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("⌫", "0", "")
                )
                keys.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { key ->
                            when (key) {
                                "" -> Spacer(Modifier.size(72.dp))
                                else -> KeyButton(label = key, onClick = {
                                    if (key == "⌫") {
                                        if (input.isNotEmpty()) input = input.dropLast(1)
                                        error = null
                                    } else if (input.length < expectedPassword.length) {
                                        val next = input + key
                                        input = next
                                        error = null
                                        submitAfterInput(next)
                                    }
                                })
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreen(
    onRequestFingerprintConfirm: (onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showVerifyPinDialog by remember { mutableStateOf(false) }
    var showChangeAppPasswordDialog by remember { mutableStateOf(false) }
    var appPassword by remember { mutableStateOf(Prefs.getAppPassword(context)) }
    var serviceEnabled by remember { mutableStateOf(isAccessibilityEnabled(context)) }
    var pinSet by remember { mutableStateOf(Prefs.isPinSet(context)) }
    var fingerprintEnabled by remember { mutableStateOf(Prefs.isFingerprintEnabled(context)) }
    var fingerprintCount by remember { mutableStateOf(Prefs.getFingerprintCount(context)) }
    var wallpaperUri by remember { mutableStateOf(Prefs.getWallpaperUri(context)) }
    var pendingWallpaperUri by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var toast by remember { mutableStateOf<String?>(null) }
    var enrollRequested by remember { mutableStateOf(false) }
    var pendingFingerprintConfirm by remember { mutableStateOf(false) }

    val wallpaperLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            pendingWallpaperUri = uri.toString()
        }
    }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2200)
            toast = null
        }
    }

    fun refresh() {
        scope.launch {
            loading = true
            apps = loadApps(context)
            loading = false
            serviceEnabled = isAccessibilityEnabled(context)
            pinSet = Prefs.isPinSet(context)
            fingerprintEnabled = Prefs.isFingerprintEnabled(context)
            fingerprintCount = Prefs.getFingerprintCount(context)
            wallpaperUri = Prefs.getWallpaperUri(context)
            appPassword = Prefs.getAppPassword(context)
        }
    }

    val currentEnrollRequested by rememberUpdatedState(enrollRequested)
    val onEnrollReturned by rememberUpdatedState {
        enrollRequested = false
        pendingFingerprintConfirm = true
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (currentEnrollRequested) onEnrollReturned()
                scope.launch { refresh() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(Unit) { refresh() }

    LaunchedEffect(pendingFingerprintConfirm) {
        if (!pendingFingerprintConfirm) return@LaunchedEffect
        val canBiometric = BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS
        if (!canBiometric) {
            toast = "No fingerprint is available in Android Settings"
            pendingFingerprintConfirm = false
            return@LaunchedEffect
        }
        onRequestFingerprintConfirm(
            {
                if (Prefs.addFingerprint(context)) {
                    fingerprintCount = Prefs.getFingerprintCount(context)
                    fingerprintEnabled = true
                    toast = "XepLock fingerprint $fingerprintCount of ${Prefs.MAX_FINGERPRINTS} saved"
                } else {
                    toast = "Maximum of ${Prefs.MAX_FINGERPRINTS} fingerprints reached"
                }
                pendingFingerprintConfirm = false
            },
            { message ->
                if (!message.contains("cancel", ignoreCase = true)) toast = message
                pendingFingerprintConfirm = false
            }
        )
    }

    if (showPinDialog) {
        SetPinDialog(
            isChange = pinSet,
            onDismiss = { showPinDialog = false },
            onSave = { newPin ->
                Prefs.setPin(context, newPin)
                pinSet = true
                showPinDialog = false
                toast = "App PIN saved"
            }
        )
    }

    if (showVerifyPinDialog) {
        VerifyPinDialog(
            realPin = Prefs.getPin(context).orEmpty(),
            onDismiss = { showVerifyPinDialog = false },
            onVerified = {
                showVerifyPinDialog = false
                enrollRequested = true
                openFingerprintSettings(context)
            }
        )
    }

    if (showChangeAppPasswordDialog) {
        ChangeAppPasswordDialog(
            currentPassword = appPassword,
            onDismiss = { showChangeAppPasswordDialog = false },
            onSave = { newPassword ->
                Prefs.setAppPassword(context, newPassword)
                appPassword = newPassword
                showChangeAppPasswordDialog = false
                toast = "App password changed"
            }
        )
    }

    pendingWallpaperUri?.let { uri ->
        WallpaperPreviewDialog(
            uri = uri,
            onUse = {
                Prefs.setWallpaperUri(context, uri)
                wallpaperUri = uri
                pendingWallpaperUri = null
                toast = "Lock wallpaper updated"
            },
            onDismiss = { pendingWallpaperUri = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("XepLock") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { inner ->
        Box(modifier = Modifier.fillMaxSize().padding(inner)) {
            Column(modifier = Modifier.fillMaxSize()) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (serviceEnabled && pinSet)
                            MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (serviceEnabled && pinSet) "Protection active" else "Setup needed",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "XepLock app password: set",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        TextButton(onClick = { showChangeAppPasswordDialog = true }) {
                            Text("Change app password")
                        }

                        if (!pinSet) {
                            Text("Set a PIN to protect your apps.", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { showPinDialog = true }) { Text("Set PIN") }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("PIN: set", style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.width(12.dp))
                                TextButton(onClick = { showPinDialog = true }) { Text("Change PIN") }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        if (!serviceEnabled) {
                            Text(
                                "Enable the Accessibility service so XepLock can detect when a locked app opens.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }) { Text("Open Accessibility Settings") }
                        } else {
                            Text("Accessibility service: enabled", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Unlock options", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))

                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Fingerprint unlock", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (fingerprintEnabled && fingerprintCount > 0)
                                        "On — $fingerprintCount/${Prefs.MAX_FINGERPRINTS} slots, tap the fingerprint button to unlock"
                                    else
                                        "Off — add a fingerprint first",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = fingerprintEnabled && fingerprintCount > 0,
                                enabled = fingerprintCount > 0,
                                onCheckedChange = { checked ->
                                    if (checked && fingerprintCount > 0) {
                                        Prefs.setFingerprintEnabled(context, true)
                                        fingerprintEnabled = true
                                    } else if (!checked) {
                                        Prefs.setFingerprintEnabled(context, false)
                                        fingerprintEnabled = false
                                    }
                                }
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Uses fingerprints enrolled in Android Settings. XepLock tracks up to ${Prefs.MAX_FINGERPRINTS} slots, but Android cannot keep them separate from phone unlock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = {
                                    if (!pinSet) toast = "Set a PIN first"
                                    else if (fingerprintCount >= Prefs.MAX_FINGERPRINTS) {
                                        toast = "Maximum of ${Prefs.MAX_FINGERPRINTS} fingerprints reached"
                                    } else {
                                        showVerifyPinDialog = true
                                    }
                                },
                                enabled = fingerprintCount < Prefs.MAX_FINGERPRINTS && pinSet
                            ) {
                                Text("Add fingerprint")
                            }
                            if (fingerprintCount > 0) {
                                Spacer(Modifier.width(8.dp))
                                TextButton(onClick = {
                                    Prefs.clearFingerprints(context)
                                    fingerprintCount = 0
                                    fingerprintEnabled = false
                                    toast = "Fingerprint slots cleared"
                                }) { Text("Clear all") }
                            }
                        }

                        HorizontalDivider(Modifier.padding(vertical = 12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Wallpaper, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Lock page wallpaper", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (wallpaperUri.isNullOrEmpty()) "Default gradient" else "Custom image set",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = { wallpaperLauncher.launch("image/*") }) {
                                Text("Choose")
                            }
                            if (!wallpaperUri.isNullOrEmpty()) {
                                Spacer(Modifier.width(8.dp))
                                TextButton(onClick = {
                                    Prefs.setWallpaperUri(context, null)
                                    wallpaperUri = null
                                }) { Text("Reset") }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    label = { Text("Search apps") },
                    singleLine = true
                )

                if (loading) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Loading apps...")
                    }
                } else {
                    val filtered = apps.filter {
                        it.label.contains(query, ignoreCase = true) ||
                            it.packageName.contains(query, ignoreCase = true)
                    }
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(filtered, key = { it.packageName }) { app ->
                            AppRow(
                                app = app,
                                onToggle = { locked ->
                                    if (!pinSet) {
                                        showPinDialog = true
                                    } else {
                                        Prefs.setLocked(context, app.packageName, locked)
                                        apps = apps.map {
                                            if (it.packageName == app.packageName) it.copy(isLocked = locked) else it
                                        }
                                    }
                                }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }

            if (toast != null) {
                Card(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.inverseSurface
                    )
                ) {
                    Text(
                        text = toast!!,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AppRow(app: AppEntry, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val bmp = remember(app.packageName) { app.icon.toBitmap(96, 96).asImageBitmap() }
        Image(
            bitmap = bmp,
            contentDescription = app.label,
            modifier = Modifier.size(44.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = app.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = app.isLocked, onCheckedChange = onToggle)
    }
}

@Composable
private fun SetPinDialog(isChange: Boolean, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isChange) "Change app PIN" else "Set app PIN") },
        text = {
            Column {
                Text("Choose a 4-6 digit PIN. It auto-unlocks locked apps when entered correctly.")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    label = { Text("PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirm = it },
                    label = { Text("Confirm PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    pin.length < 4 -> error = "PIN must be at least 4 digits"
                    pin != confirm -> error = "PINs do not match"
                    else -> onSave(pin)
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun VerifyPinDialog(realPin: String, onDismiss: () -> Unit, onVerified: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm app PIN") },
        text = {
            Column {
                Text("Enter your app PIN before adding a fingerprint.")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) input = it },
                    label = { Text("PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (input == realPin) onVerified() else error = "Wrong PIN"
            }) { Text("Confirm") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ChangeAppPasswordDialog(
    currentPassword: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var current by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change app password") },
        text = {
            Column {
                Text("Enter the current password, then choose a new 4-8 digit password.")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = current,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) current = it },
                    label = { Text("Current password") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPassword = it },
                    label = { Text("New password") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) confirm = it },
                    label = { Text("Confirm new password") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    current != currentPassword -> error = "Current password is wrong"
                    newPassword.length < 4 -> error = "New password must be at least 4 digits"
                    newPassword != confirm -> error = "New passwords do not match"
                    else -> onSave(newPassword)
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun WallpaperPreviewDialog(uri: String, onUse: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lock wallpaper preview") },
        text = {
            Column {
                Image(
                    painter = rememberAsyncImagePainter(uri),
                    contentDescription = "Wallpaper preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(MaterialTheme.shapes.medium),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "This image will cover the lock page. Tap Use wallpaper to save it.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = { Button(onClick = onUse) { Text("Use wallpaper") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun KeyButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.size(72.dp),
        shape = androidx.compose.foundation.shape.CircleShape,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White.copy(alpha = 0.12f),
            contentColor = Color.White
        )
    ) {
        Text(text = label, fontSize = 22.sp, fontWeight = FontWeight.Medium)
    }
}

private fun openFingerprintSettings(context: Context) {
    val enroll = Intent(Settings.ACTION_BIOMETRIC_ENROLL)
    if (enroll.resolveActivity(context.packageManager) != null) {
        context.startActivity(enroll)
    } else {
        context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
    }
}

private suspend fun loadApps(context: Context): List<AppEntry> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
    val resolved = pm.queryIntentActivities(intent, 0)
    val locked = Prefs.getLockedPackages(context)
    resolved
        .map { ri ->
            val pkg = ri.activityInfo.packageName
            val label = ri.loadLabel(pm)?.toString() ?: pkg
            val icon = ri.loadIcon(pm)
            AppEntry(label = label, packageName = pkg, icon = icon, isLocked = locked.contains(pkg))
        }
        .filter { it.packageName != context.packageName }
        .distinctBy { it.packageName }
        .sortedWith(compareBy({ !it.isLocked }, { it.label.lowercase() }))
}

private fun isAccessibilityEnabled(context: Context): Boolean {
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
    val byService = enabled.any { it.resolveInfo.serviceInfo.packageName == context.packageName }
    if (byService) return true
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val expected = "${context.packageName}/${AppLockService::class.java.name}"
    return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
}
