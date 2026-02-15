package com.neurohis.ui.canvas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Button to Sign and Sync the clinical note.
 * Includes a simulated Biometric Prompt.
 */
@Composable
fun SignAndSyncButton(
    isLocked: Boolean,
    onSignAndSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showBiometricDialog by remember { mutableStateOf(false) }

    Button(
        onClick = { 
            if (!isLocked) {
                showBiometricDialog = true
            }
        },
        enabled = !isLocked,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isLocked) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
            contentColor = if (isLocked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        elevation = if (isLocked) ButtonDefaults.buttonElevation(0.dp) else ButtonDefaults.buttonElevation(4.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isLocked) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Locked")
            } else {
                Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Sign & Sync")
            }
        }
    }

    if (showBiometricDialog) {
        BiometricSimulationDialog(
            onDismiss = { showBiometricDialog = false },
            onSuccess = {
                showBiometricDialog = false
                onSignAndSync()
            }
        )
    }
}

@Composable
private fun BiometricSimulationDialog(
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    var authenticationState by remember { mutableStateOf(BiometricState.Scanning) }

    LaunchedEffect(Unit) {
        // Simulate scanning delay
        delay(1500)
        authenticationState = BiometricState.Success
        delay(500)
        onSuccess()
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Biometric Authentication",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Text(
                    text = "Confirm with fingerprint to sign",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(80.dp)
                        .background(
                            color = when (authenticationState) {
                                BiometricState.Scanning -> MaterialTheme.colorScheme.primaryContainer
                                BiometricState.Success -> Color(0xFFE8F5E9) // Light Green
                                BiometricState.Failed -> Color(0xFFFFEBEE) // Light Red
                            },
                            shape = RoundedCornerShape(40.dp)
                        )
                ) {
                    Icon(
                        imageVector = when (authenticationState) {
                            BiometricState.Scanning -> Icons.Default.Fingerprint
                            BiometricState.Success -> Icons.Default.Check
                            BiometricState.Failed -> Icons.Default.Close
                        },
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = when (authenticationState) {
                            BiometricState.Scanning -> MaterialTheme.colorScheme.primary
                            BiometricState.Success -> Color(0xFF2E7D32) // Green
                            BiometricState.Failed -> Color(0xFFC62828) // Red
                        }
                    )
                }

                Text(
                    text = when (authenticationState) {
                        BiometricState.Scanning -> "Scanning..."
                        BiometricState.Success -> "Authenticated"
                        BiometricState.Failed -> "Not Recognized"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                if (authenticationState == BiometricState.Scanning) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

private enum class BiometricState {
    Scanning, Success, Failed
}
