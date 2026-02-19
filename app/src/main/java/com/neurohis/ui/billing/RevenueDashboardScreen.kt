package com.neurohis.ui.billing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.neurohis.ui.theme.ClinicalColors

/**
 * Revenue Cycle Management Dashboard
 * 
 * Overview of financial health and billing metrics:
 * - Key performance indicators (KPIs)
 * - Claims status tracking
 * - Revenue trends
 * - Aging accounts receivable
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevenueDashboardScreen(
    modifier: Modifier = Modifier
) {
    var selectedPeriod by remember { mutableStateOf("This Month") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Revenue Cycle Dashboard") },
                actions = {
                    // Period selector
                    FilterChip(
                        selected = true,
                        onClick = { /* Show period picker */ },
                        label = { Text(selectedPeriod) },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) }
                    )
                    IconButton(onClick = { /* Export report */ }) {
                        Icon(Icons.Default.FileDownload, "Export")
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val isPortrait = maxHeight > maxWidth

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // KPI Cards Row
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            KpiCard(
                                title = "Total Revenue",
                                value = "₱2,847,500",
                                change = "+12.5%",
                                isPositive = true,
                                icon = Icons.Default.TrendingUp
                            )
                        }
                        item {
                            KpiCard(
                                title = "Claims Submitted",
                                value = "342",
                                change = "+8.2%",
                                isPositive = true,
                                icon = Icons.Default.Send
                            )
                        }
                        item {
                            KpiCard(
                                title = "Collection Rate",
                                value = "94.2%",
                                change = "+2.1%",
                                isPositive = true,
                                icon = Icons.Default.AccountBalance
                            )
                        }
                        item {
                            KpiCard(
                                title = "Days in A/R",
                                value = "32",
                                change = "-5 days",
                                isPositive = true,
                                icon = Icons.Default.Schedule
                            )
                        }
                        item {
                            KpiCard(
                                title = "Denial Rate",
                                value = "4.8%",
                                change = "-1.2%",
                                isPositive = true,
                                icon = Icons.Default.Cancel
                            )
                        }
                    }
                }

                // Claims Status and Revenue Chart
                if (isPortrait) {
                    // Portrait: stack vertically
                    item { ClaimsStatusCard(modifier = Modifier.fillMaxWidth()) }
                    item { RevenueByPayerCard(modifier = Modifier.fillMaxWidth()) }
                } else {
                    // Landscape: side by side
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ClaimsStatusCard(modifier = Modifier.weight(1f))
                            RevenueByPayerCard(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Aging A/R
                item {
                    AgingARCard(isPortrait = isPortrait)
                }

                // Recent Claims
                item {
                    RecentClaimsCard()
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    change: String,
    isPositive: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        modifier = Modifier.width(180.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isPositive) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                    contentDescription = null,
                    tint = if (isPositive) ClinicalColors.Success else ClinicalColors.Critical,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = change,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPositive) ClinicalColors.Success else ClinicalColors.Critical
                )
                Text(
                    text = " vs last month",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ClaimsStatusCard(modifier: Modifier = Modifier) {
    val claimsData = listOf(
        ClaimStatusData("Paid", 245, Color(0xFF4CAF50)),
        ClaimStatusData("Pending", 67, Color(0xFFFFA726)),
        ClaimStatusData("Denied", 18, Color(0xFFE53935)),
        ClaimStatusData("In Review", 12, Color(0xFF2196F3))
    )
    val total = claimsData.sumOf { it.count }
    
    OutlinedCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Claims Status",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Donut Chart
                Box(
                    modifier = Modifier.size(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DonutChart(data = claimsData)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = total.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Total",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                // Legend
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    claimsData.forEach { data ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .padding(end = 8.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawCircle(color = data.color)
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${data.label}: ${data.count}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DonutChart(data: List<ClaimStatusData>) {
    val total = data.sumOf { it.count }.toFloat()
    
    Canvas(modifier = Modifier.fillMaxSize()) {
        var startAngle = -90f
        val strokeWidth = 24.dp.toPx()
        val radius = (size.minDimension - strokeWidth) / 2
        
        data.forEach { item ->
            val sweepAngle = (item.count / total) * 360f
            drawArc(
                color = item.color,
                startAngle = startAngle,
                sweepAngle = sweepAngle - 2f, // Small gap between segments
                useCenter = false,
                topLeft = Offset(
                    (size.width - radius * 2) / 2,
                    (size.height - radius * 2) / 2
                ),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            startAngle += sweepAngle
        }
    }
}

@Composable
private fun RevenueByPayerCard(modifier: Modifier = Modifier) {
    val payerData = listOf(
        PayerRevenue("PhilHealth", 1250000.0, 0.44f),
        PayerRevenue("Maxicare", 680000.0, 0.24f),
        PayerRevenue("Intellicare", 420000.0, 0.15f),
        PayerRevenue("Self-Pay", 320000.0, 0.11f),
        PayerRevenue("Others", 177500.0, 0.06f)
    )
    
    OutlinedCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Revenue by Payer",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            payerData.forEach { payer ->
                PayerRevenueRow(payer = payer)
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PayerRevenueRow(payer: PayerRevenue) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = payer.name,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "₱${String.format("%,.0f", payer.amount)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = payer.percentage,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun AgingARCard(isPortrait: Boolean = false) {
    val agingData = listOf(
        AgingBucket("0-30 days", 850000.0, Color(0xFF4CAF50)),
        AgingBucket("31-60 days", 320000.0, Color(0xFFFFA726)),
        AgingBucket("61-90 days", 145000.0, Color(0xFFFF7043)),
        AgingBucket("90+ days", 85000.0, Color(0xFFE53935))
    )
    val totalAR = agingData.sumOf { it.amount }

    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Accounts Receivable Aging",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Total: ₱${String.format("%,.0f", totalAR)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isPortrait) {
                // Portrait: 2x2 grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    agingData.take(2).forEach { bucket ->
                        AgingBucketItem(
                            bucket = bucket,
                            totalAR = totalAR,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    agingData.drop(2).forEach { bucket ->
                        AgingBucketItem(
                            bucket = bucket,
                            totalAR = totalAR,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                // Landscape: 4 in a row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    agingData.forEach { bucket ->
                        AgingBucketItem(
                            bucket = bucket,
                            totalAR = totalAR,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AgingBucketItem(
    bucket: AgingBucket,
    totalAR: Double,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = bucket.color.copy(alpha = 0.1f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = bucket.label,
                style = MaterialTheme.typography.labelSmall,
                color = bucket.color
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "₱${String.format("%,.0f", bucket.amount)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = bucket.color
            )
            Text(
                text = "${((bucket.amount / totalAR) * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecentClaimsCard() {
    val recentClaims = listOf(
        RecentClaim("CLM-2026-0842", "John Doe", "PhilHealth", 45000.0, "Paid"),
        RecentClaim("CLM-2026-0841", "Jane Smith", "Maxicare", 28500.0, "Pending"),
        RecentClaim("CLM-2026-0840", "Bob Wilson", "PhilHealth", 62000.0, "In Review"),
        RecentClaim("CLM-2026-0839", "Alice Brown", "Intellicare", 18750.0, "Denied"),
        RecentClaim("CLM-2026-0838", "Charlie Davis", "Self-Pay", 12500.0, "Paid")
    )
    
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Claims",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { /* View all */ }) {
                    Text("View All")
                    Icon(Icons.Default.ArrowForward, null, modifier = Modifier.size(16.dp))
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            recentClaims.forEach { claim ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = claim.claimId,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${claim.patientName} • ${claim.payer}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "₱${String.format("%,.0f", claim.amount)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        val statusColor = when (claim.status) {
                            "Paid" -> ClinicalColors.Success
                            "Pending" -> ClinicalColors.Warning
                            "Denied" -> ClinicalColors.Critical
                            else -> ClinicalColors.Info
                        }
                        Text(
                            text = claim.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor
                        )
                    }
                }
                if (claim != recentClaims.last()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .padding(vertical = 4.dp)
                            .then(Modifier.fillMaxWidth())
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }
            }
        }
    }
}

// Data classes
data class ClaimStatusData(val label: String, val count: Int, val color: Color)
data class PayerRevenue(val name: String, val amount: Double, val percentage: Float)
data class AgingBucket(val label: String, val amount: Double, val color: Color)
data class RecentClaim(val claimId: String, val patientName: String, val payer: String, val amount: Double, val status: String)
