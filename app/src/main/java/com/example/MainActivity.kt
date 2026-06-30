package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.OrderEntity
import com.example.ui.MainViewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: MainViewModel = viewModel()
                
                // Navigation States
                val selectedTab by viewModel.selectedTab.collectAsState()
                
                // Deep navigation state (Sub-views)
                var activeChatId by remember { mutableStateOf<Int?>(null) }
                var activeEFormId by remember { mutableStateOf<Int?>(null) }

                Scaffold(
                    bottomBar = {
                        // Render bottom navigation only if we are not deep in Chat details or EForm writer
                        if (activeChatId == null && activeEFormId == null) {
                            BottomNavigationBar(
                                selectedIndex = selectedTab,
                                onTabSelected = { index ->
                                    viewModel.setSelectedTab(index)
                                }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AnimatedContent(
                            targetState = NavigationState(selectedTab, activeChatId, activeEFormId),
                            transitionSpec = {
                                fadeIn().togetherWith(fadeOut())
                            },
                            label = "MainScreenTransition"
                        ) { state ->
                            when {
                                state.eformId != null -> {
                                    EFormScreen(
                                        viewModel = viewModel,
                                        orderId = state.eformId,
                                        simulateLateArrival = false, // Controlled by toggle on Order tab
                                        onBack = { activeEFormId = null }
                                    )
                                }
                                state.chatId != null -> {
                                    ChatScreen(
                                        viewModel = viewModel,
                                        orderId = state.chatId,
                                        onBack = { activeChatId = null }
                                    )
                                }
                                else -> {
                                    when (state.tabIndex) {
                                        0 -> HomeScreen(
                                            viewModel = viewModel,
                                            onNavigateToChat = { id -> activeChatId = id },
                                            onNavigateToEForm = { id -> activeEFormId = id }
                                        )
                                        1 -> AssetOrderScreen(
                                            viewModel = viewModel,
                                            onNavigateToChat = { id -> activeChatId = id },
                                            onNavigateToEForm = { id -> activeEFormId = id }
                                        )
                                        2 -> MessageCenterScreen(
                                            viewModel = viewModel,
                                            onNavigateToChat = { id -> activeChatId = id }
                                        )
                                        3 -> MyPageScreen(
                                            viewModel = viewModel
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Data holder to track reactive navigation transitions cleanly
data class NavigationState(
    val tabIndex: Int,
    val chatId: Int?,
    val eformId: Int?
)

@Composable
fun BottomNavigationBar(
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit
) {
    NavigationBar(
        tonalElevation = 8.dp,
        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        NavigationBarItem(
            selected = selectedIndex == 0,
            onClick = { onTabSelected(0) },
            icon = {
                Icon(
                    imageVector = if (selectedIndex == 0) Icons.Filled.Home else Icons.Outlined.Home,
                    contentDescription = "Home"
                )
            },
            label = { Text("홈", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("nav_tab_home")
        )
        
        NavigationBarItem(
            selected = selectedIndex == 1,
            onClick = { onTabSelected(1) },
            icon = {
                Icon(
                    imageVector = if (selectedIndex == 1) Icons.Filled.Assignment else Icons.Outlined.Assignment,
                    contentDescription = "Schedules"
                )
            },
            label = { Text("시설/오더", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("nav_tab_assets")
        )
        
        NavigationBarItem(
            selected = selectedIndex == 2,
            onClick = { onTabSelected(2) },
            icon = {
                BadgedBox(
                    badge = {
                        Badge(containerColor = MaterialTheme.colorScheme.primary) { Text("1", color = Color.White) }
                    }
                ) {
                    Icon(
                        imageVector = if (selectedIndex == 2) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Messages"
                    )
                }
            },
            label = { Text("메시지", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("nav_tab_chat")
        )
        
        NavigationBarItem(
            selected = selectedIndex == 3,
            onClick = { onTabSelected(3) },
            icon = {
                Icon(
                    imageVector = if (selectedIndex == 3) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle,
                    contentDescription = "MyPage"
                )
            },
            label = { Text("마이페이지", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("nav_tab_mypage")
        )
    }
}

// Sub-Tab 2 Screen: Chat list hub
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageCenterScreen(
    viewModel: MainViewModel,
    onNavigateToChat: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val role by viewModel.currentUserRole.collectAsState()
    val ownerOrders by viewModel.ownerOrdersList.collectAsState()
    val inspectorOrders by viewModel.inspectorOrdersList.collectAsState()

    val chatList = if (role == "OWNER") {
        ownerOrders.filter { it.status == "MATCHED" || it.status == "INSPECTED" || it.status == "COMPLETED" }
    } else {
        inspectorOrders.filter { it.status == "MATCHED" || it.status == "INSPECTED" || it.status == "COMPLETED" }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("안심 메신저 보관함", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp)
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Safety badge notice
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = "Security", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "개인정보(휴대폰 번호, 이름) 노출 없이 안심하고 대화하세요.",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (chatList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.ChatBubbleOutline, contentDescription = "No Chats", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("활성화된 안심 채팅 채널이 없습니다.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(chatList) { order ->
                        ChatRoomListItem(
                            order = order,
                            role = role,
                            onClick = { onNavigateToChat(order.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatRoomListItem(
    order: OrderEntity,
    role: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Forum,
                    contentDescription = "Chat room",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (role == "OWNER") "이영희 전기기사 (점검원)" else "김민수 대표 (소유주)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    
                    Box(
                        modifier = Modifier
                            .background(
                                when (order.status) {
                                    "MATCHED" -> Color(0xFFFFF3E0)
                                    "INSPECTED" -> Color(0xFFE8F5E9)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = when(order.status) {
                                "MATCHED" -> "일정조율중"
                                "INSPECTED" -> "E-Form제출"
                                "COMPLETED" -> "정산완료"
                                else -> "대기"
                            },
                            fontSize = 10.sp,
                            color = when(order.status) {
                                "MATCHED" -> Color(0xFFEF6C00)
                                "INSPECTED" -> Color(0xFF2E7D32)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = order.title,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.Default.ChevronRight, contentDescription = "Enter chat", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
        }
    }
}
