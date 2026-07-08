package com.example.data.repository

import com.example.data.model.FuelPrice
import com.example.ui.screens.MonthlyAverage
import kotlin.math.sqrt

class FuelPriceTrendService {

    /**
     * Calculates Simple Moving Average (SMA) for a given list of fuel prices.
     * @param prices Sorted list of FuelPrice objects (ascending by date)
     * @param period The SMA window period (e.g., 7 days, 30 days)
     * @return List of SMA values mapped to each date/price point. First few elements < period will have partial SMA.
     */
    fun calculateDailyMovingAverage(prices: List<FuelPrice>, period: Int): List<Double> {
        if (prices.isEmpty() || period <= 0) return emptyList()
        val smaList = ArrayList<Double>(prices.size)
        var sum = 0.0
        for (i in prices.indices) {
            sum += prices[i].price
            if (i >= period) {
                sum -= prices[i - period].price
                smaList.add(Math.round((sum / period) * 100.0) / 100.0)
            } else {
                // Partial period average for early points
                val currentPeriod = i + 1
                smaList.add(Math.round((sum / currentPeriod) * 100.0) / 100.0)
            }
        }
        return smaList
    }

    /**
     * Calculates Moving Average for monthly data.
     * @param monthlyAverages Monthly averages
     * @param period The window size (e.g. 2 months, 3 months)
     */
    fun calculateMonthlyMovingAverage(monthlyAverages: List<MonthlyAverage>, period: Int): List<Double> {
        if (monthlyAverages.isEmpty() || period <= 0) return emptyList()
        val maList = ArrayList<Double>(monthlyAverages.size)
        var sum = 0.0
        for (i in monthlyAverages.indices) {
            sum += monthlyAverages[i].averagePrice
            if (i >= period) {
                sum -= monthlyAverages[i - period].averagePrice
                maList.add(Math.round((sum / period) * 100.0) / 100.0)
            } else {
                val currentPeriod = i + 1
                maList.add(Math.round((sum / currentPeriod) * 100.0) / 100.0)
            }
        }
        return maList
    }

    /**
     * Calculates price volatility using standard deviation of daily percentage changes.
     */
    fun calculatePriceVolatility(prices: List<FuelPrice>): Double {
        if (prices.size < 2) return 0.0
        
        // Calculate daily returns (percentage changes)
        val returns = mutableListOf<Double>()
        for (i in 1 until prices.size) {
            val prev = prices[i - 1].price
            val curr = prices[i].price
            if (prev > 0) {
                returns.add((curr - prev) / prev)
            }
        }
        
        if (returns.isEmpty()) return 0.0
        val mean = returns.average()
        val sumOfSquares = returns.sumOf { (it - mean) * (it - mean) }
        val variance = sumOfSquares / returns.size
        
        // Volatility score scaled to a readable percentage
        return Math.round(sqrt(variance) * 100.0 * 100.0) / 100.0
    }

    /**
     * Analyzes price momentum based on Simple Moving Average (SMA).
     * If the current price is above 30-day SMA -> Upward Momentum (Bullish)
     * If below -> Downward Momentum (Bearish)
     */
    fun getMomentumTrend(currentPrice: Double, smaValue: Double): String {
        val difference = currentPrice - smaValue
        return when {
            difference > 0.05 -> "UP"
            difference < -0.05 -> "DOWN"
            else -> "STABLE"
        }
    }
}
