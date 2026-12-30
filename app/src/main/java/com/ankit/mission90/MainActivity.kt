package com.ankit.mission90

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ankit.mission90.model.AppTab
import com.ankit.mission90.ui.components.SettingsBackupDialog
import com.ankit.mission90.ui.components.SosResetDialog
import com.ankit.mission90.ui.screens.ControlScreen
import com.ankit.mission90.ui.screens.MocksScreen
import com.ankit.mission90.ui.screens.RoadmapScreen
import com.ankit.mission90.ui.screens.TodayScreen
import com.ankit.mission90.ui.screens.WorkoutScreen
import com.ankit.mission90.ui.theme.AccentGreen
import com.ankit.mission90.ui.theme.AccentRed
import com.ankit.mission90.ui.theme.BgDark
import com.ankit.mission90.ui.theme.BgSurface
import com.ankit.mission90.ui.theme.BorderColor
import com.ankit.mission90.ui.theme.Mission90Theme
import com.ankit.mission90.ui.theme.TextMuted
import com.ankit.mission90.ui.theme.TextPrimary
import com.ankit.mission90.viewmodel.MissionViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            Mission90Theme {
                Mission90Root(onExit = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Mission90Root(
    onExit: () -> Unit,
    vm: MissionViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by vm.uiState.collectAsState()

    var currentTab by remember { mutableStateOf(AppTab.TODAY) }
    var showSos by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var lastBackMs by remember { mutableLongStateOf(0L) }

    BackHandler(enabled = true) {
        when {
            showSos -> {
                vm.stopSosBreathing()
                showSos = false
            }
            showSettings -> showSettings = false
            currentTab != AppTab.TODAY -> currentTab = AppTab.TODAY
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackMs < 2000L) {
                    onExit()
                } else {
                    lastBackMs = now
                    Toast.makeText(context, "Exit karne ke liye dobara Back dabao", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BgDark,
                    titleContentColor = TextPrimary
                ),
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Mission 90+", fontSize = 17.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "45 DAYS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AccentGreen,
                                modifier = Modifier
                                    .background(AccentGreen.copy(alpha = 0.16f), RoundedCornerShape(50))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text("31 Dec → 15 Feb • 16 Feb Boards", fontSize = 11.sp, color = TextMuted)
                    }
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                vm.vibrate(25L)
                                showSos = true
                            },
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = AccentRed.copy(alpha = 0.16f),
                                contentColor = Color(0xFFFCA5A5)
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("SOS Reset", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }

                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Default.Settings, contentDescription = "Backup", tint = TextPrimary)
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = BgSurface,
                modifier = Modifier.border(0.5.dp, BorderColor)
            ) {
                val navItems = listOf(
                    AppTab.TODAY to Icons.Default.CheckCircle,
                    AppTab.ROADMAP to Icons.Default.DateRange,
                    AppTab.WORKOUT to Icons.Default.PlayArrow,
                    AppTab.CONTROL to Icons.Default.Favorite,
                    AppTab.MOCKS to Icons.Default.Star
                )
                navItems.forEach { (tab, icon) ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            vm.vibrate(14L)
                            currentTab = tab
                        },
                        icon = { Icon(icon, contentDescription = tab.label, modifier = Modifier.size(21.dp)) },
                        label = { Text(tab.label, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentGreen,
                            selectedTextColor = AccentGreen,
                            indicatorColor = AccentGreen.copy(alpha = 0.16f),
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(BgDark)
        ) {
            when (currentTab) {
                AppTab.TODAY -> TodayScreen(state = state, vm = vm)
                AppTab.ROADMAP -> RoadmapScreen(
                    state = state,
                    vm = vm,
                    onJumpToToday = { currentTab = AppTab.TODAY }
                )
                AppTab.WORKOUT -> WorkoutScreen(state = state, vm = vm)
                AppTab.CONTROL -> ControlScreen(state = state)
                AppTab.MOCKS -> MocksScreen(state = state, vm = vm)
            }
        }
    }

    if (showSos) {
        SosResetDialog(
            state = state,
            vm = vm,
            onDismiss = { showSos = false }
        )
    }

    if (showSettings) {
        SettingsBackupDialog(
            vm = vm,
            onDismiss = { showSettings = false }
        )
    }
}
