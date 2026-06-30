package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AssetEntity
import com.example.data.OrderEntity
import com.example.ui.MainViewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetOrderScreen(
    viewModel: MainViewModel,
    onNavigateToChat: (Int) -> Unit,
    onNavigateToEForm: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val role by viewModel.currentUserRole.collectAsState()
    val assets by viewModel.allAssets.collectAsState()
    val ownerOrders by viewModel.ownerOrdersList.collectAsState()
    val inspectorOrders by viewModel.inspectorOrdersList.collectAsState()

    var showAddAssetDialog by remember { mutableStateOf(false) }
    var selectedReportPath by remember { mutableStateOf<String?>(null) }

    // State for Simulating Late Arrival
    var simulateLateArrival by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (role == "OWNER") "내 시설 및 점검 이력" else "내 점검 스케줄 & 기록표", fontWeight = FontWeight.Bold) },
                actions = {
                    if (role == "OWNER") {
                        Button(
                            onClick = { showAddAssetDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(end = 8.dp).testTag("add_asset_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Asset", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("시설 추가", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // GPS Simulator toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .background(
                                    if (simulateLateArrival) Color(0xFFFFEBEE) else Color(0xFFE8F5E9),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { simulateLateArrival = !simulateLateArrival }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                if (simulateLateArrival) Icons.Default.TimerOff else Icons.Default.Timer,
                                contentDescription = "GPS Simulator",
                                tint = if (simulateLateArrival) Color(0xFFC62828) else Color(0xFF2E7D32),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (simulateLateArrival) "GPS 지각 시뮬레이션 ON" else "실시간 GPS 정상 도착",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (simulateLateArrival) Color(0xFFC62828) else Color(0xFF2E7D32)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp)
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (role == "OWNER") {
                // 1. Owner view of Assets
                item {
                    Text(
                        text = "등록된 보유 안전 관리 시설물",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (assets.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp))
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("등록된 시설물이 없습니다. 상단의 [시설 추가]를 통해 아파트 충전소, 태양광 발전소, GHP 기계실 등을 등록하세요.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    items(assets) { asset ->
                        AssetCard(asset)
                    }
                }

                // 2. Owner's order tracking and Report approval
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "법정 점검 진행 및 에스크로 결제 정산",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (ownerOrders.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp))
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("점검 이력이 없습니다.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(ownerOrders) { order ->
                        OwnerOrderCard(
                            order = order,
                            assetName = assets.find { it.id == order.assetId }?.name ?: "지정 시설물",
                            onApprove = { viewModel.approvePayment(order.id) },
                            onChat = { onNavigateToChat(order.id) },
                            onViewReport = { selectedReportPath = "${order.title} 안전점검결과서.pdf" }
                        )
                    }
                }

            } else {
                // 3. Inspector's schedules
                item {
                    Text(
                        text = "배정된 법정 안전점검 일정 (스마트 캘린더)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                val ongoingJobs = inspectorOrders.filter { it.status == "MATCHED" || it.status == "INSPECTED" }
                val completedJobs = inspectorOrders.filter { it.status == "COMPLETED" }

                if (ongoingJobs.isEmpty() && completedJobs.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp))
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("현재 배정된 일정이 없습니다. 홈 화면에서 유휴 점검 코더를 수락해 매칭을 개시하세요.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                }

                if (ongoingJobs.isNotEmpty()) {
                    item {
                        Text("진행중인 점검 (E-Form 기록 작성 대상)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    items(ongoingJobs) { order ->
                        InspectorJobCard(
                            order = order,
                            onChat = { onNavigateToChat(order.id) },
                            onEForm = { onNavigateToEForm(order.id) },
                            simulateLateArrival = simulateLateArrival
                        )
                    }
                }

                if (completedJobs.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("정산 완료된 업무 이력", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    }
                    items(completedJobs) { order ->
                        InspectorCompletedJobCard(order)
                    }
                }
            }
        }
    }

    if (showAddAssetDialog) {
        AddAssetDialog(
            onDismiss = { showAddAssetDialog = false },
            onAdd = { name, type, capacity, installDate, address ->
                viewModel.addAsset(name, type, capacity, installDate, address)
                showAddAssetDialog = false
            }
        )
    }

    if (selectedReportPath != null) {
        AlertDialog(
            onDismissRequest = { selectedReportPath = null },
            icon = { Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = Color(0xFFC73E3E), modifier = Modifier.size(36.dp)) },
            title = { Text("관공서 제출용 공인 직무고시 리포트", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("파일명: $selectedReportPath", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("전자서명: 세이프체크(주) 제 2026-993A호 공인인증 필", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("본 디지털 양식은 산업통상자원부 법정 정밀안전점검 별지 제7호, 제12호 서식을 100% 만족하며 공인 전자기록물 보관소에 안전하게 등록되어 관공서(구청/한국전기안전공사) 정기 수검 시 모바일로 즉시 제시 가능합니다.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 16.sp)
                }
            },
            confirmButton = {
                Button(onClick = { selectedReportPath = null }) { Text("확인") }
            }
        )
    }
}

@Composable
fun AssetCard(asset: AssetEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when(asset.type) {
                        "EV_CHARGER" -> Icons.Default.EvStation
                        "SOLAR" -> Icons.Default.LightMode
                        "ESS" -> Icons.Default.BatteryChargingFull
                        "FUEL_CELL" -> Icons.Default.ElectricCar // represents energy fuel
                        else -> Icons.Default.LocalFireDepartment
                    },
                    contentDescription = asset.type,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(asset.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text("종류: ${getAssetTypeName(asset.type)} | 용량: ${asset.capacity}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("주소: ${asset.address}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

fun getAssetTypeName(type: String): String {
    return when(type) {
        "EV_CHARGER" -> "전기차 충전소"
        "SOLAR" -> "옥상 태양광"
        "ESS" -> "에너지 저장소(ESS)"
        "FUEL_CELL" -> "연료 전지"
        "HEAT_PUMP" -> "히트펌프(EHP/GHP)"
        else -> "일반 에너지설비"
    }
}

@Composable
fun OwnerOrderCard(
    order: OrderEntity,
    assetName: String,
    onApprove: () -> Unit,
    onChat: () -> Unit,
    onViewReport: () -> Unit
) {
    val formattedPrice = NumberFormat.getNumberInstance(Locale.KOREA).format(order.price)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.scheduledType,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )

                Text(
                    text = when(order.status) {
                        "PENDING_MATCH" -> "매칭 진행 대기중"
                        "MATCHED" -> "전문 기사 현장 매칭완료"
                        "INSPECTED" -> "점검 완료 (승인 대기)"
                        "COMPLETED" -> "정산 완료"
                        else -> order.status
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = when(order.status) {
                        "PENDING_MATCH" -> MaterialTheme.colorScheme.error
                        "MATCHED" -> MaterialTheme.colorScheme.tertiary
                        "INSPECTED" -> Color(0xFF2E7D32)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(order.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text("대상: $assetName", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("예치금: ${formattedPrice}원", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

            if (order.penaltyApplied && order.status == "INSPECTED") {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "🚨 점검원 지각 페널티가 확인되어 총액의 10% 감액 조율 정산 대상입니다.",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (order.status == "MATCHED" || order.status == "INSPECTED") {
                    OutlinedButton(
                        onClick = onChat,
                        modifier = Modifier.weight(1.0f)
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = "Chat", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("채팅 조율", fontSize = 12.sp)
                    }
                }

                if (order.status == "INSPECTED") {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier.weight(1.5f).testTag("approve_and_pay_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("E-Form 승인 & 대금 이체", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (order.status == "COMPLETED") {
                    Button(
                        onClick = onViewReport,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("서명 날인된 공인 PDF 보고서 열기")
                    }
                }
            }
        }
    }
}

@Composable
fun InspectorJobCard(
    order: OrderEntity,
    onChat: () -> Unit,
    onEForm: () -> Unit,
    simulateLateArrival: Boolean
) {
    val formattedPrice = NumberFormat.getNumberInstance(Locale.KOREA).format(order.price)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.scheduledType,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )

                Text(
                    text = if (order.status == "INSPECTED") "작성 완료 (승인 대기)" else "E-Form 미작성",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (order.status == "INSPECTED") Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(order.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text("점검 마감일: ${order.dueDate}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("정산 정가 금액: ${formattedPrice}원", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

            if (simulateLateArrival && order.status != "INSPECTED") {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFEBEE), shape = RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.PriorityHigh, contentDescription = "Late", tint = Color(0xFFC62828), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("시뮬레이션: 지각 제출로 설정되었습니다 (정산 시 10% 감액 페널티 적용)", color = Color(0xFFC62828), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onChat,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Chat", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("소유주 채팅", fontSize = 12.sp)
                }

                Button(
                    onClick = onEForm,
                    modifier = Modifier.weight(1.2f).testTag("write_eform_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (order.status == "INSPECTED") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Default.Assignment, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (order.status == "INSPECTED") "기록서 보기/수정" else "E-Form 점검 시작", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun InspectorCompletedJobCard(order: OrderEntity) {
    val formattedPrice = NumberFormat.getNumberInstance(Locale.KOREA).format(order.price)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.scheduledType,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )

                Text(
                    text = "정산 완료",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E7D32)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(order.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
            Spacer(modifier = Modifier.height(2.dp))
            Text("지급 정산액: ${formattedPrice}원", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF2E7D32))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAssetDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("EV_CHARGER") }
    var capacity by remember { mutableStateOf("") }
    var installDate by remember { mutableStateOf("2024-06-29") }
    var address by remember { mutableStateOf("") }

    var isOcrScanning by remember { mutableStateOf(false) }

    val types = listOf(
        Pair("EV_CHARGER", "전기차 충전소"),
        Pair("SOLAR", "옥상 태양광"),
        Pair("ESS", "에너지 저장소(ESS)"),
        Pair("FUEL_CELL", "연료전지실"),
        Pair("HEAT_PUMP", "히트펌프(GHP)")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("신규 법정 대상 시설물 등록", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // OCR auto-scan simulated button
                Button(
                    onClick = {
                        isOcrScanning = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                    modifier = Modifier.fillMaxWidth().testTag("ocr_auto_scan_button")
                ) {
                    Icon(Icons.Default.DocumentScanner, contentDescription = "OCR")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("사업자등록증 OCR 가입 정보 가져오기", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (isOcrScanning) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFE8F5E9), shape = RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Column {
                            Text("✅ OCR 스캔 성공!", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("사업자명: 주식회사 에코안전개발\n주소: 서울시 마포구 신촌로 25\n용량: 법정 점검 대상 규격 자동 계산 적용 완료.", color = Color(0xFF2E7D32), fontSize = 11.sp)
                        }
                    }
                    
                    // Trigger automated fill mock data
                    LaunchedEffect(Unit) {
                        name = "마포 신촌빌딩 전기차 충전소"
                        selectedType = "EV_CHARGER"
                        capacity = "50kW 5대"
                        address = "서울시 마포구 신촌로 25"
                    }
                }

                Divider()

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("시설물 명칭 (예: 마포 래미안 충전소)") },
                    modifier = Modifier.fillMaxWidth().testTag("asset_name_input")
                )

                // Dropdown for type
                Text("에너지 설비 종류", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Column {
                    types.forEach { (typeKey, typeLabel) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedType = typeKey }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = selectedType == typeKey,
                                onClick = { selectedType = typeKey }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(typeLabel, fontSize = 13.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = capacity,
                    onValueChange = { capacity = it },
                    label = { Text("설치 용량 (예: 100kW, 50kWh)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = installDate,
                    onValueChange = { installDate = it },
                    label = { Text("최초 설치일 (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("설치 주소") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onAdd(name, selectedType, capacity, installDate, address)
                    }
                }
            ) {
                Text("시설 등록 완료", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}
