package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.FuelPrice
import kotlinx.coroutines.flow.Flow

@Dao
interface FuelPriceDao {
    @Query("SELECT * FROM fuel_prices ORDER BY date DESC, fuelType ASC")
    fun getAllPricesFlow(): Flow<List<FuelPrice>>

    @Query("SELECT * FROM fuel_prices WHERE date = :date ORDER BY fuelType ASC")
    fun getPricesByDate(date: String): List<FuelPrice>

    @Query("SELECT * FROM fuel_prices WHERE date = :date ORDER BY fuelType ASC")
    fun getPricesByDateFlow(date: String): Flow<List<FuelPrice>>

    @Query("SELECT * FROM fuel_prices WHERE fuelType = :fuelType ORDER BY date DESC")
    fun getPricesByFuelType(fuelType: String): Flow<List<FuelPrice>>

    @Query("SELECT * FROM fuel_prices WHERE fuelType = :fuelType ORDER BY date DESC LIMIT :limit")
    fun getLatestPricesByFuelType(fuelType: String, limit: Int): Flow<List<FuelPrice>>

    @Query("SELECT * FROM fuel_prices WHERE fuelType = :fuelType ORDER BY date DESC LIMIT :limit")
    fun getLatestPricesByFuelTypeSync(fuelType: String, limit: Int): List<FuelPrice>

    @Query("SELECT * FROM fuel_prices WHERE fuelType = :fuelType AND date >= :startDate ORDER BY date ASC")
    fun getPricesByFuelTypeAndDateRange(fuelType: String, startDate: String): Flow<List<FuelPrice>>

    @Query("SELECT MAX(date) FROM fuel_prices")
    fun getLatestPriceDate(): Flow<String?>

    @Query("SELECT * FROM fuel_prices WHERE date = (SELECT MAX(date) FROM fuel_prices) ORDER BY fuelType ASC")
    fun getLatestPricesFlow(): Flow<List<FuelPrice>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrice(price: FuelPrice)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrices(prices: List<FuelPrice>)

    @Query("DELETE FROM fuel_prices")
    suspend fun clearAllPrices()
}
