package com.neurohis.ui.components

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.neurohis.security.*
import com.neurohis.ui.theme.BedsideAlertColors
import com.neurohis.ui.theme.BedsideDimensions
import com.neurohis.util.HashUtil
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Sign & Sync Button
 *
 * A biometric-authenticated button for signing and syncing clinical records.
 * Supports biometric (fingerprint/face), device credential (PIN), and handwritten signature.
 *
 * Flow:
 * 1. User taps button
 * 2. Biometric prompt appears (or handwritten fallback if unavailable)
 * 3. On success, generates cryptographic signature
 * 4. Document is marked signed and queued for sync
 *
 * PhilHealth CF4 Compliance:
 * - Captures signer identity
 * - Records signature timestamp
 * - Generates verifiable signature hash
 */
@Composable
fun SignAndSyncButton(
    documentId: String,
    documentContent: String,
    onSignComplete: (DocumentSignature) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    biometricService: BiometricSignatureService? = null,
    recordType: String = "Clinical Note",
    signerId: String = "CURRENT_USER",
    signerName: String = "",
    signerRole: String = "PHYSICIAN"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var buttonState by remember { mutableStateOf(SignButtonState.IDLE) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showHandwrittenDialog by remember { mutableStateOf(false) }

    // Check biometric availability
    val biometricCapability = remember {
        biometricService?.getBiometricCapability() ?: BiometricCapability.NO_HARDWARE
    }

    val canUseBiometric = biometricCapability == BiometricCapability.BIOMETRIC_STRONG ||
                          biometricCapability == BiometricCapability.BIOMETRIC_WEAK ||
                          biometricCapability == BiometricCapability.DEVICE_CREDENTIAL_ONLY

    // Calculate document hash for signing
    val documentHash = remember(documentContent) {
        HashUtil.sha256(documentContent)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Main button
        Button(
            onClick = {
                if (!canUseBiometric) {
                    // Fallback to handwritten signature
                    showHandwrittenDialog = true
                    return@Button
                }

                val activity = context as? FragmentActivity
                if (activity == null) {
                    onError("Unable to access authentication")
                    return@Button
                }

                buttonState = SignButtonState.AUTHENTICATING

                scope.launch {
                    val result = biometricService?.signDocument(
                        activity = activity,
                        documentId = documentId,
                        documentHash = documentHash,
                        userId = signerId,
                        userName = signerName,
                        userRole = signerRole,
                        title = "Sign $recordType",
                        subtitle = "Authenticate to sign and queue for sync"
                    )

                    when (result) {
                        is SignatureResult.Success -> {
                            buttonState = SignButtonState.SUCCESS
                            onSignComplete(result.signature)
                        }

                        is SignatureResult.Cancelled -> {
                            buttonState = SignButtonState.IDLE
                            // Offer handwritten fallback
                            showHandwrittenDialog = true
                        }

                        is SignatureResult.Error -> {
                            errorMessage = result.message
                            onError(result.message)
                            buttonState = SignButtonState.ERROR
                        }

                        null -> {
                            errorMessage = "Biometric service unavailable"
                            onError("Biometric service unavailable")
                            buttonState = SignButtonState.ERROR
                        }
                    }
                }
            },
            enabled = enabled && buttonState != SignButtonState.AUTHENTICATING,
            modifier = Modifier
                .heightIn(min = BedsideDimensions.ButtonMinHeight)
                .widthIn(min = 200.dp),
            shape = RoundedCornerShape(BedsideDimensions.CardCornerRadius),
            colors = ButtonDefaults.buttonColors(
                containerColor = when (buttonState) {
                    SignButtonState.SUCCESS -> BedsideAlertColors.Low
                    SignButtonState.ERROR -> BedsideAlertColors.Critical
                    else -> MaterialTheme.colorScheme.primary
                }
            ),
            contentPadding = PaddingValues(
                horizontal = BedsideDimensions.TouchPadding,
                vertical = BedsideDimensions.ContentPadding
            )
        ) {
            when (buttonState) {
                SignButtonState.IDLE -> {
                    Icon(
                        imageVector = if (canUseBiometric) Icons.Default.Fingerprint else Icons.Default.Draw,
                        contentDescription = null,
                        modifier = Modifier.size(BedsideDimensions.IconSizeLarge)
                    )
                    Spacer(Modifier.width(BedsideDimensions.ItemSpacing))
                    Text(
                        text = "Sign & Sync",
                        fontSize = BedsideDimensions.TextSizeLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                SignButtonState.AUTHENTICATING -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(BedsideDimensions.IconSizeMedium),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(BedsideDimensions.ItemSpacing))
                    Text(
                        text = "Authenticating...",
                        fontSize = BedsideDimensions.TextSizeNormal,
                        fontWeight = FontWeight.Bold
                    )
                }

                SignButtonState.SUCCESS -> {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(BedsideDimensions.IconSizeLarge)
                    )
                    Spacer(Modifier.width(BedsideDimensions.ItemSpacing))
                    Text(
                        text = "Signed & Queued",
                        fontSize = BedsideDimensions.TextSizeLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                SignButtonState.ERROR -> {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = null,
                        modifier = Modifier.size(BedsideDimensions.IconSizeLarge)
                    )
                    Spacer(Modifier.width(BedsideDimensions.ItemSpacing))
                    Text(
                        text = "Failed",
                        fontSize = BedsideDimensions.TextSizeLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Error message display
        errorMessage?.let { error ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = error,
                color = BedsideAlertColors.Critical,
                style = MaterialTheme.typography.bodySmall
            )
        }

        // Biometric availability hint
        if (!canUseBiometric) {
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Draw,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Text(
                    text = "Handwritten signature required",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }

        // Reset button after success/error
        if (buttonState == SignButtonState.SUCCESS || buttonState == SignButtonState.ERROR) {
            LaunchedEffect(buttonState) {
                kotlinx.coroutines.delay(3000)
                buttonState = SignButtonState.IDLE
                errorMessage = null
            }
        }
    }

    // Handwritten signature dialog
    if (showHandwrittenDialog) {
        AlertDialog(
            onDismissRequest = { showHandwrittenDialog = false },
            title = { Text("Handwritten Signature") },
            text = {
                SignatureCapture(
                    onSignatureComplete = { bitmap ->
                        showHandwrittenDialog = false
                        buttonState = SignButtonState.SUCCESS

                        // Create signature from handwritten
                        val signature = DocumentSignature(
                            signatureId = UUID.randomUUID().toString(),
                            documentId = documentId,
                            documentHash = documentHash,
                            signatureValue = bitmap.base64.take(64), // Use first 64 chars as signature
                            signatureType = SignatureType.HANDWRITTEN,
                            signedBy = signerId,
                            signerName = signerName,
                            signerRole = signerRole,
                            signedAt = LocalDateTime.now(),
                            deviceId = Build.MODEL,
                            deviceFingerprint = "${Build.MANUFACTURER}_${Build.MODEL}"
                        )

                        onSignComplete(signature)
                    },
                    onCancel = { showHandwrittenDialog = false },
                    signerName = signerName
                )
            },
            confirmButton = {},
            dismissButton = {}
        )
    }
}

/**
 * Button state enum
 */
private enum class SignButtonState {
    IDLE,
    AUTHENTICATING,
    SUCCESS,
    ERROR
}

/**
 * Compact version of Sign & Sync button for toolbar use
 */
@Composable
fun SignAndSyncIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isSigned: Boolean = false
) {
    IconButton(
        onClick = onClick,
        enabled = enabled && !isSigned,
        modifier = modifier
    ) {
        Icon(
            imageVector = if (isSigned) Icons.Default.Check else Icons.Default.Fingerprint,
            contentDescription = if (isSigned) "Signed" else "Sign & Sync",
            tint = if (isSigned) {
                BedsideAlertColors.Low
            } else {
                MaterialTheme.colorScheme.primary
            }
        )
    }
}

/**
 * Signed status badge for displaying signature info
 */
@Composable
fun SignedStatusBadge(
    signerName: String,
    signedAt: LocalDateTime,
    signatureType: SignatureType,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = BedsideAlertColors.Low.copy(alpha = 0.1f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = when (signatureType) {
                    SignatureType.BIOMETRIC -> Icons.Default.Fingerprint
                    SignatureType.DEVICE_CREDENTIAL -> Icons.Default.Lock
                    SignatureType.HANDWRITTEN -> Icons.Default.Draw
                },
                contentDescription = null,
                tint = BedsideAlertColors.Low,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = "Signed by $signerName",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = signedAt.format(DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a")),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}
