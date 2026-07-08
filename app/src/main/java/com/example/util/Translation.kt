package com.example.util

object Trans {
    private val en = mapOf(
        "app_title" to "Oil Price Thailand Pro",
        "nav_home" to "Dashboard",
        "nav_history" to "Analysis",
        "nav_search" to "Search",
        "nav_alerts" to "Alerts",
        "nav_admin" to "Admin",
        "nav_settings" to "Settings",
        "current_fuel_prices" to "PTT Fuel Reference",
        "last_updated" to "Last Updated",
        "connection_online" to "Sync Connected",
        "pull_to_refresh" to "Pull to Refresh",
        "today_price" to "Today's Prices",
        "today_change" to "Today's Change",
        "historical_chart" to "Interactive Price History",
        "search_hint" to "Search fuel type...",
        "search_date_hint" to "Filter date (YYYY-MM-DD)...",
        "notifications_title" to "Push Notifications History",
        "mark_all_read" to "Mark All Read",
        "clear_all" to "Clear All",
        "settings_title" to "Preferences",
        "dark_mode" to "Dark Mode Theme",
        "language" to "Application Language",
        "enable_notif" to "Enable Price Alerts",
        "enable_notif_desc" to "Get push alerts when prices adjust.",
        "favorite_fuels" to "Favorite Fuel Filters",
        "refresh_interval" to "Auto-Check Interval",
        "admin_title" to "Simulated Admin Console",
        "trigger_sync" to "Check PTT Web Price",
        "force_adjust" to "Simulate Price Adjustment",
        "import_json" to "Import JSON Records",
        "import_csv" to "Import CSV Records",
        "view_logs" to "Simulation Background Logs",
        "stats_highest" to "Highest Price",
        "stats_lowest" to "Lowest Price",
        "stats_average" to "Average Price",
        "share_btn" to "Share Current Prices",
        "export_csv" to "Export CSV",
        "export_success" to "Prices exported successfully!",
        "no_history_to_export" to "No price history to export",
        "export_history" to "Export History",
        "widget_sim" to "Launcher Widget Customizer",
        "quick_view" to "Quick Widget Preview",
        "price_alert_threshold" to "Price Alert Threshold",
        "price_alert_threshold_desc" to "Notify only when a price change is at least this amount.",
        "all_changes" to "All",
        "alert_filter_all" to "All",
        "alert_filter_up" to "Increases",
        "alert_filter_down" to "Reductions",
        "alert_filter_info" to "News & Info",
        "notification_center" to "Notification Center",
        "price_trend_up" to "Price Increase Alert",
        "price_trend_down" to "Price Decrease Alert",
        "price_trend_mixed" to "Mixed Price Adjustments",
        "price_trend_stable" to "Prices Stable",
        "price_trend_info" to "General Updates"
    )

