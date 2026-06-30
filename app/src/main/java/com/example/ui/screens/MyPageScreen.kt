package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CertEntity
import com.example.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPageScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val role by viewModel.currentUserRole.collectAsState()
    val user by viewModel.currentUser.collectAsState()
    val certs by viewModel.inspectorCerts.collectAsState()

    var showRenewDialog by remember { mutableStateOf<CertEntity?>(null) }
    var showDemoSuccessAlert by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("마이페이지 및 QC 관리", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.resetToDemoData()
                            showDemoSuccessAlert = true
                        },
                        modifier = Modifier.testTag("reset_demo_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset Demo", tint = MaterialTheme.colorScheme.primary)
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
            // Profile Summary Header Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Avatar placeholder
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (role == "OWNER") Icons.Default.Person else Icons.Default.Engineering,
                                contentDescription = "Profile Avatar",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user?.name ?: "김민수 대표",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = if (role == "OWNER") "소유주 및 기업회원 | 사업자자격 필" else "검증된 전문점검기사 | Level: ${user?.level ?: "Pro"}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (role == "INSPECTOR") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = "Rating", tint = Color(0xFFFBC02D), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${user?.rating ?: 5.0} (${user?.ratingCount ?: 1}건 점검완료)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (role == "OWNER") {
                // Owner settings
                item {
                    Text("안전 관리 및 과금 결제 정보", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column {
                            SettingsListItem(
                                icon = Icons.Default.CreditCard,
                                title = "등록된 결제용 법인 카드",
                                subtitle = "신한카드 (****-****-1290-3498) 등록 완료",
                                onClick = {}
                            )
                            Divider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsListItem(
                                icon = Icons.Default.ReceiptLong,
                                title = "세금계산서 및 영수증 증빙",
                                subtitle = "siberialaw@gmail.com 자동 발행 설정",
                                onClick = {}
                            )
                            Divider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsListItem(
                                icon = Icons.Default.AssignmentInd,
                                title = "소유주 가입 사업자등록증 정보",
                                subtitle = "등록번호: ${user?.businessNumber ?: "123-45-67890"} (승인 완료)",
                                onClick = {}
                            )
                        }
                    }
                }

            } else {
                // Inspector settings (MANDATORY CERTIFICATIONS & CALIBRATIONS)
                item {
                    Text("국가기술자격증 승인 현황", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Verified, contentDescription = "Verified", tint = Color(0xFF2E7D32), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("전기기사 (한국산업인력공단 승인완료)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Verified, contentDescription = "Verified", tint = Color(0xFF2E7D32), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("기계설비유지관리자 (국토교통부 승인완료)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Verified, contentDescription = "Verified", tint = Color(0xFF2E7D32), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("소방안전관리자 1급 (소방청 승인완료)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                item {
                    Column {
                        Text("법정 필수 계측 장비 KOLAS 교정 성적서 관리", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("⚠️ 장비교정 유효기간 만료 시 관련 Tier 오더 선착순 수락이 즉시 차단됩니다. (만료된 항목을 클릭하여 갱신하세요)", fontSize = 11.sp, color = MaterialTheme.colorScheme.error, lineHeight = 16.sp)
                    }
                }

                items(certs) { cert ->
                    CalibrationCertItem(
                        cert = cert,
                        onClick = { showRenewDialog = cert }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("지급 정산 계좌 관리", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        SettingsListItem(
                            icon = Icons.Default.AccountBalanceWallet,
                            title = "기사 정산용 계좌 지정",
                            subtitle = "우리은행 (1002-384-993201) 예금주: 이영희",
                            onClick = {}
                        )
                    }
                }
            }

            // Version info B2B footer
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("세이프체크 프로 v1.0.4 - B2B 관공서 제출 대행 플랫폼", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    Text("산업통상자원부 고시 전기안전공사 승인 템플릿 완비", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                }
            }
        }
    }

    if (showRenewDialog != null) {
        RenewCertDialog(
            cert = showRenewDialog!!,
            onDismiss = { showRenewDialog = null },
            onRenew = { certId, newCertNo, newExpiry ->
                viewModel.renewCertificate(certId, newCertNo, newExpiry)
                showRenewDialog = null
            }
        )
    }

    if (showDemoSuccessAlert) {
        AlertDialog(
            onDismissRequest = { showDemoSuccessAlert = false },
            title = { Text("데모 데이터 초기화 성공") },
            text = { Text("어플리케이션 내 저장소 및 데이터베이스가 최초 기획 사양의 모범 시연용 상태로 안전하게 롤백 초기화 완료되었습니다.") },
            confirmButton = {
                Button(onClick = { showDemoSuccessAlert = false }) { Text("확인") }
            }
        )
    }
}

@Composable
fun SettingsListItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = "Details", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
    }
}

@Composable
fun CalibrationCertItem(
    cert: CertEntity,
    onClick: () -> Unit
) {
    val isExpired = cert.status == "EXPIRED"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isExpired) Color(0xFFFFEBEE) else MaterialTheme.colorScheme.surface
        ),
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
                    .size(40.dp)
                    .background(
                        if (isExpired) Color(0xFFFFCDD2) else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isExpired) Icons.Default.ReportProblem else Icons.Default.Analytics,
                    contentDescription = cert.deviceName,
                    tint = if (isExpired) Color(0xFFC62828) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(cert.deviceName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("인증번호: ${cert.certNumber}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "차기교정만료일: ${cert.expiryDate}",
                    fontSize = 11.sp,
                    color = if (isExpired) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isExpired) FontWeight.Bold else FontWeight.Normal
                )
            }

            Box(
                modifier = Modifier
                    .background(
                        if (isExpired) Color(0xFFC62828) else Color(0xFF2E7D32),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isExpired) "교정 만료" else "검정 합격",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RenewCertDialog(
    cert: CertEntity,
    onDismiss: () -> Unit,
    onRenew: (Int, String, String) -> Unit
) {
    var certNumber by remember { mutableStateOf(cert.certNumber) }
    var expiryDate by remember { mutableStateOf("2027-06-29") } // Auto renew 1 year from now!

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("[교정 성적서 정보 등록/갱신]", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${cert.deviceName}의 최신 KOLAS 국가공인 성적서 사진 촬영 및 교정 유효 기한을 입력하여 주십시오.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = certNumber,
                    onValueChange = { certNumber = it },
                    label = { Text("KOLAS 성적서 번호") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = expiryDate,
                    onValueChange = { expiryDate = it },
                    label = { Text("차기 교정 만료일 (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Virtual Camera clicker
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFE8F5E9), shape = RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Camera", tint = Color(0xFF2E7D32))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("✅ 성적서 사본 업로드 완료 (KOLAS-STAMP-OK)", color = Color(0xFF2E7D32), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onRenew(cert.id, certNumber, expiryDate)
                }
            ) {
                Text("인증 갱신 승인")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}
