package com.example.authentication

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBgSecondary
import com.example.ui.theme.ZacBlue
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AuthFlowHost(
    authRepository: AuthRepository,
    session: AuthSessionState,
    biometricEnabled: Boolean,
    hasDecoyPin: Boolean
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val byokSecrets by authRepository.byokSecrets.collectAsState()
    val oauthConfigured = byokSecrets.googleWebClientId.trim().isNotBlank() || authRepository.isGoogleOAuthConfigured()

    LaunchedEffect(Unit) {
        if (session.stage == AuthStage.SPLASH) {
            delay(650L)
            authRepository.initializeStage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ZacBgPrimary, ZacBgSecondary, ZacBgPrimary)
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        when (session.stage) {
            AuthStage.SPLASH -> SplashScreen()
            AuthStage.WELCOME -> WelcomeScreen(
                onContinue = { authRepository.goToStage(AuthStage.GOOGLE_LOGIN) },
                onUseAllFeaturesNow = { scope.launch { authRepository.continueWithoutGoogleNow(skipPatternToo = true) } }
            )
            AuthStage.GOOGLE_LOGIN -> GoogleLoginScreen(
                session = session,
                isOAuthConfigured = oauthConfigured,
                savedClientId = byokSecrets.googleWebClientId,
                onGoogleSignIn = {
                    scope.launch { authRepository.signInWithGoogle(context) }
                },
                onUseAllFeaturesNow = {
                    scope.launch { authRepository.continueWithoutGoogleNow(skipPatternToo = true) }
                },
                onSaveByokCredentials = { clientId, clientSecret ->
                    authRepository.saveByokGoogleCredentials(clientId, clientSecret)
                },
                onOfflineProfileSignIn = { email, name ->
                    scope.launch { authRepository.signInOfflinePreviewIdentity(email, name) }
                },
                onBack = { authRepository.goToStage(AuthStage.WELCOME) }
            )
            AuthStage.PATTERN_CREATE -> PatternSetupScreen(
                title = "Create ZacOS Pattern",
                subtitle = "Connect at least 4 nodes. Your pattern is stored as a salted PBKDF2 verifier protected by ZacOS security.",
                session = session,
                onPatternDrawn = { authRepository.submitInitialPattern(it) },
                onBack = null,
                onSkipForNow = if (session.authMode == "LOCAL_QUICK_START") {
                    { authRepository.goToStage(AuthStage.AUTHENTICATED) }
                } else null
            )
            AuthStage.PATTERN_CONFIRM -> PatternSetupScreen(
                title = "Confirm ZacOS Pattern",
                subtitle = "Redraw your pattern to confirm and lock your workspace environment.",
                session = session,
                onPatternDrawn = { nodes -> scope.launch { authRepository.confirmPattern(nodes) } },
                onBack = { authRepository.goToStage(AuthStage.PATTERN_CREATE) },
                onSkipForNow = null
            )
            AuthStage.UNLOCK -> UnlockScreen(
                session = session,
                biometricEnabled = biometricEnabled,
                hasDecoyPin = hasDecoyPin,
                onPatternDrawn = { nodes -> scope.launch { authRepository.unlockWithPattern(nodes) } },
                onBiometricRequest = {
                    triggerBiometricPrompt(
                        context = context,
                        onSuccess = { authRepository.unlockViaBiometricSuccess() }
                    )
                },
                onDecoyUnlock = { pin -> scope.launch { authRepository.verifyDecoyPin(pin) } },
                onForgotPattern = { authRepository.goToStage(AuthStage.RECOVERY) },
                onSwitchAccount = { scope.launch { authRepository.logout() } }
            )
            AuthStage.RECOVERY -> PatternRecoveryScreen(
                session = session,
                onVerifyAccount = { email ->
                    scope.launch { authRepository.recoverPatternWithAccountCheck(email) }
                },
                onBack = { authRepository.goToStage(AuthStage.UNLOCK) }
            )
            AuthStage.AUTHENTICATED -> Unit
        }
    }
}

@Composable
private fun SplashScreen() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(32.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.zacos_logo_icon),
            contentDescription = "ZacOS Emblem",
            modifier = Modifier.size(112.dp)
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = "ZacOS",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Initializing Workspaces & Keystore...",
            style = MaterialTheme.typography.bodyMedium,
            color = ZacTextSecondary
        )
        Spacer(Modifier.height(24.dp))
        CircularProgressIndicator(color = ZacCyan, modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
    }
}

