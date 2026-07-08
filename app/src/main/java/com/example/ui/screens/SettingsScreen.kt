package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DieselColor
import com.example.ui.theme.Gasohol95Color
import com.example.ui.theme.PriceDown
import com.example.ui.viewmodel.OilPriceViewModel
import com.example.util.Trans

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: OilPriceViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notifEnabled by viewModel.notificationsEnabled.collectAsState()
    val darkMode by viewModel.isDarkMode.collectAsState()
    val lang by viewModel.language.collectAsState()
    val interval by viewModel.refreshInterval.collectAsState()
    val threshold by viewModel.priceAlertThreshold.collectAsState()
    val favorites by viewModel.favoriteFuels.collectAsState()

    val fuelTypes = listOf(
        "Gasohol 95", "Gasohol 91", "E20", "E85", "Premium Gasohol",
        "Diesel", "Premium Diesel", "B7", "B10", "NGV",
        "World Pulp (NBSK)", "World Paper (Kraft)"
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = Trans.get("nav_settings", lang),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // General Settings
            item {
                Text(
                    text = Trans.get("settings_title", lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Dark Mode Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DarkMode, contentDescription = "Dark Mode", tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(Trans.get("dark_mode", lang), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                            Switch(
                                checked = darkMode,
                                onCheckedChange = { viewModel.setDarkMode(it) }
                            )
                        }

                        Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                        // Language Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Language, contentDescription = "Language", tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(Trans.get("language", lang), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (lang == "en") MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { viewModel.setLanguage("en") }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("EN", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (lang == "en") Color.White else MaterialTheme.colorScheme.onSurface)
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (lang == "th") MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { viewModel.setLanguage("th") }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("TH", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (lang == "th") Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }

            // Notifications
            item {
                Text(
                    text = Trans.get("enable_notif", lang),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.8f)) {
                                Text(Trans.get("enable_notif", lang), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text(Trans.get("enable_notif_desc", lang), fontSize = 11.sp, color = Color.Gray)
                            }
                            Switch(
                                checked = notifEnabled,
                                onCheckedChange = { viewModel.setNotificationsEnabled(it) },
                                modifier = Modifier.weight(0.5f)
                            )
                        }

                        Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                        // Refresh intervals
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(Trans.get("refresh_interval", lang), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val intervals = listOf("15 min", "30 min", "1 hour")
                                intervals.forEach { item ->
                                    val isSelected = item == interval
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { viewModel.setRefreshInterval(item) }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = item, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }

                        Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                        // Price Alert Threshold
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(Trans.get("price_alert_threshold", lang), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(Trans.get("price_alert_threshold_desc", lang), fontSize = 11.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val thresholds = listOf("0.00", "0.20", "0.30", "0.40", "0.50")
                                thresholds.forEach { item ->
                                    val isSelected = item == threshold
                                    val displayText = if (item == "0.00") {
                                        Trans.get("all_changes", lang)
                                    } else {
                                        "$item THB"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { viewModel.setPriceAlertThreshold(item) }
                                            .padding(vertical = 8.dp)
                                            .testTag("threshold_box_$item"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = displayText,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Favorites Filter selection
            item {
                Text(
                    text = Trans.get("favorite_fuels", lang),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fuelTypes.forEach { fuel ->
                            val isFav = favorites.contains(fuel)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.toggleFavoriteFuel(fuel) }
                                    .padding(vertical = 4.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = Trans.getFuelDisplayName(fuel, lang), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Checkbox(
                                    checked = isFav,
                                    onCheckedChange = { viewModel.toggleFavoriteFuel(fuel) }
                                )
                            }
                        }
                    }
                }
            }

            // Visual Home Widget Simulation
            item {
                Text(
                    text = Trans.get("widget_sim", lang),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = Trans.get("quick_view", lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Widget Preview Canvas
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.EvStation, contentDescription = null, tint = Gasohol95Color, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Gasohol 95", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text("PTT Pro Widget", fontSize = 9.sp, color = Color.Gray)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Text(
                                        text = "35.85 THB/L",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.TrendingDown, contentDescription = null, tint = PriceDown, modifier = Modifier.size(12.dp))
                                        Text("-0.40", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PriceDown)
                                    }
                                }

                                Text(
                                    text = "Updated: Today, 05:00 AM",
                                    fontSize = 8.sp,
                                    color = Color.Gray
                                )
                            }
                        }

                        Button(
                            onClick = {
                                Toast.makeText(context, "Shortcut placed on your home launcher screen!", Toast.LENGTH_LONG).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add shortcut")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Simulate Pin Widget to Home", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}
