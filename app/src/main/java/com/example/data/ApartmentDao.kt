package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ApartmentDao {
    // Unit Queries
    @Query("SELECT * FROM units ORDER BY id ASC")
    fun getAllUnits(): Flow<List<UnitEntity>>

    @Query("SELECT * FROM units WHERE id = :id")
    fun getUnitFlow(id: String): Flow<UnitEntity?>

    @Query("SELECT * FROM units WHERE id = :id")
    suspend fun getUnitById(id: String): UnitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllUnits(units: List<UnitEntity>)

    @Update
    suspend fun updateUnit(unit: UnitEntity)

    // Water Bill Queries
    @Query("SELECT * FROM water_bills ORDER BY dateCreated DESC")
    fun getAllWaterBills(): Flow<List<WaterBillEntity>>

    @Query("SELECT * FROM water_bills WHERE unitId = :unitId ORDER BY dateCreated DESC")
    fun getWaterBillsForUnit(unitId: String): Flow<List<WaterBillEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterBill(bill: WaterBillEntity)

    @Update
    suspend fun updateWaterBill(bill: WaterBillEntity)

    // Receipt Queries
    @Query("SELECT * FROM receipts ORDER BY timestamp DESC")
    fun getAllReceipts(): Flow<List<ReceiptEntity>>

    @Query("SELECT * FROM receipts WHERE status = 'PENDING' ORDER BY timestamp DESC")
    fun getPendingReceipts(): Flow<List<ReceiptEntity>>

    @Query("SELECT * FROM receipts WHERE unitId = :unitId ORDER BY timestamp DESC")
    fun getReceiptsForUnit(unitId: String): Flow<List<ReceiptEntity>>

    @Query("SELECT * FROM receipts WHERE id = :id")
    suspend fun getReceiptById(id: Int): ReceiptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(receipt: ReceiptEntity)

    @Update
    suspend fun updateReceipt(receipt: ReceiptEntity)

    // Payment Logs
    @Query("SELECT * FROM payment_logs ORDER BY timestamp DESC")
    fun getAllPaymentLogs(): Flow<List<PaymentLogEntity>>

    @Query("SELECT * FROM payment_logs WHERE unitId = :unitId ORDER BY timestamp DESC")
    fun getPaymentLogsForUnit(unitId: String): Flow<List<PaymentLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentLog(log: PaymentLogEntity)

    // Notifications
    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun getAllNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE unitId = :unitId OR unitId = 'ALL' ORDER BY timestamp DESC")
    fun getNotificationsForUnit(unitId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE unitId = :unitId OR unitId = 'ALL'")
    suspend fun markNotificationsAsRead(unitId: String)

    // User Queries
    @Query("SELECT * FROM users ORDER BY name ASC")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email)")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)
}
