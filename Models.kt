package uz.namoz.zikr.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class PrayerType(val title: String, val index: Int) {
    BOMDOD("Bomdod", 0),
    PESHIN("Peshin", 1),
    ASR("Asr", 2),
    SHOM("Shom", 3),
    XUFTON("Xufton", 4)
}

data class DailyPrayers(
    val date: LocalDate,
    val bomdod: LocalTime,
    val quyosh: LocalTime,
    val peshin: LocalTime,
    val asr: LocalTime,
    val shom: LocalTime,
    val xufton: LocalTime
) {
    fun timeFor(type: PrayerType): LocalTime = when (type) {
        PrayerType.BOMDOD -> bomdod
        PrayerType.PESHIN -> peshin
        PrayerType.ASR -> asr
        PrayerType.SHOM -> shom
        PrayerType.XUFTON -> xufton
    }
}

data class ActivePrayerWindow(
    val activePrayer: PrayerType?,
    val title: String,
    val nextLabel: String,
    val windowStart: LocalDateTime,
    val windowEnd: LocalDateTime,
    val prayerDateKey: LocalDate,
    val isUrgent: Boolean
) {
    fun progressFraction(now: LocalDateTime): Float {
        val total = Duration.between(windowStart, windowEnd).seconds.coerceAtLeast(1)
        val elapsed = Duration.between(windowStart, now).seconds.coerceIn(0, total)
        return elapsed.toFloat() / total.toFloat()
    }

    /** Starts at 1.0f (100% full) when prayer window begins, drains to 0.0f as time runs out. */
    fun remainingFraction(now: LocalDateTime): Float =
        (1f - progressFraction(now)).coerceIn(0f, 1f)

    fun remainingSeconds(now: LocalDateTime): Long =
        Duration.between(now, windowEnd).seconds.coerceAtLeast(0)
}

data class ZikrItem(
    val id: Int,
    val name: String,
    val count: Int,
    val limit: Int = 100
) {
    val isCompleted: Boolean get() = count >= limit
}

enum class DisciplineLevel(val label: String) {
    ALL_DONE("Hammasi o‘qilgan (5/5)"),
    ONE_MISSED("1 ta o‘qilmagan (4/5)"),
    TWO_MISSED("2 ta o‘qilmagan (3/5)"),
    THREE_MISSED("3 ta o‘qilmagan (2/5)"),
    MANY_MISSED("Ko‘p qazo");

    companion object {
        fun fromChecks(checks: List<Boolean>): DisciplineLevel {
            val done = checks.count { it }
            return when (5 - done) {
                0 -> ALL_DONE
                1 -> ONE_MISSED
                2 -> TWO_MISSED
                3 -> THREE_MISSED
                else -> MANY_MISSED
            }
        }
    }
}
