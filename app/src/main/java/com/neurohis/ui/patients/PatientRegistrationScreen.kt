package com.neurohis.ui.patients

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.neurohis.ui.theme.ClinicalColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientRegistrationScreen(
    onBack: () -> Unit,
    onPatientSaved: (String) -> Unit,
    viewModel: PatientRegistrationViewModel = hiltViewModel()
) {
    val form by viewModel.form.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    // Navigate on save success
    LaunchedEffect(uiState.savedPatientId) {
        uiState.savedPatientId?.let { onPatientSaved(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New Patient", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = { viewModel.register() },
                        enabled = form.givenName.isNotBlank() && form.familyName.isNotBlank() && !uiState.isSaving,
                        modifier = Modifier.padding(end = 8.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Save, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save")
                        }
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val isPortrait = maxHeight > maxWidth

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Error
                AnimatedVisibility(visible = uiState.errorMessage != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = ClinicalColors.CriticalContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ErrorOutline, null, tint = ClinicalColors.Critical, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(uiState.errorMessage ?: "", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.dismissError() }) { Text("Dismiss") }
                        }
                    }
                }

                // ========== IDENTITY ==========
                SectionCard("Patient Identity") {
                    if (isPortrait) {
                        FormField("First Name *", form.givenName, { viewModel.updateGivenName(it) })
                        Spacer(Modifier.height(12.dp))
                        FormField("Last Name *", form.familyName, { viewModel.updateFamilyName(it) })
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FormField("First Name *", form.givenName, { viewModel.updateGivenName(it) }, Modifier.weight(1f))
                            FormField("Last Name *", form.familyName, { viewModel.updateFamilyName(it) }, Modifier.weight(1f))
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    if (isPortrait) {
                        // Gender selector - full width
                        Column {
                            Text("Gender", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Male", "Female").forEach { g ->
                                    FilterChip(
                                        selected = form.gender == g,
                                        onClick = { viewModel.updateGender(if (form.gender == g) "" else g) },
                                        label = { Text(g) }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Date of birth - full width
                        Column {
                            var dobText by remember(form.birthDate) {
                                mutableStateOf(form.birthDate?.format(DateTimeFormatter.ofPattern("MM/dd/yyyy")) ?: "")
                            }
                            FormField("Date of Birth (MM/DD/YYYY)", dobText, { input ->
                                dobText = input
                                if (input.length == 10) {
                                    try {
                                        val parts = input.split("/")
                                        if (parts.size == 3) {
                                            val date = LocalDate.of(parts[2].toInt(), parts[0].toInt(), parts[1].toInt())
                                            viewModel.updateBirthDate(date)
                                        }
                                    } catch (_: Exception) { }
                                } else if (input.isEmpty()) {
                                    viewModel.updateBirthDate(null)
                                }
                            })
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Gender selector
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Gender", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Male", "Female").forEach { g ->
                                        FilterChip(
                                            selected = form.gender == g,
                                            onClick = { viewModel.updateGender(if (form.gender == g) "" else g) },
                                            label = { Text(g) }
                                        )
                                    }
                                }
                            }

                            // Date of birth
                            Column(modifier = Modifier.weight(1f)) {
                                var dobText by remember(form.birthDate) {
                                    mutableStateOf(form.birthDate?.format(DateTimeFormatter.ofPattern("MM/dd/yyyy")) ?: "")
                                }
                                FormField("Date of Birth (MM/DD/YYYY)", dobText, { input ->
                                    dobText = input
                                    if (input.length == 10) {
                                        try {
                                            val parts = input.split("/")
                                            if (parts.size == 3) {
                                                val date = LocalDate.of(parts[2].toInt(), parts[0].toInt(), parts[1].toInt())
                                                viewModel.updateBirthDate(date)
                                            }
                                        } catch (_: Exception) { }
                                    } else if (input.isEmpty()) {
                                        viewModel.updateBirthDate(null)
                                    }
                                })
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Blood type
                    Column {
                        Text("Blood Type", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        val bloodTypes = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
                        if (isPortrait) {
                            // 2 rows of 4 chips to avoid overflow
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                bloodTypes.take(4).forEach { bt ->
                                    FilterChip(
                                        selected = form.bloodType == bt,
                                        onClick = { viewModel.updateBloodType(if (form.bloodType == bt) null else bt) },
                                        label = { Text(bt, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                bloodTypes.drop(4).forEach { bt ->
                                    FilterChip(
                                        selected = form.bloodType == bt,
                                        onClick = { viewModel.updateBloodType(if (form.bloodType == bt) null else bt) },
                                        label = { Text(bt, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                bloodTypes.forEach { bt ->
                                    FilterChip(
                                        selected = form.bloodType == bt,
                                        onClick = { viewModel.updateBloodType(if (form.bloodType == bt) null else bt) },
                                        label = { Text(bt, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }
                }

                // ========== CONTACT ==========
                SectionCard("Contact Information") {
                    if (isPortrait) {
                        FormField("Phone", form.phone, { viewModel.updatePhone(it) }, keyboardType = KeyboardType.Phone)
                        Spacer(Modifier.height(12.dp))
                        FormField("Email", form.email, { viewModel.updateEmail(it) }, keyboardType = KeyboardType.Email)
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FormField("Phone", form.phone, { viewModel.updatePhone(it) }, Modifier.weight(1f), keyboardType = KeyboardType.Phone)
                            FormField("Email", form.email, { viewModel.updateEmail(it) }, Modifier.weight(1f), keyboardType = KeyboardType.Email)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    FormField("Address", form.addressLine, { viewModel.updateAddressLine(it) })
                    Spacer(Modifier.height(12.dp))
                    if (isPortrait) {
                        FormField("City / Municipality", form.city, { viewModel.updateCity(it) })
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FormField("Province", form.province, { viewModel.updateProvince(it) }, Modifier.weight(1f))
                            FormField("Postal Code", form.postalCode, { viewModel.updatePostalCode(it) }, Modifier.weight(0.6f), keyboardType = KeyboardType.Number)
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FormField("City / Municipality", form.city, { viewModel.updateCity(it) }, Modifier.weight(1f))
                            FormField("Province", form.province, { viewModel.updateProvince(it) }, Modifier.weight(1f))
                            FormField("Postal Code", form.postalCode, { viewModel.updatePostalCode(it) }, Modifier.weight(0.6f), keyboardType = KeyboardType.Number)
                        }
                    }
                }

                // ========== ALLERGIES ==========
                SectionCard("Allergies") {
                    var newAllergy by remember { mutableStateOf("") }

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newAllergy,
                            onValueChange = { newAllergy = it },
                            label = { Text("Add allergy") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = {
                                viewModel.addAllergy(newAllergy)
                                newAllergy = ""
                            },
                            enabled = newAllergy.isNotBlank(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                        }
                    }

                    if (form.allergies.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            form.allergies.forEach { allergy ->
                                InputChip(
                                    selected = false,
                                    onClick = { viewModel.removeAllergy(allergy) },
                                    label = { Text(allergy) },
                                    trailingIcon = {
                                        Icon(Icons.Default.Close, "Remove", Modifier.size(14.dp))
                                    },
                                    colors = InputChipDefaults.inputChipColors(
                                        containerColor = ClinicalColors.CriticalContainer
                                    )
                                )
                            }
                        }
                    }
                }

                // ========== EMERGENCY CONTACT ==========
                SectionCard("Emergency Contact") {
                    if (isPortrait) {
                        FormField("Name", form.emergencyContactName, { viewModel.updateEmergencyName(it) })
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FormField("Phone", form.emergencyContactPhone, { viewModel.updateEmergencyPhone(it) }, Modifier.weight(1f), keyboardType = KeyboardType.Phone)
                            FormField("Relation", form.emergencyContactRelation, { viewModel.updateEmergencyRelation(it) }, Modifier.weight(1f))
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FormField("Name", form.emergencyContactName, { viewModel.updateEmergencyName(it) }, Modifier.weight(1f))
                            FormField("Phone", form.emergencyContactPhone, { viewModel.updateEmergencyPhone(it) }, Modifier.weight(1f), keyboardType = KeyboardType.Phone)
                            FormField("Relation", form.emergencyContactRelation, { viewModel.updateEmergencyRelation(it) }, Modifier.weight(0.8f))
                        }
                    }
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
    )
}
