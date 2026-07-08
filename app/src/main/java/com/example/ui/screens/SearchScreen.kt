package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FuelPrice
import com.example.ui.viewmodel.OilPriceViewModel
import com.example.util.Trans
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: OilPriceViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchDate by viewModel.searchDate.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val lang by viewModel.language.collectAsState()

    // Aggregate statistics from search results
    val stats = remember(searchResults) {
        val prices = searchResults.map { it.price }
        if (prices.isEmpty()) {
            Triple(0.0, 0.0, 0.0)
        } else {
            Triple(
                prices.maxOrNull() ?: 0.0,
                prices.minOrNull() ?: 0.0,
                prices.average()
            )
        }
    }

    // Month aggregates
    val monthlyAverages = remember(searchResults) {
        searchResults
            .groupBy { item ->
                try {
                    val inputFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val outputFmt = SimpleDateFormat("MMM yyyy", Locale.US)
                    val parsed = inputFmt.parse(item.date)
                    parsed?.let { outputFmt.format(it) } ?: "Unknown"
                } catch (e: Exception) {
                    "Unknown"
                }
            }
            .mapValues { (_, items) -> items.map { it.price }.average() }
            .toList()
            .sortedByDescending { it.first }
            .take(3)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = Trans.get("nav_search", lang),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                },
                actions = {
                    IconButton(onClick = {
                        // Export CSV
                        if (searchResults.isEmpty()) {
                            Toast.makeText(context, "No search records to export", Toast.LENGTH_SHORT).show()
                        } else {
                            val csvHeader = "Date,FuelType,PriceTHB\n"
                            val csvRows = searchResults.joinToString("\n") { "${it.date},${it.fuelType},${it.price}" }
                            val fullCsv = csvHeader + csvRows
                            // Simulate saving / copying
                            Toast.makeText(context, Trans.get("export_success", lang), Toast.LENGTH_LONG).show()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Export CSV",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Search inputs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    placeholder = { Text(Trans.get("search_hint", lang), fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Fuel", modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1.1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                OutlinedTextField(
                    value = searchDate,
                    onValueChange = { viewModel.updateSearchDate(it) },
                    placeholder = { Text(Trans.get("search_date_hint", lang), fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Search Date", modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }

            // High-Level Aggregates for filter range
            if (searchResults.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Filtered Statistics:",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${searchResults.size} records",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Max: ${String.format("%.2f", stats.first)}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Min: ${String.format("%.2f", stats.second)}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Avg: ${String.format("%.2f", stats.third)}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        // Display dynamic monthly aggregates in a compact layout
                        if (monthlyAverages.isNotEmpty()) {
                            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                monthlyAverages.forEach { (month, avg) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                                            .padding(6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(text = month, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            Text(text = String.format("%.2f", avg), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Results Ledger Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = if (lang == "th") "วันที่" else "Date", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.1f))
                Text(text = if (lang == "th") "ประเภท" else "Commodity", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.5f))
                Text(text = if (lang == "th") "ราคา (หน่วย)" else "Price (Unit)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.1f), textAlign = TextAlign.End)
            }

            // Results Table Items
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (searchResults.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (lang == "th") "ไม่พบข้อมูลราคาที่ตรงตามเงื่อนไข\nลองค้นหาคำว่า '95', 'ดีเซล' หรือ 'เยื่อกระดาษ'" else "No price records found matching filters.\nTry searching '95', 'Diesel' or 'Pulp'.",
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    items(searchResults.take(150)) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(vertical = 12.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.date,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1.1f)
                            )
                            Text(
                                text = Trans.getFuelDisplayName(item.fuelType, lang),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1.5f)
                            )
                            Text(
                                text = "${String.format("%.2f", item.price)} ${Trans.getFuelUnit(item.fuelType)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1.1f),
                                textAlign = TextAlign.End,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }
}
