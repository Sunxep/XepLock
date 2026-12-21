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
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import com.antigem.applock.ui.GlassPanel
import com.antigem.applock.ui.GlassPrimaryButton
import com.antigem.applock.ui.GlassSecondaryButton
import com.antigem.applock.ui.GlassTextAction
import com.antigem.applock.ui.LiquidBackground
import com.antigem.applock.ui.theme.AppLockTheme
import com.antigem.applock.ui.theme.GlassAccent
import com.antigem.applock.ui.theme.GlassBorder
import com.antigem.applock.ui.theme.GlassDanger
import com.antigem.applock.ui.theme.GlassMint
import com.antigem.applock.ui.theme.GlassText
import com.antigem.applock.ui.theme.GlassTextMuted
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
    val icon: androidx.compose.ui.graphics.ImageBitmap,
    val isLocked: Boolean,
)

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            AppLockTheme {
                var appUnlocked by rememberSaveable { mutableStateOf(false) }
                Crossfade(
                    targetState = appUnlocked,
                    animationSpec = tween(durationMillis = 220),
                    label = "unlock"
                ) { unlocked ->
                    if (!unlocked) {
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

    LiquidBackground {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            GlassPanel(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                strong = true,
                contentPadding = PaddingValues(22.dp)
            ) {
                Column {
                    Icon(
                        Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = GlassAccent,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text("Welcome to XepLock", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = GlassText)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Set a private app password. This protects XepLock itself before anyone can change your locked apps.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GlassTextMuted
                    )
                    Spacer(Modifier.height(18.dp))
                    GlassField(value = password, onValue = { if (it.length <= 8 && it.all(Char::isDigit)) password = it }, label = "New password")
                    Spacer(Modifier.height(10.dp))
                    GlassField(value = confirm, onValue = { if (it.length <= 8 && it.all(Char::isDigit)) confirm = it }, label = "Confirm password")
                    if (error != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(error!!, color = GlassDanger, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(18.dp))
                    GlassPrimaryButton(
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
                    ) { Text("Secure XepLock") }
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

    LiquidBackground {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            GlassPanel(strong = true, shape = CircleShape, contentPadding = PaddingValues(20.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = GlassAccent, modifier = Modifier.size(42.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text("XepLock", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = GlassText)
            Spacer(Modifier.height(6.dp))
            Text("Enter your app password", style = MaterialTheme.typography.bodyMedium, color = GlassTextMuted)
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(expectedPassword.length) { i ->
                    val filled = i < input.length
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(if (filled) GlassAccent else Color.White.copy(alpha = 0.18f))
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (error != null) {
                Text(error!!, color = GlassDanger, style = MaterialTheme.typography.bodyMedium)
            } else {
                Spacer(Modifier.height(20.dp))
            }
            Spacer(Modifier.height(18.dp))
            Keypad { key ->
                if (key == "⌫") {
                    if (input.isNotEmpty()) input = input.dropLast(1)
                    error = null
                } else if (input.length < expectedPassword.length) {
                    val next = input + key
                    input = next
                    error = null
                    submitAfterInput(next)
                }
            }
        }
    }
}

@Composable
private fun Keypad(onPress: (String) -> Unit) {
    val keys = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", ""))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        keys.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { key ->
                    if (key.isEmpty()) {
                        Spacer(Modifier.size(78.dp))
                    } else {
                        TextButton(
                            onClick = { onPress(key) },
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, GlassBorder, CircleShape)
                        ) {
                            Text(key, fontSize = 24.sp, color = GlassText, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassField(value: String, onValue: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GlassText,
            unfocusedTextColor = GlassText,
            focusedLabelColor = GlassAccent,
            unfocusedLabelColor = GlassTextMuted,
            focusedBorderColor = GlassAccent,
            unfocusedBorderColor = GlassBorder,
            cursorColor = GlassAccent,
            focusedContainerColor = Color.White.copy(alpha = 0.06f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
        )
    )
}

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
    var showSystemApps by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var toast by remember { mutableStateOf<String?>(null) }
    var enrollRequested by remember { mutableStateOf(false) }
    var pendingFingerprintConfirm by remember { mutableStateOf(false) }
    var hasLoadedApps by remember { mutableStateOf(false) }

    val wallpaperLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            try {
                val file = File(context.filesDir, "lock_wallpaper_${System.currentTimeMillis()}.img")
                val input = context.contentResolver.openInputStream(uri) ?: throw IllegalArgumentException("Cannot read image")
                input.use { inputStream -> FileOutputStream(file).use { output -> inputStream.copyTo(output) } }
                context.filesDir.listFiles()?.forEach { old ->
                    if (old.name.startsWith("lock_wallpaper") && old.absolutePath != file.absolutePath) old.delete()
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
        if (toast != null) { delay(2200); toast = null }
    }

    fun refreshApps(includeSystem: Boolean = showSystemApps, silent: Boolean = false) {
        scope.launch {
            if (!silent && apps.isEmpty()) loading = true
            try {
                val fresh = loadApps(context, includeSystem)
                if (!silent || fresh.map { it.packageName } != apps.map { it.packageName }) {
                    apps = fresh
                }
            } catch (e: Exception) {
                if (!silent) {
                    apps = emptyList()
                    toast = "Could not load apps: ${e.message ?: "unknown error"}"
                }
            } finally {
                if (!silent) loading = false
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
                if (!hasLoadedApps) {
                    hasLoadedApps = true
                    refreshApps(currentShowSystemApps)
                } else {
                    refreshApps(currentShowSystemApps, silent = true)
                }
                refreshSettings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(pendingFingerprintConfirm) {
        if (!pendingFingerprintConfirm) return@LaunchedEffect
        val canBiometric = BiometricManager.from(context).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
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
                    toast = "Fingerprint slot ${fingerprintCount}/${Prefs.MAX_FINGERPRINTS} saved"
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
        SetPinDialog(isChange = pinSet, onDismiss = { showPinDialog = false }, onSave = { newPin ->
            Prefs.setPin(context, newPin); pinSet = true; showPinDialog = false; toast = "App PIN saved"
        })
    }
    if (showVerifyPinDialog) {
        VerifyPinDialog(realPin = Prefs.getPin(context).orEmpty(), onDismiss = { showVerifyPinDialog = false }, onVerified = {
            showVerifyPinDialog = false; enrollRequested = true; openFingerprintSettings(context)
        })
    }
    if (showChangeAppPasswordDialog) {
        ChangeAppPasswordDialog(currentPassword = appPassword, onDismiss = { showChangeAppPasswordDialog = false }, onSave = { newPassword ->
            Prefs.setAppPassword(context, newPassword); appPassword = newPassword; showChangeAppPasswordDialog = false; toast = "App password changed"
        })
    }
    pendingWallpaperUri?.let { uri ->
        WallpaperPreviewDialog(uri = uri, initialScale = wallpaperScale, initialOffsetY = wallpaperOffsetY, lockTitle = lockTitle, lockEmoji = lockEmoji,
            onUse = { scale, offsetY ->
                Prefs.setWallpaperUri(context, uri); Prefs.setWallpaperDimensions(context, scale, offsetY)
                wallpaperUri = uri; wallpaperScale = scale; wallpaperOffsetY = offsetY; pendingWallpaperUri = null
                toast = "Lock wallpaper updated"
            }, onDismiss = { pendingWallpaperUri = null })
    }

    val filtered = remember(apps, query) {
        apps.filter { it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true) }
    }
    val lockedCount = apps.count { it.isLocked }

    Scaffold(containerColor = Color.Transparent) { inner ->
        LiquidBackground(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = inner.calculateTopPadding() + 16.dp,
                    bottom = inner.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassPanel(strong = true, contentPadding = PaddingValues(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(R.drawable.ic_launcher_logo),
                                    contentDescription = "XepLock logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFFD8DBE4))
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("XepLock", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = GlassText)
                                    Text("Liquid protection for your apps", style = MaterialTheme.typography.bodyMedium, color = GlassTextMuted)
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatPill(label = "Locked", value = "$lockedCount", modifier = Modifier.weight(1f))
                                StatPill(label = "Apps", value = "${apps.size}", modifier = Modifier.weight(1f))
                                StatPill(label = "Status", value = if (serviceEnabled && pinSet) "Ready" else "Setup", accent = if (serviceEnabled && pinSet) GlassMint else GlassAccent, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            SectionTitle(icon = { Icon(Icons.Rounded.CheckCircle, null, tint = GlassAccent) }, title = "Protection", subtitle = "Everything XepLock needs to guard your apps")
                            StatusRow("App password", "Set", true) { GlassTextAction(onClick = { showChangeAppPasswordDialog = true }, label = "Change") }
                            StatusRow("App PIN", if (pinSet) "Set" else "Missing", pinSet) { GlassTextAction(onClick = { showPinDialog = true }, label = if (pinSet) "Change" else "Set") }
                            StatusRow("Accessibility", if (serviceEnabled) "Enabled" else "Off", serviceEnabled) {
                                GlassTextAction(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, label = "Open")
                            }
                        }
                    }
                }

                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            SectionTitle(icon = { Icon(Icons.Rounded.Fingerprint, null, tint = GlassAccent) }, title = "Unlock", subtitle = "Fingerprint is tap-only and uses your device biometrics")
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Fingerprint unlock", color = GlassText, fontWeight = FontWeight.Medium)
                                    Text(
                                        if (fingerprintEnabled && fingerprintCount > 0) "On • $fingerprintCount/${Prefs.MAX_FINGERPRINTS} slot(s) saved" else "Add a fingerprint, then enable it",
                                        color = GlassTextMuted, style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Switch(
                                    checked = fingerprintEnabled && fingerprintCount > 0,
                                    enabled = fingerprintCount > 0,
                                    onCheckedChange = { checked -> Prefs.setFingerprintEnabled(context, checked); fingerprintEnabled = checked },
                                    colors = SwitchDefaults.colors(checkedThumbColor = GlassAccent, checkedTrackColor = GlassAccent.copy(alpha = 0.25f))
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassSecondaryButton(onClick = {
                                    if (!pinSet) toast = "Set a PIN first"
                                    else if (fingerprintCount >= Prefs.MAX_FINGERPRINTS) toast = "Maximum of ${Prefs.MAX_FINGERPRINTS} fingerprints reached"
                                    else showVerifyPinDialog = true
                                }, enabled = fingerprintCount < Prefs.MAX_FINGERPRINTS && pinSet) { Text("Add fingerprint") }
                                if (fingerprintCount > 0) GlassTextAction(onClick = { Prefs.clearFingerprints(context); fingerprintCount = 0; fingerprintEnabled = false; toast = "Fingerprint slots cleared" }, label = "Clear")
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("System fingerprints are used for confirmation. XepLock can't store private fingerprint templates on Android.", color = GlassTextMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            SectionTitle(icon = { Icon(Icons.Rounded.Wallpaper, null, tint = GlassAccent) }, title = "Lock screen look", subtitle = "Customize what people see when an app is locked")
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Wallpaper", color = GlassText, fontWeight = FontWeight.Medium)
                                    Text(if (wallpaperUri.isNullOrEmpty()) "Default liquid gradient" else "Zoom ${"%.1f".format(wallpaperScale)}x • shift ${wallpaperOffsetY.toInt()}dp", color = GlassTextMuted, style = MaterialTheme.typography.bodySmall)
                                }
                                GlassSecondaryButton(onClick = { wallpaperLauncher.launch("image/*") }) { Text("Choose") }
                            }
                            if (!wallpaperUri.isNullOrEmpty()) {
                                Row { GlassTextAction(onClick = { pendingWallpaperUri = wallpaperUri }, label = "Adjust"); GlassTextAction(onClick = { Prefs.setWallpaperUri(context, null); wallpaperUri = null; toast = "Wallpaper reset" }, label = "Reset") }
                            }
                            Spacer(Modifier.height(10.dp))
                            GlassFieldSimple(value = lockTitle, onValue = { lockTitle = it }, label = "Lock title")
                            Spacer(Modifier.height(8.dp))
                            GlassFieldSimple(value = lockEmoji, onValue = { if (it.length <= 8) lockEmoji = it }, label = "Lock emoji")
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("$lockEmoji  $lockTitle", color = GlassText, modifier = Modifier.weight(1f))
                                GlassPrimaryButton(onClick = {
                                    Prefs.setLockPageText(context, lockTitle, lockEmoji)
                                    lockTitle = Prefs.getLockTitle(context); lockEmoji = Prefs.getLockEmoji(context)
                                    toast = "Lock text saved"
                                }) { Text("Save") }
                            }
                        }
                    }
                }

                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Apps", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = GlassText)
                                    Text("${filtered.size} shown • $lockedCount locked", color = GlassTextMuted, style = MaterialTheme.typography.bodySmall)
                                }
                                Text("System", color = GlassTextMuted, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.width(8.dp))
                                Switch(checked = showSystemApps, onCheckedChange = { enabled -> showSystemApps = enabled; refreshApps(enabled) }, colors = SwitchDefaults.colors(checkedThumbColor = GlassAccent, checkedTrackColor = GlassAccent.copy(alpha = 0.25f)))
                            }
                            Spacer(Modifier.height(10.dp))
                            GlassFieldSimple(value = query, onValue = { query = it }, label = "Search apps")
                        }
                    }
                }

                if (loading) {
                    item { GlassPanel(modifier = Modifier.fillMaxWidth()) { Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { Text("Loading apps…", color = GlassTextMuted) } } }
                } else if (filtered.isEmpty()) {
                    item { GlassPanel(modifier = Modifier.fillMaxWidth()) { Text("No apps found. Try search or turn on System to show more apps.", color = GlassTextMuted, modifier = Modifier.padding(4.dp)) } }
                } else {
                    items(filtered, key = { it.packageName }) { app ->
                        AppGlassRow(app = app, modifier = Modifier.animateItem(), onToggle = { locked ->
                            if (!pinSet) { showPinDialog = true } else {
                                Prefs.setLocked(context, app.packageName, locked)
                                apps = apps.map { if (it.packageName == app.packageName) it.copy(isLocked = locked) else it }
                            }
                        })
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }

            if (toast != null) {
                GlassPanel(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = inner.calculateBottomPadding() + 16.dp),
                    strong = true,
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) { Text(toast!!, color = GlassText) }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier, accent: Color = GlassAccent) {
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(18.dp))
            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(value, color = accent, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(label, color = GlassTextMuted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SectionTitle(icon: @Composable () -> Unit, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        icon()
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = GlassText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = GlassTextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun StatusRow(label: String, value: String, ok: Boolean, action: @Composable () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = GlassText, style = MaterialTheme.typography.bodyLarge)
            Text(value, color = if (ok) GlassMint else GlassDanger, style = MaterialTheme.typography.bodySmall)
        }
        action()
    }
}

@Composable
private fun GlassFieldSimple(value: String, onValue: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GlassText,
            unfocusedTextColor = GlassText,
            focusedLabelColor = GlassAccent,
            unfocusedLabelColor = GlassTextMuted,
            focusedBorderColor = GlassAccent,
            unfocusedBorderColor = GlassBorder,
            cursorColor = GlassAccent,
            focusedContainerColor = Color.White.copy(alpha = 0.06f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
        )
    )
}

@Composable
private fun AppGlassRow(app: AppEntry, modifier: Modifier = Modifier, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(20.dp))
            .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(app.label, color = GlassText, fontWeight = FontWeight.Medium, maxLines = 1)
        }
        Switch(
            checked = app.isLocked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = GlassAccent, checkedTrackColor = GlassAccent.copy(alpha = 0.25f))
        )
    }
}

@Composable
private fun SetPinDialog(isChange: Boolean, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF16243A),
        title = { Text(if (isChange) "Change app PIN" else "Set app PIN", color = GlassText) },
        text = {
            Column {
                Text("Choose a 4-6 digit PIN. Locked apps unlock automatically when the PIN is correct.", color = GlassTextMuted)
                Spacer(Modifier.height(12.dp))
                GlassFieldSimple(pin, { if (it.length <= 6 && it.all(Char::isDigit)) pin = it }, "PIN")
                Spacer(Modifier.height(8.dp))
                GlassFieldSimple(confirm, { if (it.length <= 6 && it.all(Char::isDigit)) confirm = it }, "Confirm PIN")
                if (error != null) { Spacer(Modifier.height(8.dp)); Text(error!!, color = GlassDanger) }
            }
        },
        confirmButton = { GlassPrimaryButton(onClick = {
            when {
                pin.length < 4 -> error = "PIN must be at least 4 digits"
                pin != confirm -> error = "PINs do not match"
                else -> onSave(pin)
            }
        }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = GlassTextMuted) } }
    )
}

