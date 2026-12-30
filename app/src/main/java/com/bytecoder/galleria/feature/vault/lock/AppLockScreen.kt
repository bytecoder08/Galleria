package com.bytecoder.galleria.feature.vault.lock


import com.bytecoder.galleria.core.ui.util.AppToast
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.data.datasource.local.AppLockPreferencesDataSource
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLockScreen(
    appContainer: AppContainer,
    onBack: () -> Unit,
    allowChange: Boolean = true,
    onSuccess: () -> Unit = onBack,
) {
    val viewModel: AppLockViewModel = viewModel(
        factory = AppLockViewModelFactory(
            appContainer.appLockRepository,
            appContainer.vaultRepository,
        ),
    )

    val context = LocalContext.current
    val fragmentActivity = remember(context) {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is FragmentActivity) return@remember ctx
            ctx = ctx.baseContext
        }
        null
    }

    val hasPinNow = appContainer.hasAppLockPin
    val hasDeviceNow = viewModel.isAuthModeEnabled(AppLockPreferencesDataSource.MODE_DEVICE_SECURITY)
    val hasCustomNow = hasPinNow && viewModel.isAuthModeEnabled(AppLockPreferencesDataSource.MODE_IN_APP_PIN)
    val hasBiometricNow = viewModel.isAuthModeEnabled(AppLockPreferencesDataSource.MODE_BIOMETRIC)
    val hasPrimaryAuthNow = hasDeviceNow || hasCustomNow
    val hasInvalidBiometricOnly = !hasPrimaryAuthNow && hasBiometricNow

    val enabledModes = remember(hasPrimaryAuthNow, hasDeviceNow, hasCustomNow, hasBiometricNow) {
        buildList {
            // Biometric is optional and only active when a primary lock is configured.
            if (hasPrimaryAuthNow && hasBiometricNow) add(AppLockPreferencesDataSource.MODE_BIOMETRIC)
            if (hasDeviceNow) add(AppLockPreferencesDataSource.MODE_DEVICE_SECURITY)
            if (hasCustomNow) add(AppLockPreferencesDataSource.MODE_IN_APP_PIN)
        }
    }

    val defaultMode = remember(enabledModes) {
        when {
            AppLockPreferencesDataSource.MODE_BIOMETRIC in enabledModes -> AppLockPreferencesDataSource.MODE_BIOMETRIC
            AppLockPreferencesDataSource.MODE_DEVICE_SECURITY in enabledModes -> AppLockPreferencesDataSource.MODE_DEVICE_SECURITY
            AppLockPreferencesDataSource.MODE_IN_APP_PIN in enabledModes -> AppLockPreferencesDataSource.MODE_IN_APP_PIN
            else -> ""
        }
    }

    var activeAuthMode by remember { mutableStateOf(defaultMode) }

    var pin by rememberSaveable { mutableStateOf("") }
    var confirmation by rememberSaveable { mutableStateOf("") }
    var isConfirmingStep by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var changingPin by rememberSaveable { mutableStateOf(false) }
    var failedAttempts by remember { mutableIntStateOf(viewModel.getFailedAttempts()) }

    var showSecurityQuestionDialog by remember { mutableStateOf(false) }
    var securityAnswerInput by remember { mutableStateOf("") }
    var securityErrorMsg by remember { mutableStateOf<String?>(null) }
    var showWipeConfirmDialog by remember { mutableStateOf(false) }

    var showRecoveryPromptSheet by rememberSaveable { mutableStateOf(false) }
    var showRecoverySetupDialog by rememberSaveable { mutableStateOf(false) }
    var pendingPin by rememberSaveable { mutableStateOf("") }
    var recoveryQuestionInput by rememberSaveable { mutableStateOf("") }
    var recoveryAnswerInput by rememberSaveable { mutableStateOf("") }

    var cooldownUntilMs by remember { mutableLongStateOf(viewModel.getCooldownUntil()) }
    var currentSystemTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val hasPin = appContainer.hasAppLockPin
    val hasAnyVaultAuth = hasPrimaryAuthNow
    val isNewVaultCreation = remember { !hasPrimaryAuthNow && !hasBiometricNow }
    var choseCustomSetup by rememberSaveable { mutableStateOf(false) }
    var enableDeviceWithCustom by rememberSaveable { mutableStateOf(false) }
    var pendingReconfigDeviceAuth by rememberSaveable { mutableStateOf(false) }
    var showBiometricSetupDialog by rememberSaveable { mutableStateOf(false) }
    var biometricSetupError by rememberSaveable { mutableStateOf<String?>(null) }

    val showSetupChoice = !hasAnyVaultAuth && !changingPin && !choseCustomSetup
    val verifying = hasAnyVaultAuth && !changingPin && !choseCustomSetup
    val isCooldownActive = cooldownUntilMs > currentSystemTimeMs
    val remainingCooldownSeconds = ((cooldownUntilMs - currentSystemTimeMs) / 1000L).coerceAtLeast(0L)

    fun checkBiometricAvailability(): String? {
        val biometricManager = BiometricManager.from(context)
        return when (
            biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK,
            )
        ) {
            BiometricManager.BIOMETRIC_SUCCESS -> null
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                "No fingerprint or biometric credential is enrolled on this device. You can add one in Android Settings and enable it later in Vault Settings."
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                "This device does not support biometric authentication. You can continue using your primary Vault lock."
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                "Biometric hardware is currently unavailable. You can enable it later in Vault Settings."
            else -> "Biometric authentication is unavailable on this device. You can continue using your primary Vault lock."
        }
    }

    fun finishPrimarySetup() {
        if (isNewVaultCreation && !viewModel.isAuthModeEnabled(AppLockPreferencesDataSource.MODE_BIOMETRIC)) {
            biometricSetupError = null
            showBiometricSetupDialog = true
        } else {
            onSuccess()
        }
    }

    fun handleAuthenticated(fromDeviceReconfig: Boolean = false) {
        viewModel.resetFailedAttempts()
        if (fromDeviceReconfig) {
            pendingReconfigDeviceAuth = false
            viewModel.setAuthModeEnabled(AppLockPreferencesDataSource.MODE_DEVICE_SECURITY, true)
            AppToast.show(context, "Device PIN enabled as primary Vault lock.", Toast.LENGTH_SHORT)
            onSuccess()
        } else if (allowChange) {
            changingPin = true
            pin = ""
            confirmation = ""
            isConfirmingStep = false
            message = null
        } else {
            onSuccess()
        }
    }

    val deviceLockLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            handleAuthenticated(fromDeviceReconfig = pendingReconfigDeviceAuth)
        } else {
            pendingReconfigDeviceAuth = false
            message = "Device credential authentication cancelled or failed."
        }
    }

    fun launchBiometricAuth() {
        if (!hasPrimaryAuthNow) {
            message = AppLockPreferencesDataSource.MSG_PRIMARY_AUTH_REQUIRED
            return
        }
        val act = fragmentActivity
        if (act == null) {
            message = "Biometric authentication is unavailable."
            return
        }
        val bioError = checkBiometricAvailability()
        if (bioError != null) {
            message = bioError
            return
        }

        message = null
        val executor = ContextCompat.getMainExecutor(act)
        val biometricPrompt = BiometricPrompt(
            act,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    handleAuthenticated()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_CANCELED
                    ) {
                        message = errString.toString()
                    }
                }

                override fun onAuthenticationFailed() {
                    message = "Biometric verification failed. Try again."
                }
            },
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Vault Biometric Unlock")
            .setSubtitle("Touch sensor or scan face to open Vault")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK,
            )
            .setNegativeButtonText("Cancel")
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    fun launchDeviceLockAuth() {
        val act = fragmentActivity
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguardManager == null || !keyguardManager.isKeyguardSecure) {
            message = "No screen lock PIN, pattern, or password is set on this device."
            return
        }
        message = null
        if (act != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            val biometricManager = BiometricManager.from(context)
            val canUseDeviceCred = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            ) == BiometricManager.BIOMETRIC_SUCCESS
            if (canUseDeviceCred) {
                val prompt = BiometricPrompt(
                    act,
                    ContextCompat.getMainExecutor(act),
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            handleAuthenticated(fromDeviceReconfig = pendingReconfigDeviceAuth)
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            pendingReconfigDeviceAuth = false
                            if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                                errorCode != BiometricPrompt.ERROR_CANCELED
                            ) {
                                message = errString.toString()
                            }
                        }

                        override fun onAuthenticationFailed() {
                            message = "Device credential verification failed. Try again."
                        }
                    },
                )
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Vault Device Security")
                    .setSubtitle("Confirm with your device PIN, pattern, or password")
                    .setAllowedAuthenticators(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                    .build()
                prompt.authenticate(info)
                return
            }
        }
        @Suppress("DEPRECATION")
        val intent = keyguardManager.createConfirmDeviceCredentialIntent(
            "Vault Security",
            "Authenticate with your system PIN, pattern or password",
        )
        if (intent != null) {
            deviceLockLauncher.launch(intent)
        } else {
            message = "Device credential prompt is unavailable."
        }
    }

    LaunchedEffect(isCooldownActive) {
        while (isCooldownActive) {
            currentSystemTimeMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(verifying, activeAuthMode) {
        if (verifying) {
            delay(200L)
            when (activeAuthMode) {
                "Biometric" -> launchBiometricAuth()
                "Device Security" -> launchDeviceLockAuth()
            }
        }
    }

    fun verifyEnteredPin(entered: String) {
        if (isCooldownActive) {
            pin = ""
            message = "Cooldown active. Please wait $remainingCooldownSeconds seconds."
            return
        }

        if (!viewModel.isAuthModeEnabled(AppLockPreferencesDataSource.MODE_IN_APP_PIN)) {
            pin = ""
            message = "Custom PIN authentication is disabled. Use your active Vault lock method."
            return
        }

        if (viewModel.isValid(entered)) {
            failedAttempts = 0
            if (allowChange) {
                changingPin = true
                pin = ""
                confirmation = ""
                isConfirmingStep = false
            } else {
                onSuccess()
            }
        } else {
            val totalFailed = viewModel.recordFailedAttempt()
            failedAttempts = totalFailed
            pin = ""

            if (totalFailed >= 10) {
                message = "10 failed attempts detected. Vault has been wiped for security."
                viewModel.wipeVault()
                changingPin = false
                isConfirmingStep = false
                confirmation = ""
            } else if (totalFailed >= 5) {
                val until = System.currentTimeMillis() + 60_000L
                viewModel.setCooldownUntil(until)
                cooldownUntilMs = until
                message = "5 failed attempts. Cooldown active for 60 seconds."
            } else {
                message = "Incorrect PIN ($totalFailed/5 attempts)"
            }
        }
    }

    fun addDigit(digit: String) {
        if (isCooldownActive) return
        message = null
        if (verifying) {
            if (pin.length < 4) {
                val updated = pin + digit
                pin = updated
                if (updated.length == 4) {
                    verifyEnteredPin(updated)
                }
            }
        } else {
            if (!isConfirmingStep) {
                if (pin.length < 4) {
                    val updated = pin + digit
                    pin = updated
                    if (updated.length == 4) {
                        isConfirmingStep = true
                    }
                }
            } else {
                if (confirmation.length < 4) {
                    val updated = confirmation + digit
                    confirmation = updated
                    if (updated.length == 4) {
                        if (updated == pin) {
                            if (!hasPin || !viewModel.hasSecurityQuestion()) {
                                pendingPin = pin
                                recoveryQuestionInput = viewModel.getSecurityQuestion().orEmpty()
                                recoveryAnswerInput = ""
                                message = null
                                showRecoveryPromptSheet = true
                            } else {
                                viewModel.savePin(pin)
                                onSuccess()
                            }
                        } else {
                            confirmation = ""
                            message = "PINs do not match. Try again."
                        }
                    }
                }
            }
        }
    }

    fun handleBackspace() {
        if (isCooldownActive) return
        message = null
        if (verifying) {
            if (pin.isNotEmpty()) pin = pin.dropLast(1)
        } else {
            if (isConfirmingStep) {
                if (confirmation.isNotEmpty()) {
                    confirmation = confirmation.dropLast(1)
                } else {
                    isConfirmingStep = false
                    pin = ""
                }
            } else {
                if (pin.isNotEmpty()) pin = pin.dropLast(1)
            }
        }
    }

    val activeLength = if (verifying) pin.length else if (isConfirmingStep) confirmation.length else pin.length

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        AppTopBar(title = "Vault", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (verifying && enabledModes.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 20.dp),
                ) {
                    enabledModes.forEach { mode ->
                        val active = activeAuthMode == mode
                        Surface(
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.clickable { activeAuthMode = mode },
                        ) {
                            Text(
                                text = mode,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            if (showSetupChoice) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(bottom = 16.dp),
                ) {
                    Icon(
                        Icons.Default.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(20.dp).size(38.dp),
                    )
                }
                Text(if (hasInvalidBiometricOnly) "Restore Primary Lock" else "Choose Vault Lock", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (hasInvalidBiometricOnly) {
                        "A primary lock (Device PIN or Custom PIN) is required alongside Biometric unlock. Choose one to restore full protection. Your Vault media and existing settings are preserved."
                    } else {
                        "Choose how you want to protect your private Vault."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 24.dp),
                )
                Button(
                    onClick = {
                        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                        if (keyguard != null && keyguard.isKeyguardSecure) {
                            if (hasInvalidBiometricOnly) {
                                pendingReconfigDeviceAuth = true
                                launchDeviceLockAuth()
                            } else {
                                viewModel.setAuthModeEnabled(AppLockPreferencesDataSource.MODE_DEVICE_SECURITY, true)
                                viewModel.setAuthModeEnabled(AppLockPreferencesDataSource.MODE_IN_APP_PIN, false)
                                AppToast.show(context, "Device PIN lock enabled for Vault", Toast.LENGTH_SHORT)
                                finishPrimarySetup()
                            }
                        } else {
                            message = "No screen lock PIN, pattern, or password is set on this device."
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                ) { Text("Device PIN") }
                OutlinedButton(
                    onClick = {
                        enableDeviceWithCustom = false
                        choseCustomSetup = true
                        message = null
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                ) { Text("Custom PIN") }
                OutlinedButton(
                    onClick = {
                        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                        if (keyguard != null && keyguard.isKeyguardSecure) {
                            enableDeviceWithCustom = true
                            choseCustomSetup = true
                            message = null
                        } else {
                            message = "Set a device screen lock first, or choose Custom PIN."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Both (Device PIN & Custom PIN)") }
                message?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            } else if (verifying && activeAuthMode == "Biometric") {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .padding(bottom = 16.dp)
                        .clickable { launchBiometricAuth() },
                ) {
                    Icon(
                        Icons.Default.Fingerprint,
                        contentDescription = "Scan Fingerprint",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(24.dp).size(56.dp),
                    )
                }
                Text("Biometric Authentication", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Touch sensor or scan face to unlock",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Button(
                    onClick = { launchBiometricAuth() },
                    modifier = Modifier.padding(top = 24.dp),
                ) {
                    Text("Unlock with Biometrics")
                }
                message?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            } else if (verifying && activeAuthMode == "Device Security") {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .padding(bottom = 16.dp)
                        .clickable { launchDeviceLockAuth() },
                ) {
                    Icon(
                        Icons.Default.Smartphone,
                        contentDescription = "Device Lock",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(24.dp).size(56.dp),
                    )
                }
                Text("Device Lock Security", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Use system Android PIN, Pattern or Password",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Button(
                    onClick = { launchDeviceLockAuth() },
                    modifier = Modifier.padding(top = 24.dp),
                ) {
                    Text("Unlock with Device Lock")
                }
                message?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(bottom = 16.dp),
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(20.dp).size(38.dp),
                    )
                }

                Text(
                    text = when {
                        verifying -> "Enter Vault PIN"
                        isConfirmingStep -> "Confirm Vault PIN"
                        changingPin -> "Choose a new PIN"
                        else -> "Create Vault PIN"
                    },
                    style = MaterialTheme.typography.titleLarge,
                )

                Text(
                    text = when {
                        isCooldownActive -> "Wait $remainingCooldownSeconds seconds to try again"
                        verifying -> "Unlock your protected private media"
                        isConfirmingStep -> "Re-enter your 4-digit PIN to confirm"
                        else -> "Keep your private photos and videos secure"
                    },
                    color = if (isCooldownActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp, bottom = 24.dp),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 20.dp),
                ) {
                    repeat(4) { index ->
                        val isActive = index < activeLength
                        val dotSize by animateDpAsState(if (isActive) 14.dp else 10.dp, label = "dotSize")
                        Surface(
                            shape = CircleShape,
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.size(dotSize),
                        ) {}
                    }
                }

                message?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }

                PinPad(
                    onDigit = ::addDigit,
                    onBackspace = ::handleBackspace,
                )

                if (verifying) {
                    TextButton(
                        onClick = {
                            if (viewModel.hasSecurityQuestion()) {
                                securityErrorMsg = null
                                securityAnswerInput = ""
                                showSecurityQuestionDialog = true
                            } else {
                                showWipeConfirmDialog = true
                            }
                        },
                        modifier = Modifier.padding(top = 16.dp),
                    ) {
                        Text("Forgot PIN? Reset Vault", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    if (showSecurityQuestionDialog) {
        val questionText = viewModel.getSecurityQuestion() ?: "Custom Security Question"
        AlertDialog(
            onDismissRequest = { showSecurityQuestionDialog = false },
            title = { Text("Security Question") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(questionText, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = securityAnswerInput,
                        onValueChange = { securityAnswerInput = it },
                        label = { Text("Your Answer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    securityErrorMsg?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (viewModel.verifySecurityAnswer(securityAnswerInput)) {
                            showSecurityQuestionDialog = false
                            changingPin = true
                            pin = ""
                            confirmation = ""
                            isConfirmingStep = false
                            message = "Answer verified! Set a new Vault PIN."
                        } else {
                            val attempts = viewModel.recordFailedAttempt()
                            if (attempts >= 10) {
                                showSecurityQuestionDialog = false
                                viewModel.wipeVault()
                                message = "Multiple failed recovery attempts. Vault wiped for security."
                            } else {
                                securityErrorMsg = "Incorrect answer ($attempts/10 attempts)"
                            }
                        }
                    },
                    enabled = securityAnswerInput.isNotBlank(),
                ) {
                    Text("Verify & Reset PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSecurityQuestionDialog = false
                    showWipeConfirmDialog = true
                }) {
                    Text("Forgot Answer? (Wipe Vault)")
                }
            },
        )
    }

    if (showWipeConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showWipeConfirmDialog = false },
            title = { Text("Wipe Vault Data & Reset PIN?") },
            text = { Text("WARNING: Without the correct PIN or security answer, wiping the Vault will permanently delete all encrypted files in your Vault. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.wipeVault()
                    showWipeConfirmDialog = false
                    changingPin = false
                    pin = ""
                    confirmation = ""
                    isConfirmingStep = false
                    message = "Vault has been wiped. Create a new PIN."
                }) {
                    Text("Wipe Vault & Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirmDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    fun completePinSetupLater() {
        showRecoveryPromptSheet = false
        viewModel.savePin(pendingPin)
        if (enableDeviceWithCustom) {
            viewModel.setAuthModeEnabled(AppLockPreferencesDataSource.MODE_DEVICE_SECURITY, true)
        }
        AppToast.show(
            context,
            "You can set a recovery question later in Vault Settings → Security Question & Recovery",
            Toast.LENGTH_LONG,
        )
        finishPrimarySetup()
    }

    if (showRecoveryPromptSheet) {
        AppModalBottomSheet(
            title = "Set Up Recovery Question?",
            onDismissRequest = ::completePinSetupLater,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp).size(24.dp),
                        )
                    }
                    Text(
                        text = "We recommend setting a recovery question and answer now so you can recover your Vault data and reset your PIN if you ever forget it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = ::completePinSetupLater,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Do It Later")
                    }
                    Button(
                        onClick = {
                            showRecoveryPromptSheet = false
                            showRecoverySetupDialog = true
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Set Up Now")
                    }
                }
            }
        }
    }

    if (showRecoverySetupDialog) {
        VaultSecurityQuestionDialog(
            question = recoveryQuestionInput,
            onQuestionChange = { recoveryQuestionInput = it },
            answer = recoveryAnswerInput,
            onAnswerChange = { recoveryAnswerInput = it },
            onSave = {
                viewModel.savePin(pendingPin)
                if (enableDeviceWithCustom) {
                    viewModel.setAuthModeEnabled(AppLockPreferencesDataSource.MODE_DEVICE_SECURITY, true)
                }
                viewModel.setSecurityQuestion(recoveryQuestionInput, recoveryAnswerInput)
                showRecoverySetupDialog = false
                finishPrimarySetup()
            },
            onDismiss = {
                showRecoverySetupDialog = false
                showRecoveryPromptSheet = true
            },
        )
    }

    if (showBiometricSetupDialog) {
        val currentBioError = biometricSetupError
        AlertDialog(
            onDismissRequest = {
                showBiometricSetupDialog = false
                onSuccess()
            },
            title = { Text(if (currentBioError == null) "Enable Biometric Unlock?" else "Biometric Unavailable") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Icon(
                            Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(14.dp).size(32.dp),
                        )
                    }
                    Text(
                        text = currentBioError
                            ?: "Add fingerprint or face unlock as an optional extra way to unlock your Vault alongside your primary lock. You can enable or disable it anytime in Vault Settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                if (currentBioError == null) {
                    Button(
                        onClick = {
                            val availabilityError = checkBiometricAvailability()
                            if (availabilityError == null) {
                                viewModel.setAuthModeEnabled(AppLockPreferencesDataSource.MODE_BIOMETRIC, true)
                                AppToast.show(context, "Biometric unlock enabled for Vault.", Toast.LENGTH_SHORT)
                                showBiometricSetupDialog = false
                                onSuccess()
                            } else {
                                biometricSetupError = availabilityError
                            }
                        },
                    ) {
                        Text("Enable Biometric")
                    }
                } else {
                    Button(
                        onClick = {
                            showBiometricSetupDialog = false
                            onSuccess()
                        },
                    ) {
                        Text("Continue")
                    }
                }
            },
            dismissButton = if (currentBioError == null) {
                {
                    TextButton(
                        onClick = {
                            showBiometricSetupDialog = false
                            onSuccess()
                        },
                    ) {
                        Text("Skip for Now")
                    }
                }
            } else {
                null
            },
        )
    }
}

/**
 * Single unified Vault Security Question & Recovery dialog reused by both initial
 * PIN setup and Vault Settings so both flows share identical design and behavior.
 */
@Composable
internal fun VaultSecurityQuestionDialog(
    question: String,
    onQuestionChange: (String) -> Unit,
    answer: String,
    onAnswerChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val suggestedQuestions = remember {
        listOf(
            "First pet's name?" to "What is the name of your first pet?",
            "City of birth?" to "In which city were you born?",
            "Favorite teacher?" to "What is your favorite teacher's name?",
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Security Question & Answer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Create a recovery question and answer so you can recover your Vault data and reset your PIN if you forget it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    suggestedQuestions.forEach { (label, fullQuestion) ->
                        SuggestionChip(
                            onClick = { onQuestionChange(fullQuestion) },
                            label = { Text(label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = question,
                    onValueChange = onQuestionChange,
                    label = { Text("Recovery Question") },
                    placeholder = { Text("e.g. What is the name of your first pet?") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = onAnswerChange,
                    label = { Text("Recovery Answer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                enabled = question.isNotBlank() && answer.isNotBlank(),
            ) {
                Text("Save & Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun PinPad(onDigit: (String) -> Unit, onBackspace: () -> Unit) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "back"),
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(top = 8.dp),
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                row.forEach { key ->
                    when (key) {
                        "back" -> IconButton(onClick = onBackspace, modifier = Modifier.size(60.dp)) {
                            Icon(Icons.Default.Backspace, contentDescription = "Delete digit", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        "" -> Box(Modifier.size(60.dp))
                        else -> Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(60.dp)
                                .clickable { onDigit(key) },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(key, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}
