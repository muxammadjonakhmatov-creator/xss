package uz.namoz.zikr.domain

import uz.namoz.zikr.data.CityPreset
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.*

object PrayerCalculator {
    private val fmt = DateTimeFormatter.ofPattern("HH:mm")
    private const val TIMEZONE_OFFSET = 5.0
    private const val FAJR_ANGLE = 15.5
    private const val ISHA_ANGLE = 15.0

    fun calculateForDate(date: LocalDate, city: CityPreset): DailyPrayers {
        val jd = julianDay(date.year, date.monthValue, date.dayOfMonth) - city.longitude / (15.0 * 24.0)

        val bomdodH = sunAngleTime(jd, FAJR_ANGLE, city.latitude, isMorning = true)
        val quyoshH = sunAngleTime(jd, 0.833, city.latitude, isMorning = true)
        val peshinH = midDay(jd)
        val asrH = asrTime(jd, factor = 2.0, latitude = city.latitude)
        val shomH = sunAngleTime(jd, 0.833, city.latitude, isMorning = false)
        val xuftonH = sunAngleTime(jd, ISHA_ANGLE, city.latitude, isMorning = false)

        val offsetShift = TIMEZONE_OFFSET - city.longitude / 15.0
        return DailyPrayers(
            date = date,
            bomdod = toLocalTime(bomdodH + offsetShift),
            quyosh = toLocalTime(quyoshH + offsetShift),
            peshin = toLocalTime(peshinH + offsetShift + 2.0 / 60.0),
            asr = toLocalTime(asrH + offsetShift),
            shom = toLocalTime(shomH + offsetShift + 2.0 / 60.0),
            xufton = toLocalTime(xuftonH + offsetShift)
        )
    }

    fun resolveActiveWindow(now: LocalDateTime, city: CityPreset): ActivePrayerWindow {
        val today = now.toLocalDate()
        val t = calculateForDate(today, city)
        val tomorrow = calculateForDate(today.plusDays(1), city)
        val yesterday = calculateForDate(today.minusDays(1), city)
        val currentTime = now.toLocalTime()

        val window = when {
            currentTime.isBefore(t.bomdod) -> ActivePrayerWindow(
                activePrayer = PrayerType.XUFTON,
                title = "Xufton namozi",
                nextLabel = "Bomdod: ${t.bomdod.format(fmt)} da",
                windowStart = LocalDateTime.of(today.minusDays(1), yesterday.xufton),
                windowEnd = LocalDateTime.of(today, t.bomdod),
                prayerDateKey = today.minusDays(1),
                isUrgent = false
            )
            currentTime.isBefore(t.quyosh) -> ActivePrayerWindow(
                activePrayer = PrayerType.BOMDOD,
                title = "Bomdod namozi",
                nextLabel = "Quyosh: ${t.quyosh.format(fmt)} da",
                windowStart = LocalDateTime.of(today, t.bomdod),
                windowEnd = LocalDateTime.of(today, t.quyosh),
                prayerDateKey = today,
                isUrgent = false
            )
            currentTime.isBefore(t.peshin) -> ActivePrayerWindow(
                activePrayer = null,
                title = "Keyingi namoz: Peshin",
                nextLabel = "Peshin: ${t.peshin.format(fmt)} da",
                windowStart = LocalDateTime.of(today, t.quyosh),
                windowEnd = LocalDateTime.of(today, t.peshin),
                prayerDateKey = today,
                isUrgent = false
            )
            currentTime.isBefore(t.asr) -> ActivePrayerWindow(
                activePrayer = PrayerType.PESHIN,
                title = "Peshin namozi",
                nextLabel = "Asr: ${t.asr.format(fmt)} da",
                windowStart = LocalDateTime.of(today, t.peshin),
                windowEnd = LocalDateTime.of(today, t.asr),
                prayerDateKey = today,
                isUrgent = false
            )
            currentTime.isBefore(t.shom) -> ActivePrayerWindow(
                activePrayer = PrayerType.ASR,
                title = "Asr namozi",
                nextLabel = "Shom: ${t.shom.format(fmt)} da",
                windowStart = LocalDateTime.of(today, t.asr),
                windowEnd = LocalDateTime.of(today, t.shom),
                prayerDateKey = today,
                isUrgent = false
            )
            currentTime.isBefore(t.xufton) -> ActivePrayerWindow(
                activePrayer = PrayerType.SHOM,
                title = "Shom namozi",
                nextLabel = "Xufton: ${t.xufton.format(fmt)} da",
                windowStart = LocalDateTime.of(today, t.shom),
                windowEnd = LocalDateTime.of(today, t.xufton),
                prayerDateKey = today,
                isUrgent = false
            )
            else -> ActivePrayerWindow(
                activePrayer = PrayerType.XUFTON,
                title = "Xufton namozi",
                nextLabel = "Bomdod: ${tomorrow.bomdod.format(fmt)} da",
                windowStart = LocalDateTime.of(today, t.xufton),
                windowEnd = LocalDateTime.of(today.plusDays(1), tomorrow.bomdod),
                prayerDateKey = today,
                isUrgent = false
            )
        }

        val remaining = window.remainingSeconds(now)
        return window.copy(isUrgent = window.activePrayer != null && remaining in 1..900)
    }

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunDeclinationAndEqTime(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = Math.toRadians((357.529 + 0.98560028 * d) % 360.0)
        val q = (280.459 + 0.98564736 * d) % 360.0
        val l = Math.toRadians((q + 1.915 * sin(g) + 0.020 * sin(2 * g)) % 360.0)
        val e = Math.toRadians(23.439 - 0.00000036 * d)
        val ra = Math.toDegrees(atan2(cos(e) * sin(l), cos(l))) / 15.0
        val eqTime = q / 15.0 - fixHour(ra)
        val decl = asin(sin(e) * sin(l))
        return decl to eqTime
    }

    private fun midDay(jd: Double): Double {
        val (_, eqTime) = sunDeclinationAndEqTime(jd)
        return fixHour(12.0 - eqTime)
    }

    private fun sunAngleTime(jd: Double, angleDeg: Double, latDeg: Double, isMorning: Boolean): Double {
        val (decl, _) = sunDeclinationAndEqTime(jd)
        val lat = Math.toRadians(latDeg)
        val noon = midDay(jd)
        val cosHa = (-sin(Math.toRadians(angleDeg)) - sin(decl) * sin(lat)) / (cos(decl) * cos(lat))
        val ha = Math.toDegrees(acos(cosHa.coerceIn(-1.0, 1.0))) / 15.0
        return noon + if (isMorning) -ha else ha
    }

    private fun asrTime(jd: Double, factor: Double, latitude: Double): Double {
        val (decl, _) = sunDeclinationAndEqTime(jd)
        val lat = Math.toRadians(latitude)
        val angle = atan(1.0 / (factor + tan(abs(lat - decl))))
        val noon = midDay(jd)
        val cosHa = (sin(angle) - sin(decl) * sin(lat)) / (cos(decl) * cos(lat))
        val ha = Math.toDegrees(acos(cosHa.coerceIn(-1.0, 1.0))) / 15.0
        return noon + ha
    }

    private fun fixHour(a: Double): Double {
        var x = a % 24.0
        if (x < 0) x += 24.0
        return x
    }

    private fun toLocalTime(hours: Double): LocalTime {
        val fixed = fixHour(hours)
        val totalMinutes = (fixed * 60.0).roundToInt() % (24 * 60)
        return LocalTime.of(totalMinutes / 60, totalMinutes % 60)
    }
}