    private val th = mapOf(
        "app_title" to "ราคาน้ำมันไทยโปร",
        "nav_home" to "แดชบอร์ด",
        "nav_history" to "วิเคราะห์",
        "nav_search" to "ค้นหา",
        "nav_alerts" to "แจ้งเตือน",
        "nav_admin" to "แอดมิน",
        "nav_settings" to "ตั้งค่า",
        "current_fuel_prices" to "ราคาน้ำมันอ้างอิง PTT",
        "last_updated" to "อัปเดตล่าสุด",
        "connection_online" to "เชื่อมต่อข้อมูลแล้ว",
        "pull_to_refresh" to "ดึงเพื่อรีเฟรช",
        "today_price" to "ราคาประจำวันนี้",
        "today_change" to "การเปลี่ยนแปลงวันนี้",
        "historical_chart" to "ประวัติราคาแบบโต้ตอบ",
        "search_hint" to "ค้นหาประเภทน้ำมัน...",
        "search_date_hint" to "กรองวันที่ (ปปปป-ดด-วว)...",
        "notifications_title" to "ประวัติการแจ้งเตือนด่วน",
        "mark_all_read" to "อ่านทั้งหมด",
        "clear_all" to "ล้างทั้งหมด",
        "settings_title" to "ตั้งค่าการใช้งาน",
        "dark_mode" to "โหมดกลางคืน",
        "language" to "ภาษาของแอปพลิเคชัน",
        "enable_notif" to "เปิดแจ้งเตือนราคาปรับขึ้น/ลง",
        "enable_notif_desc" to "รับข้อความเตือนเมื่อ PTT ประกาศปรับราคา",
        "favorite_fuels" to "เลือกแสดงประเภทน้ำมันโปรด",
        "refresh_interval" to "ความถี่การอัปเดตอัตโนมัติ",
        "admin_title" to "แผงจำลองการควบคุมแอดมิน",
        "trigger_sync" to "ตรวจสอบเว็บ PTT",
        "force_adjust" to "จำลองการปรับขึ้นลงของราคา",
        "import_json" to "นำเข้าข้อมูล JSON",
        "import_csv" to "นำเข้าข้อมูล CSV",
        "view_logs" to "บันทึกการทำงานจำลองเบื้องหลัง",
        "stats_highest" to "ราคาสูงสุด",
        "stats_lowest" to "ราคาต่ำสุด",
        "stats_average" to "ราคาเฉลี่ย",
        "share_btn" to "แชร์ราคาน้ำมันวันนี้",
        "export_csv" to "ส่งออกไฟล์ CSV",
        "export_success" to "ส่งออกข้อมูลสำเร็จแล้ว!",
        "no_history_to_export" to "ไม่มีประวัติราคาเพื่อส่งออก",
        "export_history" to "ส่งออกประวัติราคา",
        "widget_sim" to "จำลองวิดเจ็ตหน้าโฮม",
        "quick_view" to "ตัวอย่างวิดเจ็ตราคาด่วน",
        "price_alert_threshold" to "เกณฑ์แจ้งเตือนราคาขั้นต่ำ",
        "price_alert_threshold_desc" to "รับแจ้งเตือนเฉพาะเมื่อราคาปรับขึ้นหรือลงถึงเกณฑ์ที่กำหนด",
        "all_changes" to "ทั้งหมด",
        "alert_filter_all" to "ทั้งหมด",
        "alert_filter_up" to "ปรับขึ้น",
        "alert_filter_down" to "ปรับลง",
        "alert_filter_info" to "ข่าวสาร",
        "notification_center" to "ศูนย์แจ้งเตือนราคา",
        "price_trend_up" to "แจ้งราคาปรับขึ้น",
        "price_trend_down" to "แจ้งราคาปรับลง",
        "price_trend_mixed" to "ราคาปรับขึ้นและลงคละกัน",
        "price_trend_stable" to "ราคาไม่มีการเปลี่ยนแปลง",
        "price_trend_info" to "ข่าวสารทั่วไป"
    )

    fun get(key: String, lang: String): String {
        return if (lang == "th") {
            th[key] ?: en[key] ?: key
        } else {
            en[key] ?: key
        }
    }

    fun getFuelDisplayName(fuelType: String, lang: String): String {
        return if (lang == "th") {
            when (fuelType) {
                "World Pulp (NBSK)" -> "เยื่อกระดาษโลก (NBSK)"
                "World Paper (Kraft)" -> "กระดาษคราฟต์โลก (Kraft)"
                "Gasohol 95" -> "แก๊สโซฮอล์ 95"
                "Gasohol 91" -> "แก๊สโซฮอล์ 91"
                "E20" -> "อี 20"
                "E85" -> "อี 85"
                "Premium Gasohol" -> "แก๊สโซฮอล์พรีเมียม"
                "Diesel" -> "ดีเซล"
                "Premium Diesel" -> "ดีเซลพรีเมียม"
                "B7" -> "บี 7"
                "B10" -> "บี 10"
                "NGV" -> "เอ็นจีวี"
                else -> fuelType
            }
        } else {
            fuelType
        }
    }

    fun getFuelUnit(fuelType: String): String {
        return when (fuelType) {
            "World Pulp (NBSK)", "World Paper (Kraft)" -> "USD/t"
            else -> "THB/L"
        }
    }
}
