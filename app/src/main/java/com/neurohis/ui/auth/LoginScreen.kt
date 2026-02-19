package com.neurohis.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neurohis.security.ClinicalRole
import com.neurohis.ui.theme.*

/**
 * Login Screen
 *
 * Responsive layout:
 * - Landscape: Side-by-side branding + login card (original tablet layout)
 * - Portrait: Stacked branding above login card (scrollable, compact)
 */
@Composable
fun LoginScreen(
    onLogin: (username: String, password: String) -> Unit,
    onBiometricLogin: () -> Unit,
    isBiometricAvailable: Boolean,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onDemoLogin: ((ClinicalRole) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    // Animated Background
    val infiniteTransition = rememberInfiniteTransition(label = "background_anim")
    val gradientOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gradient_offset"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        GradientPrimaryStart,
                        GradientPrimaryEnd,
                        Color(0xFF000000)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(gradientOffset, gradientOffset)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Detect orientation via constraints
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val isPortrait = maxHeight > maxWidth

            if (isPortrait) {
                // ===== PORTRAIT: Stacked vertical layout, scrollable =====
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Compact Branding
                    BrandingHeader(isCompact = true)

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "AI-Native Hospital Operations",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Intelligent clinical documentation and patient care",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.6f)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FeatureChip(Icons.Default.OfflineBolt, "Offline")
                        FeatureChip(Icons.Default.Psychology, "AI")
                        FeatureChip(Icons.Default.Security, "Secure")
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Login Card - reduced padding for portrait
                    LoginCardContent(
                        username = username,
                        onUsernameChange = { username = it },
                        password = password,
                        onPasswordChange = { password = it },
                        passwordVisible = passwordVisible,
                        onPasswordToggle = { passwordVisible = !passwordVisible },
                        onLogin = onLogin,
                        onBiometricLogin = onBiometricLogin,
                        isBiometricAvailable = isBiometricAvailable,
                        isLoading = isLoading,
                        errorMessage = errorMessage,
                        onDemoLogin = onDemoLogin,
                        focusManager = focusManager,
                        cardPadding = 24.dp
                    )

                    Spacer(modifier = Modifier.height(48.dp))
                }
            } else {
                // ===== LANDSCAPE: Side-by-side (original layout) =====
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .fillMaxHeight(0.75f),
                    horizontalArrangement = Arrangement.spacedBy(64.dp)
                ) {
                    // Left side - Branding & Welcome
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        BrandingHeader(isCompact = false)

                        Spacer(modifier = Modifier.height(48.dp))

                        Text(
                            text = "AI-Native\nHospital Operations",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            lineHeight = 44.sp
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = "Seamlessly integrate documentation, diagnostics, and patient care with intelligent assistance.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth(0.9f)
                        )

                        Spacer(modifier = Modifier.height(48.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FeatureChip(Icons.Default.OfflineBolt, "Offline-First")
                            FeatureChip(Icons.Default.Psychology, "AI-Assisted")
                            FeatureChip(Icons.Default.Security, "HIPAA Secure")
                        }
                    }

                    // Right side - Glass Login Card
                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        LoginCardContent(
                            username = username,
                            onUsernameChange = { username = it },
                            password = password,
                            onPasswordChange = { password = it },
                            passwordVisible = passwordVisible,
                            onPasswordToggle = { passwordVisible = !passwordVisible },
                            onLogin = onLogin,
                            onBiometricLogin = onBiometricLogin,
                            isBiometricAvailable = isBiometricAvailable,
                            isLoading = isLoading,
                            errorMessage = errorMessage,
                            onDemoLogin = onDemoLogin,
                            focusManager = focusManager,
                            cardPadding = 48.dp
                        )
                    }
                }
            }
        }

        // Footer Version
        Text(
            text = "v1.0.0 • Authorized Personnel Only",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.3f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }
}

// ========== SHARED COMPOSABLES ==========

