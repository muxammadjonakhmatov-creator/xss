package uz.namoz.zikr.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import uz.namoz.zikr.domain.PrayerType
import uz.namoz.zikr.domain.ZikrItem
import java.time.LocalDate

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "namoz_zikr_pro_prefs")

object ZikrCatalog {
    val names = listOf(
        "Subhanalloh",
        "Alhamdulillah",
        "Allohu Akbar",
        "Astag‘firulloh",
        "Sollallohu alayka ya Rasululloh",
        "La ilaha illalloh"
    )
}

class AppPreferencesDataSource(private val context: Context) {

    private object Keys {
        val CITY_ID = stringPreferencesKey("city_id")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
        val ZIKR_DATE = stringPreferencesKey("zikr_date")
        fun zikrCount(idx: Int) = intPreferencesKey("zikr_count_$idx")
        fun dayMask(dateStr: String) = intPreferencesKey("day_mask_$dateStr")
    }

    val preferencesFlow: Flow<Preferences> = context.appDataStore.data

    val selectedCityId: Flow<String> = preferencesFlow.map { it[Keys.CITY_ID] ?: "toshkent" }
    val onboardingCompleted: Flow<Boolean> = preferencesFlow.map { it[Keys.ONBOARDING_DONE] ?: false }
    val alertsEnabled: Flow<Boolean> = preferencesFlow.map { it[Keys.ALERTS_ENABLED] ?: true }

    val zikrItems: Flow<List<ZikrItem>> = preferencesFlow.map { prefs ->
        val today = LocalDate.now().toString()
        val savedDate = prefs[Keys.ZIKR_DATE]
        ZikrCatalog.names.mapIndexed { idx, name ->
            val count = if (savedDate == today) (prefs[Keys.zikrCount(idx)] ?: 0) else 0
            ZikrItem(id = idx, name = name, count = count.coerceIn(0, 100), limit = 100)
        }
    }

    fun decodeDayMask(prefs: Preferences, date: LocalDate): List<Boolean> {
        val mask = prefs[Keys.dayMask(date.toString())] ?: 0
        return (0 until 5).map { idx -> (mask and (1 shl idx)) != 0 }
    }

    suspend fun setCity(cityId: String, markOnboarding: Boolean = true) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.CITY_ID] = cityId
            if (markOnboarding) prefs[Keys.ONBOARDING_DONE] = true
        }
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.ALERTS_ENABLED] = enabled
        }
    }

    suspend fun togglePrayer(date: LocalDate, prayer: PrayerType) {
        context.appDataStore.edit { prefs ->
            val key = Keys.dayMask(date.toString())
            val current = prefs[key] ?: 0
            prefs[key] = current xor (1 shl prayer.index)
        }
    }

    suspend fun markPrayerDone(date: LocalDate, prayer: PrayerType) {
        context.appDataStore.edit { prefs ->
            val key = Keys.dayMask(date.toString())
            val current = prefs[key] ?: 0
            prefs[key] = current or (1 shl prayer.index)
        }
    }

    suspend fun incrementZikr(index: Int) {
        val today = LocalDate.now().toString()
        context.appDataStore.edit { prefs ->
            if (prefs[Keys.ZIKR_DATE] != today) {
                for (i in ZikrCatalog.names.indices) prefs[Keys.zikrCount(i)] = 0
                prefs[Keys.ZIKR_DATE] = today
            }
            val key = Keys.zikrCount(index)
            val current = prefs[key] ?: 0
            if (current < 100) {
                prefs[key] = current + 1
            }
        }
    }

    suspend fun decrementZikr(index: Int) {
        val today = LocalDate.now().toString()
        context.appDataStore.edit { prefs ->
            if (prefs[Keys.ZIKR_DATE] != today) return@edit
            val key = Keys.zikrCount(index)
            val current = prefs[key] ?: 0
            if (current > 0) {
                prefs[key] = current - 1
            }
        }
    }

    suspend fun getSelectedCity(): CityPreset =
        UzbekistanCities.findById(selectedCityId.first())
}
