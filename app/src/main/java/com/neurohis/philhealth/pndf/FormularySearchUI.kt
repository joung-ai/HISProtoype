package com.neurohis.philhealth.pndf

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Formulary Search UI
 *
 * Unified drug search that shows:
 * - Hospital formulary items (in-stock first)
 * - PNDF reimbursement status
 * - Stock levels and warnings
 *
 * Used in prescribing workflow.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularySearchDialog(
    formularyService: FormularyService,
    onDrugSelected: (FormularySearchResult) -> Unit,
    onDismiss: () -> Unit,
    pndfOnlyMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<FormularySearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var showPNDFOnly by remember { mutableStateOf(pndfOnlyMode) }
    var stats by remember { mutableStateOf<FormularyStats?>(null) }

    // Load stats on first composition
    LaunchedEffect(Unit) {
        stats = formularyService.getFormularyStats()
    }

    // Debounced search
    LaunchedEffect(searchQuery, showPNDFOnly) {
        if (searchQuery.length >= 2) {
            isSearching = true
            delay(300) // Debounce
            searchResults = if (showPNDFOnly) {
                formularyService.searchPNDFOnly(searchQuery)
            } else {
                formularyService.searchDrugs(searchQuery)
            }
            isSearching = false
        } else {
            searchResults = emptyList()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.fillMaxWidth(0.95f).fillMaxHeight(0.9f)
    ) {
        Card(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Drug Formulary Search",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Stats row
                stats?.let { s ->
                    FormularyStatsRow(s)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search by generic name, brand, or drug code...") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Filter chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !showPNDFOnly,
                        onClick = { showPNDFOnly = false },
                        label = { Text("All Drugs") },
                        leadingIcon = if (!showPNDFOnly) {
                            { Icon(Icons.Default.Check, contentDescription = null, Modifier.size(16.dp)) }
                        } else null
                    )
                    FilterChip(
                        selected = showPNDFOnly,
                        onClick = { showPNDFOnly = true },
                        label = { Text("PNDF Only") },
                        leadingIcon = if (showPNDFOnly) {
                            { Icon(Icons.Default.Check, contentDescription = null, Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Results
                Box(modifier = Modifier.weight(1f)) {
                    when {
                        isSearching -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                        searchQuery.length < 2 -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "Type at least 2 characters to search",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        searchResults.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.Warning,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "No drugs found for \"$searchQuery\"",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        else -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(searchResults) { result ->
                                    FormularyResultCard(
                                        result = result,
                                        onClick = { onDrugSelected(result) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormularyStatsRow(stats: FormularyStats) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(8.dp)
            )
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        StatItem(
            label = "Total",
            value = stats.totalActiveDrugs.toString()
        )
        StatItem(
            label = "PNDF",
            value = stats.pndfDrugs.toString(),
            color = MaterialTheme.colorScheme.primary
        )
        StatItem(
            label = "Low Stock",
            value = stats.lowStockCount.toString(),
            color = Color(0xFFFF9800) // Orange
        )
        StatItem(
            label = "Out of Stock",
            value = stats.outOfStockCount.toString(),
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun FormularyResultCard(
    result: FormularySearchResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stockColor = when (result.stockStatus) {
        StockStatus.IN_STOCK -> Color(0xFF4CAF50) // Green
        StockStatus.LOW_STOCK -> Color(0xFFFF9800) // Orange
        StockStatus.OUT_OF_STOCK -> MaterialTheme.colorScheme.error
        StockStatus.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val borderColor = if (result.isPNDFReimbursable) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (result.isPNDFReimbursable) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (result.stockStatus == StockStatus.OUT_OF_STOCK) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            // Top row: Drug name + badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${result.item.therapeuticCategory} | ${result.item.route}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // PNDF badge
                    if (result.isPNDFReimbursable) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary
                        ) {
                            Text("PNDF", modifier = Modifier.padding(horizontal = 4.dp))
                        }
                    }

                    // Stock badge
                    Badge(
                        containerColor = stockColor
                    ) {
                        Text(
                            when (result.stockStatus) {
                                StockStatus.IN_STOCK -> "In Stock"
                                StockStatus.LOW_STOCK -> "Low Stock"
                                StockStatus.OUT_OF_STOCK -> "Out of Stock"
                                StockStatus.UNKNOWN -> "Stock N/A"
                            },
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Price row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = result.priceDisplay,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (result.item.drugCode.isNotEmpty()) {
                    Text(
                        text = result.item.drugCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Warnings
            if (result.warnings.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                result.warnings.forEach { warning ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = Color(0xFFFF9800)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFF9800)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Inline formulary search field for embedding in prescribing forms
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularySearchField(
    formularyService: FormularyService,
    selectedDrug: HospitalFormularyItem?,
    onDrugSelected: (HospitalFormularyItem) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Drug",
    pndfOnlyMode: Boolean = false
) {
    var showDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        OutlinedTextField(
            value = selectedDrug?.let { "${it.genericName} ${it.strength}" } ?: "",
            onValueChange = { },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            readOnly = true,
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null)
            },
            trailingIcon = {
                if (selectedDrug != null) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            supportingText = selectedDrug?.let { drug ->
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (drug.isPNDFListed) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Text("PNDF", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(
                            "₱${String.format("%.2f", drug.hospitalPrice)}",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            },
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                .also { interactionSource ->
                    LaunchedEffect(interactionSource) {
                        interactionSource.interactions.collect {
                            if (it is androidx.compose.foundation.interaction.PressInteraction.Release) {
                                showDialog = true
                            }
                        }
                    }
                }
        )
    }

    if (showDialog) {
        FormularySearchDialog(
            formularyService = formularyService,
            onDrugSelected = { result ->
                onDrugSelected(result.item)
                showDialog = false
            },
            onDismiss = { showDialog = false },
            pndfOnlyMode = pndfOnlyMode
        )
    }
}