@Composable
private fun VerifyPinDialog(realPin: String, onDismiss: () -> Unit, onVerified: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF16243A),
        title = { Text("Confirm app PIN", color = GlassText) },
        text = {
            Column {
                Text("Enter your PIN before adding a fingerprint.", color = GlassTextMuted)
                Spacer(Modifier.height(12.dp))
                GlassFieldSimple(input, { if (it.length <= 6 && it.all(Char::isDigit)) input = it }, "PIN")
                if (error != null) { Spacer(Modifier.height(8.dp)); Text(error!!, color = GlassDanger) }
            }
        },
        confirmButton = { GlassPrimaryButton(onClick = { if (input == realPin) onVerified() else error = "Wrong PIN" }) { Text("Confirm") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = GlassTextMuted) } }
    )
}

@Composable
private fun ChangeAppPasswordDialog(currentPassword: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var current by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF16243A),
        title = { Text("Change app password", color = GlassText) },
        text = {
            Column {
                Text("Use a 4-8 digit password. This protects XepLock itself.", color = GlassTextMuted)
                Spacer(Modifier.height(12.dp))
                GlassFieldSimple(current, { if (it.length <= 8 && it.all(Char::isDigit)) current = it }, "Current password")
                Spacer(Modifier.height(8.dp))
                GlassFieldSimple(newPassword, { if (it.length <= 8 && it.all(Char::isDigit)) newPassword = it }, "New password")
                Spacer(Modifier.height(8.dp))
                GlassFieldSimple(confirm, { if (it.length <= 8 && it.all(Char::isDigit)) confirm = it }, "Confirm new password")
                if (error != null) { Spacer(Modifier.height(8.dp)); Text(error!!, color = GlassDanger) }
            }
        },
        confirmButton = {
            GlassPrimaryButton(onClick = {
                error = when {
                    current != currentPassword -> "Current password is wrong"
                    newPassword.length < 4 -> "New password must be at least 4 digits"
                    newPassword == Prefs.INVALID_APP_PASSWORD -> "Choose a different password"
                    newPassword != confirm -> "New passwords do not match"
                    else -> { onSave(newPassword); null }
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = GlassTextMuted) } }
    )
}

