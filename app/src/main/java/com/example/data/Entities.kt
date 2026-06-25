package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "units")
data class UnitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // "HOUSE" or "SHOP"
    val rentAmount: Double,
    val rentBalance: Double,
    val waterBalance: Double,
    val tenantName: String,
    val tenantPhone: String
)

@Entity(tableName = "water_bills")
data class WaterBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val unitId: String,
    val month: String,
    val amount: Double,
    val isPaid: Boolean = false,
    val dateCreated: Long = System.currentTimeMillis()
)

@Entity(tableName = "receipts")
data class ReceiptEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val unitId: String,
    val amount: Double,
    val paymentType: String, // "RENT" or "WATER"
    val reference: String,
    val status: String, // "PENDING", "APPROVED", "REJECTED"
    val timestamp: Long = System.currentTimeMillis(),
    val rejectionReason: String? = null,
    val bankName: String = "Equity Bank Kenya",
    val receiptNotes: String = "",
    val scannedText: String = ""
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val unitId: String, // "ALL" or specific unitId
    val title: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(tableName = "payment_logs")
data class PaymentLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val unitId: String,
    val amount: Double,
    val paymentType: String, // "RENT" or "WATER"
    val reference: String,
    val timestamp: Long = System.currentTimeMillis(),
    val description: String,
    val status: String // "SUCCESS", "REJECTED"
)

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val email: String,
    val name: String,
    val phone: String,
    val idNumber: String,
    val house: String,
    val gender: String,
    val role: String
)

