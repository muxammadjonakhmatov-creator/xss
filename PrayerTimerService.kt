package uz.namoz.zikr.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import uz.namoz.zikr.MainActivity
import uz.namoz.zikr.R
import uz.namoz.zikr.data.AppPreferencesDataSource
import uz.namoz.zikr.domain.PrayerCalculator
import uz.namoz.zikr.receiver.MarkPrayedReceiver
import java.time.LocalDateTime

class PrayerTimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var loopJob: Job? = null
    private lateinit var storage: AppPreferencesDataSource
    private var lastUrgentWindowKey: String? = null

    override fun onCreate() {
        super.onCreate()
        storage = AppPreferencesDataSource(applicationContext)
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID, buildPlaceholderNotification())
        loopJob?.cancel()
        loopJob = scope.launch {
            while (isActive) {
                val delayMs = updateNotificationAndComputeNextDelay()
                delay(delayMs)
            }
        }
        return START_STICKY
    }

    private fun buildPlaceholderNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_PERSISTENT)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .setContentTitle("Namoz vaqti hisoblanmoqda...")
            .build()
    }

    private suspend fun updateNotificationAndComputeNextDelay(): Long {
        val city = storage.getSelectedCity()
        val now = LocalDateTime.now()
        val window = PrayerCalculator.resolveActiveWindow(now, city)
        val remainingSec = window.remainingSeconds(now)
        val remainingPct = (window.remainingFraction(now) * 100).toInt().coerceIn(0, 100)

        val activeBarId = when {
            remainingPct > 65 -> R.id.notif_progress_green
            remainingPct > 40 -> R.id.notif_progress_yellow
            remainingPct > 20 -> R.id.notif_progress_orange
            else -> R.id.notif_progress_red
        }

        val allBarIds = listOf(
            R.id.notif_progress_green,
            R.id.notif_progress_yellow,
            R.id.notif_progress_orange,
            R.id.notif_progress_red
        )

        val remoteViews = RemoteViews(packageName, R.layout.notif_liquid_prayer).apply {
            setTextViewText(R.id.notif_prayer_title, window.title.uppercase())
            setTextViewText(R.id.notif_next_badge, window.nextLabel)
            allBarIds.forEach { barId ->
                if (barId == activeBarId) {
                    setViewVisibility(barId, View.VISIBLE)
                    setProgressBar(barId, 100, remainingPct, false)
                } else {
                    setViewVisibility(barId, View.GONE)
                }
            }
            setChronometerCountDown(R.id.notif_chronometer, true)
            setChronometer(
                R.id.notif_chronometer,
                SystemClock.elapsedRealtime() + remainingSec * 1000L,
                null,
                true
            )
        }

        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_PERSISTENT)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(remoteViews)
            .setCustomBigContentView(remoteViews)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openIntent)

        if (window.activePrayer != null) {
            val markIntent = Intent(this, MarkPrayedReceiver::class.java).apply {
                putExtra(MarkPrayedReceiver.EXTRA_PRAYER_INDEX, window.activePrayer.index)
                putExtra(MarkPrayedReceiver.EXTRA_DATE_STR, window.prayerDateKey.toString())
            }
            val markPending = PendingIntent.getBroadcast(
                this, 101, markIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "O‘qidim ✓", markPending)
        }

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, builder.build())

        val windowKey = "${window.prayerDateKey}_${window.activePrayer?.name}"
        if (window.isUrgent && lastUrgentWindowKey != windowKey) {
            lastUrgentWindowKey = windowKey
            if (storage.alertsEnabled.first()) {
                vibrateWarning()
            }
        }

        val secToUrgent = if (remainingSec > 900) remainingSec - 900 else Long.MAX_VALUE
        val nextSec = minOf(remainingSec.coerceAtLeast(1), secToUrgent, 30L)
        return nextSec * 1000L
    }

    private fun vibrateWarning() {
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 220, 140, 220), -1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            v.vibrate(effect)
        }
    }

    private fun createChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_PERSISTENT,
            "Doimiy Namoz Taymeri",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Joriy namoz tugashigacha teskari sanoq bildirishnomasi"
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_PERSISTENT = "namoz_timer_channel"
        const val NOTIF_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, PrayerTimerService::class.java)
            context.startForegroundService(intent)
        }
    }
}
