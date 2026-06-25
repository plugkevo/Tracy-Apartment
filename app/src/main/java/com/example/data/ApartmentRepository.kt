package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlin.random.Random
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ApartmentRepository(private val apartmentDao: ApartmentDao) {

    val allUnits: Flow<List<UnitEntity>> = apartmentDao.getAllUnits()
    val allReceipts: Flow<List<ReceiptEntity>> = apartmentDao.getAllReceipts()
    val pendingReceipts: Flow<List<ReceiptEntity>> = apartmentDao.getPendingReceipts()
    val allWaterBills: Flow<List<WaterBillEntity>> = apartmentDao.getAllWaterBills()
    val allPaymentLogs: Flow<List<PaymentLogEntity>> = apartmentDao.getAllPaymentLogs()
    val allNotifications: Flow<List<NotificationEntity>> = apartmentDao.getAllNotifications()
    val allUsers: Flow<List<UserEntity>> = apartmentDao.getAllUsers()

    fun getUnitFlow(id: String): Flow<UnitEntity?> = apartmentDao.getUnitFlow(id)
    fun getWaterBillsForUnit(unitId: String): Flow<List<WaterBillEntity>> = apartmentDao.getWaterBillsForUnit(unitId)
    fun getReceiptsForUnit(unitId: String): Flow<List<ReceiptEntity>> = apartmentDao.getReceiptsForUnit(unitId)
    fun getPaymentLogsForUnit(unitId: String): Flow<List<PaymentLogEntity>> = apartmentDao.getPaymentLogsForUnit(unitId)
    fun getNotificationsForUnit(unitId: String): Flow<List<NotificationEntity>> = apartmentDao.getNotificationsForUnit(unitId)

    suspend fun getUnitById(id: String): UnitEntity? = apartmentDao.getUnitById(id)

    suspend fun updateUnit(unit: UnitEntity) = apartmentDao.updateUnit(unit)

    suspend fun getUserByEmail(email: String): UserEntity? = apartmentDao.getUserByEmail(email)

    suspend fun insertUser(user: UserEntity) = apartmentDao.insertUser(user)

    suspend fun addTenant(
        context: android.content.Context,
        name: String,
        email: String,
        phone: String,
        idNumber: String,
        houseId: String,
        gender: String,
        role: String
    ) {
        // Try registering in Firebase Authentication using a secondary app to avoid logging out the current landlord session
        try {
            val app = com.google.firebase.FirebaseApp.getInstance()
            val options = app.options
            val secondaryApp = try {
                com.google.firebase.FirebaseApp.getInstance("SecondaryRegisterApp")
            } catch (e: Exception) {
                com.google.firebase.FirebaseApp.initializeApp(context, options, "SecondaryRegisterApp")
            }
            val secondaryAuth = com.google.firebase.auth.FirebaseAuth.getInstance(secondaryApp)
            
            suspendCancellableCoroutine { cont ->
                secondaryAuth.createUserWithEmailAndPassword(email, idNumber)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            secondaryAuth.signOut()
                            cont.resume(Unit)
                        } else {
                            val ex = task.exception ?: Exception("Authentication registration failed.")
                            cont.resumeWithException(ex)
                        }
                    }
            }
        } catch (e: Exception) {
            android.util.Log.e("ApartmentRepository", "Firebase Auth registration error: ${e.message}", e)
            val msg = e.message ?: ""
            if (e is com.google.firebase.auth.FirebaseAuthException || msg.contains("FirebaseAuth") || msg.contains("email") || msg.contains("password")) {
                throw e
            }
        }

        val user = UserEntity(
            email = email,
            name = name,
            phone = phone,
            idNumber = idNumber,
            house = houseId,
            gender = gender,
            role = role
        )
        apartmentDao.insertUser(user)

        // Also update UnitEntity with tenantName and tenantPhone if a house was selected
        if (houseId.isNotBlank() && role == "TENANT") {
            val unit = apartmentDao.getUnitById(houseId)
            if (unit != null) {
                val updatedUnit = unit.copy(
                    tenantName = name,
                    tenantPhone = phone
                )
                apartmentDao.updateUnit(updatedUnit)
            }
        }

        // Try writing to Cloud Firestore
        try {
            val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            val userData = hashMapOf(
                "name" to name,
                "email" to email,
                "phone" to phone,
                "idNumber" to idNumber,
                "house" to houseId,
                "gender" to gender,
                "role" to role
            )
            db.collection("tracyapt")
                .document("users_doc")
                .collection("users")
                .document(email)
                .set(userData)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun addWaterBill(unitId: String, month: String, amount: Double) {
        val bill = WaterBillEntity(unitId = unitId, month = month, amount = amount, isPaid = false)
        apartmentDao.insertWaterBill(bill)

        // Update the unit's water balance
        val unit = apartmentDao.getUnitById(unitId)
        if (unit != null) {
            val updatedUnit = unit.copy(waterBalance = unit.waterBalance + amount)
            apartmentDao.updateUnit(updatedUnit)
        }

        // Send Notification
        val notification = NotificationEntity(
            unitId = unitId,
            title = "New Water Bill Posted",
            message = "A new water bill of KSh ${String.format("%,.2f", amount)} for $month has been posted. Please review and pay your balance."
        )
        apartmentDao.insertNotification(notification)
    }

    suspend fun submitReceipt(
        unitId: String,
        amount: Double,
        paymentType: String,
        reference: String,
        bankName: String,
        receiptNotes: String
    ) {
        val unit = apartmentDao.getUnitById(unitId)
        val tenantName = unit?.tenantName ?: "Tenant"
        val scannedTextSimulated = """
            ===========================================
                      $bankName TRANSACTION RECORD
            ===========================================
            Txn Ref: $reference
            Status: SUCCESS
            Date: June 23, 2026, 11:34 AM
            Received from: $tenantName
            For unit: $unitId ($paymentType PAYMENT)
            Amount Paid: KSh ${String.format("%,.2f", amount)}
            ===========================================
            Thank you for paying Tracy Apartments.
        """.trimIndent()

        val receipt = ReceiptEntity(
            unitId = unitId,
            amount = amount,
            paymentType = paymentType,
            reference = reference,
            status = "PENDING",
            bankName = bankName,
            receiptNotes = receiptNotes,
            scannedText = scannedTextSimulated
        )
        apartmentDao.insertReceipt(receipt)

        // Add pending payment log for tenant view
        val log = PaymentLogEntity(
            unitId = unitId,
            amount = amount,
            paymentType = paymentType,
            reference = reference,
            description = "Submitted $paymentType payment proof (Ref: $reference). Awaiting verification.",
            status = "PENDING"
        )
        apartmentDao.insertPaymentLog(log)

        // Add Notification for Landlord
        val landlordNotification = NotificationEntity(
            unitId = "LANDLORD",
            title = "Receipt Uploaded: $unitId",
            message = "$tenantName has uploaded a proof of payment of KSh ${String.format("%,.2f", amount)} for $paymentType."
        )
        apartmentDao.insertNotification(landlordNotification)
    }

    suspend fun approveReceipt(receiptId: Int) {
        val receipt = apartmentDao.getReceiptById(receiptId) ?: return
        val updatedReceipt = receipt.copy(status = "APPROVED")
        apartmentDao.updateReceipt(updatedReceipt)

        val unit = apartmentDao.getUnitById(receipt.unitId)
        if (unit != null) {
            // Deduct from appropriate balance
            val updatedUnit = if (receipt.paymentType == "RENT") {
                val newBalance = (unit.rentBalance - receipt.amount).coerceAtLeast(0.0)
                unit.copy(rentBalance = newBalance)
            } else {
                val newBalance = (unit.waterBalance - receipt.amount).coerceAtLeast(0.0)
                unit.copy(waterBalance = newBalance)
            }
            apartmentDao.updateUnit(updatedUnit)

            // Add SUCCESS payment log
            val log = PaymentLogEntity(
                unitId = receipt.unitId,
                amount = receipt.amount,
                paymentType = receipt.paymentType,
                reference = receipt.reference,
                description = "Verified ${receipt.paymentType} payment of KSh ${String.format("%,.2f", receipt.amount)} (Ref: ${receipt.reference})",
                status = "SUCCESS"
            )
            apartmentDao.insertPaymentLog(log)

            // Send confirmation Notification to Tenant
            val notification = NotificationEntity(
                unitId = receipt.unitId,
                title = "Payment Approved! 🎉",
                message = "Your payment of KSh ${String.format("%,.2f", receipt.amount)} for ${receipt.paymentType} has been approved by the landlord. Your balances have been updated."
            )
            apartmentDao.insertNotification(notification)
        }
    }

    suspend fun rejectReceipt(receiptId: Int, reason: String) {
        val receipt = apartmentDao.getReceiptById(receiptId) ?: return
        val updatedReceipt = receipt.copy(status = "REJECTED", rejectionReason = reason)
        apartmentDao.updateReceipt(updatedReceipt)

        val unit = apartmentDao.getUnitById(receipt.unitId)
        if (unit != null) {
            // Add REJECTED payment log
            val log = PaymentLogEntity(
                unitId = receipt.unitId,
                amount = receipt.amount,
                paymentType = receipt.paymentType,
                reference = receipt.reference,
                description = "Rejected ${receipt.paymentType} payment proof (Ref: ${receipt.reference}). Reason: $reason",
                status = "REJECTED"
            )
            apartmentDao.insertPaymentLog(log)

            // Send rejection Notification to Tenant
            val notification = NotificationEntity(
                unitId = receipt.unitId,
                title = "Payment Rejected ❌",
                message = "The payment receipt of KSh ${String.format("%,.2f", receipt.amount)} for ${receipt.paymentType} was rejected. Reason: $reason. Please upload a valid payment proof."
            )
            apartmentDao.insertNotification(notification)
        }
    }

    suspend fun triggerMpesaStkPush(unitId: String, amount: Double, paymentType: String, phone: String): Boolean {
        // Here we simulate a real M-Pesa STK Push prompt on the phone
        // Delay to simulate network logic
        kotlinx.coroutines.delay(1000)

        // Generate a random MPESA reference e.g. "KJH98A19B"
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val ref = "M" + (1..9).map { chars[Random.nextInt(chars.length)] }.joinToString("")

        // Auto approve Mpesa pushes as they represent synchronous cash transfers in Kenya (or let tenants submit it and clear immediately)
        // Let's instantly log it as success and deduct balances to give a beautifully responsive demo!
        val unit = apartmentDao.getUnitById(unitId)
        if (unit != null) {
            val updatedUnit = if (paymentType == "RENT") {
                val newBal = (unit.rentBalance - amount).coerceAtLeast(0.0)
                unit.copy(rentBalance = newBal)
            } else {
                val newBal = (unit.waterBalance - amount).coerceAtLeast(0.0)
                unit.copy(waterBalance = newBal)
            }
            apartmentDao.updateUnit(updatedUnit)

            // Add payment log
            val log = PaymentLogEntity(
                unitId = unitId,
                amount = amount,
                paymentType = paymentType,
                reference = ref,
                description = "M-Pesa STK Push Payment of KSh ${String.format("%,.2f", amount)} completed successfully via phone $phone",
                status = "SUCCESS"
            )
            apartmentDao.insertPaymentLog(log)

            // Auto-log receipt as APPROVED automatically for M-Pesa
            val receipt = ReceiptEntity(
                unitId = unitId,
                amount = amount,
                paymentType = paymentType,
                reference = ref,
                status = "APPROVED",
                bankName = "Safcom M-Pesa",
                receiptNotes = "STK Push triggered from phone $phone",
                scannedText = "M-PESA receipt: KSh ${String.format("%,.2f", amount)} received from $phone for $unitId $paymentType. Ref: $ref."
            )
            apartmentDao.insertReceipt(receipt)

            // Send notification
            val notification = NotificationEntity(
                unitId = unitId,
                title = "M-Pesa Payment Received",
                message = "Your M-Pesa payment of KSh ${String.format("%,.2f", amount)} was processed instantly. Remaining Rent KSh ${String.format("%,.2f", updatedUnit.rentBalance)}"
            )
            apartmentDao.insertNotification(notification)

            // Landlord notification
            val landlordNotification = NotificationEntity(
                unitId = "LANDLORD",
                title = "M-Pesa Payment from $unitId",
                message = "${unit.tenantName} ($unitId) paid KSh ${String.format("%,.2f", amount)} for $paymentType via M-Pesa. Ref: $ref."
            )
            apartmentDao.insertNotification(landlordNotification)

            return true
        }
        return false
    }

    suspend fun markNotificationsAsRead(unitId: String) {
        apartmentDao.markNotificationsAsRead(unitId)
    }

    suspend fun initializeDatabaseIfEmpty() {
        // Check if database is empty by fetching units list
        val currentUnits = apartmentDao.getAllUnits().firstOrNull() ?: emptyList()
        if (currentUnits.isNotEmpty()) return // already initialized

        // Initialize 12 Houses
        val houses = listOf(
            UnitEntity("H01", "House 1", "HOUSE", 15000.0, 0.0, 150.0, "John Kamau", "+254712456789"),
            UnitEntity("H02", "House 2", "HOUSE", 15000.0, 15000.0, 450.0, "Mary Wambui", "+254722556782"),
            UnitEntity("H03", "House 3", "HOUSE", 15000.0, 5000.0, 200.0, "David Ochieng", "+254733355291"),
            UnitEntity("H04", "House 4", "HOUSE", 15000.0, 15000.0, 600.0, "Alice Mwangi", "+254711902812"),
            UnitEntity("H05", "House 5", "HOUSE", 15000.0, 0.0, 0.0, "James Otieno", "+254721445588"),
            UnitEntity("H06", "House 6", "HOUSE", 15000.0, 30000.0, 1200.0, "Grace Chemutai", "+254712992299"),
            UnitEntity("H07", "House 7", "HOUSE", 15000.0, 0.0, 180.0, "Peter Kiprop", "+254725330011"),
            UnitEntity("H08", "House 8", "HOUSE", 15000.0, 15000.0, 400.0, "Sarah Njeri", "+254714552233"),
            UnitEntity("H09", "House 9", "HOUSE", 15000.0, 0.0, 0.0, "Michael Wafula", "+254727448899"),
            UnitEntity("H10", "House 10", "HOUSE", 15000.0, 15000.0, 500.0, "Emily Nduku", "+254732115599"),
            UnitEntity("H11", "House 11", "HOUSE", 15000.0, 0.0, 100.0, "Robert Mutua", "+254721998811"),
            UnitEntity("H12", "House 12", "HOUSE", 15000.0, 0.0, 50.0, "Susan Wanjiku", "+254715556677")
        )

        // Initialize 7 Shops
        val shops = listOf(
            UnitEntity("S01", "Shop 1", "SHOP", 20000.0, 0.0, 250.0, "Evans (Tracy Electronics)", "+254724991122"),
            UnitEntity("S02", "Shop 2", "SHOP", 20000.0, 20000.0, 800.0, "Lucy (Choice Salon)", "+254713445522"),
            UnitEntity("S03", "Shop 3", "SHOP", 20000.0, 40000.0, 1500.0, "Dennis (Quick Mini-Mart)", "+254711663344"),
            UnitEntity("S04", "Shop 4", "SHOP", 20000.0, 0.0, 0.0, "Dr. Mercy (Peak Pharmacy)", "+254731448833"),
            UnitEntity("S05", "Shop 5", "SHOP", 20000.0, 20000.0, 650.0, "Steve (Apex Barber Shop)", "+254722442299"),
            UnitEntity("S06", "Shop 6", "SHOP", 20000.0, 0.0, 150.0, "Rose (Executive Laundry)", "+254715228800"),
            UnitEntity("S07", "Shop 7", "SHOP", 20000.0, 10000.0, 300.0, "Kenneth (Elite Cafe)", "+254712554433")
        )

        apartmentDao.insertAllUnits(houses + shops)

        // Prepopulate baseline water bills
        val waterBills = listOf(
            WaterBillEntity(unitId = "H01", month = "May 2026", amount = 150.0, isPaid = true),
            WaterBillEntity(unitId = "H02", month = "May 2026", amount = 450.0, isPaid = false),
            WaterBillEntity(unitId = "H03", month = "May 2026", amount = 200.0, isPaid = false),
            WaterBillEntity(unitId = "S01", month = "May 2026", amount = 250.0, isPaid = true),
            WaterBillEntity(unitId = "S02", month = "May 2026", amount = 800.0, isPaid = false)
        )
        for (bill in waterBills) {
            apartmentDao.insertWaterBill(bill)
        }

        // Prepopulate two PENDING receipts
        val pendingReceipt1 = ReceiptEntity(
            unitId = "H03",
            amount = 10000.0,
            paymentType = "RENT",
            reference = "MPESA-JH76HG89",
            status = "PENDING",
            bankName = "Safaricom M-Pesa",
            receiptNotes = "Did a partial rent transfer of 10,000 via M-Pesa due to tough business month. Please verify and update my balance.",
            scannedText = """
                ===========================================
                          SAFARICOM M-PESA RECEIPT
                ===========================================
                Receipt No: JH76HG89
                Date: 22/06/2026 14:15:32
                Amount: KSh 10,000.00
                Sender: DAVID OCHIENG (+254733355291)
                Recipient: TRACY APARTMENTS
                Ref: House 3 (H03) Rent June
                ===========================================
            """.trimIndent()
        )

        val pendingReceipt2 = ReceiptEntity(
            unitId = "S05",
            amount = 20000.0,
            paymentType = "RENT",
            reference = "COOP-TXN-492194",
            status = "PENDING",
            bankName = "Co-operative Bank",
            receiptNotes = "Paid full rent for Shop 5 via bank agent deposit.",
            scannedText = """
                ===========================================
                     CO-OPERATIVE BANK IN-BRANCH DEPOSIT
                ===========================================
                Transaction Code: TXN-492194
                Branch: Tracy Mall Agent
                Date: 21/06/2026 09:30:11
                Amount: KSh 20,000.00
                Depositor Name: STEVE MUNYAO (Apex Barber)
                Beneficiary: TRACY PROPERTY MANAGEMENT AC
                Beneficiary A/C: 011294819481900
                ===========================================
            """.trimIndent()
        )

        apartmentDao.insertReceipt(pendingReceipt1)
        apartmentDao.insertReceipt(pendingReceipt2)

        // Prepopulate some approved payment logs
        val sampleLogs = listOf(
            PaymentLogEntity(
                unitId = "H01",
                amount = 15000.0,
                paymentType = "RENT",
                reference = "MPESA-KL82HG89",
                description = "Verified Rent payment of KSh 15,000.00 (Ref: MPESA-KL82HG89)",
                status = "SUCCESS"
            ),
            PaymentLogEntity(
                unitId = "H05",
                amount = 15000.0,
                paymentType = "RENT",
                reference = "MPESA-OK12LK90",
                description = "Verified Rent payment of KSh 15,000.00 (Ref: MPESA-OK12LK90)",
                status = "SUCCESS"
            ),
            PaymentLogEntity(
                unitId = "S01",
                amount = 20000.0,
                paymentType = "RENT",
                reference = "EQ-BANK-90021",
                description = "Verified Rent payment of KSh 20,000.00 (Ref: EQ-BANK-90021)",
                status = "SUCCESS"
            )
        )
        for (log in sampleLogs) {
            apartmentDao.insertPaymentLog(log)
        }

        // Generic notifications
        val notifications = listOf(
            NotificationEntity(
                unitId = "ALL",
                title = "Welcome to Tracy Apartments app!",
                message = "You can now manage and verify all balances and bills on this app."
            ),
            NotificationEntity(
                unitId = "ALL",
                title = "Upcoming Rent Due Date",
                message = "June 2026 Rent and Water balances are due for audit starting June 30th. Please pay and upload proof before deadline to avoid penalties."
            )
        )
        for (notification in notifications) {
            apartmentDao.insertNotification(notification)
        }
    }
}
