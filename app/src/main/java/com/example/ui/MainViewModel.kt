package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.data.AssetEntity
import com.example.data.CertEntity
import com.example.data.ChatMessageEntity
import com.example.data.EFormEntity
import com.example.data.OrderEntity
import com.example.data.UserEntity
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppRepository.getDatabase(application)
    val repository = AppRepository(db)

    // Current State for active session/role
    private val _currentUserId = MutableStateFlow("owner1")
    val currentUserId: StateFlow<String> = _currentUserId.asStateFlow()

    private val _currentUserRole = MutableStateFlow("OWNER")
    val currentUserRole: StateFlow<String> = _currentUserRole.asStateFlow()

    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    // Active screen navigation index or route
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    // Form states
    private val _activeChatOrderId = MutableStateFlow<Int?>(null)
    val activeChatOrderId: StateFlow<Int?> = _activeChatOrderId.asStateFlow()

    init {
        viewModelScope.launch {
            // First populate mock data
            repository.populateMockData()
            // Observe active user state
            combine(_currentUserId, _currentUserRole) { uid, role ->
                Pair(uid, role)
            }.collectLatest { (uid, role) ->
                val user = repository.getUser(uid)
                if (user != null) {
                    _currentUser.value = user
                } else {
                    // Create if not exists
                    val newUser = if (role == "OWNER") {
                        UserEntity(id = uid, name = "신규 사업자", role = "OWNER", businessNumber = "999-99-99999", wallet = 1000000)
                    } else {
                        UserEntity(id = uid, name = "신규 전기기사", role = "INSPECTOR", certifications = "전기기사", level = "Starter", wallet = 0)
                    }
                    repository.insertUser(newUser)
                    _currentUser.value = newUser
                }
            }
        }
    }

    // Role Switching helper for live mockup demos
    fun switchRole() {
        viewModelScope.launch {
            if (_currentUserRole.value == "OWNER") {
                _currentUserRole.value = "INSPECTOR"
                _currentUserId.value = "inspector1"
            } else {
                _currentUserRole.value = "OWNER"
                _currentUserId.value = "owner1"
            }
            _selectedTab.value = 0 // Reset to Home on switch
        }
    }

    fun setSelectedTab(index: Int) {
        _selectedTab.value = index
    }

    fun setActiveChat(orderId: Int?) {
        _activeChatOrderId.value = orderId
    }

    // Streams
    val allAssets: StateFlow<List<AssetEntity>> = currentUserId.flatMapLatest { uid ->
        repository.getAssetsForOwner(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inspectorCerts: StateFlow<List<CertEntity>> = currentUserId.flatMapLatest { uid ->
        repository.getCertsForInspector(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingOrdersList: StateFlow<List<OrderEntity>> = repository.pendingOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ownerOrdersList: StateFlow<List<OrderEntity>> = currentUserId.flatMapLatest { uid ->
        repository.getOrdersForOwner(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inspectorOrdersList: StateFlow<List<OrderEntity>> = currentUserId.flatMapLatest { uid ->
        repository.getOrdersForInspector(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Chat Message flow for the active order
    val chatMessagesList: StateFlow<List<ChatMessageEntity>> = activeChatOrderId.flatMapLatest { orderId ->
        if (orderId == null) flowOf(emptyList())
        else repository.getChatMessages(orderId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Actions
    fun addAsset(name: String, type: String, capacity: String, installDate: String, address: String) {
        viewModelScope.launch {
            val asset = AssetEntity(
                ownerId = _currentUserId.value,
                name = name,
                type = type,
                capacity = capacity,
                installDate = installDate,
                address = address
            )
            repository.insertAsset(asset)
            
            // Auto calculate next schedules (Auto-scheduling feature)
            // Generate standard monthly schedule (D-30 alert)
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, 30)
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val dueDateStr = sdf.format(cal.time)

            // Let's create an auto-generated pending order
            val title = "$name 법정 안전 정기점검"
            val price = when (type) {
                "EV_CHARGER" -> 200000
                "SOLAR" -> 350000
                "ESS" -> 500000
                "FUEL_CELL" -> 600000
                else -> 400000
            }

            // Fetch newly inserted asset to get its ID (we will just query or use current list size+1 as a reference)
            // For safety, let's query all assets and get the latest
            val currentAssets = repository.getAssetsForOwner(_currentUserId.value).firstOrNull() ?: emptyList()
            val nextAssetId = (currentAssets.maxByOrNull { it.id }?.id ?: 0) + 1

            val autoOrder = OrderEntity(
                assetId = nextAssetId,
                ownerId = _currentUserId.value,
                title = title,
                description = "시설 등록에 따른 법정 의무 점검 스케줄(D-30 자동 계산). $name 시설의 안전을 위한 의무 수검 항목입니다.",
                price = price,
                date = dueDateStr,
                status = "PENDING_MATCH",
                scheduledType = "정기검사",
                dueDate = dueDateStr
            )
            repository.insertOrder(autoOrder)
        }
    }

    // Manual custom Order Request from Owner
    fun requestCustomInspection(assetId: Int, scheduledType: String, price: Int, date: String, title: String, description: String) {
        viewModelScope.launch {
            val asset = repository.getAssetById(assetId) ?: return@launch
            val order = OrderEntity(
                assetId = assetId,
                ownerId = _currentUserId.value,
                title = title,
                description = description,
                price = price,
                date = date,
                status = "PENDING_MATCH",
                scheduledType = scheduledType,
                dueDate = date
            )
            repository.insertOrder(order)
        }
    }

    // Accept Order (Match Call)
    fun acceptOrder(orderId: Int) {
        viewModelScope.launch {
            val order = repository.getOrderById(orderId) ?: return@launch
            // Update order status and set inspector
            val updated = order.copy(
                status = "MATCHED",
                inspectorId = "inspector1"
            )
            repository.insertOrder(updated)

            // System prompt chat introduction
            val systemMsg = ChatMessageEntity(
                orderId = orderId,
                senderId = "system",
                message = "기사님과 소유주님이 성공적으로 매칭되었습니다! 실시간 채팅으로 방문 상세 일정(날짜 및 시간)을 조율하고 안전모 및 계측기를 준비해 주세요."
            )
            repository.insertChatMessage(systemMsg)
        }
    }

    // Submit E-Form (Dynamic E-Form record saving)
    fun submitEForm(eform: EFormEntity, checkInTimeLate: Boolean = false) {
        viewModelScope.launch {
            // Save form
            repository.insertEForm(eform)

            // Update order status to INSPECTED (awaiting owner approval)
            val order = repository.getOrderById(eform.orderId) ?: return@launch
            val updated = order.copy(
                status = "INSPECTED",
                penaltyApplied = checkInTimeLate // Simulation of GPS late check-in penalty
            )
            repository.insertOrder(updated)

            // Insert system announcement in chat
            val systemMsg = ChatMessageEntity(
                orderId = eform.orderId,
                senderId = "system",
                message = "전산 보고서(E-Form) 작성이 완료되었습니다! 관공서 제출용 직무고시 PDF가 자동 생성되어 소유주에게 전송되었습니다. 소유주님의 최종 [승인] 이후 대금 정산이 실행됩니다."
            )
            repository.insertChatMessage(systemMsg)
        }
    }

    // Escrow payment approval
    fun approvePayment(orderId: Int) {
        viewModelScope.launch {
            val order = repository.getOrderById(orderId) ?: return@launch
            if (order.status != "INSPECTED") return@launch

            // 1. Mark status as COMPLETED
            val updated = order.copy(status = "COMPLETED")
            repository.insertOrder(updated)

            // 2. Transfer funds (simulated ledger)
            val ownerUser = repository.getUser(order.ownerId)
            val inspectorUser = repository.getUser(order.inspectorId ?: "")

            if (ownerUser != null && inspectorUser != null) {
                // Deduct from owner, pay to inspector (with potential penalty deduction if late)
                val finalPay = if (order.penaltyApplied) {
                    (order.price * 0.9).toInt() // 10% penalty for late check-in
                } else {
                    order.price
                }

                val newOwnerWallet = (ownerUser.wallet - order.price).coerceAtLeast(0)
                val newInspectorWallet = inspectorUser.wallet + finalPay

                // Update owner
                repository.insertUser(ownerUser.copy(wallet = newOwnerWallet))

                // Update inspector level if needed (completed jobs counter / level up)
                val newCount = inspectorUser.ratingCount + 1
                val newLevel = if (newCount >= 10) "Pro" else "Starter"
                repository.insertUser(inspectorUser.copy(
                    wallet = newInspectorWallet,
                    ratingCount = newCount,
                    level = newLevel
                ))
            }

            // Chat notice
            val systemMsg = ChatMessageEntity(
                orderId = orderId,
                senderId = "system",
                message = "소유주님이 안전점검 결과서를 승인하였습니다! 대금(${order.price}원)이 안전하게 정산되어 기사님의 지갑으로 지급되었습니다."
            )
            repository.insertChatMessage(systemMsg)
        }
    }

    // Renew Equipment Calibration Certificate (valid for 1 year)
    fun renewCertificate(certId: Int, certNumber: String, expiryDate: String) {
        viewModelScope.launch {
            val certs = inspectorCerts.value
            val cert = certs.find { it.id == certId } ?: return@launch
            val renewed = cert.copy(
                certNumber = certNumber,
                expiryDate = expiryDate,
                status = "VALID"
            )
            repository.insertCert(renewed)
        }
    }

    // Send a message in built-in chat
    fun sendMessage(orderId: Int, messageText: String, photoUri: String? = null) {
        viewModelScope.launch {
            val msg = ChatMessageEntity(
                orderId = orderId,
                senderId = _currentUserId.value,
                message = messageText,
                photoUri = photoUri
            )
            repository.insertChatMessage(msg)
        }
    }

    // Helper: Reset Database to original mock values for demonstration
    fun resetToDemoData() {
        viewModelScope.launch {
            db.clearAllTables()
            repository.populateMockData()
            // Force re-read
            val user = repository.getUser(_currentUserId.value)
            if (user != null) {
                _currentUser.value = user
            }
        }
    }
}