@Composable
private fun WelcomeScreen(
    onContinue: () -> Unit,
    onUseAllFeaturesNow: () -> Unit
) {
    Column(
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.zacos_logo_icon),
            contentDescription = "ZacOS Logo",
            modifier = Modifier.size(96.dp)
        )
        Spacer(Modifier.height(20.dp))
        Text("Welcome to ZacOS", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "Your Android. Your Workspaces. Your Operating Environment.",
            style = MaterialTheme.typography.bodyLarge,
            color = ZacCyan,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))

        val highlights = listOf(
            "Multi-Workspace Desktop" to "Switch between 9 isolated environments with floating windows and split panes.",
            "ZacOS Explorer & AES Vault" to "Dual-pane file manager, ZIP tools, and Android Keystore AES-256-GCM encryption.",
            "Debian Userspace, VM & Firewall" to "ARM64 PRoot workstation, QEMU ISO virtualization, local VpnService firewall, and Capture Studio."
        )
        highlights.forEach { (title, desc) ->
            Surface(
                color = ZacSurface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .border(1.dp, ZacBorder, RoundedCornerShape(16.dp))
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = ZacCyan, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.size(12.dp))
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("welcome_continue_button"),
            colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Continue to Identity Setup", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onUseAllFeaturesNow,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("welcome_skip_google_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Skip Google & Enter ZacOS Now")
        }
    }
}

