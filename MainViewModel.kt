package uz.namoz.zikr.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import uz.namoz.zikr.data.AppPreferencesDataSource
import uz.namoz.zikr.data.CityPreset
import uz.namoz.zikr.data.UzbekistanCities
import uz.namoz.zikr.domain.*
import uz.namoz.zikr.service.PrayerTimerService
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

data class MainUiState(
    val now: LocalDateTime = LocalDateTime.now(),
    val city: CityPreset = UzbekistanCities.all.first(),
    val onboardingCompleted: Boolean = true,
    val alertsEnabled: Boolean = true,
    val dailyPrayers: DailyPrayers = PrayerCalculator.calculateForDate(LocalDate.now(), UzbekistanCities.all.first()),
    val activeWindow: ActivePrayerWindow = PrayerCalculator.resolveActiveWindow(LocalDateTime.now(), UzbekistanCities.all.first()),
    val todayStatus: List<Boolean> = List(5) { false },
    val zikrItems: List<ZikrItem> = emptyList(),
    val selectedMonth: YearMonth = YearMonth.now(),
    val monthHistory: Map<LocalDate, List<Boolean>> = emptyMap()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = AppPreferencesDataSource(application.applicationContext)
    private val nowFlow = MutableStateFlow(LocalDateTime.now())
    private val selectedMonthFlow = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<MainUiState> = combine(
        nowFlow,
        storage.preferencesFlow,
        storage.zikrItems,
        selectedMonthFlow
    ) { now, prefs, zikrs, month ->
        val cityId = prefs[androidx.datastore.preferences.core.stringPreferencesKey("city_id")] ?: "toshkent"
        val city = UzbekistanCities.findById(cityId)
        val onboardingDone = prefs[androidx.datastore.preferences.core.booleanPreferencesKey("onboarding_done")] ?: false
        val alertsEnabled = prefs[androidx.datastore.preferences.core.booleanPreferencesKey("alerts_enabled")] ?: true

        val daily = PrayerCalculator.calculateForDate(now.toLocalDate(), city)
        val window = PrayerCalculator.resolveActiveWindow(now, city)
        val todayStatus = storage.decodeDayMask(prefs, window.prayerDateKey)

        val history = (1..month.lengthOfMonth()).associate { day ->
            val date = month.atDay(day)
            date to storage.decodeDayMask(prefs, date)
        }

        MainUiState(
            now = now,
            city = city,
            onboardingCompleted = onboardingDone,
            alertsEnabled = alertsEnabled,
            dailyPrayers = daily,
            activeWindow = window,
            todayStatus = todayStatus,
            zikrItems = zikrs,
            selectedMonth = month,
            monthHistory = history
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            while (true) {
                nowFlow.value = LocalDateTime.now()
                delay(1_000L)
            }
        }
    }

    fun selectCity(cityId: String) {
        viewModelScope.launch {
            storage.setCity(cityId, markOnboarding = true)
            PrayerTimerService.start(getApplication())
        }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { storage.setAlertsEnabled(enabled) }
    }

    fun toggleTodayPrayer(prayer: PrayerType) {
        val dateKey = uiState.value.activeWindow.prayerDateKey
        viewModelScope.launch { storage.togglePrayer(dateKey, prayer) }
    }

    fun toggleDatePrayer(date: LocalDate, prayer: PrayerType) {
        viewModelScope.launch { storage.togglePrayer(date, prayer) }
    }

    fun incrementZikr(id: Int) {
        viewModelScope.launch { storage.incrementZikr(id) }
    }

    fun decrementZikr(id: Int) {
        viewModelScope.launch { storage.decrementZikr(id) }
    }

    fun changeMonth(delta: Long) {
        selectedMonthFlow.value = selectedMonthFlow.value.plusMonths(delta)
    }
}