@Composable
private fun WallpaperPreviewDialog(
    uri: String,
    initialScale: Float,
    initialOffsetY: Float,
    lockTitle: String,
    lockEmoji: String,
    onUse: (Float, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableStateOf(initialScale) }
    var offsetY by remember { mutableStateOf(initialOffsetY) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF16243A),
        title = { Text("Wallpaper preview", color = GlassText) },
        text = {
            Column {
                Box(modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(18.dp))) {
                    WallpaperImage(uri = uri, scale = scale, offsetY = offsetY, modifier = Modifier.fillMaxSize())
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.55f)))))
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                        Text(lockEmoji, fontSize = 28.sp)
                        Text(lockTitle, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Preview", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Zoom: ${"%.1f".format(scale)}x", color = GlassTextMuted)
                Slider(value = scale, onValueChange = { scale = it }, valueRange = 1f..3f, colors = SliderDefaults.colors(thumbColor = GlassAccent, activeTrackColor = GlassAccent))
                Text("Vertical shift: ${offsetY.toInt()} dp", color = GlassTextMuted)
                Slider(value = offsetY, onValueChange = { offsetY = it }, valueRange = -300f..300f, colors = SliderDefaults.colors(thumbColor = GlassAccent, activeTrackColor = GlassAccent))
                GlassTextAction(onClick = { scale = 1f; offsetY = 0f }, label = "Reset dimensions")
            }
        },
        confirmButton = { GlassPrimaryButton(onClick = { onUse(scale, offsetY) }) { Text("Use wallpaper") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = GlassTextMuted) } }
    )
}

