package com.antigem.applock

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.antigem.applock.ui.GlassPanel
import com.antigem.applock.ui.GlassSecondaryButton
import com.antigem.applock.ui.LiquidBackground
import com.antigem.applock.ui.theme.AppLockTheme
import com.antigem.applock.ui.theme.GlassAccent
import com.antigem.applock.ui.theme.GlassBorder
import com.antigem.applock.ui.theme.GlassDanger
import com.antigem.applock.ui.theme.GlassText
import com.antigem.applock.ui.theme.GlassTextMuted
import java.util.concurrent.Executor

class LockActivity : FragmentActivity() {

    companion object {
        const val EXTRA_LOCKED_PKG = "locked_pkg"
    }

    private var lockedPkg by mutableStateOf<String?>(null)
    private var biometricError by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        lockedPkg = intent.getStringExtra(EXTRA_LOCKED_PKG)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { goHome() }
        })

        setContent {
            AppLockTheme {
                val pkg = lockedPkg
                key(pkg) {
                    LockScreen(
                    appName = appLabel(this, pkg),
                    lockTitle = Prefs.getLockTitle(this),
                    lockEmoji = Prefs.getLockEmoji(this),
                    wallpaperUri = Prefs.getWallpaperUri(this),
                    wallpaperScale = Prefs.getWallpaperScale(this),
                    wallpaperOffsetY = Prefs.getWallpaperOffsetY(this),
                    fingerprintEnabled = canUseFingerprint() && Prefs.isFingerprintEnabled(this) && Prefs.getFingerprintCount(this) > 0,
                    pinLength = Prefs.getPin(this)?.length ?: 4,
                    biometricError = biometricError,
                    onUnlock = { pin ->
                        val real = Prefs.getPin(this)
                        if (real != null && pin == real) { unlock(); true } else false
                    },
                    onFingerprint = { biometricError = null; showBiometricPrompt() },
                    onCancel = { goHome() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        lockedPkg = intent.getStringExtra(EXTRA_LOCKED_PKG)
    }

    private fun canUseFingerprint(): Boolean {
        return BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun showBiometricPrompt() {
        val executor: Executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                biometricError = null
                unlock()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode != BiometricPrompt.ERROR_USER_CANCELED && errorCode != BiometricPrompt.ERROR_CANCELED) {
                    biometricError = errString.toString()
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                biometricError = "Fingerprint did not match"
            }
        })
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock XepLock")
                .setSubtitle("Use your fingerprint to open the app")
                .setNegativeButtonText("Use PIN")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build()
        )
    }

    private fun unlock() {
        lockedPkg?.let { AppLockService.markUnlocked(it) }
        finish()
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(home)
        finish()
    }
}

@Composable
private fun LockScreen(
    appName: String,
    lockTitle: String,
    lockEmoji: String,
    wallpaperUri: String?,
    wallpaperScale: Float,
    wallpaperOffsetY: Float,
    fingerprintEnabled: Boolean,
    pinLength: Int,
    biometricError: String?,
    onUnlock: (String) -> Boolean,
    onFingerprint: () -> Unit,
    onCancel: () -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun submitAfterInput(newInput: String) {
        if (newInput.length == pinLength) {
            if (!onUnlock(newInput)) {
                error = "Wrong PIN"
                input = ""
            }
        }
    }

    Scaffold(containerColor = Color.Transparent) { inner ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (wallpaperUri.isNullOrEmpty()) {
                LiquidBackground(modifier = Modifier.fillMaxSize()) {}
            } else {
                WallpaperImage(uri = wallpaperUri, scale = wallpaperScale, offsetY = wallpaperOffsetY, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.20f), Color.Black.copy(alpha = 0.72f)))
                    )
                )
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                GlassPanel(strong = true, shape = RoundedCornerShape(32.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.size(72.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)).border(1.dp, GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                            Text(lockEmoji, fontSize = 34.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(lockTitle, color = GlassText, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Text(appName, color = GlassTextMuted, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(22.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            repeat(pinLength) { i ->
                                val filled = i < input.length
                                Box(
                                    modifier = Modifier.size(14.dp).clip(CircleShape)
                                        .background(if (filled) GlassAccent else Color.White.copy(alpha = 0.18f))
                                        .border(1.dp, if (filled) GlassAccent else GlassBorder, CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        val err = error
                        if (err != null) Text(err, color = GlassDanger, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
                        else Spacer(Modifier.height(20.dp))

                        Spacer(Modifier.height(10.dp))
                        val keys = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", ""))
                        keys.forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                row.forEach { key ->
                                    if (key.isEmpty()) {
                                        Spacer(Modifier.size(74.dp))
                                    } else {
                                        TextButton(
                                            onClick = {
                                                if (key == "⌫") {
                                                    if (input.isNotEmpty()) input = input.dropLast(1)
                                                    error = null
                                                } else if (input.length < pinLength) {
                                                    val next = input + key
                                                    input = next
                                                    error = null
                                                    submitAfterInput(next)
                                                }
                                            },
                                            modifier = Modifier.size(74.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)).border(1.dp, GlassBorder, CircleShape)
                                        ) { Text(key, fontSize = 24.sp, color = GlassText, fontWeight = FontWeight.Medium) }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        if (fingerprintEnabled) {
                            Spacer(Modifier.height(4.dp))
                            GlassSecondaryButton(onClick = onFingerprint) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("Use fingerprint")
                            }
                            if (biometricError != null) {
                                Spacer(Modifier.height(8.dp))
                                Text(biometricError, color = GlassDanger, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                TextButton(onClick = onCancel) { Text("Cancel", color = GlassTextMuted) }
            }
        }
    }
}

private fun appLabel(context: Context, packageName: String?): String {
    if (packageName.isNullOrBlank()) return "App"
    return runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName.substringAfterLast('.'))
}
