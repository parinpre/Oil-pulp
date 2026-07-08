package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NotificationItem
import com.example.ui.theme.*
import com.example.ui.viewmodel.OilPriceViewModel
import com.example.util.Trans
import java.text.SimpleDateFormat
import java.util.*

enum class PriceTrendDirection {
    UP, DOWN, MIXED, STABLE, INFO
}

fun detectPriceTrend(message: String): PriceTrendDirection {
    var hasUp = false
    var hasDown = false
    var hasUnchanged = false

    val upRegex = "\\b(up|increase|hike|hikes|เพิ่ม|ปรับขึ้น)\\b|\\+".toRegex(RegexOption.IGNORE_CASE)
    val downRegex = "\\b(down|reduction|decrease|drop|drops|ลด|ปรับลง)\\b|-".toRegex(RegexOption.IGNORE_CASE)
    val stableRegex = "\\b(unchanged|stable|same|คงเดิม|คงที่|คงราคา)\\b".toRegex(RegexOption.IGNORE_CASE)

    val lines = message.lines()
    for (line in lines) {
        if (upRegex.containsMatchIn(line)) {
            hasUp = true
        }
        if (downRegex.containsMatchIn(line)) {
            hasDown = true
        }
        if (stableRegex.containsMatchIn(line)) {
            hasUnchanged = true
        }
    }

    return when {
        hasUp && hasDown -> PriceTrendDirection.MIXED
        hasUp -> PriceTrendDirection.UP
        hasDown -> PriceTrendDirection.DOWN
        hasUnchanged -> PriceTrendDirection.STABLE
        else -> PriceTrendDirection.INFO
    }
}

fun parseFuelPriceChanges(message: String): List<Pair<String, String>> {
    val result = mutableListOf<Pair<String, String>>()
    val lines = message.lines()
    for (line in lines) {
        if (line.contains("announced oil price adjustments", ignoreCase = true) || line.contains("ประกาศปรับราคา", ignoreCase = true)) {
            continue
        }
        if (line.contains("Effective", ignoreCase = true) || line.contains("มีผลบังคับใช้", ignoreCase = true)) {
            continue
        }
        
        if (line.trim().startsWith("•")) {
            val cleanLine = line.trim().removePrefix("•").trim()
            val parts = cleanLine.split(":")
            if (parts.size >= 2) {
                val fuel = parts[0].trim()
                val change = parts[1].trim()
                result.add(fuel to change)
            }
        } else {
            val parts = line.split(",")
            for (part in parts) {
                val trimmed = part.trim()
                if (trimmed.contains("+") || trimmed.contains("-0") || trimmed.contains("-1") || trimmed.contains("-2") || trimmed.contains("-3") || trimmed.contains("unchanged", ignoreCase = true)) {
                    val signIdx = trimmed.indexOfAny(charArrayOf('+', '-'))
                    if (signIdx != -1) {
                        val fuel = trimmed.substring(0, signIdx).trim()
                        val change = trimmed.substring(signIdx).trim()
                        result.add(fuel to change)
                    } else if (trimmed.contains("unchanged", ignoreCase = true)) {
                        val idx = trimmed.lowercase().indexOf("unchanged")
                        val fuel = trimmed.substring(0, idx).trim()
                        val change = "unchanged"
                        result.add(fuel to change)
                    }
                }
            }
        }
    }
    return result
}