private fun openFingerprintSettings(context: Context) {
    val enroll = Intent(Settings.ACTION_BIOMETRIC_ENROLL)
    if (enroll.resolveActivity(context.packageManager) != null) context.startActivity(enroll)
    else context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
}

private suspend fun loadApps(context: Context, includeSystem: Boolean): List<AppEntry> =
    withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val locked = Prefs.getLockedPackages(context)
        val fallbackBitmap = runCatching {
            (context.getDrawable(android.R.drawable.sym_def_app_icon)
                ?: android.graphics.drawable.ColorDrawable(android.graphics.Color.GRAY))
                .toBitmap(96, 96)
                .asImageBitmap()
        }.getOrElse { androidx.compose.ui.graphics.ImageBitmap(1, 1) }

        fun entryOf(packageName: String, label: String, loadIcon: () -> android.graphics.drawable.Drawable): AppEntry? =
            runCatching {
                AppEntry(
                    label = label.ifBlank { packageName },
                    packageName = packageName,
                    icon = runCatching { loadIcon().toBitmap(96, 96).asImageBitmap() }
                        .getOrDefault(fallbackBitmap),
                    isLocked = locked.contains(packageName)
                )
            }.getOrNull()

        fun installedEntry(info: android.content.pm.ApplicationInfo): AppEntry? {
            if (info.packageName == context.packageName) return null
            val label = runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(info.packageName)
            return entryOf(info.packageName, label) { pm.getApplicationIcon(info) }
        }

        val entries = if (includeSystem) {
            runCatching { pm.getInstalledApplications(PackageManager.GET_META_DATA) }
                .getOrDefault(emptyList())
                .mapNotNull { installedEntry(it) }
        } else {
            val launcher = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            val launchable = runCatching { pm.queryIntentActivities(launcher, 0) }.getOrDefault(emptyList())
            if (launchable.isNotEmpty()) {
                launchable.mapNotNull { ri ->
                    val pkg = ri.activityInfo.packageName
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                    entryOf(pkg, label) { ri.loadIcon(pm) }
                }
            } else {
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

private fun isAccessibilityEnabled(context: Context): Boolean {
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
    val byService = enabled.any { it.resolveInfo.serviceInfo.packageName == context.packageName }
    if (byService) return true
    val enabledServices = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
    val expected = "${context.packageName}/${AppLockService::class.java.name}"
    return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
}
