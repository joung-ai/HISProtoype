package com.neurohis.philhealth.pndf

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neurohis.ui.theme.ClinicalColors
import kotlinx.coroutines.delay

/**
 * PNDFDrugSearchField: Smart drug search with PNDF prioritization.
 * 
 * Features:
 * - Brand → Generic auto-suggestion
 * - Visual PNDF/Non-PNDF indicators
 * - Essential Drug List highlighting
 */
@Composable
fun PNDFDrugSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onDrugSelected: (DrugSearchResult) -> Unit, // Changed from PNDFDrug?
    searchResults: List<DrugSearchResult>,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    var showDropdown by remember { mutableStateOf(false) }
    
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = { 
                onValueChange(it)
                showDropdown = it.length >= 2
            },
            label = { Text("Search Medication (Brand or Generic)") },
            leadingIcon = { 
                Icon(Icons.Default.Medication, null, tint = MaterialTheme.colorScheme.primary) 
            },
            trailingIcon = {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )
        
        // Search results dropdown
        if (showDropdown && searchResults.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 300.dp)
                ) {
                    items(searchResults) { result ->
                        DrugResultItem(
                            result = result,
                            onClick = {
                                onDrugSelected(result)
                                showDropdown = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrugResultItem(
    result: DrugSearchResult,
    onClick: () -> Unit
) {
    val backgroundColor = when {
        !result.isPNDF -> ClinicalColors.WarningContainer
        result.drug?.isEssentialDrug == true -> ClinicalColors.SuccessContainer
        else -> MaterialTheme.colorScheme.surface
    }

    val iconColor = when {
        !result.isPNDF -> ClinicalColors.Warning
        result.drug?.isEssentialDrug == true -> ClinicalColors.Success
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        onClick = onClick,
        color = backgroundColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Reimbursement Badge Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // PhilHealth Status Badge
                ReimbursementBadge(
                    isPNDF = result.isPNDF,
                    isEssential = result.drug?.isEssentialDrug == true
                )

                // Price indicator (only for PNDF drugs)
                result.drug?.let {
                    PriceBadge(
                        price = it.maxReimbursablePrice,
                        unit = it.unitOfMeasure
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Drug info row
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when {
                        !result.isPNDF -> Icons.Default.Warning
                        result.drug?.isEssentialDrug == true -> Icons.Default.Star
                        result.matchType == MatchType.BRAND_TO_GENERIC -> Icons.Default.SwapHoriz
                        else -> Icons.Default.CheckCircle
                    },
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (result.isPNDF) FontWeight.SemiBold else FontWeight.Normal
                    )

                    result.subtitle?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    result.warning?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = ClinicalColors.Warning,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
}

/**
 * PhilHealth Reimbursement Badge
 * Shows "PhilHealth Reimbursable" (green) or "Out-of-Pocket" (gray/warning)
 */
@Composable
private fun ReimbursementBadge(
    isPNDF: Boolean,
    isEssential: Boolean
) {
    val (badgeColor, textColor, text) = when {
        !isPNDF -> Triple(
            ClinicalColors.Warning.copy(alpha = 0.15f),
            ClinicalColors.Warning,
            "OUT-OF-POCKET"
        )
        isEssential -> Triple(
            ClinicalColors.Success.copy(alpha = 0.2f),
            ClinicalColors.Success,
            "ESSENTIAL DRUG"
        )
        else -> Triple(
            ClinicalColors.Success.copy(alpha = 0.15f),
            ClinicalColors.Success,
            "PhilHealth Reimbursable"
        )
    }

    Surface(
        color = badgeColor,
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isPNDF) Icons.Default.VerifiedUser else Icons.Default.MoneyOff,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = textColor,
                fontSize = 10.sp
            )
        }
    }
}

/**
 * Price Badge showing max reimbursable price
 */
@Composable
private fun PriceBadge(
    price: Double,
    unit: String
) {
    Surface(
        color = ClinicalColors.Success.copy(alpha = 0.1f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "₱${String.format("%.2f", price)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ClinicalColors.Success
            )
            Text(
                text = "max/$unit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 9.sp
            )
        }
    }
}

/**
 * Non-PNDF Warning Banner: Shown when user selects non-formulary drug.
 */
@Composable
fun NonPNDFWarningBanner(
    drugName: String,
    suggestedAlternative: PNDFDrug?,
    onSwitchToGeneric: () -> Unit,
    onKeepBrand: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = ClinicalColors.WarningContainer
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Warning,
                    null,
                    tint = ClinicalColors.Warning
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Non-PNDF Medication",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ClinicalColors.Warning
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "\"$drugName\" is not in the Philippine National Drug Formulary. " +
                       "Patient will pay out-of-pocket for this medication.",
                style = MaterialTheme.typography.bodySmall
            )
            
            if (suggestedAlternative != null) {
                Spacer(modifier = Modifier.height(12.dp))
                
                OutlinedCard(
                    onClick = onSwitchToGeneric,
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = ClinicalColors.SuccessContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.SwapHoriz,
                            null,
                            tint = ClinicalColors.Success
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Switch to PNDF Generic",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ClinicalColors.Success
                            )
                            Text(
                                text = suggestedAlternative.genericName,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Text(
                            text = "₱${String.format("%.2f", suggestedAlternative.maxReimbursablePrice)}",
                            fontWeight = FontWeight.Bold,
                            color = ClinicalColors.Success
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row {
                OutlinedButton(
                    onClick = onKeepBrand,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Keep Brand")
                }
                
                if (suggestedAlternative != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onSwitchToGeneric,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ClinicalColors.Success
                        )
                    ) {
                        Text("Use Generic")
                    }
                }
            }
        }
    }
}