@Composable
private fun GoogleLoginScreen(
    session: AuthSessionState,
    isOAuthConfigured: Boolean,
    savedClientId: String,
    onGoogleSignIn: () -> Unit,
    onUseAllFeaturesNow: () -> Unit,
    onSaveByokCredentials: (String, String) -> Unit,
    onOfflineProfileSignIn: (String, String) -> Unit,
    onBack: () -> Unit
) {
    var offlineEmail by remember { mutableStateOf("") }
    var offlineName by remember { mutableStateOf("") }
    var byokClientId by remember(savedClientId) { mutableStateOf(savedClientId) }
    var byokClientSecret by remember { mutableStateOf("") }
    var showByokSetup by remember { mutableStateOf(false) }
    var showLocalFallback by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(ZacBlue.copy(alpha = 0.2f))
                .border(1.dp, ZacBlue, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.VerifiedUser, contentDescription = "Identity Verification", tint = ZacCyan, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("Authenticate Account", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Sign in with Google via Android Credential Manager to bind your ZacOS profile and recovery identity.",
            style = MaterialTheme.typography.bodyMedium,
            color = ZacTextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                if (!isOAuthConfigured) {
                    showByokSetup = true
                }
                onGoogleSignIn()
            },
            enabled = !session.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("google_signin_button"),
            colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (session.isLoading) {
                CircularProgressIndicator(color = ZacBgPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("Continue with Google", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onUseAllFeaturesNow,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("skip_google_use_now_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Skip Google & Enter ZacOS Now")
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "You can add your Google Web Client ID & Secret anytime later in Settings.",
            style = MaterialTheme.typography.labelSmall,
            color = ZacTextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(10.dp))
        TextButton(onClick = { showByokSetup = !showByokSetup }) {
            Text(
                if (showByokSetup) "Hide Google OAuth Client Setup" else "Add Google Web Client ID & Secret Now",
                color = ZacCyan
            )
        }

        AnimatedVisibility(visible = showByokSetup) {
            Surface(
                color = ZacSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .border(1.dp, ZacViolet.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "BYOK Google OAuth Setup (Permanent)",
                        style = MaterialTheme.typography.titleSmall,
                        color = ZacCyan
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (isOAuthConfigured) "OAuth credentials are saved permanently in Android Keystore."
                        else "Enter your Google Web Client ID and optional Client Secret, or skip above and add them later in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZacTextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = byokClientId,
                        onValueChange = { byokClientId = it },
                        label = { Text("Google Web Client ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("login_byok_client_id_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = byokClientSecret,
                        onValueChange = { byokClientSecret = it },
                        label = { Text("Google Web Client Secret (Optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("login_byok_client_secret_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onSaveByokCredentials(byokClientId, byokClientSecret) },
                        enabled = byokClientId.isNotBlank() || byokClientSecret.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("login_byok_save_ok_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ZacViolet, contentColor = ZacBgPrimary)
                    ) {
                        Text("OK — Save Permanently")
                    }
                }
            }
        }

        session.statusNote?.let { note ->
            Spacer(Modifier.height(8.dp))
            Text(note, style = MaterialTheme.typography.bodySmall, color = ZacEmerald, textAlign = TextAlign.Center)
        }

        session.errorMessage?.let { msg ->
            Spacer(Modifier.height(12.dp))
            Text(msg, style = MaterialTheme.typography.bodySmall, color = ZacCrimson, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onUseAllFeaturesNow,
                colors = ButtonDefaults.buttonColors(containerColor = ZacEmerald, contentColor = ZacBgPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Skip Google & Enter ZacOS Now")
            }
        }

        Spacer(Modifier.height(16.dp))
        TextButton(onClick = { showLocalFallback = !showLocalFallback }) {
            Text(
                if (showLocalFallback) "Hide Local Offline Profile" else "Configure Offline Workspace Profile + Pattern",
                color = ZacCyan
            )
        }

        AnimatedVisibility(visible = showLocalFallback) {
            Surface(
                color = ZacSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ZacBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Offline Verified Identity", style = MaterialTheme.typography.titleSmall, color = ZacEmerald)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = offlineEmail,
                        onValueChange = { offlineEmail = it },
                        label = { Text("Account Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("offline_email_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = offlineName,
                        onValueChange = { offlineName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("offline_name_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            if (offlineEmail.contains("@")) {
                                onOfflineProfileSignIn(offlineEmail, offlineName)
                            }
                        },
                        enabled = offlineEmail.contains("@") && offlineEmail.length >= 5,
                        modifier = Modifier.fillMaxWidth().testTag("offline_profile_submit")
                    ) {
                        Text("Bind Local Workspace Profile")
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onBack) { Text("Back", color = ZacTextSecondary) }
    }
}

@Composable
private fun PatternSetupScreen(
    title: String,
    subtitle: String,
    session: AuthSessionState,
    onPatternDrawn: (List<Int>) -> Unit,
    onBack: (() -> Unit)?,
    onSkipForNow: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Security, contentDescription = null, tint = ZacCyan, modifier = Modifier.size(38.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary, textAlign = TextAlign.Center)
        session.statusNote?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = ZacEmerald, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(20.dp))
        PatternLockView(
            isError = session.errorMessage != null,
            onPatternComplete = onPatternDrawn
        )
        session.errorMessage?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = ZacCrimson, textAlign = TextAlign.Center)
        }
        if (onBack != null) {
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onBack) { Text("Redraw Initial Pattern", color = ZacCyan) }
        }
        if (onSkipForNow != null) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onSkipForNow) { Text("Return to ZacOS Desktop (Set Pattern Later)", color = ZacTextSecondary) }
        }
    }
}

@Composable
private fun UnlockScreen(
    session: AuthSessionState,
    biometricEnabled: Boolean,
    hasDecoyPin: Boolean,
    onPatternDrawn: (List<Int>) -> Unit,
    onBiometricRequest: () -> Unit,
    onDecoyUnlock: (String) -> Unit,
    onForgotPattern: () -> Unit,
    onSwitchAccount: () -> Unit
) {
    var showDecoyDialog by remember { mutableStateOf(false) }
    var decoyPin by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(ZacSurface)
                .border(1.dp, ZacCyan.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Lock, contentDescription = "ZacOS App Lock", tint = ZacCyan)
        }
        Spacer(Modifier.height(12.dp))
        Text("Unlock ZacOS", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "${session.googleName.ifBlank { "Operator" }} • ${session.googleEmail}",
            style = MaterialTheme.typography.bodySmall,
            color = ZacTextSecondary
        )
        Text(
            text = "App-level environment lock (not Android system lockscreen)",
            style = MaterialTheme.typography.labelSmall,
            color = ZacTextSecondary.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(20.dp))

        PatternLockView(
            isError = session.errorMessage != null,
            enabled = session.lockoutRemainingSec == 0L,
            onPatternComplete = onPatternDrawn
        )

        session.errorMessage?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = ZacCrimson, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (biometricEnabled) {
                OutlinedButton(onClick = onBiometricRequest) {
                    Icon(Icons.Default.Fingerprint, contentDescription = "Biometric Unlock", tint = ZacCyan)
                    Spacer(Modifier.size(6.dp))
                    Text("Biometric")
                }
            }
            if (hasDecoyPin) {
                OutlinedButton(onClick = { showDecoyDialog = !showDecoyDialog }) {
                    Text("Decoy PIN")
                }
            }
        }

        AnimatedVisibility(visible = showDecoyDialog) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OutlinedTextField(
                    value = decoyPin,
                    onValueChange = { decoyPin = it },
                    label = { Text("Enter Decoy PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onDecoyUnlock(decoyPin) }) { Text("Enter Decoy Workspace") }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TextButton(onClick = onForgotPattern) { Text("Recover Pattern", color = ZacCyan) }
            TextButton(onClick = onSwitchAccount) { Text("Switch Account", color = ZacTextSecondary) }
        }
    }
}

@Composable
private fun PatternRecoveryScreen(
    session: AuthSessionState,
    onVerifyAccount: (String) -> Unit,
    onBack: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Pattern Recovery", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "Verify your linked Google/ZacOS account email to reset your unlock pattern.",
            style = MaterialTheme.typography.bodySmall,
            color = ZacTextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Linked Account Email") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        session.errorMessage?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = ZacCrimson)
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onVerifyAccount(email) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary)
        ) {
            Text("Verify & Reset Pattern")
        }
        TextButton(onClick = onBack) { Text("Back to Unlock", color = ZacTextSecondary) }
    }
}

fun triggerBiometricPrompt(
    context: Context,
    onSuccess: () -> Unit,
    onError: (String) -> Unit = {}
) {
    val activity = context as? FragmentActivity ?: run {
        onError("Activity does not support BiometricPrompt")
        return
    }
    val manager = BiometricManager.from(context)
    val canAuth = manager.canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
    )
    if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
        onError("Biometric hardware not enrolled or unavailable")
        return
    }
    val executor = ContextCompat.getMainExecutor(context)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onError(errString.toString())
            }
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Unlock ZacOS")
        .setSubtitle("Verify biometrics to enter your workspace environment")
        .setNegativeButtonText("Use Pattern")
        .build()
    prompt.authenticate(info)
}
