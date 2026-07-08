package com.example.data.repository

import android.content.Context
import com.example.data.local.FuelPriceDao
import com.example.data.local.NotificationDao
import com.example.data.model.FuelPrice
import com.example.data.model.NotificationItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class FuelPriceRepository(
    private val fuelPriceDao: FuelPriceDao,
    private val notificationDao: NotificationDao
) {
    val allPrices: Flow<List<FuelPrice>> = fuelPriceDao.getAllPricesFlow()
    val latestPriceDate: Flow<String?> = fuelPriceDao.getLatestPriceDate()
    val latestPrices: Flow<List<FuelPrice>> = fuelPriceDao.getLatestPricesFlow()

    fun getPricesByDate(date: String): Flow<List<FuelPrice>> {
        return fuelPriceDao.getPricesByDateFlow(date)
    }

    fun getPricesByFuelType(fuelType: String): Flow<List<FuelPrice>> {
        return fuelPriceDao.getPricesByFuelType(fuelType)
    }

    fun getPricesByFuelTypeAndDateRange(fuelType: String, days: Int): Flow<List<FuelPrice>> {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -days)
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val startDateStr = format.format(calendar.time)
        return fuelPriceDao.getPricesByFuelTypeAndDateRange(fuelType, startDateStr)
    }

    suspend fun insertPrices(prices: List<FuelPrice>) = withContext(Dispatchers.IO) {
        fuelPriceDao.insertPrices(prices)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        fuelPriceDao.clearAllPrices()
    }

    /**
     * Checks if the database is empty, and if so, pre-populates it with 365 days of realistic fuel history.
     */
    suspend fun checkAndPrepopulateHistory() = withContext(Dispatchers.IO) {
        val latestDate = fuelPriceDao.getLatestPriceDate().firstOrNull()
        if (latestDate == null) {
            generateMockHistory()
        }
    }

    private suspend fun generateMockHistory() {
        val list = mutableListOf<FuelPrice>()
        val startCal = Calendar.getInstance()
        startCal.set(2026, Calendar.JANUARY, 1, 0, 0, 0)
        startCal.set(Calendar.MILLISECOND, 0)

        val endCal = Calendar.getInstance() // Today
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val monthlyRanges = listOf(
            35.45 to 34.25, // January (0)
            34.25 to 36.85, // February (1)
            36.85 to 36.50, // March (2)
            36.50 to 38.25, // April (3)
            38.25 to 36.15, // May (4)
            36.15 to 38.95, // June (5)
            38.95 to 39.45, // July (6)
            39.45 to 39.45  // August onwards
        )

        // Generate daily data from startCal to endCal
        val currentCal = startCal.clone() as Calendar
        val rand = Random(42) // Consistent seed for deterministic mock data

        while (!currentCal.after(endCal)) {
            val dateStr = format.format(currentCal.time)
            val month = currentCal.get(Calendar.MONTH) // 0-11
            val dayOfMonth = currentCal.get(Calendar.DAY_OF_MONTH)
            val maxDay = currentCal.getActualMaximum(Calendar.DAY_OF_MONTH)

            // Interpolated base price for Gasohol 95
            val monthIdx = month.coerceIn(0, monthlyRanges.size - 1)
            val (startP, endP) = monthlyRanges[monthIdx]
            val t = (dayOfMonth - 1).toDouble() / (if (maxDay > 1) maxDay - 1 else 1).toDouble()
            var gas95Base = startP + t * (endP - startP)

            // Add a small daily random fluctuation (-0.15 to +0.15 THB) to make it look realistic
            val noise = (rand.nextDouble() - 0.5) * 0.30
            gas95Base += noise

            // Calculate all other fuel types relative to Gasohol 95 with standard realistic offsets
            val fuels = mapOf(
                "Gasohol 95" to gas95Base,
                "Gasohol 91" to gas95Base - 0.37,
                "E20" to gas95Base - 1.71,
                "E85" to gas95Base - 7.65,
                "Premium Gasohol" to gas95Base + 9.09,
                "Diesel" to if (monthIdx <= 2) 32.44 + (noise * 0.1) else 32.94 + (noise * 0.1), // Diesel is heavily subsidized/regulated
                "Premium Diesel" to (if (monthIdx <= 2) 41.04 else 41.54) + noise,
                "B7" to if (monthIdx <= 2) 32.44 + (noise * 0.1) else 32.94 + (noise * 0.1),
                "B10" to (if (monthIdx <= 2) 32.00 else 32.50) + (noise * 0.1),
                "NGV" to 18.59 + (rand.nextInt(3) - 1) * 0.10,
                "World Pulp (NBSK)" to 1150.0 + (gas95Base - 35.0) * 18.0 + (noise * 100.0),
                "World Paper (Kraft)" to 820.0 + (gas95Base - 35.0) * 12.0 + (noise * 80.0)
            )

            for ((fuel, rawPrice) in fuels) {
                val price = Math.round(rawPrice * 100.0) / 100.0
                list.add(
                    FuelPrice(
                        date = dateStr,
                        fuelType = fuel,
                        price = price,
                        updatedAt = currentCal.timeInMillis
                    )
                )
            }

            // Move to next day
            currentCal.add(Calendar.DAY_OF_YEAR, 1)
        }

        fuelPriceDao.insertPrices(list)

        // Add 3 historic notifications
        val notification1 = NotificationItem(
            title = "📢 PTT Oil Price Updated",
            message = "Gasohol 95 +0.40 THB/L, Diesel unchanged.\nEffective tomorrow at 05:00 AM.",
            timestamp = System.currentTimeMillis() - 86400000 * 3, // 3 days ago
            isRead = true
        )
        val notification2 = NotificationItem(
            title = "📢 Special Energy Subsidy",
            message = "Ministry of Energy announces a -0.50 THB/L reduction for E20 support.",
            timestamp = System.currentTimeMillis() - 86400000 * 2, // 2 days ago
            isRead = true
        )
        val notification3 = NotificationItem(
            title = "📢 PTT Oil Price Updated",
            message = "Premium Gasohol -0.40 THB/L, Gasohol 91 -0.40 THB/L.\nEffective tomorrow at 05:00 AM.",
            timestamp = System.currentTimeMillis() - 3600000 * 4, // 4 hours ago
            isRead = false
        )
        notificationDao.insertNotification(notification1)
        notificationDao.insertNotification(notification2)
        notificationDao.insertNotification(notification3)
    }

    /**
     * Simulation of fetching remote update from PTT / OR
     * Returns a list of prices if there's an update, otherwise null
     */
    suspend fun checkRemoteUpdates(context: Context, forceChange: Boolean = false): List<FuelPrice>? = withContext(Dispatchers.IO) {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = format.format(Date())

        val existingToday = fuelPriceDao.getPricesByDate(todayStr)
        if (existingToday.isNotEmpty() && !forceChange) {
            return@withContext null // Already updated for today
        }

        // Retrieve the stored threshold for push notifications
        val prefs = context.getSharedPreferences("oil_price_thailand_pro_prefs", Context.MODE_PRIVATE)
        val thresholdStr = prefs.getString("price_alert_threshold", "0.00") ?: "0.00"
        val threshold = thresholdStr.toDoubleOrNull() ?: 0.0

        // Generate today's prices based on yesterday's or baseline
        val basePrices = mapOf(
            "Gasohol 95" to 35.85,
            "Gasohol 91" to 35.48,
            "E20" to 33.74,
            "E85" to 28.10,
            "Premium Gasohol" to 44.94,
            "Diesel" to 32.94,
            "Premium Diesel" to 41.54,
            "B7" to 32.94,
            "B10" to 32.50,
            "NGV" to 18.59,
            "World Pulp (NBSK)" to 1250.00,
            "World Paper (Kraft)" to 890.00
        )

        val updatedPrices = mutableListOf<FuelPrice>()
        val randomChange = if (forceChange || Random.nextInt(2) == 0) {
            val directions = listOf(-0.40, +0.40, +0.50, -0.30)
            directions.random()
        } else {
            0.0
        }

        var detailMsg = ""
        for ((fuel, base) in basePrices) {
            var current = base
            if (existingToday.isNotEmpty()) {
                val match = existingToday.firstOrNull { it.fuelType == fuel }
                if (match != null) {
                    current = match.price
                }
            }

            var delta = randomChange
            if (fuel == "NGV") {
                delta = if (randomChange != 0.0) (Random.nextInt(2) - 0.5) * 0.10 else 0.0
            } else if (fuel == "World Pulp (NBSK)" || fuel == "World Paper (Kraft)") {
                delta = if (randomChange != 0.0) randomChange * 40.0 else 0.0
            }
            val nextPrice = Math.round((current + delta) * 100.0) / 100.0

            updatedPrices.add(
                FuelPrice(
                    date = todayStr,
                    fuelType = fuel,
                    price = nextPrice,
                    updatedAt = System.currentTimeMillis()
                )
            )

            if (delta != 0.0) {
                val absDelta = kotlin.math.abs(delta)
                val unit = com.example.util.Trans.getFuelUnit(fuel)
                val effectiveThreshold = if (unit == "USD/t") threshold * 40.0 else threshold
                if (absDelta >= effectiveThreshold) {
                    val sign = if (delta > 0) "+" else ""
                    detailMsg += "• ${com.example.util.Trans.getFuelDisplayName(fuel, "en")}: $sign${String.format("%.2f", delta)} $unit\n"
                }
            }
        }

        fuelPriceDao.insertPrices(updatedPrices)

        // Save a push notification
        if (detailMsg.isNotEmpty()) {
            val msg = "PTT Station announced oil price adjustments:\n$detailMsg\nEffective Tomorrow 05:00 AM."
            notificationDao.insertNotification(
                NotificationItem(
                    title = "📢 PTT Oil Price Updated",
                    message = msg,
                    timestamp = System.currentTimeMillis(),
                    isRead = false,
                    dateString = todayStr
                )
            )
        }

        return@withContext updatedPrices
    }
}