@Composable
private fun BrandingHeader(isCompact: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            modifier = Modifier.size(if (isCompact) 48.dp else 64.dp),
            shape = RoundedCornerShape(if (isCompact) 12.dp else 16.dp),
            color = PrimaryLight.copy(alpha = 0.9f),
            shadowElevation = 8.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.LocalHospital,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (isCompact) 24.dp else 32.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(if (isCompact) 16.dp else 24.dp))

        Column {
            Text(
                text = "NeuroHIS",
                style = if (isCompact) MaterialTheme.typography.headlineMedium
                else MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "CLINICAL OS v2.0",
                style = MaterialTheme.typography.labelLarge,
                color = PrimaryLight,
                letterSpacing = 2.sp
            )
        }
    }
}

/**
 * The glass login card content — shared between portrait and landscape.
 * Only the padding changes between orientations.
 */
@Composable
private fun LoginCardContent(
    username: String,
    onUsernameChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onPasswordToggle: () -> Unit,
    onLogin: (String, String) -> Unit,
    onBiometricLogin: () -> Unit,
    isBiometricAvailable: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onDemoLogin: ((ClinicalRole) -> Unit)?,
    focusManager: androidx.compose.ui.focus.FocusManager,
    cardPadding: androidx.compose.ui.unit.Dp
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .highContrastGlass()
            .padding(cardPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Sign In",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Text(
            text = "Access your clinical workspace",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.6f)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Error Message
        AnimatedVisibility(visible = errorMessage != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(8.dp),
                color = ClinicalColors.Critical.copy(alpha = 0.2f),
                border = androidx.compose.foundation.BorderStroke(1.dp, ClinicalColors.Critical.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = ClinicalColors.Critical,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Inputs
        GlassTextField(
            value = username,
            onValueChange = onUsernameChange,
            label = "Username ID",
            icon = Icons.Default.Person,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )

        Spacer(modifier = Modifier.height(16.dp))

        GlassTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = "Password",
            icon = Icons.Default.Lock,
            isPassword = true,
            passwordVisible = passwordVisible,
            onPasswordToggle = onPasswordToggle,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                if (username.isNotBlank() && password.isNotBlank()) onLogin(username, password)
            })
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Main Action
        Button(
            onClick = { onLogin(username, password) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = username.isNotBlank() && password.isNotBlank() && !isLoading,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryLight,
                contentColor = Color.White,
                disabledContainerColor = PrimaryLight.copy(alpha = 0.5f),
                disabledContentColor = Color.White.copy(alpha = 0.5f)
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 8.dp,
                pressedElevation = 2.dp
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = "Authenticate",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Secondary Action - Biometric
        if (isBiometricAvailable) {
            Spacer(modifier = Modifier.height(24.dp))

            val infinitePulse = rememberInfiniteTransition(label = "pulse")
            val pulseScale by infinitePulse.animateFloat(
                initialValue = 1f,
                targetValue = 1.05f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulse_scale"
            )

            OutlinedButton(
                onClick = onBiometricLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .scale(if (!isLoading) pulseScale else 1f),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Fingerprint, null)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Unlock with Biometrics")
            }
        }

        // Demo Login Section
        if (onDemoLogin != null) {
            Spacer(modifier = Modifier.height(24.dp))

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Text(
                text = "Quick Demo Login",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.5f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onDemoLogin(ClinicalRole.REGISTERED_NURSE) },
                    modifier = Modifier.weight(1f),
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text("Nurse", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onDemoLogin(ClinicalRole.ATTENDING) },
                    modifier = Modifier.weight(1f),
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text("Doctor", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onDemoLogin(ClinicalRole.ADMIN) },
                    modifier = Modifier.weight(1f),
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text("Admin", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onPasswordToggle: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = Color.White.copy(alpha = 0.7f)) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f)
            )
        },
        trailingIcon = if (isPassword && onPasswordToggle != null) {
            {
                IconButton(onClick = onPasswordToggle) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle password",
                        tint = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        } else null,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PrimaryLight,
            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = PrimaryLight,
            focusedContainerColor = Color.White.copy(alpha = 0.05f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
        ),
        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
private fun FeatureChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.1f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}
