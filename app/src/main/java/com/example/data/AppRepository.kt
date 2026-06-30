package com.example.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

class AppRepository(private val db: AppDatabase) {
    private val dao = db.appDao()

    val allUsers: Flow<List<UserEntity>> = dao.getAllUsersFlow()
    val allOrders: Flow<List<OrderEntity>> = dao.getAllOrders()
    val pendingOrders: Flow<List<OrderEntity>> = dao.getPendingOrders()

    suspend fun getUser(id: String): UserEntity? = withContext(Dispatchers.IO) {
        dao.getUser(id)
    }

    suspend fun insertUser(user: UserEntity) = withContext(Dispatchers.IO) {
        dao.insertUser(user)
    }

    suspend fun updateUser(user: UserEntity) = withContext(Dispatchers.IO) {
        dao.updateUser(user)
    }

    fun getAssetsForOwner(ownerId: String): Flow<List<AssetEntity>> = dao.getAssetsForOwner(ownerId)

    fun getAllAssets(): Flow<List<AssetEntity>> = dao.getAllAssets()

    suspend fun getAssetById(id: Int): AssetEntity? = withContext(Dispatchers.IO) {
        dao.getAssetById(id)
    }

    suspend fun insertAsset(asset: AssetEntity) = withContext(Dispatchers.IO) {
        dao.insertAsset(asset)
    }

    fun getOrdersForOwner(ownerId: String): Flow<List<OrderEntity>> = dao.getOrdersForOwner(ownerId)

    fun getOrdersForInspector(inspectorId: String): Flow<List<OrderEntity>> = dao.getOrdersForInspector(inspectorId)

    suspend fun getOrderById(id: Int): OrderEntity? = withContext(Dispatchers.IO) {
        dao.getOrderById(id)
    }

    fun getOrderByIdFlow(id: Int): Flow<OrderEntity?> = dao.getOrderByIdFlow(id)

    suspend fun insertOrder(order: OrderEntity) = withContext(Dispatchers.IO) {
        dao.insertOrder(order)
    }

    suspend fun updateOrder(order: OrderEntity) = withContext(Dispatchers.IO) {
        dao.updateOrder(order)
    }

    fun getCertsForInspector(inspectorId: String): Flow<List<CertEntity>> = dao.getCertsForInspector(inspectorId)

    suspend fun insertCert(cert: CertEntity) = withContext(Dispatchers.IO) {
        dao.insertCert(cert)
    }

    suspend fun updateCert(cert: CertEntity) = withContext(Dispatchers.IO) {
        dao.updateCert(cert)
    }

    suspend fun getEForm(orderId: Int): EFormEntity? = withContext(Dispatchers.IO) {
        dao.getEForm(orderId)
    }

    fun getEFormFlow(orderId: Int): Flow<EFormEntity?> = dao.getEFormFlow(orderId)

    suspend fun insertEForm(eform: EFormEntity) = withContext(Dispatchers.IO) {
        dao.insertEForm(eform)
    }

    fun getChatMessages(orderId: Int): Flow<List<ChatMessageEntity>> = dao.getChatMessages(orderId)

    suspend fun insertChatMessage(msg: ChatMessageEntity) = withContext(Dispatchers.IO) {
        dao.insertChatMessage(msg)
    }