fun getFuelColor(fuelType: String): Color {
    return when {
        fuelType.contains("Gasohol 95", ignoreCase = true) || fuelType.contains("95") -> Gasohol95Color
        fuelType.contains("Gasohol 91", ignoreCase = true) || fuelType.contains("91") -> Gasohol91Color
        fuelType.contains("E20", ignoreCase = true) -> E20Color
        fuelType.contains("E85", ignoreCase = true) -> Color(0xFF4CAF50)
        fuelType.contains("NGV", ignoreCase = true) -> NGVColor
        fuelType.contains("Premium Gasohol", ignoreCase = true) -> PremiumColor
        fuelType.contains("Premium Diesel", ignoreCase = true) -> PremiumColor
        fuelType.contains("Diesel", ignoreCase = true) -> DieselColor
        else -> PetrolSecondary
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    viewModel: OilPriceViewModel,
    modifier: Modifier = Modifier
) {
    val notifications by viewModel.notifications.collectAsState(initial = emptyList())
    val unreadCount by viewModel.unreadNotificationsCount.collectAsState(initial = 0)
    val lang by viewModel.language.collectAsState()

    var activeFilterIndex by remember { mutableStateOf(0) }

    val filteredNotifications = remember(notifications, activeFilterIndex) {
        when (activeFilterIndex) {
            0 -> notifications
            1 -> notifications.filter { detectPriceTrend(it.message) == PriceTrendDirection.UP || detectPriceTrend(it.message) == PriceTrendDirection.MIXED }
            2 -> notifications.filter { detectPriceTrend(it.message) == PriceTrendDirection.DOWN || detectPriceTrend(it.message) == PriceTrendDirection.MIXED }
            3 -> notifications.filter { detectPriceTrend(it.message) == PriceTrendDirection.STABLE || detectPriceTrend(it.message) == PriceTrendDirection.INFO }
            else -> notifications
        }
    }

    // Weekly summary of trends
    val (hikesThisWeek, dropsThisWeek) = remember(notifications) {
        var hikes = 0
        var drops = 0
        val oneWeekAgo = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000
        notifications.forEach {
            if (it.timestamp >= oneWeekAgo) {
                val trend = detectPriceTrend(it.message)
                if (trend == PriceTrendDirection.UP || trend == PriceTrendDirection.MIXED) hikes++
                if (trend == PriceTrendDirection.DOWN || trend == PriceTrendDirection.MIXED) drops++
            }
        }
        hikes to drops
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = Trans.get("nav_alerts", lang),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (unreadCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$unreadCount",
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (notifications.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.markAllNotificationsAsRead() },
                            modifier = Modifier.testTag("mark_all_read_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = Trans.get("mark_all_read", lang),
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        IconButton(
                            onClick = { viewModel.clearAllNotifications() },
                            modifier = Modifier.testTag("clear_all_notifs_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = Trans.get("clear_all", lang),
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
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
        ) {
            // Summary Banner
            if (notifications.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (lang == "th") "บทสรุปสัปดาห์นี้" else "This Week's Trend Summary",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.TrendingUp,
                                        contentDescription = "Hikes",
                                        tint = PriceUp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (lang == "th") "ขึ้น: $hikesThisWeek ครั้ง" else "Up: $hikesThisWeek times",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.TrendingDown,
                                        contentDescription = "Drops",
                                        tint = PriceDown,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (lang == "th") "ลง: $dropsThisWeek ครั้ง" else "Down: $dropsThisWeek times",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Icon(
                            imageVector = if (hikesThisWeek > dropsThisWeek) Icons.Default.TrendingUp else if (dropsThisWeek > hikesThisWeek) Icons.Default.TrendingDown else Icons.Default.TrendingFlat,
                            contentDescription = null,
                            tint = if (hikesThisWeek > dropsThisWeek) PriceUp else if (dropsThisWeek > hikesThisWeek) PriceDown else PriceStable,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // Horizontal Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val filters = listOf(
                    0 to Trans.get("alert_filter_all", lang),
                    1 to Trans.get("alert_filter_up", lang),
                    2 to Trans.get("alert_filter_down", lang),
                    3 to Trans.get("alert_filter_info", lang)
                )

                filters.forEach { (index, label) ->
                    val isSelected = activeFilterIndex == index
                    val activeColor = when (index) {
                        1 -> PriceUp
                        2 -> PriceDown
                        3 -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.primary
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = { activeFilterIndex = index },
                        label = {
                            Text(
                                text = label,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = activeColor.copy(alpha = 0.15f),
                            selectedLabelColor = activeColor,
                            selectedLeadingIconColor = activeColor,
                            labelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        ),
                        leadingIcon = {
                            if (isSelected) {
                                Icon(
                                    imageVector = when (index) {
                                        1 -> Icons.Default.TrendingUp
                                        2 -> Icons.Default.TrendingDown
                                        3 -> Icons.Default.Info
                                        else -> Icons.Default.Notifications
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        modifier = Modifier
                            .testTag("filter_chip_$index")
                            .height(36.dp)
                    )
                }
            }

            // Notification List
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredNotifications.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 80.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "No notifications",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                                modifier = Modifier.size(72.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (lang == "th") "ไม่พบการแจ้งเตือน" else "No Notifications Found",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Text(
                                text = if (lang == "th") 
                                    "การแจ้งเตือนราคาน้ำมันและข้อมูลข่าวสารจะปรากฏขึ้นที่นี่" 
                                    else "Price adjustments and announcement alerts will appear here immediately.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 4.dp)
                            )
                        }
                    }
                } else {
                    items(filteredNotifications, key = { it.id }) { alert ->
                        NotificationCard(
                            alert = alert,
                            lang = lang,
                            onClick = { viewModel.markNotificationAsRead(alert.id) },
                            onDelete = { viewModel.deleteNotification(alert.id) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }
    }
}

@Composable
fun NotificationCard(
    alert: NotificationItem,
    lang: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val trend = remember(alert.message) { detectPriceTrend(alert.message) }
    val fuelChanges = remember(alert.message) { parseFuelPriceChanges(alert.message) }

    val trendColor = when (trend) {
        PriceTrendDirection.UP -> PriceUp
        PriceTrendDirection.DOWN -> PriceDown
        PriceTrendDirection.MIXED -> MaterialTheme.colorScheme.tertiary
        PriceTrendDirection.STABLE -> PriceStable
        PriceTrendDirection.INFO -> MaterialTheme.colorScheme.primary
    }

    val trendIcon = when (trend) {
        PriceTrendDirection.UP -> Icons.Default.TrendingUp
        PriceTrendDirection.DOWN -> Icons.Default.TrendingDown
        PriceTrendDirection.MIXED -> Icons.Default.CompareArrows
        PriceTrendDirection.STABLE -> Icons.Default.TrendingFlat
        PriceTrendDirection.INFO -> Icons.Default.Info
    }

    val trendLabel = when (trend) {
        PriceTrendDirection.UP -> Trans.get("price_trend_up", lang)
        PriceTrendDirection.DOWN -> Trans.get("price_trend_down", lang)
        PriceTrendDirection.MIXED -> Trans.get("price_trend_mixed", lang)
        PriceTrendDirection.STABLE -> Trans.get("price_trend_stable", lang)
        PriceTrendDirection.INFO -> Trans.get("price_trend_info", lang)
    }

    val formattedTime = remember(alert.timestamp) {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", if (lang == "th") Locale("th", "TH") else Locale.US)
        sdf.format(Date(alert.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notification_card_${alert.id}")
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (alert.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (alert.isRead) 1.dp else 4.dp),
        border = BorderStroke(
            width = if (alert.isRead) 1.dp else 1.5.dp,
            color = if (alert.isRead) MaterialTheme.colorScheme.outline.copy(alpha = 0.12f) else trendColor.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min) // Force the left indicator strip to fill the entire height of the card
        ) {
            // Visual accent strip on the left
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(trendColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top row with Category Badge and Delete Sweep
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Trend Circle Avatar
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(trendColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = trendIcon,
                                contentDescription = null,
                                tint = trendColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column {
                            Text(
                                text = trendLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = trendColor
                            )
                            if (!alert.isRead) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (lang == "th") "ใหม่" else "NEW",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("delete_notification_${alert.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Delete notification",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Title
                Text(
                    text = alert.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Message text
                Text(
                    text = alert.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    lineHeight = 20.sp
                )

                // Visual fuel badges grid/scroll if available!
                if (fuelChanges.isNotEmpty()) {
                    Text(
                        text = if (lang == "th") "รายการปรับปรุงราคาน้ำมัน:" else "Fuel Adjustments Summary:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        fuelChanges.forEach { (fuel, change) ->
                            val fuelColor = getFuelColor(fuel)
                            val isUp = change.contains("+")
                            val isDown = change.contains("-")
                            val badgeColor = when {
                                isUp -> PriceUp
                                isDown -> PriceDown
                                else -> PriceStable
                            }
                            
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                    .border(
                                        width = 1.dp,
                                        color = badgeColor.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Colored Bullet
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(fuelColor)
                                    )
                                    Text(
                                        text = fuel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = change,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = badgeColor
                                    )
                                }
                            }
                        }
                    }
                }

                // Footer row with date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}
