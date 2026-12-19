package com.antigem.applock

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.antigem.applock.ui.theme.AppLockTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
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
                    if (Prefs.isAppPasswordSet(this@MainActivity)) {
                        AppGate(
                            expectedPassword = Prefs.getAppPassword(this@MainActivity),
                            onUnlock = { appUnlocked = true }
                        )
                    } else {
                        FirstRunPasswordScreen(
                            onSave = { password ->
                                Prefs.setAppPassword(this@MainActivity, password)
                                appUnlocked = true
                            }
                        )
                    }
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
private fun FirstRunPasswordScreen(onSave: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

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
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(inner)
                    .padding(24.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("🔐", fontSize = 44.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Set XepLock password",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Choose a unique 4-8 digit password to open XepLock. You'll need it every time you open the app.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) confirm = it },
                        label = { Text("Confirm password") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(error!!, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = {
                            error = when {
                                password.length < 4 -> "Password must be at least 4 digits"
                                password == Prefs.INVALID_APP_PASSWORD -> "Choose a different password"
                                password != confirm -> "Passwords do not match"
                                else -> {
                                    onSave(password)
                                    null
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Set password")
                    }
                }
            }
        }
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
                modifier = Modifier.fillMaxSize().padding(inner).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("🔒", fontSize = 48.sp)
                Spacer(Modifier.height(12.dp))
                Text("XepLock", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Enter app password",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(expectedPassword.length) { i ->
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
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
    var wallpaperScale by remember { mutableStateOf(Prefs.getWallpaperScale(context)) }
    var wallpaperOffsetY by remember { mutableStateOf(Prefs.getWallpaperOffsetY(context)) }
    var lockTitle by remember { mutableStateOf(Prefs.getLockTitle(context)) }
    var lockEmoji by remember { mutableStateOf(Prefs.getLockEmoji(context)) }
    var pendingWallpaperUri by remember { mutableStateOf<String?>(null) }
    var showSystemApps by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var toast by remember { mutableStateOf<String?>(null) }
    var enrollRequested by remember { mutableStateOf(false) }
    var pendingFingerprintConfirm by remember { mutableStateOf(false) }

    val wallpaperLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            try {
                val file = File(context.filesDir, "lock_wallpaper.img")
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalArgumentException("Cannot read image")
                input.use { inputStream ->
                    FileOutputStream(file).use { output -> inputStream.copyTo(output) }
                }
                withContext(Dispatchers.Main) {
                    wallpaperScale = 1f
                    wallpaperOffsetY = 0f
                    pendingWallpaperUri = Uri.fromFile(file).toString()
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { toast = "Could not load that image" }
            }
        }
    }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2200)
            toast = null
        }
    }

    fun refreshApps(includeSystem: Boolean = showSystemApps) {
        scope.launch {
            loading = true
            try {
                apps = loadApps(context, includeSystem)
            } catch (e: Exception) {
                apps = emptyList()
                toast = "Could not load apps: ${e.message ?: "unknown error"}"
            } finally {
                loading = false
            }
        }
    }

    fun refreshSettings() {
        serviceEnabled = isAccessibilityEnabled(context)
        pinSet = Prefs.isPinSet(context)
        fingerprintEnabled = Prefs.isFingerprintEnabled(context)
        fingerprintCount = Prefs.getFingerprintCount(context)
        wallpaperUri = Prefs.getWallpaperUri(context)
        wallpaperScale = Prefs.getWallpaperScale(context)
        wallpaperOffsetY = Prefs.getWallpaperOffsetY(context)
        lockTitle = Prefs.getLockTitle(context)
        lockEmoji = Prefs.getLockEmoji(context)
        appPassword = Prefs.getAppPassword(context)
    }

    val currentEnrollRequested by rememberUpdatedState(enrollRequested)
    val currentShowSystemApps by rememberUpdatedState(showSystemApps)
    val onEnrollReturned by rememberUpdatedState {
        enrollRequested = false
        pendingFingerprintConfirm = true
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (currentEnrollRequested) onEnrollReturned()
                refreshApps(currentShowSystemApps)
                refreshSettings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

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
            initialScale = wallpaperScale,
            initialOffsetY = wallpaperOffsetY,
            onUse = { scale, offsetY ->
                Prefs.setWallpaperUri(context, uri)
                Prefs.setWallpaperDimensions(context, scale, offsetY)
                wallpaperUri = uri
                wallpaperScale = scale
                wallpaperOffsetY = offsetY
                pendingWallpaperUri = null
                toast = "Lock wallpaper updated"
            },
            onDismiss = { pendingWallpaperUri = null }
        )
    }

    val filtered = apps.filter {
        it.label.contains(query, ignoreCase = true) ||
            it.packageName.contains(query, ignoreCase = true)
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (serviceEnabled && pinSet)
                                MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (serviceEnabled && pinSet) "Protection active" else "Setup needed",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text("XepLock app password: set", style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { showChangeAppPasswordDialog = true }) {
                                Text("Change app password")
                            }
                            if (!pinSet) {
                                Text("Set a PIN to protect your apps.", style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = { showPinDialog = true }) { Text("Set PIN") }
                            } else {
                                Text("PIN: set", style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = { showPinDialog = true }) { Text("Change PIN") }
                            }
                            if (!serviceEnabled) {
                                Text(
                                    "Enable Accessibility so XepLock can detect locked apps.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                TextButton(onClick = {
                                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                }) { Text("Open Accessibility Settings") }
                            } else {
                                Text("Accessibility service: enabled", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Unlock options", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Fingerprint unlock", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = if (fingerprintEnabled && fingerprintCount > 0)
                                            "On — $fingerprintCount/${Prefs.MAX_FINGERPRINTS} slots, tap to unlock"
                                        else "Off — add a fingerprint first",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = fingerprintEnabled && fingerprintCount > 0,
                                    enabled = fingerprintCount > 0,
                                    onCheckedChange = { checked ->
                                        Prefs.setFingerprintEnabled(context, checked)
                                        fingerprintEnabled = checked
                                    }
                                )
                            }
                            Text(
                                text = "Uses Android system fingerprints; XepLock tracks up to ${Prefs.MAX_FINGERPRINTS} slots but cannot isolate them from phone unlock.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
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
                                ) { Text("Add fingerprint") }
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

                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Wallpaper, contentDescription = null)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Lock wallpaper", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = if (wallpaperUri.isNullOrEmpty()) "Default gradient"
                                        else "Zoom ${"%.1f".format(wallpaperScale)}x · shift ${wallpaperOffsetY.toInt()}dp",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(onClick = { wallpaperLauncher.launch("image/*") }) { Text("Choose") }
                                if (!wallpaperUri.isNullOrEmpty()) {
                                    Spacer(Modifier.width(6.dp))
                                    TextButton(onClick = { pendingWallpaperUri = wallpaperUri }) { Text("Adjust") }
                                    TextButton(onClick = {
                                        Prefs.setWallpaperUri(context, null)
                                        wallpaperUri = null
                                    }) { Text("Reset") }
                                }
                            }

                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            Text("Lock page text", style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = lockTitle,
                                onValueChange = { lockTitle = it },
                                label = { Text("Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = lockEmoji,
                                onValueChange = { if (it.length <= 8) lockEmoji = it },
                                label = { Text("Emoji") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("$lockEmoji  $lockTitle", style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.width(12.dp))
                                TextButton(onClick = {
                                    Prefs.setLockPageText(context, lockTitle, lockEmoji)
                                    lockTitle = Prefs.getLockTitle(context)
                                    lockEmoji = Prefs.getLockEmoji(context)
                                    toast = "Lock page text saved"
                                }) { Text("Save") }
                            }
                        }
                    }
                }

                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Apps (${apps.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("Show system", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = showSystemApps,
                                    onCheckedChange = { enabled ->
                                        showSystemApps = enabled
                                        refreshApps(enabled)
                                    }
                                )
                            }
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                label = { Text("Search apps") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (loading) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(80.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Loading apps...")
                            }
                        }
                    }
                } else if (filtered.isEmpty()) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "No apps found. Try the search box or turn on Show system apps.",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.packageName }) { app ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column {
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val bmp = remember(app.packageName) { app.icon.toBitmap(72, 72).asImageBitmap() }
        Image(bitmap = bmp, contentDescription = app.label, modifier = Modifier.size(40.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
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
            Button(onClick = { if (input == realPin) onVerified() else error = "Wrong PIN" }) {
                Text("Confirm")
            }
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
                error = when {
                    current != currentPassword -> "Current password is wrong"
                    newPassword.length < 4 -> "New password must be at least 4 digits"
                    newPassword == Prefs.INVALID_APP_PASSWORD -> "Choose a different password"
                    newPassword != confirm -> "New passwords do not match"
                    else -> {
                        onSave(newPassword)
                        null
                    }
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun WallpaperPreviewDialog(
    uri: String,
    initialScale: Float,
    initialOffsetY: Float,
    onUse: (Float, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableStateOf(initialScale) }
    var offsetY by remember { mutableStateOf(initialOffsetY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Wallpaper preview") },
        text = {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(MaterialTheme.shapes.medium)
                ) {
                    WallpaperImage(
                        uri = uri,
                        scale = scale,
                        offsetY = offsetY,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.55f))
                            )
                        )
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("Zoom: ${"%.1f".format(scale)}x", style = MaterialTheme.typography.bodyMedium)
                Slider(value = scale, onValueChange = { scale = it }, valueRange = 1f..3f)
                Text("Vertical shift: ${offsetY.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                Slider(value = offsetY, onValueChange = { offsetY = it }, valueRange = -300f..300f)
                TextButton(onClick = { scale = 1f; offsetY = 0f }) { Text("Reset dimensions") }
            }
        },
        confirmButton = { Button(onClick = { onUse(scale, offsetY) }) { Text("Use wallpaper") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun KeyButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.size(72.dp),
        shape = CircleShape,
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

private suspend fun loadApps(context: Context, includeSystem: Boolean): List<AppEntry> =
    withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val locked = Prefs.getLockedPackages(context)
        val fallbackIcon = context.getDrawable(android.R.drawable.sym_def_app_icon)
            ?: android.graphics.drawable.ColorDrawable(android.graphics.Color.GRAY)

        // One broken app must never hide every other app.
        fun entryOf(packageName: String, label: String, loadIcon: () -> android.graphics.drawable.Drawable): AppEntry? =
            runCatching {
                AppEntry(
                    label = label.ifBlank { packageName },
                    packageName = packageName,
                    icon = safeIcon(loadIcon, fallbackIcon),
                    isLocked = locked.contains(packageName)
                )
            }.getOrNull()

        fun installedEntry(info: android.content.pm.ApplicationInfo): AppEntry? {
            if (info.packageName == context.packageName) return null
            val label = runCatching { pm.getApplicationLabel(info).toString() }
                .getOrDefault(info.packageName)
            return entryOf(info.packageName, label) { pm.getApplicationIcon(info) }
        }

        val entries = if (includeSystem) {
            runCatching { pm.getInstalledApplications(PackageManager.GET_META_DATA) }
                .getOrDefault(emptyList())
                .mapNotNull { installedEntry(it) }
        } else {
            val launcher = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            val launchable = runCatching { pm.queryIntentActivities(launcher, 0) }
                .getOrDefault(emptyList())
            if (launchable.isNotEmpty()) {
                launchable.mapNotNull { ri ->
                    val pkg = ri.activityInfo.packageName
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                    entryOf(pkg, label) { ri.loadIcon(pm) }
                }
            } else {
                // Fallback for devices where the launcher query is restricted.
                runCatching { pm.getInstalledApplications(PackageManager.GET_META_DATA) }
                    .getOrDefault(emptyList())
                    .mapNotNull { installedEntry(it) }
            }
        }

        entries
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedWith(compareBy({ !it.isLocked }, { it.label.lowercase() }))
    }

private fun safeIcon(
    load: () -> android.graphics.drawable.Drawable,
    fallback: android.graphics.drawable.Drawable,
): android.graphics.drawable.Drawable = runCatching(load).getOrDefault(fallback)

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