    suspend fun populateMockData() = withContext(Dispatchers.IO) {
        val existingUsers = allUsers.firstOrNull()
        if (existingUsers != null && existingUsers.isNotEmpty()) {
            return@withContext // already populated
        }

        // 1. Create Default Users
        val owner = UserEntity(
            id = "owner1",
            name = "김민수 대표",
            role = "OWNER",
            businessNumber = "123-45-67890",
            wallet = 1500000
        )
        val inspector = UserEntity(
            id = "inspector1",
            name = "이영희 전기기사",
            role = "INSPECTOR",
            certifications = "전기기사, 기계설비유지관리자, 소방안전관리자",
            level = "Pro",
            rating = 4.8,
            ratingCount = 37,
            wallet = 850000
        )
        dao.insertUser(owner)
        dao.insertUser(inspector)

        // 2. Create Default Assets for the Owner
        val assets = listOf(
            AssetEntity(id = 1, ownerId = "owner1", name = "마포 래미안 지하주차장 충전소", type = "EV_CHARGER", capacity = "50kW 10대", installDate = "2023-04-12", address = "서울시 마포구 마포대로 195"),
            AssetEntity(id = 2, ownerId = "owner1", name = "서교프라자 빌딩 옥상 태양광", type = "SOLAR", capacity = "100kW", installDate = "2022-09-15", address = "서울시 마포구 서교동 365"),
            AssetEntity(id = 3, ownerId = "owner1", name = "합정동 스마트 물류센터 ESS", type = "ESS", capacity = "300kWh", installDate = "2024-01-20", address = "서울시 마포구 합정동 412"),
            AssetEntity(id = 4, ownerId = "owner1", name = "용산 첨단 오피스텔 연료전지실", type = "FUEL_CELL", capacity = "250kW", installDate = "2025-05-10", address = "서울시 용산구 청파로 85"),
            AssetEntity(id = 5, ownerId = "owner1", name = "성산빌딩 중앙 기계실 (GHP)", type = "HEAT_PUMP", capacity = "200HP", installDate = "2021-08-11", address = "서울시 마포구 성산동 210")
        )
        for (asset in assets) {
            dao.insertAsset(asset)
        }

        // 3. Create Default Calibration Certificates for Inspector
        val certs = listOf(
            CertEntity(id = 1, inspectorId = "inspector1", deviceName = "절연저항계", certNumber = "KOLAS-2026-A109", expiryDate = "2027-05-20", status = "VALID"),
            CertEntity(id = 2, inspectorId = "inspector1", deviceName = "열화상 카메라", certNumber = "KOLAS-2026-B445", expiryDate = "2027-06-15", status = "VALID"),
            CertEntity(id = 3, inspectorId = "inspector1", deviceName = "전원품질분석기", certNumber = "KOLAS-2026-C891", expiryDate = "2027-03-10", status = "VALID"),
            CertEntity(id = 4, inspectorId = "inspector1", deviceName = "연소가스분석기", certNumber = "KOLAS-2025-D034", expiryDate = "2026-05-01", status = "EXPIRED") // EXPIRED to trigger block logic!
        )
        for (cert in certs) {
            dao.insertCert(cert)
        }

        // 4. Create Default Orders (Legal schedules and jobs)
        // Order 1: Matched & Active ESS monthly inspection for inspector1
        val order1 = OrderEntity(
            id = 1,
            assetId = 3,
            ownerId = "owner1",
            inspectorId = "inspector1",
            title = "합정동 물류센터 ESS 소방 화재 안전점검",
            description = "화재 예방 특별 점검. 환경 데이터 수집 및 BMS 모니터링 연동 입력 요망.",
            price = 450000,
            date = "2026-06-29",
            status = "MATCHED",
            scheduledType = "월차",
            dueDate = "2026-07-05"
        )
        dao.insertOrder(order1)

        // Order 2: Completed solar inspection (from 2 weeks ago)
        val order2 = OrderEntity(
            id = 2,
            assetId = 2,
            ownerId = "owner1",
            inspectorId = "inspector1",
            title = "서교프라자 빌딩 옥상 태양광 반기 점검",
            description = "접속함 내부 육안 점검 및 전압/전류 측정, 열화상 모듈 핫스팟 촬영.",
            price = 350000,
            date = "2026-06-15",
            status = "COMPLETED",
            scheduledType = "반기",
            dueDate = "2026-06-20"
        )
        dao.insertOrder(order2)

        // Pre-fill EForm for Order 2 (completed)
        val eform2 = EFormEntity(
            orderId = 2,
            solarVoltage = 650.0,
            solarCurrent = 12.4,
            solarHotspotPhotoUri = "asset_mock_solar",
            solarRelayStatus = "양호",
            solarPowerQuality = "정상",
            pdfReportPath = "REPORT_PDF_solar_365.pdf"
        )
        dao.insertEForm(eform2)

        // Order 3: EV Charger Monthly. Pending Match.
        val order3 = OrderEntity(
            id = 3,
            assetId = 1,
            ownerId = "owner1",
            inspectorId = null,
            title = "마포 래미안 충전소 월간 전기 안전점검",
            description = "전선 노출 상태 확인, 방수 대책 확인, D형 금속 소화기 배치 점검 및 절연저항 계측 수치 입력.",
            price = 250000,
            date = "2026-07-01",
            status = "PENDING_MATCH",
            scheduledType = "월차",
            dueDate = "2026-07-07"
        )
        dao.insertOrder(order3)

        // Order 4: Heat Pump GHP Inspection. Pending Match.
        // Requires expired device (연소가스분석기), so inspector will see "Certificate expired" lock message!
        val order4 = OrderEntity(
            id = 4,
            assetId = 5,
            ownerId = "owner1",
            inspectorId = null,
            title = "성산빌딩 중앙기계실 GHP 성능점검 및 가스분석",
            description = "배기가스 내 질소산화물(NOx) 분석 필수 (연소가스분석기 교정성적서 필수). 초음파 유량계 COP 계산 포함.",
            price = 650000,
            date = "2026-07-10",
            status = "PENDING_MATCH",
            scheduledType = "정기검사",
            dueDate = "2026-07-15"
        )
        dao.insertOrder(order4)

        // 5. Create Default Chat Messages for Order 1
        val messages = listOf(
            ChatMessageEntity(id = 1, orderId = 1, senderId = "owner1", message = "안녕하세요, 이영희 기사님! 금일 오후 2시 방문 점검 괜찮으신가요?", timestamp = System.currentTimeMillis() - 7200000),
            ChatMessageEntity(id = 2, orderId = 1, senderId = "inspector1", message = "네, 대표님! 오후 2시에 맞춰 안전모와 필수 계측장비 지참하고 방문드리겠습니다. 기계실 환풍기 사전 가동 부탁드립니다.", timestamp = System.currentTimeMillis() - 5400000),
            ChatMessageEntity(id = 3, orderId = 1, senderId = "owner1", message = "알겠습니다. 환기 장치 미리 작동해 놓겠습니다. 현장 도착하시면 기계실로 오시면 됩니다.", timestamp = System.currentTimeMillis() - 3600000)
        )
        for (msg in messages) {
            dao.insertChatMessage(msg)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "safe_check_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
