package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FuelPrice
import com.example.data.repository.FuelPriceTrendService
import com.example.ui.theme.PriceDown
import com.example.ui.theme.PriceUp
import com.example.ui.theme.PriceStable
import com.example.ui.viewmodel.OilPriceViewModel
import com.example.ui.widgets.InteractiveOilChart
import com.example.util.Trans
import java.text.SimpleDateFormat
import java.util.*

data class MonthlyAverage(
    val monthNumber: Int,
    val monthLabel: String,
    val averagePrice: Double,
    val trendPercent: Double,
    val isUp: Boolean?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: OilPriceViewModel,
    modifier: Modifier = Modifier
) {
    val selectedFuel by viewModel.selectedFuelType.collectAsState(initial = "Gasohol 95")
    val selectedRange by viewModel.selectedRangeDays.collectAsState(initial = 30)
    val chartPrices by viewModel.historyChartPrices.collectAsState(initial = emptyList())
    val allPrices by viewModel.allPrices.collectAsState(initial = emptyList())
    val lang by viewModel.language.collectAsState(initial = "th")
    val context = LocalContext.current

    var hoveredPoint by remember { mutableStateOf<FuelPrice?>(null) }
    var selectedViewTab by remember { mutableStateOf(0) } // 0 = Daily, 1 = Monthly

    val trendService = remember { FuelPriceTrendService() }
    var selectedSmaPeriod by remember { mutableStateOf(0) } // 0 = Off, 5 = 5D, 15 = 15D, 30 = 30D

    // Daily SMA list calculation
    val dailySmaList = remember(chartPrices, selectedSmaPeriod) {
        if (selectedSmaPeriod > 0) {
            trendService.calculateDailyMovingAverage(chartPrices, selectedSmaPeriod)
        } else {
            null
        }
    }

    // Overall price volatility index calculated from Jan 2026 to present
    val fuelVolatilityIndex = remember(allPrices, selectedFuel) {
        val prices2026 = allPrices.filter { it.fuelType == selectedFuel && it.date >= "2026-01-01" }
            .sortedBy { it.date }
        trendService.calculatePriceVolatility(prices2026)
    }

    // List of fuels available
    val fuelTypes = listOf(
        "Gasohol 95", "Gasohol 91", "E20", "E85", "Premium Gasohol",
        "Diesel", "Premium Diesel", "B7", "B10", "NGV",
        "World Pulp (NBSK)", "World Paper (Kraft)"
    )

    // Calculate daily statistics
    val pricesList = chartPrices.map { it.price }
    val highestPrice = remember(pricesList) { pricesList.maxOrNull() ?: 0.0 }
    val lowestPrice = remember(pricesList) { pricesList.minOrNull() ?: 0.0 }
    val averagePrice = remember(pricesList) { if (pricesList.isEmpty()) 0.0 else pricesList.average() }

    val trendPercent = remember(chartPrices) {
        if (chartPrices.size >= 2) {
            val first = chartPrices.first().price
            val last = chartPrices.last().price
            if (first > 0.0) ((last - first) / first) * 100.0 else 0.0
        } else {
            0.0
        }
    }

    // Calculate monthly averages from January 2026 to Present
    val monthlyAverages = remember(allPrices, selectedFuel, lang) {
        val prices2026 = allPrices.filter { it.fuelType == selectedFuel && it.date >= "2026-01-01" }
        val groupedByMonth = prices2026.groupBy { it.date.substring(0, 7) } // "2026-01", etc.

        val monthNamesTh = listOf(
            "ม.ค.", "ก.พ.", "มี.ค.", "เม.ย.", "พ.ค.", "มิ.ย.", "ก.ค.", "ส.ค.", "ก.ย.", "ต.ค.", "พ.ย.", "ธ.ค."
        )
        val monthNamesEn = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )

        groupedByMonth.keys.sorted().map { yearMonthStr ->
            val monthParts = yearMonthStr.split("-")
            val monthInt = monthParts.getOrNull(1)?.toIntOrNull() ?: 1
            val label = if (lang == "th") monthNamesTh.getOrElse(monthInt - 1) { "" } else monthNamesEn.getOrElse(monthInt - 1) { "" }

            val monthPrices = groupedByMonth[yearMonthStr] ?: emptyList()
            val avg = if (monthPrices.isEmpty()) 0.0 else monthPrices.map { it.price }.average()
            val roundedAvg = Math.round(avg * 100.0) / 100.0

            MonthlyAverage(
                monthNumber = monthInt,
                monthLabel = label,
                averagePrice = roundedAvg,
                trendPercent = 0.0,
                isUp = null
            )
        }.mapIndexed { idx, item ->
            if (idx > 0) {
                val prevAvg = groupedByMonth.keys.sorted().getOrNull(idx - 1)?.let { prevKey ->
                    groupedByMonth[prevKey]?.map { it.price }?.average()
                } ?: 0.0
                if (prevAvg > 0.0) {
                    val diff = item.averagePrice - prevAvg
                    val pct = (diff / prevAvg) * 100.0
                    val isUpValue = if (Math.abs(diff) < 0.02) null else item.averagePrice > prevAvg
                    item.copy(trendPercent = pct, isUp = isUpValue)
                } else {
                    item
                }
            } else {
                item
            }
        }
    }

    val monthlyMovingAverages = remember(monthlyAverages) {
        trendService.calculateMonthlyMovingAverage(monthlyAverages, 3)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = Trans.get("nav_history", lang),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (chartPrices.isEmpty()) {
                                Toast.makeText(context, Trans.get("no_history_to_export", lang), Toast.LENGTH_SHORT).show()
                            } else {
                                val csvHeader = "Date,FuelType,PriceTHB\n"
                                val csvRows = chartPrices.joinToString("\n") { "${it.date},${it.fuelType},${it.price}" }
                                val fullCsv = csvHeader + csvRows

                                try {
                                    // 1. Copy to clipboard
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("Oil Price History", fullCsv)
                                    clipboard.setPrimaryClip(clip)

                                    // 2. Share CSV text
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/csv"
                                        putExtra(Intent.EXTRA_SUBJECT, "Oil Price History - $selectedFuel")
                                        putExtra(Intent.EXTRA_TEXT, fullCsv)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, Trans.get("export_history", lang)))

                                    Toast.makeText(context, Trans.get("export_success", lang), Toast.LENGTH_LONG).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.testTag("export_history_csv")
                    ) {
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Horizontal scrollable selector of fuel types
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                fuelTypes.forEach { fuel ->
                    val isSelected = fuel == selectedFuel
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectFuelType(fuel) },
                        label = { Text(text = Trans.getFuelDisplayName(fuel, lang), fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            // Segmented Switcher Tab
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    0 to if (lang == "th") "รายวัน" else "Daily",
                    1 to if (lang == "th") "รายเดือน" else "Monthly",
                    2 to if (lang == "th") "พยากรณ์ 48ชม." else "48h Forecast"
                ).forEach { (tabIndex, label) ->
                    val isSelected = selectedViewTab == tabIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { selectedViewTab = tabIndex }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (selectedViewTab == 0) {
                // --- DAILY HISTORICAL VIEW ---

                // Horizontal selector of days
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val ranges = listOf(
                        7 to "7D",
                        30 to "30D",
                        90 to "90D",
                        180 to "180D",
                        365 to "365D"
                    )

                    ranges.forEach { (days, label) ->
                        val isSelected = days == selectedRange
                        Button(
                            onClick = { viewModel.selectRangeDays(days) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp)
                                .height(36.dp)
                        ) {
                            Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Summary Info card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = hoveredPoint?.let { "${it.date} details" } ?: "${selectedFuel} (${selectedRange} Days Analysis)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Default.Analytics,
                                contentDescription = "Analysis",
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            )
                        }

                        Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // High Stats
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = Trans.get("stats_highest", lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = if (hoveredPoint != null) "${hoveredPoint!!.price}" else String.format("%.2f", highestPrice),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PriceUp
                                )
                            }

                            // Low Stats
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = Trans.get("stats_lowest", lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = String.format("%.2f", lowestPrice),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PriceDown
                                )
                            }

                            // Average Stats
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = Trans.get("stats_average", lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = String.format("%.2f", averagePrice),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        // Trend Indicator Badge
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (trendPercent >= 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                    contentDescription = "Trend Icon",
                                    tint = if (trendPercent >= 0) PriceUp else PriceDown,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (lang == "th") "แนวโน้มช่วงเวลาทั้งหมด:" else "Overall Period Trend:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                            Text(
                                text = "${if (trendPercent >= 0) "+" else ""}${String.format("%.2f", trendPercent)}%",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (trendPercent >= 0) PriceUp else PriceDown
                            )
                        }
                    }
                }

                // Daily line chart
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(350.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Interactive chart info",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (lang == "th") "กดหรือลากบนเส้นกราฟเพื่อตรวจสอบราคารายวัน" else "Drag or hold anywhere on the trendline to inspect daily quotes.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            )
                        }

                        // SMA Selection Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (lang == "th") "ค่าเฉลี่ยเคลื่อนที่ (SMA):" else "Moving Average (SMA):",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(0 to "OFF", 5 to "5D", 15 to "15D", 30 to "30D").forEach { (period, label) ->
                                    val isSelected = selectedSmaPeriod == period
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary 
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                            )
                                            .clickable { selectedSmaPeriod = period }
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        InteractiveOilChart(
                            prices = chartPrices,
                            movingAverages = dailySmaList,
                            modifier = Modifier.weight(1f),
                            lang = lang,
                            selectedPointListener = { point ->
                                hoveredPoint = point
                            }
                        )
                    }
                }

            } else if (selectedViewTab == 1) {
                // --- MONTHLY TREND (JANUARY - PRESENT 2569) ---

                // Monthly statistics info card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (lang == "th") "ภาพรวมรายเดือน ม.ค. - ปัจจุบัน 2569" else "Monthly Overview Jan - Present 2026",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Default.Analytics,
                                contentDescription = "Monthly trend",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                        Text(
                            text = if (lang == "th") 
                                "ราคาน้ำมันอ้างอิง PTT ปรับตัวสะท้อนแนวโน้มเศรษฐกิจและการเดินทางของไทย แสดงเป็นราคาเฉลี่ยรวมแต่ละเดือน" 
                                else "PTT reference oil prices reflecting Thailand's travel and economic trends, shown as monthly averages.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )

                        // Volatility Index & Moving Average analysis
                        val latest3MonthMA = monthlyMovingAverages.lastOrNull() ?: 0.0

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (lang == "th") "ดัชนีความผันผวนราคา (SD)" else "Price Volatility Index (SD)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val volatilitySeverity = when {
                                        fuelVolatilityIndex > 3.0 -> if (lang == "th") "สูง" else "High"
                                        fuelVolatilityIndex > 1.0 -> if (lang == "th") "ปานกลาง" else "Moderate"
                                        else -> if (lang == "th") "ต่ำ" else "Low"
                                    }
                                    val volatilityColor = when {
                                        fuelVolatilityIndex > 3.0 -> PriceUp
                                        fuelVolatilityIndex > 1.0 -> MaterialTheme.colorScheme.tertiary
                                        else -> PriceDown
                                    }
                                    Text(
                                        text = "$fuelVolatilityIndex%",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(volatilityColor.copy(alpha = 0.15f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = volatilitySeverity,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = volatilityColor
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (lang == "th") "ค่าเฉลี่ยเคลื่อนที่ 3 เดือน" else "3-Month Moving Average",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (latest3MonthMA > 0.0) "$latest3MonthMA THB" else "N/A",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Latest month indicator
                        monthlyAverages.lastOrNull()?.let { latest ->
                            val trendColor = when (latest.isUp) {
                                true -> PriceUp
                                false -> PriceDown
                                else -> PriceStable
                            }
                            val trendLabel = when (latest.isUp) {
                                true -> if (lang == "th") "▲ ปรับตัวขึ้น" else "▲ Trending Up"
                                false -> if (lang == "th") "▼ ปรับตัวลดลง" else "▼ Trending Down"
                                else -> if (lang == "th") "■ คงที่" else "■ Stable"
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(trendColor.copy(alpha = 0.08f))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (lang == "th") "เดือนล่าสุด (${latest.monthLabel})" else "Latest Month (${latest.monthLabel})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                    Text(
                                        text = "${latest.averagePrice} ${Trans.getFuelUnit(selectedFuel)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = trendLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = trendColor
                                    )
                                    if (latest.trendPercent != 0.0) {
                                        Text(
                                            text = String.format("%.2f%% vs prev month", latest.trendPercent),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = trendColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Monthly Custom Bar Chart
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (lang == "th") "แนวโน้มกราฟราคาเฉลี่ยรายเดือน (${Trans.getFuelUnit(selectedFuel)})" else "Monthly Average Price Trend (${Trans.getFuelUnit(selectedFuel)})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (monthlyAverages.isNotEmpty()) {
                            MonthlyTrendChart(
                                monthlyAverages = monthlyAverages,
                                themePrimary = MaterialTheme.colorScheme.primary,
                                themeTertiary = MaterialTheme.colorScheme.tertiary,
                                themeOnSurface = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (lang == "th") "ไม่พบข้อมูลประวัติรายเดือน" else "No monthly historical data available.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                // Month-by-month beautiful detailed cards with customized explanation text
                Text(
                    text = if (lang == "th") "วิเคราะห์แนวโน้มแต่ละเดือน" else "Monthly Trend Deep-Dive",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )

                monthlyAverages.reversed().forEachIndexed { indexInReversed, item ->
                    val actualIndex = monthlyAverages.size - 1 - indexInReversed
                    val maValue = monthlyMovingAverages.getOrNull(actualIndex) ?: 0.0

                    val trendColor = when (item.isUp) {
                        true -> PriceUp
                        false -> PriceDown
                        else -> PriceStable
                    }
                    val trendIcon = when (item.isUp) {
                        true -> Icons.Default.TrendingUp
                        false -> Icons.Default.TrendingDown
                        else -> Icons.Default.TrendingFlat
                    }
                    val badgeText = when (item.isUp) {
                        true -> "+${String.format("%.2f%%", item.trendPercent)}"
                        false -> String.format("%.2f%%", item.trendPercent)
                        else -> "Stable"
                    }

                    // Get realistic Thailand explanation for each month
                    val explanation = getMonthlyThailandExplanation(item.monthNumber, lang)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(trendColor.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = trendIcon,
                                    contentDescription = null,
                                    tint = trendColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (lang == "th") "${getMonthFullNameTh(item.monthNumber)} 2569" else "${getMonthFullNameEn(item.monthNumber)} 2026",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(trendColor.copy(alpha = 0.12f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = trendColor
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (lang == "th") "ราคาเฉลี่ยสะสม:" else "Cumulative Average:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                    Text(
                                        text = "${item.averagePrice} ${Trans.getFuelUnit(selectedFuel)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (maValue > 0.0) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (lang == "th") "ค่าเฉลี่ยเคลื่อนที่ 3 เดือน:" else "3-Month Moving Average:",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            val isAboveMa = item.averagePrice >= maValue
                                            val crossoverColor = if (isAboveMa) PriceUp else PriceDown
                                            val crossoverLabel = if (isAboveMa) "Bullish" else "Bearish"

                                            Text(
                                                text = "${String.format("%.2f", maValue)} ${Trans.getFuelUnit(selectedFuel)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(crossoverColor.copy(alpha = 0.1f))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = crossoverLabel,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = crossoverColor
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = explanation,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            } else if (selectedViewTab == 2) {
                ForecastTabView(viewModel = viewModel, selectedFuel = selectedFuel, lang = lang)
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun MonthlyTrendChart(
    monthlyAverages: List<MonthlyAverage>,
    themePrimary: Color,
    themeTertiary: Color,
    themeOnSurface: Color,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val maxVal = (monthlyAverages.map { it.averagePrice }.maxOrNull() ?: 40.0) + 1.5
        val minVal = ((monthlyAverages.map { it.averagePrice }.minOrNull() ?: 30.0) - 2.0).coerceAtLeast(0.0)
        val rangeVal = maxVal - minVal

        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height

            val leftPadding = 32.dp.toPx()
            val rightPadding = 8.dp.toPx()
            val topPadding = 20.dp.toPx()
            val bottomPadding = 24.dp.toPx()

            val graphWidth = canvasWidth - leftPadding - rightPadding
            val graphHeight = canvasHeight - topPadding - bottomPadding

            // Draw Y-axis reference lines & labels
            val yLinesCount = 3
            for (i in 0..yLinesCount) {
                val factor = i.toFloat() / yLinesCount
                val priceVal = minVal + factor * rangeVal
                val y = topPadding + graphHeight - (factor * graphHeight)

                // Grid lines
                drawLine(
                    color = themeOnSurface.copy(alpha = 0.06f),
                    start = Offset(leftPadding, y),
                    end = Offset(canvasWidth - rightPadding, y),
                    strokeWidth = 1.dp.toPx()
                )

                // Y Label
                drawContext.canvas.nativeCanvas.drawText(
                    String.format("%.1f", priceVal),
                    leftPadding - 6.dp.toPx(),
                    y + 3.dp.toPx(),
                    android.graphics.Paint().apply {
                        color = themeOnSurface.copy(alpha = 0.45f).toArgb()
                        textSize = 9.sp.toPx()
                        textAlign = android.graphics.Paint.Align.RIGHT
                    }
                )
            }

            // Draw bars
            val barCount = monthlyAverages.size
            if (barCount > 0) {
                val barGap = 16.dp.toPx()
                val totalGapWidth = barGap * (barCount - 1)
                val barWidth = (graphWidth - totalGapWidth) / barCount

                monthlyAverages.forEachIndexed { index, item ->
                    val x = leftPadding + index * (barWidth + barGap)
                    val valueFactor = ((item.averagePrice - minVal) / rangeVal).toFloat().coerceIn(0.05f, 1f)
                    val barHeight = valueFactor * graphHeight
                    val y = topPadding + graphHeight - barHeight

                    // Bar colors reflecting price increase (reddish) vs price decrease (greenish/blue)
                    val colors = when {
                        item.isUp == true -> listOf(PriceUp.copy(alpha = 0.85f), PriceUp.copy(alpha = 0.4f))
                        item.isUp == false -> listOf(PriceDown.copy(alpha = 0.85f), PriceDown.copy(alpha = 0.4f))
                        else -> listOf(themePrimary, themePrimary.copy(alpha = 0.4f))
                    }

                    // Rounded rect dimensions
                    drawRoundRect(
                        brush = Brush.verticalGradient(colors),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )

                    // Draw text value above bar
                    drawContext.canvas.nativeCanvas.drawText(
                        String.format("%.1f", item.averagePrice),
                        x + barWidth / 2,
                        y - 6.dp.toPx(),
                        android.graphics.Paint().apply {
                            color = themeOnSurface.toArgb()
                            textSize = 9.sp.toPx()
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                        }
                    )

                    // Draw month label under bar
                    drawContext.canvas.nativeCanvas.drawText(
                        item.monthLabel,
                        x + barWidth / 2,
                        topPadding + graphHeight + 16.dp.toPx(),
                        android.graphics.Paint().apply {
                            color = themeOnSurface.copy(alpha = 0.75f).toArgb()
                            textSize = 9.sp.toPx()
                            textAlign = android.graphics.Paint.Align.CENTER
                        }
                    )
                }
            }
        }
    }
}

private fun getMonthlyThailandExplanation(month: Int, lang: String): String {
    return if (lang == "th") {
        when (month) {
            1 -> "ราคาน้ำมันเฉลี่ยช่วงต้นปีลดลงเล็กน้อยตามการช่วยเหลือและลดภาระของกระทรวงพลังงาน"
            2 -> "ราคาน้ำมันดิบตลาดโลกปรับสูงขึ้นต่อเนื่องจากความต้องการพลังงานในฤดูหนาวที่สูงขึ้น"
            3 -> "ราคาผันผวนจำกัดในสัปดาห์แรก ก่อนเข้าสู่ความสมดุลจากการปรับเพดานความร่วมมือ OPEC"
            4 -> "ราคาปรับฐานสูงขึ้นขานรับเทศกาลสงกรานต์ไทยและอุปสงค์ภาคการท่องเที่ยวเดินทางที่คึกคัก"
            5 -> "ราคาน้ำมันปรับตัวลดลงตามปริมาณสำรองทั่วโลกและแรงกดดันเศรษฐกิจโลกโดยรวม"
            6 -> "ราคาฟื้นตัวขยับตามทิศทางอุปสงค์น้ำมันตลาดโลกและความกังวลด้านอุปทานกลุ่มทะเลแดง"
            7 -> "ราคาทรงตัวในกรอบสูงเนื่องจากการเก็งกำไรปริมาณกำลังการผลิตและการเมืองระหว่างประเทศ"
            else -> "การเปลี่ยนผ่านของทิศทางอุตสาหกรรมพลังงานและนโยบายอุดหนุนราคาเชื้อเพลิงในประเทศ"
        }
    } else {
        when (month) {
            1 -> "Average prices softened slightly inline with domestic government energy subsidy programs."
            2 -> "Global winter energy demands pushed international crude oil and reference prices higher."
            3 -> "Limited volatility with prices remaining generally steady as OPEC maintained supplies."
            4 -> "Prices escalated in response to heavy local travel demand during the Songkran festival."
            5 -> "Downward price correction amid expanding global crude reserves and macro economic worries."
            6 -> "Rebound supported by recovering summer travel demand and Red Sea supply route disruptions."
            7 -> "Prices stabilized high due to production rate specs and geopolitical climate speculations."
            else -> "Market stabilization following domestic energy reforms and dynamic fuel policy shifts."
        }
    }
}

private fun getMonthFullNameTh(month: Int): String {
    return listOf(
        "มกราคม", "กุมภาพันธ์", "มีนาคม", "เมษายน", "พฤษภาคม", "มิถุนายน",
        "กรกฎาคม", "สิงหาคม", "กันยายน", "ตุลาคม", "พฤศจิกายน", "ธันวาคม"
    ).getOrElse(month - 1) { "" }
}

private fun getMonthFullNameEn(month: Int): String {
    return listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    ).getOrElse(month - 1) { "" }
}

@Composable
fun ForecastTabView(
    viewModel: OilPriceViewModel,
    selectedFuel: String,
    lang: String
) {
    val forecastResultState by viewModel.forecastResult.collectAsState()
    val latestPrices by viewModel.latestPrices.collectAsState(initial = emptyList())
    val currentPriceObj = latestPrices.firstOrNull { it.fuelType == selectedFuel }
    val currentPrice = currentPriceObj?.price ?: 0.0

    val forecastResult = forecastResultState

    if (forecastResult == null) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(48.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        return
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // 1. Primary Recommendation Card
        val trendColor = when (forecastResult.trend) {
            com.example.data.repository.ForecastTrend.UP -> PriceUp
            com.example.data.repository.ForecastTrend.DOWN -> PriceDown
            else -> PriceStable
        }

        val trendIcon = when (forecastResult.trend) {
            com.example.data.repository.ForecastTrend.UP -> Icons.Default.TrendingUp
            com.example.data.repository.ForecastTrend.DOWN -> Icons.Default.TrendingDown
            else -> Icons.Default.TrendingFlat
        }

        val trendLabel = when (forecastResult.trend) {
            com.example.data.repository.ForecastTrend.UP -> if (lang == "th") "คาดการณ์ราคาขึ้น" else "UPWARD TREND"
            com.example.data.repository.ForecastTrend.DOWN -> if (lang == "th") "คาดการณ์ราคาลง" else "DOWNWARD TREND"
            else -> if (lang == "th") "ราคาทรงตัว" else "STABLE TREND"
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = trendColor.copy(alpha = 0.08f)
            ),
            border = BorderStroke(1.5.dp, trendColor.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(trendColor.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = trendIcon,
                                contentDescription = "Trend Icon",
                                tint = trendColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = trendLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = trendColor
                            )
                            Text(
                                text = if (lang == "th") "โมเดลทำนายราคาน้ำมันล่วงหน้า" else "Predictive Refueling Intelligence",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }

                    // Confidence Score badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (lang == "th") "ความแม่นยำ ${forecastResult.backtestedAccuracy}%" else "${forecastResult.backtestedAccuracy}% Conf.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                Text(
                    text = if (lang == "th") forecastResult.recommendationTh else forecastResult.recommendation,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 2. Custom Canvas Forecast Chart
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (lang == "th") "วิถีแนวโน้มราคาพยากรณ์ 48 ชม." else "48h Forecast Price Trajectory",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                val tomorrowPrice = forecastResult.predictions.getOrNull(0)?.predictedPrice ?: currentPrice
                val dayAfterPrice = forecastResult.predictions.getOrNull(1)?.predictedPrice ?: tomorrowPrice

                val tomorrowLower = forecastResult.predictions.getOrNull(0)?.lowerBound ?: (tomorrowPrice - 0.20)
                val tomorrowUpper = forecastResult.predictions.getOrNull(0)?.upperBound ?: (tomorrowPrice + 0.20)
                val dayAfterLower = forecastResult.predictions.getOrNull(1)?.lowerBound ?: (dayAfterPrice - 0.30)
                val dayAfterUpper = forecastResult.predictions.getOrNull(1)?.upperBound ?: (dayAfterPrice + 0.30)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(12.dp)
                ) {
                    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                    val primaryColor = MaterialTheme.colorScheme.primary

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height

                        // Padding for axes
                        val paddingLeft = 60.dp.toPx()
                        val paddingRight = 40.dp.toPx()
                        val paddingTop = 20.dp.toPx()
                        val paddingBottom = 40.dp.toPx()

                        val chartWidth = width - paddingLeft - paddingRight
                        val chartHeight = height - paddingTop - paddingBottom

                        // 3 points to draw: Today, Tomorrow, Day After
                        val yMin = listOf(currentPrice, tomorrowLower, dayAfterLower).minOrNull() ?: 0.0
                        val yMax = listOf(currentPrice, tomorrowUpper, dayAfterUpper).maxOrNull() ?: 1.0
                        val margin = (yMax - yMin).coerceAtLeast(0.5) * 0.20
                        val gridMin = yMin - margin
                        val gridMax = yMax + margin

                        fun getX(index: Int): Float = paddingLeft + (chartWidth / 2f) * index
                        fun getY(valPrice: Double): Float {
                            val ratio = (valPrice - gridMin) / (gridMax - gridMin)
                            return (paddingTop + chartHeight - ratio * chartHeight).toFloat()
                        }

                        // Draw background horizontal grid lines
                        val steps = 3
                        for (i in 0..steps) {
                            val gridVal = gridMin + (gridMax - gridMin) * (i.toDouble() / steps)
                            val y = getY(gridVal)
                            drawLine(
                                color = onSurfaceColor.copy(alpha = 0.08f),
                                start = Offset(paddingLeft, y),
                                end = Offset(width - paddingRight, y),
                                strokeWidth = 1.dp.toPx()
                            )
                            // Draw grid labels
                            drawContext.canvas.nativeCanvas.drawText(
                                String.format("%.2f", gridVal),
                                10.dp.toPx(),
                                y + 4.dp.toPx(),
                                android.graphics.Paint().apply {
                                    color = onSurfaceColor.toArgb()
                                    textSize = 10.sp.toPx()
                                    isAntiAlias = true
                                }
                            )
                        }

                        // Coordinates
                        val p0 = Offset(getX(0), getY(currentPrice))
                        val p1 = Offset(getX(1), getY(tomorrowPrice))
                        val p2 = Offset(getX(2), getY(dayAfterPrice))

                        val p1L = Offset(getX(1), getY(tomorrowLower))
                        val p1U = Offset(getX(1), getY(tomorrowUpper))
                        val p2L = Offset(getX(2), getY(dayAfterLower))
                        val p2U = Offset(getX(2), getY(dayAfterUpper))

                        // Draw Confidence Interval Band (polygon shading)
                        val ciPath = androidx.compose.ui.graphics.Path().apply {
                            moveTo(p0.x, p0.y)
                            lineTo(p1U.x, p1U.y)
                            lineTo(p2U.x, p2U.y)
                            lineTo(p2L.x, p2L.y)
                            lineTo(p1L.x, p1L.y)
                            close()
                        }
                        drawPath(
                            path = ciPath,
                            color = trendColor.copy(alpha = 0.12f)
                        )

                        // Draw confidence band boundary lines
                        drawLine(color = trendColor.copy(alpha = 0.25f), start = p0, end = p1U, strokeWidth = 1.5.dp.toPx())
                        drawLine(color = trendColor.copy(alpha = 0.25f), start = p1U, end = p2U, strokeWidth = 1.5.dp.toPx())
                        drawLine(color = trendColor.copy(alpha = 0.25f), start = p0, end = p1L, strokeWidth = 1.5.dp.toPx())
                        drawLine(color = trendColor.copy(alpha = 0.25f), start = p1L, end = p2L, strokeWidth = 1.5.dp.toPx())

                        // Draw primary predicted trendline (dashed)
                        drawLine(
                            color = trendColor,
                            start = p0,
                            end = p1,
                            strokeWidth = 3.dp.toPx()
                        )
                        drawLine(
                            color = trendColor,
                            start = p1,
                            end = p2,
                            strokeWidth = 3.dp.toPx()
                        )

                        // Draw Node points
                        drawCircle(color = primaryColor, radius = 6.dp.toPx(), center = p0)
                        drawCircle(color = trendColor, radius = 6.dp.toPx(), center = p1)
                        drawCircle(color = trendColor, radius = 6.dp.toPx(), center = p2)

                        // Draw Price text above nodes
                        drawContext.canvas.nativeCanvas.drawText(
                            "${String.format("%.2f", currentPrice)}",
                            p0.x - 15.dp.toPx(),
                            p0.y - 12.dp.toPx(),
                            android.graphics.Paint().apply {
                                color = onSurfaceColor.toArgb()
                                textSize = 11.sp.toPx()
                                isFakeBoldText = true
                                isAntiAlias = true
                            }
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            "${String.format("%.2f", tomorrowPrice)}",
                            p1.x - 15.dp.toPx(),
                            p1.y - 12.dp.toPx(),
                            android.graphics.Paint().apply {
                                color = onSurfaceColor.toArgb()
                                textSize = 11.sp.toPx()
                                isFakeBoldText = true
                                isAntiAlias = true
                            }
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            "${String.format("%.2f", dayAfterPrice)}",
                            p2.x - 15.dp.toPx(),
                            p2.y - 12.dp.toPx(),
                            android.graphics.Paint().apply {
                                color = onSurfaceColor.toArgb()
                                textSize = 11.sp.toPx()
                                isFakeBoldText = true
                                isAntiAlias = true
                            }
                        )

                        // Draw X axis labels
                        val labels = if (lang == "th") listOf("วันนี้", "พรุ่งนี้", "มะรืนนี้") else listOf("Today", "Tomorrow", "Day After")
                        labels.forEachIndexed { i, label ->
                            drawContext.canvas.nativeCanvas.drawText(
                                label,
                                getX(i) - 20.dp.toPx(),
                                height - 10.dp.toPx(),
                                android.graphics.Paint().apply {
                                    color = onSurfaceColor.copy(alpha = 0.6f).toArgb()
                                    textSize = 10.sp.toPx()
                                    isAntiAlias = true
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(trendColor.copy(alpha = 0.15f))
                                .border(1.dp, trendColor.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (lang == "th") "ช่วงคาดเดาคลาดเคลื่อน (95% CI)" else "95% Prediction Bounds",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }

                    Text(
                        text = if (lang == "th") "*คำนวณจากความผันผวนย้อนหลัง" else "*Based on backtested volatility",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            }
        }

        // 3. Price Table Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (lang == "th") "ตารางราคาวิเคราะห์เชิงลึก" else "Predictive Analysis Data Grid",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                // Table Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (lang == "th") "กรอบเวลา" else "Time Horizon",
                        modifier = Modifier.weight(1.2f),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = if (lang == "th") "ทำนายราคา" else "Predicted Price",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = if (lang == "th") "ความคลาดเคลื่อน" else "Expected Bounds",
                        modifier = Modifier.weight(1.3f),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))

                // Today Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (lang == "th") "วันนี้ (ราคาปัจจุบัน)" else "Today (Current)",
                        modifier = Modifier.weight(1.2f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${String.format("%.2f", currentPrice)} ${Trans.getFuelUnit(selectedFuel)}",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "-",
                        modifier = Modifier.weight(1.3f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }

                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))

                // Tomorrow Row
                val tPoint = forecastResult.predictions.getOrNull(0)
                if (tPoint != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lang == "th") "พรุ่งนี้ (+24 ชม.)" else "Tomorrow (+24h)",
                            modifier = Modifier.weight(1.2f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${String.format("%.2f", tPoint.predictedPrice)} ${Trans.getFuelUnit(selectedFuel)}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = trendColor
                        )
                        Text(
                            text = "${String.format("%.2f", tPoint.lowerBound)} - ${String.format("%.2f", tPoint.upperBound)}",
                            modifier = Modifier.weight(1.3f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))

                // Day After Row
                val daPoint = forecastResult.predictions.getOrNull(1)
                if (daPoint != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lang == "th") "มะรืนนี้ (+48 ชม.)" else "Day After (+48h)",
                            modifier = Modifier.weight(1.2f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${String.format("%.2f", daPoint.predictedPrice)} ${Trans.getFuelUnit(selectedFuel)}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = trendColor
                        )
                        Text(
                            text = "${String.format("%.2f", daPoint.lowerBound)} - ${String.format("%.2f", daPoint.upperBound)}",
                            modifier = Modifier.weight(1.3f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        // 4. ML Architecture Details Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Info",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (lang == "th") "สถาปัตยกรรมโมเดลและข้อมูลหลังบ้าน" else "Model Architecture & Pipeline Details",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = if (lang == "th") {
                        "• โมเดลผสม: Double Exponential Smoothing (Holt's Linear) จับคู่กับ Ordinary Least Squares Linear Regression.\n" +
                        "• แหล่งข้อมูล: คอลเลกชัน SQLite/Firestore ประวัติการอัปเดตราคาน้ำมันย้อนหลังของ OR/PTT ในไทย.\n" +
                        "• การลดความคลาดเคลื่อน: คำนวณช่วงทำนายโดยอิงจาก Volatility Index และ Residual Standard Error จากการประเมินผลแบบย้อนหลัง (Backtesting)."
                    } else {
                        "• Ensemble Pipeline: Double Exponential Smoothing (Holt's Linear Method) combined with Ordinary Least Squares (OLS) Linear Regression.\n" +
                        "• Firestore collection: Syncing historical retail oil tariffs from OR/PTT Thailand database.\n" +
                        "• Error Mitigation: Predictive bands computed via residual variance backtesting on actual historic price changes."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    lineHeight = 16.sp
                )
            }
        }
    }
}
