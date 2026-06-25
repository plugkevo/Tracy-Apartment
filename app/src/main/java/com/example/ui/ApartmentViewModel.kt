package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ApartmentRepository
import com.example.data.UnitEntity
import com.example.data.ReceiptEntity
import com.example.data.WaterBillEntity
import com.example.data.PaymentLogEntity
import com.example.data.NotificationEntity
import com.example.data.UserEntity
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ApartmentViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ApartmentRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ApartmentRepository(database.apartmentDao())
        
        // Populate initial mock data in db if table is empty
        viewModelScope.launch {
            repository.initializeDatabaseIfEmpty()
        }
    }

    // Role state
    private val _currentUserRole = MutableStateFlow("LANDLORD") // "LANDLORD" or "TENANT"
    val currentUserRole: StateFlow<String> = _currentUserRole.asStateFlow()

    private val _authenticatedUserRole = MutableStateFlow<String?>(null)
    val authenticatedUserRole: StateFlow<String?> = _authenticatedUserRole.asStateFlow()

    private val _currentTenantUnitId = MutableStateFlow("H02") // Mary Wambui (default tenant demo)
    val currentTenantUnitId: StateFlow<String> = _currentTenantUnitId.asStateFlow()

    // Screen navigation state
    private val _activeScreen = MutableStateFlow("DASHBOARD")
    val activeScreen: StateFlow<String> = _activeScreen.asStateFlow()

    // Authentication state
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _currentUserEmail = MutableStateFlow<String?>(null)
    val currentUserEmail: StateFlow<String?> = _currentUserEmail.asStateFlow()

    // Drilled down unit view (for landlord)
    private val _selectedUnitId = MutableStateFlow<String?>(null)
    val selectedUnitId: StateFlow<String?> = _selectedUnitId.asStateFlow()

    // Data Flows from Repository
    val allUnits: StateFlow<List<UnitEntity>> = repository.allUnits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReceipts: StateFlow<List<ReceiptEntity>> = repository.allReceipts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingReceipts: StateFlow<List<ReceiptEntity>> = repository.pendingReceipts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWaterBills: StateFlow<List<WaterBillEntity>> = repository.allWaterBills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPaymentLogs: StateFlow<List<PaymentLogEntity>> = repository.allPaymentLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotifications: StateFlow<List<NotificationEntity>> = repository.allNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<UserEntity>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Reactor Flows based on active Tenant
    val currentTenantUnit: StateFlow<UnitEntity?> = _currentTenantUnitId
        .flatMapLatest { unitId -> repository.getUnitFlow(unitId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentTenantWaterBills: StateFlow<List<WaterBillEntity>> = _currentTenantUnitId
        .flatMapLatest { unitId -> repository.getWaterBillsForUnit(unitId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentTenantReceipts: StateFlow<List<ReceiptEntity>> = _currentTenantUnitId
        .flatMapLatest { unitId -> repository.getReceiptsForUnit(unitId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentTenantPaymentLogs: StateFlow<List<PaymentLogEntity>> = _currentTenantUnitId
        .flatMapLatest { unitId -> repository.getPaymentLogsForUnit(unitId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentTenantNotifications: StateFlow<List<NotificationEntity>> = _currentTenantUnitId
        .flatMapLatest { unitId -> repository.getNotificationsForUnit(unitId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Loading states & operation statuses
    private val _isMpesaLoading = MutableStateFlow(false)
    val isMpesaLoading: StateFlow<Boolean> = _isMpesaLoading.asStateFlow()

    private val _isReceiptLoading = MutableStateFlow(false)
    val isReceiptLoading: StateFlow<Boolean> = _isReceiptLoading.asStateFlow()

    private val _operationMessage = MutableStateFlow<String?>(null)
    val operationMessage: StateFlow<String?> = _operationMessage.asStateFlow()

    // Quick filter analytics
    // Filter types: "ALL", "RENT_PAID", "RENT_UNPAID", "WATER_PAID", "WATER_UNPAID"
    private val _analyticsFilter = MutableStateFlow("ALL")
    val analyticsFilter: StateFlow<String> = _analyticsFilter.asStateFlow()

    fun setAnalyticsFilter(filter: String) {
        _analyticsFilter.value = filter
    }

    fun clearOperationMessage() {
        _operationMessage.value = null
    }

    fun selectUnit(unitId: String?) {
        _selectedUnitId.value = unitId
    }

    fun navigateTo(screen: String) {
        _activeScreen.value = screen
    }

    fun switchUserRole(role: String, tenantId: String = "H02") {
        _currentUserRole.value = role
        if (role == "TENANT") {
            _currentTenantUnitId.value = tenantId
        }
        _activeScreen.value = "DASHBOARD"
        _selectedUnitId.value = null
    }

    fun logInUser(email: String, associatedHouse: String? = null, userRole: String? = null) {
        _currentUserEmail.value = email
        
        val lowerEmail = email.lowercase().trim()
        viewModelScope.launch {
            var dbUser = repository.getUserByEmail(email.trim())
            
            // Try fetching from Firestore if local DB does not have the user
            if (dbUser == null) {
                try {
                    val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    val task = db.collection("tracyapt")
                        .document("users_doc")
                        .collection("users")
                        .document(email.trim())
                        .get()
                    
                    val snapshot = kotlin.coroutines.suspendCoroutine { cont ->
                        task.addOnCompleteListener { fsTask ->
                            if (fsTask.isSuccessful) {
                                cont.resumeWith(Result.success(fsTask.result))
                            } else {
                                cont.resumeWith(Result.failure(fsTask.exception ?: Exception("Firestore read failed")))
                            }
                        }
                    }
                    
                    if (snapshot != null && snapshot.exists()) {
                        val name = snapshot.getString("name") ?: ""
                        val phone = snapshot.getString("phone") ?: ""
                        val idNum = snapshot.getString("idNumber") ?: ""
                        val house = snapshot.getString("house") ?: ""
                        val role = snapshot.getString("role") ?: "TENANT"
                        val gender = snapshot.getString("gender") ?: "Male"
                        
                        val syncedUser = UserEntity(
                            email = email.trim(),
                            name = name,
                            phone = phone,
                            idNumber = idNum,
                            house = house,
                            gender = gender,
                            role = role
                        )
                        repository.insertUser(syncedUser)
                        dbUser = syncedUser
                        android.util.Log.d("ApartmentViewModel", "Synced user from Firestore: $email, role: $role, house: $house")
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ApartmentViewModel", "Firestore sync error: ${e.message}")
                }
            }

            var finalRole = "TENANT"
            var finalHouse: String? = null
            
            if (dbUser != null) {
                finalRole = dbUser.role
                finalHouse = dbUser.house
            } else if (userRole != null) {
                finalRole = userRole
                if (userRole == "TENANT" && associatedHouse != null) {
                    finalHouse = associatedHouse
                }
            } else {
                if (lowerEmail.contains("landlord") || lowerEmail.contains("admin")) {
                    finalRole = "LANDLORD"
                } else {
                    finalRole = "TENANT"
                    val prefix = lowerEmail.substringBefore('@').uppercase()
                    val hasValidUnitPrefix = prefix.length == 3 && (prefix.startsWith("H") || prefix.startsWith("S"))
                    finalHouse = if (hasValidUnitPrefix) prefix else "H02"
                }
            }
            
            _currentUserRole.value = finalRole
            _authenticatedUserRole.value = finalRole
            if (finalRole == "TENANT" && finalHouse != null) {
                _currentTenantUnitId.value = finalHouse
            }
            _activeScreen.value = "DASHBOARD"
            _selectedUnitId.value = null
            _isLoggedIn.value = true
        }
    }

    fun addTenant(
        name: String,
        email: String,
        phone: String,
        idNumber: String,
        houseId: String,
        gender: String,
        role: String,
        onComplete: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val isHouseRequired = role == "TENANT"
                if (name.isBlank() || email.isBlank() || phone.isBlank() || idNumber.isBlank() || (isHouseRequired && houseId.isBlank()) || gender.isBlank() || role.isBlank()) {
                    onComplete(false, "All fields are required.")
                    return@launch
                }
                
                repository.addTenant(
                    context = getApplication(),
                    name = name.trim(),
                    email = email.trim(),
                    phone = phone.trim(),
                    idNumber = idNumber.trim(),
                    houseId = houseId.trim(),
                    gender = gender.trim(),
                    role = role.trim()
                )
                
                _operationMessage.value = "Registered $name successfully for House $houseId!"
                onComplete(true, "Tenant successfully added!")
            } catch (e: Exception) {
                onComplete(false, "Failed to register: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun logOutUser() {
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (e: Exception) {
            // Firebase might be uninitialized in the active environment
        }
        _currentUserEmail.value = null
        _isLoggedIn.value = false
        _authenticatedUserRole.value = null
        _currentUserRole.value = "LANDLORD"
        _activeScreen.value = "DASHBOARD"
    }

    // Landlord Actions
    fun distributeWaterBill(unitId: String, month: String, amount: Double) {
        viewModelScope.launch {
            try {
                repository.addWaterBill(unitId, month, amount)
                _operationMessage.value = "Water bill of KSh ${String.format("%,.2f", amount)} successfully distributed to $unitId!"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to post water bill: ${e.message}"
            }
        }
    }

    fun approveReceipt(receiptId: Int) {
        viewModelScope.launch {
            try {
                repository.approveReceipt(receiptId)
                _operationMessage.value = "Payment receipt accepted. Balances recalculated!"
            } catch (e: Exception) {
                _operationMessage.value = "Verification error: ${e.message}"
            }
        }
    }

    fun rejectReceipt(receiptId: Int, reason: String) {
        viewModelScope.launch {
            try {
                repository.rejectReceipt(receiptId, reason)
                _operationMessage.value = "Receipt rejected. Tenant notified."
            } catch (e: Exception) {
                _operationMessage.value = "Rejection error: ${e.message}"
            }
        }
    }

    // Tenant Actions
    fun submitReceiptProof(
        amount: Double,
        paymentType: String,
        reference: String,
        bankName: String,
        notes: String
    ) {
        viewModelScope.launch {
            _isReceiptLoading.value = true
            try {
                repository.submitReceipt(
                    unitId = _currentTenantUnitId.value,
                    amount = amount,
                    paymentType = paymentType,
                    reference = reference,
                    bankName = bankName,
                    receiptNotes = notes
                )
                _operationMessage.value = "Receipt successfully uploaded for landlord review!"
                _activeScreen.value = "DASHBOARD" // return to dashboard
            } catch (e: Exception) {
                _operationMessage.value = "Upload failed: ${e.message}"
            } finally {
                _isReceiptLoading.value = false
            }
        }
    }

    fun payViaMpesaSTK(amount: Double, paymentType: String, phone: String) {
        viewModelScope.launch {
            _isMpesaLoading.value = true
            try {
                val success = repository.triggerMpesaStkPush(
                    unitId = _currentTenantUnitId.value,
                    amount = amount,
                    paymentType = paymentType,
                    phone = phone
                )
                if (success) {
                    _operationMessage.value = "M-Pesa payment received! Balances updated."
                } else {
                    _operationMessage.value = "M-Pesa STK Push was cancelled or failed."
                }
            } catch (e: Exception) {
                _operationMessage.value = "M-Pesa Error: ${e.message}"
            } finally {
                _isMpesaLoading.value = false
            }
        }
    }

    fun markCurrentNotificationsAsRead() {
        viewModelScope.launch {
            val unit = if (_currentUserRole.value == "LANDLORD") "LANDLORD" else _currentTenantUnitId.value
            repository.markNotificationsAsRead(unit)
        }
    }
}
