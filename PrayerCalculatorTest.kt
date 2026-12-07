package uz.namoz.zikr

import org.junit.Assert.*
import org.junit.Test
import uz.namoz.zikr.data.UzbekistanCities
import uz.namoz.zikr.domain.DisciplineLevel
import uz.namoz.zikr.domain.PrayerCalculator
import uz.namoz.zikr.domain.PrayerType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class PrayerCalculatorTest {

    @Test
    fun `tashkent daily prayers are chronologically ordered`() {
        val city = UzbekistanCities.findById("toshkent")
        val p = PrayerCalculator.calculateForDate(LocalDate.of(2026, 12, 7), city)

        assertTrue(p.bomdod.isBefore(p.quyosh))
        assertTrue(p.quyosh.isBefore(p.peshin))
        assertTrue(p.peshin.isBefore(p.asr))
        assertTrue(p.asr.isBefore(p.shom))
        assertTrue(p.shom.isBefore(p.xufton))
    }

    @Test
    fun `post midnight before bomdod attributes to yesterday xufton`() {
        val city = UzbekistanCities.findById("toshkent")
        val afterMidnight = LocalDateTime.of(2026, 12, 7, 1, 30)
        val window = PrayerCalculator.resolveActiveWindow(afterMidnight, city)

        assertEquals(PrayerType.XUFTON, window.activePrayer)
        assertEquals(LocalDate.of(2026, 12, 6), window.prayerDateKey)
    }

    @Test
    fun `sunrise to peshin gap has null active prayer and points to peshin`() {
        val city = UzbekistanCities.findById("toshkent")
        val morning = LocalDateTime.of(LocalDate.of(2026, 12, 7), LocalTime.of(9, 30))
        val window = PrayerCalculator.resolveActiveWindow(morning, city)

        assertNull(window.activePrayer)
        assertTrue(window.nextLabel.startsWith("Peshin:"))
    }

    @Test
    fun `discipline level maps all 5 missed prayer counts accurately`() {
        assertEquals(DisciplineLevel.ALL_DONE, DisciplineLevel.fromChecks(listOf(true, true, true, true, true)))
        assertEquals(DisciplineLevel.ONE_MISSED, DisciplineLevel.fromChecks(listOf(true, true, true, true, false)))
        assertEquals(DisciplineLevel.TWO_MISSED, DisciplineLevel.fromChecks(listOf(true, true, true, false, false)))
        assertEquals(DisciplineLevel.THREE_MISSED, DisciplineLevel.fromChecks(listOf(true, true, false, false, false)))
        assertEquals(DisciplineLevel.MANY_MISSED, DisciplineLevel.fromChecks(listOf(true, false, false, false, false)))
        assertEquals(DisciplineLevel.MANY_MISSED, DisciplineLevel.fromChecks(listOf(false, false, false, false, false)))
    }
}
