package com.example

import com.example.ui.screens.PriceTrendDirection
import com.example.ui.screens.detectPriceTrend
import com.example.ui.screens.parseFuelPriceChanges
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testDetectPriceTrend() {
    val upMsg = "PTT Station announced oil price adjustments:\n• Gasohol 95: +0.40 THB/L\n• Gasohol 91: +0.40 THB/L"
    assertEquals(PriceTrendDirection.UP, detectPriceTrend(upMsg))

    val downMsg = "Ministry of Energy announces a -0.50 THB/L reduction for E20 support."
    assertEquals(PriceTrendDirection.DOWN, detectPriceTrend(downMsg))

    val mixedMsg = "Gasohol 95 +0.40 THB/L, Diesel -0.30 THB/L.\nEffective tomorrow at 05:00 AM."
    assertEquals(PriceTrendDirection.MIXED, detectPriceTrend(mixedMsg))

    val stableMsg = "Prices remain unchanged for the holiday weekend."
    assertEquals(PriceTrendDirection.STABLE, detectPriceTrend(stableMsg))
  }

  @Test
  fun testParseFuelPriceChanges() {
    val upMsg = "PTT Station announced oil price adjustments:\n• Gasohol 95: +0.40 THB/L\n• Gasohol 91: +0.40 THB/L"
    val changes = parseFuelPriceChanges(upMsg)
    assertEquals(2, changes.size)
    assertEquals("Gasohol 95", changes[0].first)
    assertEquals("+0.40 THB/L", changes[0].second)
    assertEquals("Gasohol 91", changes[1].first)
    assertEquals("+0.40 THB/L", changes[1].second)

    val commaMsg = "Gasohol 95 +0.40 THB/L, Diesel unchanged.\nEffective tomorrow at 05:00 AM."
    val commaChanges = parseFuelPriceChanges(commaMsg)
    assertEquals(2, commaChanges.size)
    assertEquals("Gasohol 95", commaChanges[0].first)
    assertEquals("+0.40 THB/L", commaChanges[0].second)
    assertEquals("Diesel", commaChanges[1].first)
    assertEquals("unchanged", commaChanges[1].second)
  }
}
