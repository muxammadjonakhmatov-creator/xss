package uz.namoz.zikr.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import uz.namoz.zikr.data.AppPreferencesDataSource
import uz.namoz.zikr.domain.PrayerType
import java.time.LocalDate

class MarkPrayedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerIdx = intent.getIntExtra(EXTRA_PRAYER_INDEX, -1)
        val dateStr = intent.getStringExtra(EXTRA_DATE_STR) ?: return
        val prayer = PrayerType.entries.firstOrNull { it.index == prayerIdx } ?: return
        val date = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AppPreferencesDataSource(context.applicationContext).markPrayerDone(date, prayer)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_PRAYER_INDEX = "extra_prayer_index"
        const val EXTRA_DATE_STR = "extra_date_str"
    }
}
