package uz.namoz.zikr

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import uz.namoz.zikr.data.UzbekistanCities
import uz.namoz.zikr.service.PrayerTimerService
import uz.namoz.zikr.ui.screens.CalendarScreen
import uz.namoz.zikr.ui.screens.PrayersScreen
import uz.namoz.zikr.ui.screens.ZikrScreen
import uz.namoz.zikr.ui.state.MainViewModel
import uz.namoz.zikr.ui.theme.AppColors

class MainActivity : ComponentActivity() {

    private val requestNotifPerm = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            PrayerTimerService.start(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val ok = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (ok) PrayerTimerService.start(this)
            else requestNotifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            PrayerTimerService.start(this)
        }

        setContent {
            NamozZikrRoot()
        }
    }
}

@Composable
private fun NamozZikrRoot(vm: MainViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var activeTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(AppColors.BgTop, AppColors.BgMid, AppColors.BgBottom)
                )
            )
            .systemBarsPadding()
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(
                    containerColor = Color(0xDD0B1526),
                    contentColor = Color.White
                ) {
                    NavigationBarItem(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        icon = { Icon(Icons.Default.Schedule, contentDescription = null) },
                        label = { Text("Namozlar") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF042F2E),
                            selectedTextColor = Color(0xFF34D399),
                            indicatorColor = AppColors.Emerald,
                            unselectedIconColor = AppColors.Muted,
                            unselectedTextColor = AppColors.Muted
                        )
                    )
                    NavigationBarItem(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        icon = { Icon(Icons.Default.WaterDrop, contentDescription = null) },
                        label = { Text("Zikr (6)") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF042F2E),
                            selectedTextColor = AppColors.Cyan,
                            indicatorColor = AppColors.Cyan,
                            unselectedIconColor = AppColors.Muted,
                            unselectedTextColor = AppColors.Muted
                        )
                    )
                    NavigationBarItem(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                        label = { Text("Kalendar") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF042F2E),
                            selectedTextColor = Color(0xFF34D399),
                            indicatorColor = AppColors.Emerald,
                            unselectedIconColor = AppColors.Muted,
                            unselectedTextColor = AppColors.Muted
                        )
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (activeTab) {
                    0 -> PrayersScreen(
                        state = state,
                        onTogglePrayer = vm::toggleTodayPrayer,
                        onOpenSettings = { showSettings = true }
                    )
                    1 -> ZikrScreen(
                        items = state.zikrItems,
                        onIncrement = vm::incrementZikr,
                        onDecrement = vm::decrementZikr
                    )
                    else -> CalendarScreen(
                        month = state.selectedMonth,
                        activePrayerDateKey = state.activeWindow.prayerDateKey,
                        currentTime = state.now.toLocalTime(),
                        dailyPrayers = state.dailyPrayers,
                        monthHistory = state.monthHistory,
                        onChangeMonth = vm::changeMonth,
                        onToggleDayPrayer = vm::toggleDatePrayer
                    )
                }
            }
        }

        if (!state.onboardingCompleted) {
            RegionPickerDialog(
                selectedCityId = state.city.id,
                isFirstLaunch = true,
                alertsEnabled = state.alertsEnabled,
                onSelectCity = vm::selectCity,
                onToggleAlerts = vm::setAlertsEnabled,
                onOpenBatterySettings = {},
                onDismiss = {}
            )
        }

        if (showSettings) {
            RegionPickerDialog(
                selectedCityId = state.city.id,
                isFirstLaunch = false,
                alertsEnabled = state.alertsEnabled,
                onSelectCity = { id ->
                    vm.selectCity(id)
                    showSettings = false
                },
                onToggleAlerts = vm::setAlertsEnabled,
                onOpenBatterySettings = {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    runCatching { context.startActivity(intent) }
                },
                onDismiss = { showSettings = false }
            )
        }
    }
}

@Composable
private fun RegionPickerDialog(
    selectedCityId: String,
    isFirstLaunch: Boolean,
    alertsEnabled: Boolean,
    onSelectCity: (String) -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onOpenBatterySettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isFirstLaunch) onDismiss() },
        containerColor = Color(0xFF0F1B2D),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFCBD5E1),
        title = {
            Text(
                text = if (isFirstLaunch) "Hududingizni tanlang" else "Sozlamalar",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!isFirstLaunch) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("15 daq qolganda ogohlantirish", fontSize = 13.sp)
                        Switch(checked = alertsEnabled, onCheckedChange = onToggleAlerts)
                    }
                    OutlinedButton(
                        onClick = onOpenBatterySettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Batareya cheklovidan chiqarish", fontSize = 12.sp)
                    }
                    Text("Hudud:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                } else {
                    Text(
                        "Namoz vaqtlarini aniq hisoblash uchun shahar yoki viloyatingizni tanlang:",
                        fontSize = 13.sp
                    )
                }

                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(UzbekistanCities.all) { c ->
                        val isSel = c.id == selectedCityId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) Color(0x3310B981) else Color.Transparent)
                                .clickable { onSelectCity(c.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = c.name,
                                color = if (isSel) Color(0xFF6EE7B7) else Color.White,
                                fontSize = 14.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                            )
                            if (isSel) {
                                Text("✓", color = Color(0xFF34D399), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isFirstLaunch) {
                TextButton(onClick = onDismiss) {
                    Text("Yopish", color = Color(0xFF34D399))
                }
            }
        }
    )
}
