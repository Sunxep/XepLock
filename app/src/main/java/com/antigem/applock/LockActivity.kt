package com.antigem.applock

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.rememberAsyncImagePainter
import com.antigem.applock.ui.theme.AppLockTheme
import java.util.concurrent.Executor

class LockActivity : FragmentActivity() {

    companion object {
        const val EXTRA_LOCKED_PKG = "locked_pkg"
    }

    private var lockedPkg by mutableStateOf<String?>(null)
    private var biometricError by mutableStateOf<String?>(null)
    private var biometricPrompt: BiometricPrompt? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lockedPkg = intent.getStringExtra(EXTRA_LOCKED_PKG)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goHome()
            }
        })

        setContent {
            AppLockTheme {
                LockScreen(
                    packageName = lockedPkg ?: "App",
                    lockTitle = Prefs.getLockTitle(this),
                    lockEmoji = Prefs.getLockEmoji(this),
                    wallpaperUri = Prefs.getWallpaperUri(this),
                    wallpaperScale = Prefs.getWallpaperScale(this),
                    wallpaperOffsetY = Prefs.getWallpaperOffsetY(this),
                    fingerprintEnabled = canUseFingerprint() && Prefs.isFingerprintEnabled(this) && Prefs.getFingerprintCount(this) > 0,
                    pinLength = Prefs.getPin(this)?.length ?: 4,
                    onUnlock = { pin ->
                        val real = Prefs.getPin(this)
                        if (real != null && pin == real) {
                            unlock()
                            true
                        } else {
                            false
                        }
                    },
                    biometricError = biometricError,
                    onFingerprint = {
                        biometricError = null
                        showBiometricPrompt()
                    },
                    onCancel = { goHome() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        lockedPkg = intent.getStringExtra(EXTRA_LOCKED_PKG)
    }

    private fun canUseFingerprint(): Boolean {
        return BiometricManager.from(this).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS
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
                if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.ERROR_CANCELED
                ) {
                    biometricError = errString.toString()
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                biometricError = "Fingerprint did not match"
            }
        })
        biometricPrompt = prompt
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
    packageName: String,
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
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun submitAfterInput(newInput: String) {
        if (newInput.length == pinLength) {
            if (!onUnlock(newInput)) {
                error = "Wrong PIN"
                input = ""
            }
        }
    }

    Scaffold { inner ->
        Box(modifier = Modifier.fillMaxSize()) {
            WallpaperImage(
                uri = wallpaperUri,
                scale = wallpaperScale,
                offsetY = wallpaperOffsetY,
                modifier = Modifier.fillMaxSize()
            )
            if (!wallpaperUri.isNullOrEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.75f))
                        )
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = lockEmoji, fontSize = 48.sp)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = lockTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = packageName.substringAfterLast('.'),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(pinLength) { i ->
                        val filled = i < input.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else Color.White.copy(alpha = 0.35f)
                                )
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                if (error != null) {
                    Text(error!!, color = Color(0xFFFFB4AB), style = MaterialTheme.typography.bodyMedium)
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
                                    } else if (input.length < pinLength) {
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

                Spacer(Modifier.height(8.dp))
                if (fingerprintEnabled) {
                    OutlinedButton(onClick = onFingerprint) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Unlock with fingerprint")
                    }
                    if (biometricError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            biometricError,
                            color = Color(0xFFFFB4AB),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                TextButton(onClick = onCancel) {
                    Text("Cancel", color = Color.White)
                }
            }
        }
    }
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
