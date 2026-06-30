package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onNavigateToChat: (Int) -> Unit,
    onNavigateToEForm: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val role by viewModel.currentUserRole.collectAsState()
    val user by viewModel.currentUser.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageOfRole(role),
                            contentDescription = "Role Icon",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (role == "OWNER") "세이프체크 (소유주)" else "세이프체크 (점검원)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                },
                actions = {
                    // Demo switch button floating
                    Button(
                        onClick = { viewModel.switchRole() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.padding(end = 8.dp).testTag("role_switch_button")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Role Change", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("역할 전환", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp)
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (role == "OWNER") {
                OwnerHomeContent(
                    viewModel = viewModel,
                    user = user,
                    onNavigateToChat = onNavigateToChat
                )
            } else {
                InspectorHomeContent(
                    viewModel = viewModel,
                    user = user,
                    onNavigateToChat = onNavigateToChat,
                    onNavigateToEForm = onNavigateToEForm
                )
            }
        }
    }
}

private fun imageOfRole(role: String): androidx.compose.ui.graphics.vector.ImageVector {
    return if (role == "OWNER") Icons.Default.Business else Icons.Default.Engineering
}

@Composable
fun OwnerHomeContent(
    viewModel: MainViewModel,
    user: com.example.data.UserEntity?,
    onNavigateToChat: (Int) -> Unit
) {
    val assets by viewModel.allAssets.collectAsState()
    val orders by viewModel.ownerOrdersList.collectAsState()
    
    // Dialog state for requesting manual inspection
    var showRequestDialog by remember { mutableStateOf(false) }

    val formattedWallet = NumberFormat.getNumberInstance(Locale.KOREA).format(user?.wallet ?: 0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Text(
                        text = "안전관리자 파트너",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${user?.name ?: "김민수 대표"}님, 환영합니다",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "에스크로 예치 지갑 잔액",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "${formattedWallet}원",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Legal Status Dashboard
        item {
            Text(
                text = "내 시설 법정 안전 관리 현황",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            // Calculated statistics
            val dangerCount = orders.count { it.status == "PENDING_MATCH" }
            val warningCount = orders.count { it.status == "MATCHED" }
            val normalCount = assets.size - dangerCount - warningCount

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatusStatCard(
                    title = "정상 관리",
                    count = normalCount.coerceAtLeast(0),
                    color = Color(0xFF2E7D32),
                    icon = Icons.Default.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
                StatusStatCard(
                    title = "매칭 진행중",
                    count = warningCount,
                    color = Color(0xFFEF6C00),
                    icon = Icons.Default.Sync,
                    modifier = Modifier.weight(1f)
                )
                StatusStatCard(
                    title = "점검 필요 (D-30)",
                    count = dangerCount,
                    color = Color(0xFFC62828),
                    icon = Icons.Default.Warning,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Next Scheduled Inspections (Legal Scheduler alerts)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "다가오는 법정 의무 점검 일정",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(
                    onClick = { showRequestDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("request_inspection_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Request", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("점검 요청", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        val pendingJobs = orders.filter { it.status == "PENDING_MATCH" || it.status == "MATCHED" || it.status == "INSPECTED" }
        if (pendingJobs.isEmpty()) {
            item {
                EmptyStateCard(
                    message = "등록된 의무 점검 일정이 없습니다.\n새로운 설비를 등록하면 법정 주기에 맞춰 자동 스케줄링됩니다.",
                    icon = Icons.Default.CalendarToday
                )
            }
        } else {
            items(pendingJobs) { order ->
                OrderAlertItem(
                    order = order,
                    asset = assets.find { it.id == order.assetId },
                    onAction = {
                        if (order.status == "INSPECTED") {
                            // Can approve payment & report
                            viewModel.setSelectedTab(1) // Move to Assets/Orders
                        } else if (order.status == "MATCHED") {
                            // Active chat
                            onNavigateToChat(order.id)
                        } else {
                            viewModel.setSelectedTab(1)
                        }
                    }
                )
            }
        }
    }

    if (showRequestDialog) {
        RequestInspectionDialog(
            assets = assets,
            onDismiss = { showRequestDialog = false },
            onSubmit = { assetId, scheduleType, price, date, title, desc ->
                viewModel.requestCustomInspection(assetId, scheduleType, price, date, title, desc)
                showRequestDialog = false
            }
        )
    }
}

@Composable
fun InspectorHomeContent(
    viewModel: MainViewModel,
    user: com.example.data.UserEntity?,
    onNavigateToChat: (Int) -> Unit,
    onNavigateToEForm: (Int) -> Unit
) {
    val pendingMatches by viewModel.pendingOrdersList.collectAsState()
    val myOrders by viewModel.inspectorOrdersList.collectAsState()
    val certs by viewModel.inspectorCerts.collectAsState()

    val formattedEarnings = NumberFormat.getNumberInstance(Locale.KOREA).format(user?.wallet ?: 0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcoming & Earnings Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "전문 안전 진단 파트너",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${user?.name ?: "이영희 기사"}님",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        // Level chip
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "등급: ${user?.level ?: "Pro"}",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Divider(color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "총 인출 가능 금액 (지갑)",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "${formattedEarnings}원",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Urgent Pending Match Orders (SMAXH 10km concept)
        item {
            Text(
                text = "내 주변 긴급 수락 대기 오더 (반경 10km 이내)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (pendingMatches.isEmpty()) {
            item {
                EmptyStateCard(
                    message = "주변에 대기 중인 법정 안전점검 콜이 없습니다.\n지역 설정을 넓히거나 다른 분야 자격증을 추가 등록하세요.",
                    icon = Icons.Default.Check
                )
            }
        } else {
            items(pendingMatches) { order ->
                // Check if any required certification is invalid
                val certExpiredMsg = getExpiredCertWarning(order.title, certs)

                PendingCallItem(
                    order = order,
                    certExpiredWarning = certExpiredMsg,
                    onAccept = {
                        if (certExpiredMsg == null) {
                            viewModel.acceptOrder(order.id)
                        }
                    }
                )
            }
        }

        // Active Tasks
        item {
            Text(
                text = "내 진행 중인 배정 점검 업무",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        val activeJobs = myOrders.filter { it.status == "MATCHED" || it.status == "INSPECTED" }
        if (activeJobs.isEmpty()) {
            item {
                EmptyStateCard(
                    message = "현재 진행 중인 점검 프로젝트가 없습니다.\n대기 중인 오더 콜을 수락하여 매칭을 완료하세요.",
                    icon = Icons.Default.DirectionsRun
                )
            }
        } else {
            items(activeJobs) { order ->
                ActiveJobItem(
                    order = order,
                    onChat = { onNavigateToChat(order.id) },
                    onWriteForm = { onNavigateToEForm(order.id) }
                )
            }
        }
    }
}

// Check expiration block logic
fun getExpiredCertWarning(orderTitle: String, certs: List<com.example.data.CertEntity>): String? {
    if (orderTitle.contains("GHP") || orderTitle.contains("히트펌프") || orderTitle.contains("가스")) {
        // Needs 연소가스분석기
        val gasCert = certs.find { it.deviceName == "연소가스분석기" }
        if (gasCert == null) {
            return "법정 장비 [연소가스분석기] 교정 성적서 등록이 필요합니다."
        }
        if (gasCert.status == "EXPIRED") {
            return "연소가스분석기 교정성적서가 유효기간 만료(${gasCert.expiryDate})되어 점검 수락이 차단되었습니다. 마이페이지에서 갱신하세요."
        }
    }
    return null
}

@Composable
fun StatusStatCard(
    title: String,
    count: Int,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text("$count", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun OrderAlertItem(
    order: OrderEntity,
    asset: AssetEntity?,
    onAction: () -> Unit
) {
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
                Box(
                    modifier = Modifier
                        .background(
                            when(order.status) {
                                "PENDING_MATCH" -> Color(0xFFFFEBEE)
                                "MATCHED" -> Color(0xFFFFF3E0)
                                else -> Color(0xFFE8F5E9)
                            },
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when(order.status) {
                            "PENDING_MATCH" -> "매칭 매기중"
                            "MATCHED" -> "기사 매칭 완료"
                            "INSPECTED" -> "점검완료 (결제 대기)"
                            else -> "정산 완료"
                        },
                        fontSize = 11.sp,
                        color = when(order.status) {
                            "PENDING_MATCH" -> Color(0xFFC62828)
                            "MATCHED" -> Color(0xFFEF6C00)
                            else -> Color(0xFF2E7D32)
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "D-Day: ${order.dueDate}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = order.title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "위치: ${asset?.address ?: "성산동 관리 지점"}",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when(order.status) {
                        "INSPECTED" -> MaterialTheme.colorScheme.primary
                        "MATCHED" -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = when(order.status) {
                        "INSPECTED" -> MaterialTheme.colorScheme.onPrimary
                        "MATCHED" -> MaterialTheme.colorScheme.onSecondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            ) {
                Text(
                    text = when(order.status) {
                        "INSPECTED" -> "리포트 승인 및 예치금 결제"
                        "MATCHED" -> "담당 기사와 실시간 채팅 조율"
                        else -> "매칭 현황 확인"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun PendingCallItem(
    order: OrderEntity,
    certExpiredWarning: String?,
    onAccept: () -> Unit
) {
    val formattedPrice = NumberFormat.getNumberInstance(Locale.KOREA).format(order.price)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (certExpiredWarning != null) MaterialTheme.colorScheme.surface.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surface
        ),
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
                Box(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = order.scheduledType,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "콜 요금: ${formattedPrice}원",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = order.title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = order.description,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (certExpiredWarning != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFEBEE), shape = RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, contentDescription = "Blocked", tint = Color(0xFFC62828), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = certExpiredWarning,
                        color = Color(0xFFC62828),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onAccept,
                modifier = Modifier.fillMaxWidth().testTag("accept_call_button_${order.id}"),
                enabled = certExpiredWarning == null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("선착순 안전점검 콜 수락", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ActiveJobItem(
    order: OrderEntity,
    onChat: () -> Unit,
    onWriteForm: () -> Unit
) {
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
                Box(
                    modifier = Modifier
                        .background(
                            if (order.status == "INSPECTED") Color(0xFFE8F5E9) else Color(0xFFFFF3E0),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (order.status == "INSPECTED") "서류 최종 승인 대기" else "점검 대기중",
                        fontSize = 11.sp,
                        color = if (order.status == "INSPECTED") Color(0xFF2E7D32) else Color(0xFFEF6C00),
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "점검 기한: ${order.dueDate}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = order.title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onChat,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Chat", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("대표님 연락")
                }
                
                Button(
                    onClick = onWriteForm,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (order.status == "INSPECTED") MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                        contentColor = if (order.status == "INSPECTED") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Default.Assignment, contentDescription = "Form", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (order.status == "INSPECTED") "리포트 수정" else "E-Form 작성")
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    message: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = "Empty",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestInspectionDialog(
    assets: List<AssetEntity>,
    onDismiss: () -> Unit,
    onSubmit: (Int, String, Int, String, String, String) -> Unit
) {
    var selectedAssetIndex by remember { mutableStateOf(0) }
    var selectedType by remember { mutableStateOf("월차") }
    var priceInput by remember { mutableStateOf("300000") }
    var dateInput by remember { mutableStateOf("2026-07-15") }
    var titleInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }

    val schedules = listOf("월차", "분기", "반기", "연차", "정기검사")

    if (assets.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("알림") },
            text = { Text("시설 탭에서 먼저 점검을 의뢰할 시설물(EV 충전기, 태양광 등)을 등록해 주세요.") },
            confirmButton = {
                Button(onClick = onDismiss) { Text("확인") }
            }
        )
        return
    }

    // Pre-fill title based on selection
    LaunchedEffect(selectedAssetIndex, selectedType) {
        val asset = assets.getOrNull(selectedAssetIndex)
        if (asset != null) {
            titleInput = "${asset.name} 법정 ${selectedType} 안전점검"
            descInput = "${asset.name} 시설물에 대한 법령 준수 의무 ${selectedType} 점검 업무입니다."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("스마트 법정 안전점검 의뢰", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Asset Picker
                Text("점검 대상 시설물 선택", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Box(modifier = Modifier.fillMaxWidth()) {
                    var expanded by remember { mutableStateOf(false) }
                    OutlinedButton(
                        onClick = { expanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(assets[selectedAssetIndex].name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        assets.forEachIndexed { idx, asset ->
                            DropdownMenuItem(
                                text = { Text(asset.name) },
                                onClick = {
                                    selectedAssetIndex = idx
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                // Schedule Type
                Text("의무 구분", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    schedules.forEach { s ->
                        FilterChip(
                            selected = selectedType == s,
                            onClick = { selectedType = s },
                            label = { Text(s, fontSize = 11.sp) }
                        )
                    }
                }

                // Call Pricing
                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { priceInput = it },
                    label = { Text("의뢰 점검 요금 (원)") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Date
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it },
                    label = { Text("희망 점검 완료일 (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Title
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("오더 제목") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Desc
                OutlinedTextField(
                    value = descInput,
                    onValueChange = { descInput = it },
                    label = { Text("특이사항 및 점검 설명") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceInput.toIntOrNull() ?: 300000
                    onSubmit(assets[selectedAssetIndex].id, selectedType, price, dateInput, titleInput, descInput)
                }
            ) {
                Text("콜 오더 올리기", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}
