package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AssetEntity
import com.example.data.EFormEntity
import com.example.data.OrderEntity
import com.example.ui.MainViewModel
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EFormScreen(
    viewModel: MainViewModel,
    orderId: Int,
    onBack: () -> Unit,
    simulateLateArrival: Boolean,
    modifier: Modifier = Modifier
) {
    var order by remember { mutableStateOf<OrderEntity?>(null) }
    var asset by remember { mutableStateOf<AssetEntity?>(null) }

    LaunchedEffect(orderId) {
        order = viewModel.repository.getOrderById(orderId)
        order?.assetId?.let { aid ->
            asset = viewModel.repository.getAssetById(aid)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("법정 전산 점검기록표 작성", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp)
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        if (order == null || asset == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            EFormContent(
                order = order!!,
                asset = asset!!,
                onSubmit = { eform ->
                    viewModel.submitEForm(eform, checkInTimeLate = simulateLateArrival)
                    onBack()
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
fun EFormContent(
    order: OrderEntity,
    asset: AssetEntity,
    onSubmit: (EFormEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    // Form Field States

    // 1. EV Charger
    var evWiresOk by remember { mutableStateOf(true) }
    var evWaterproofOk by remember { mutableStateOf(true) }
    var evBarrierOk by remember { mutableStateOf(true) }
    var evFireExtinguisherOk by remember { mutableStateOf(true) }
    var evInsulationStr by remember { mutableStateOf("0.5") } // Default >= 0.2 MOhm ok
    var evGroundingStr by remember { mutableStateOf("45.0") } // Default <= 100 Ohm ok
    var evPhotoAttached by remember { mutableStateOf(false) }

    // 2. Solar
    var solarVoltStr by remember { mutableStateOf("600.0") }
    var solarAmpStr by remember { mutableStateOf("10.5") }
    var solarRelayOk by remember { mutableStateOf(true) }
    var solarQualityStr by remember { mutableStateOf("정상") }
    var solarPhotoAttached by remember { mutableStateOf(false) }

    // 3. ESS
    var essTempStr by remember { mutableStateOf("22.5") } // 23+-5 is 18 - 28.
    var essVentilationOk by remember { mutableStateOf(true) }
    var essVoltStr by remember { mutableStateOf("420.0") }
    var essAmpStr by remember { mutableStateOf("15.2") }
    var essSocStr by remember { mutableStateOf("82.0") }
    var essPhotoAttached by remember { mutableStateOf(false) }

    // 4. Fuel Cell
    var fcGasDetectorOk by remember { mutableStateOf(true) }
    var fcPipeOk by remember { mutableStateOf(true) }
    var fcCommOk by remember { mutableStateOf(true) }
    var fcDisplayOk by remember { mutableStateOf(true) }

    // 5. Heat Pump (EHP/GHP)
    var hpInletTempStr by remember { mutableStateOf("7.5") }
    var hpOutletTempStr by remember { mutableStateOf("12.0") }
    var hpFlowStr by remember { mutableStateOf("40.0") } // m^3/h
    var hpNoxStr by remember { mutableStateOf("35.0") } // ppm, legal limit 50

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Target Asset Info Summary
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("점검 대상 기본 정보", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(asset.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("설비 종류: ${getAssetTypeName(asset.type)} | 주소: ${asset.address}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("법정 주기 구분: ${order.scheduledType}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.secondary)
            }
        }

        // Specialized Module Forms
        when (asset.type) {
            "EV_CHARGER" -> {
                Text("전기차 충전소 검사항목 (월간 의무점검)", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                // Checklists
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("1. 외관 및 소방 안전 조치 상태", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        FormCheckItem(label = "전선 피복 노출 없음 (절연 피복 양호)", checked = evWiresOk, onCheckedChange = { evWiresOk = it })
                        FormCheckItem(label = "침수 예방 방수/방습 배수 조치 양호", checked = evWaterproofOk, onCheckedChange = { evWaterproofOk = it })
                        FormCheckItem(label = "차량 충돌방지 안전 펜스/스토퍼 설치 완비", checked = evBarrierOk, onCheckedChange = { evBarrierOk = it })
                        FormCheckItem(label = "D형 금속 소화기 인근 비치 상태 양호", checked = evFireExtinguisherOk, onCheckedChange = { evFireExtinguisherOk = it })
                    }
                }

                // Numeric Measurings
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("2. 계측정밀 진단값 기입 (접지/절연저항)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        
                        OutlinedTextField(
                            value = evInsulationStr,
                            onValueChange = { evInsulationStr = it },
                            label = { Text("절연 저항 측정치 (MΩ) [법정 기준치: ≥ 0.2 MΩ]") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        val insulationVal = evInsulationStr.toDoubleOrNull()
                        val insulationFault = insulationVal != null && insulationVal < 0.2
                        AnimatedVisibility(visible = insulationFault) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFFFEBEE), shape = RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Error, contentDescription = "Error", tint = Color(0xFFC62828), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("⚠️ 경고: 절연저항이 법정 기준치(0.2 MΩ) 미만입니다. [부적합] 판정 사유.", color = Color(0xFFC62828), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedTextField(
                            value = evGroundingStr,
                            onValueChange = { evGroundingStr = it },
                            label = { Text("접지 저항 측정치 (Ω) [법정 기준치: ≤ 100 Ω]") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        val groundingVal = evGroundingStr.toDoubleOrNull()
                        val groundingFault = groundingVal != null && groundingVal > 100
                        AnimatedVisibility(visible = groundingFault) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFFFEBEE), shape = RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Error, contentDescription = "Error", tint = Color(0xFFC62828), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("⚠️ 경고: 접지저항이 법정 기준치(100 Ω) 초과입니다. 감전 위험 수치 [부적합].", color = Color(0xFFC62828), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Photo upload simulator
                PhotoUploadSlot(
                    label = "현장 외관 전경 및 D형 소화기 비치 증빙 사진 (필수)",
                    isAttached = evPhotoAttached,
                    onClick = { evPhotoAttached = !evPhotoAttached }
                )
            }

            "SOLAR" -> {
                Text("태양광 발전설비 검사항목", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("1. 발전 현황 수기 입력", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        
                        OutlinedTextField(
                            value = solarVoltStr,
                            onValueChange = { solarVoltStr = it },
                            label = { Text("태양광 인버터 발전 전압 (V)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = solarAmpStr,
                            onValueChange = { solarAmpStr = it },
                            label = { Text("태양광 인버터 발전 전류 (A)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("2. 배전 및 접속 안전 조치", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        FormCheckItem(label = "인버터 접속함 내부 결선 육안 검사 양호", checked = solarRelayOk, onCheckedChange = { solarRelayOk = it })
                        
                        OutlinedTextField(
                            value = solarQualityStr,
                            onValueChange = { solarQualityStr = it },
                            label = { Text("인입 전원 품질 (전압 편차 / 고조파율)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                PhotoUploadSlot(
                    label = "태양광 모듈 핫스팟(Hotspot) 적외선 열화상 촬영 사진 (필수)",
                    isAttached = solarPhotoAttached,
                    onClick = { solarPhotoAttached = !solarPhotoAttached }
                )
            }

            "ESS" -> {
                Text("에너지저장장치(ESS) 검사항목 (화재 특별예방)", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                // Environment
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("1. 열환경 관리 실측 데이터", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        
                        OutlinedTextField(
                            value = essTempStr,
                            onValueChange = { essTempStr = it },
                            label = { Text("실내 배터리실 실시간 온도 (℃) [기준: 23±5℃]") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        val essTemp = essTempStr.toDoubleOrNull()
                        val essTempFault = essTemp != null && (essTemp < 18.0 || essTemp > 28.0)
                        AnimatedVisibility(visible = essTempFault) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFFFF3E0), shape = RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = "Temp Alert", tint = Color(0xFFEF6C00), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("⚠️ 경고: 실온 이탈(18~28℃ 범위를 벗어남). 배터리 열폭주 방지를 위한 냉난방기 점검이 강력 권장됩니다.", color = Color(0xFFEF6C00), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        FormCheckItem(label = "실내 환기 및 음압 공조 시스템 정상 가동 여부", checked = essVentilationOk, onCheckedChange = { essVentilationOk = it })
                    }
                }

                // BMS
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("2. BMS(배터리 관리시스템) 연동 기입", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        
                        OutlinedTextField(
                            value = essVoltStr,
                            onValueChange = { essVoltStr = it },
                            label = { Text("BMS 통합 전압 (V)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = essAmpStr,
                            onValueChange = { essAmpStr = it },
                            label = { Text("BMS 충방전 통합 전류 (A)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = essSocStr,
                            onValueChange = { essSocStr = it },
                            label = { Text("BMS SOC (충전율 %)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                PhotoUploadSlot(
                    label = "배터리 렉 외관 액누출 여부 및 단자 결선 상태 사진 (필수)",
                    isAttached = essPhotoAttached,
                    onClick = { essPhotoAttached = !essPhotoAttached }
                )
            }

            "FUEL_CELL" -> {
                Text("연료전지 안전성 검사항목", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("1. 가스 누출 및 안전 조치", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        FormCheckItem(label = "수소/도시가스 누출감지기 경보 연동 정상 작동", checked = fcGasDetectorOk, onCheckedChange = { fcGasDetectorOk = it })
                        FormCheckItem(label = "수소 공급/배관 연결부 가스 누출 실측 및 미세 점검 완료", checked = fcPipeOk, onCheckedChange = { fcPipeOk = it })
                    }
                }

                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("2. 계통 연동 통신 점검", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        FormCheckItem(label = "EMS 연계 원격 제어 통신 모듈 정상", checked = fcCommOk, onCheckedChange = { fcCommOk = it })
                        FormCheckItem(label = "비상 정지 버튼(EMG) 및 중앙 제어 모니터 정상", checked = fcDisplayOk, onCheckedChange = { fcDisplayOk = it })
                    }
                }
            }

            "HEAT_PUMP" -> {
                Text("히트펌프(EHP/GHP) 기계설비 성능검사", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                // COP Performance Calculator
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("1. AI 성능 성적계수(COP) 계산기", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Box(
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("실시간 자동연산", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        
                        OutlinedTextField(
                            value = hpInletTempStr,
                            onValueChange = { hpInletTempStr = it },
                            label = { Text("냉온수 배관 입구 온도 (℃)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = hpOutletTempStr,
                            onValueChange = { hpOutletTempStr = it },
                            label = { Text("냉온수 배관 출구 온도 (℃)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = hpFlowStr,
                            onValueChange = { hpFlowStr = it },
                            label = { Text("초음파 유량계 실측 유량 (m³/h)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Compute COP
                        val inlet = hpInletTempStr.toDoubleOrNull() ?: 0.0
                        val outlet = hpOutletTempStr.toDoubleOrNull() ?: 0.0
                        val flow = hpFlowStr.toDoubleOrNull() ?: 0.0
                        val deltaT = outlet - inlet

                        val cop = if (deltaT > 0 && flow > 0) {
                            (deltaT * flow * 0.12) + 2.1
                        } else {
                            0.0
                        }

                        val copFormatted = DecimalFormat("#.##").format(cop)

                        Divider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (cop < 2.5) Color(0xFFFFEBEE) else Color(0xFFE8F5E9),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("연산된 성적계수 (COP)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (cop < 2.5) "🚨 점검 권고 (효율 저하 발생)" else "✅ 우수 (에너지 절감 최적 규격)",
                                    fontSize = 11.sp,
                                    color = if (cop < 2.5) Color(0xFFC62828) else Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = if (cop > 0) "$copFormatted" else "온도 입력 요망",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (cop < 2.5) Color(0xFFC62828) else Color(0xFF2E7D32)
                            )
                        }
                    }
                }

                // GHP 특화 가스분석
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("2. GHP 배기가스 질소산화물 (NOx) 분석", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        
                        OutlinedTextField(
                            value = hpNoxStr,
                            onValueChange = { hpNoxStr = it },
                            label = { Text("배기가스 내 NOx 농도 측정값 (ppm) [법정 기준치: ≤ 50 ppm]") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        val nox = hpNoxStr.toDoubleOrNull() ?: 0.0
                        val isNoxFault = nox > 50.0

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isNoxFault) Color(0xFFFFEBEE) else Color(0xFFE8F5E9),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (isNoxFault) Icons.Default.Cancel else Icons.Default.CheckCircle,
                                contentDescription = "NOx Status",
                                tint = if (isNoxFault) Color(0xFFC62828) else Color(0xFF2E7D32),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = if (isNoxFault) "부적합 (대기환경보존법 규격 초과)" else "대기배출 안전 기준치 적합",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isNoxFault) Color(0xFFC62828) else Color(0xFF2E7D32)
                                )
                                if (isNoxFault) {
                                    Text("⚠️ 초과 알림: 흡기 화학세척 및 GHP 엔진오일 세트 교환 권고가 점검서에 포함됩니다.", fontSize = 10.sp, color = Color(0xFFC62828))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Action Submit
        Button(
            onClick = {
                // Determine Heatpump NOx Status
                val finalNoxStatus = if (asset.type == "HEAT_PUMP") {
                    val noxVal = hpNoxStr.toDoubleOrNull() ?: 0.0
                    if (noxVal > 50.0) "부적합" else "양호"
                } else null

                val finalCop = if (asset.type == "HEAT_PUMP") {
                    val inlet = hpInletTempStr.toDoubleOrNull() ?: 0.0
                    val outlet = hpOutletTempStr.toDoubleOrNull() ?: 0.0
                    val flow = hpFlowStr.toDoubleOrNull() ?: 0.0
                    val deltaT = outlet - inlet
                    if (deltaT > 0 && flow > 0) (deltaT * flow * 0.12) + 2.1 else 0.0
                } else null

                val eform = EFormEntity(
                    orderId = order.id,
                    evStatus = if (asset.type == "EV_CHARGER") "전선노출:${if (evWiresOk) "양호" else "부적합"},방수조치:${if (evWaterproofOk) "양호" else "부적합"},차량펜스:${if (evBarrierOk) "양호" else "부적합"},소화기:${if (evFireExtinguisherOk) "양호" else "부적합"}" else null,
                    evInsulationResistance = evInsulationStr.toDoubleOrNull(),
                    evGroundingResistance = evGroundingStr.toDoubleOrNull(),
                    solarVoltage = solarVoltStr.toDoubleOrNull(),
                    solarCurrent = solarAmpStr.toDoubleOrNull(),
                    solarRelayStatus = if (solarRelayOk) "양호" else "불량",
                    solarPowerQuality = solarQualityStr,
                    essTemp = essTempStr.toDoubleOrNull(),
                    essVentilation = if (essVentilationOk) "정상" else "점검요망",
                    essBmsVoltage = essVoltStr.toDoubleOrNull(),
                    essBmsCurrent = essAmpStr.toDoubleOrNull(),
                    essSoc = essSocStr.toDoubleOrNull(),
                    fcGasLeakStatus = if (fcGasDetectorOk) "정상 작동" else "오작동",
                    fcPipeStatus = if (fcPipeOk) "양호" else "가스 미세 누출",
                    fcCommStatus = if (fcCommOk) "양호" else "통신 불량",
                    fcDisplayStatus = if (fcDisplayOk) "양호" else "화면 불량",
                    hpInletTemp = hpInletTempStr.toDoubleOrNull(),
                    hpOutletTemp = hpOutletTempStr.toDoubleOrNull(),
                    hpWaterFlow = hpFlowStr.toDoubleOrNull(),
                    hpCop = finalCop,
                    hpNox = hpNoxStr.toDoubleOrNull(),
                    hpNoxStatus = finalNoxStatus,
                    pdfReportPath = "REPORT_PDF_order_${order.id}.pdf"
                )
                onSubmit(eform)
            },
            modifier = Modifier.fillMaxWidth().testTag("submit_eform_form_button"),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Default.DoneAll, contentDescription = "Submit")
            Spacer(modifier = Modifier.width(6.dp))
            Text("전산 기록표 최종 서명 및 제출", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun FormCheckItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun PhotoUploadSlot(
    label: String,
    isAttached: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isAttached) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                if (isAttached) Icons.Default.CheckCircle else Icons.Default.CameraAlt,
                contentDescription = "Camera",
                tint = if (isAttached) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isAttached) "✅ 사진 촬영 증빙 완료" else label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isAttached) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
