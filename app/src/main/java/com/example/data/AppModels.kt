package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Role {
    OWNER, INSPECTOR
}

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String, // username / email
    val name: String,
    val role: String, // "OWNER" or "INSPECTOR"
    val businessNumber: String? = null,
    val certifications: String? = null, // e.g., "전기기사, 소방안전관리자"
    val level: String = "Starter", // "Starter", "Pro"
    val rating: Double = 5.0,
    val ratingCount: Int = 1,
    val wallet: Int = 0,
    val profilePhotoUrl: String? = null
)

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val ownerId: String,
    val name: String,
    val type: String, // "EV_CHARGER", "SOLAR", "ESS", "FUEL_CELL", "HEAT_PUMP"
    val capacity: String, // e.g., "50kW 10대", "100kW"
    val installDate: String, // e.g., "2024-01-15"
    val address: String
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val assetId: Int,
    val ownerId: String,
    val inspectorId: String? = null,
    val title: String,
    val description: String,
    val price: Int,
    val date: String,
    val status: String, // "PENDING_MATCH", "MATCHED", "INSPECTED", "COMPLETED"
    val scheduledType: String, // "월차", "분기", "반기", "연차", "정기검사"
    val dueDate: String, // "2026-07-15"
    val penaltyApplied: Boolean = false
)

@Entity(tableName = "certs")
data class CertEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val inspectorId: String,
    val deviceName: String, // "절연저항계", "열화상 카메라", "전원품질분석기", "연소가스분석기"
    val certNumber: String,
    val expiryDate: String, // "2027-06-30"
    val status: String // "VALID", "EXPIRED"
)

@Entity(tableName = "eforms")
data class EFormEntity(
    @PrimaryKey val orderId: Int,
    // EV Charger
    val evStatus: String? = null, // "전선노출:양호,방수조치:양호,충돌방지:양호,소화기:양호"
    val evPhotoUri: String? = null,
    val evInsulationResistance: Double? = null, // MOhm
    val evGroundingResistance: Double? = null, // Ohm
    // Solar Panel
    val solarVoltage: Double? = null,
    val solarCurrent: Double? = null,
    val solarHotspotPhotoUri: String? = null,
    val solarRelayStatus: String? = null,
    val solarPowerQuality: String? = null,
    // ESS
    val essTemp: Double? = null,
    val essVentilation: String? = null,
    val essBmsVoltage: Double? = null,
    val essBmsCurrent: Double? = null,
    val essSoc: Double? = null,
    val essBatteryPhotoUri: String? = null,
    // Fuel Cell
    val fcGasLeakStatus: String? = null,
    val fcPipeStatus: String? = null,
    val fcCommStatus: String? = null,
    val fcDisplayStatus: String? = null,
    // Heat Pump
    val hpInletTemp: Double? = null,
    val hpOutletTemp: Double? = null,
    val hpWaterFlow: Double? = null,
    val hpCop: Double? = null,
    val hpNox: Double? = null,
    val hpNoxStatus: String? = null, // "양호", "부적합"
    // Report
    val pdfReportPath: String? = null
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderId: Int,
    val senderId: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val photoUri: String? = null
)
