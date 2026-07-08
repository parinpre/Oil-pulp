package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OilPriceWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                for (appWidgetId in appWidgetIds) {
                    updateAppWidgetSync(context, appWidgetManager, appWidgetId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun triggerUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = android.content.ComponentName(context, OilPriceWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            CoroutineScope(Dispatchers.IO).launch {
                for (appWidgetId in appWidgetIds) {
                    updateAppWidgetSync(context, appWidgetManager, appWidgetId)
                }
            }
        }

        private fun updateAppWidgetSync(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.oil_price_widget_layout)

            // Setup a pending intent to launch MainActivity when tapped
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_price, pendingIntent)
            views.setOnClickPendingIntent(R.id.widget_title, pendingIntent)

            // Fetch User's Selected Favorite Fuel Type
            val prefs = context.getSharedPreferences("oil_price_thailand_pro_prefs", Context.MODE_PRIVATE)
            val favorites = prefs.getStringSet("favorite_fuels", emptySet()) ?: emptySet()
            val language = prefs.getString("language", "th") ?: "th"

            val fuelTypes = listOf(
                "Gasohol 95", "Gasohol 91", "E20", "E85", "Premium Gasohol",
                "Diesel", "Premium Diesel", "B7", "B10", "NGV",
                "World Pulp (NBSK)", "World Paper (Kraft)"
            )
            val favoriteFuel = fuelTypes.firstOrNull { favorites.contains(it) } ?: "Gasohol 95"

            // Load latest 2 prices of this fuel from Database
            val db = AppDatabase.getDatabase(context)
            val prices = db.fuelPriceDao().getLatestPricesByFuelTypeSync(favoriteFuel, 2)

            var priceText = "N/A"
            var changeText = ""
            var changeColor = 0xFF757575.toInt() // Gray
            var updateTimeText = if (language == "th") "แตะเพื่ออัปเดต" else "Tap to refresh"

            if (prices.isNotEmpty()) {
                val latest = prices[0]
                priceText = String.format(Locale.US, "%.2f", latest.price)
                
                // Format update time
                val sdf = SimpleDateFormat("HH:mm", Locale.US)
                val formattedTime = sdf.format(Date(latest.updatedAt))
                updateTimeText = if (language == "th") {
                    "อัปเดตแล้ว $formattedTime น."
                } else {
                    "Updated $formattedTime"
                }

                if (prices.size >= 2) {
                    val previous = prices[1]
                    val delta = latest.price - previous.price
                    val absDelta = kotlin.math.abs(delta)
                    if (delta > 0) {
                        changeText = String.format(Locale.US, "▲ +%.2f", absDelta)
                        changeColor = 0xFFE53935.toInt() // Red (bad for buyers)
                    } else if (delta < 0) {
                        changeText = String.format(Locale.US, "▼ -%.2f", absDelta)
                        changeColor = 0xFF43A047.toInt() // Green (good for buyers)
                    } else {
                        changeText = if (language == "th") "■ คงที่" else "■ Stable"
                        changeColor = 0xFF757575.toInt() // Gray
                    }
                } else {
                    changeText = if (language == "th") "■ คงที่" else "■ Stable"
                    changeColor = 0xFF757575.toInt() // Gray
                }
            }

            val localizedTitle = com.example.util.Trans.getFuelDisplayName(favoriteFuel, language)
            val unitStr = " " + com.example.util.Trans.getFuelUnit(favoriteFuel)

            views.setTextViewText(R.id.widget_title, localizedTitle)
            views.setTextViewText(R.id.widget_price, priceText)
            views.setTextViewText(R.id.widget_unit, unitStr)
            views.setTextViewText(R.id.widget_change, changeText)
            views.setTextColor(R.id.widget_change, changeColor)
            views.setTextViewText(R.id.widget_time, if (favoriteFuel.startsWith("World")) "World Market • $updateTimeText" else "PTT Station • $updateTimeText")

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
