package uz.namoz.zikr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.namoz.zikr.domain.DailyPrayers
import uz.namoz.zikr.domain.DisciplineLevel
import uz.namoz.zikr.domain.PrayerType
import uz.namoz.zikr.ui.theme.AppColors
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private fun DisciplineLevel.colors(): Pair<Color, Color> = when (this) {
    DisciplineLevel.ALL_DONE -> AppColors.Emerald to AppColors.EmeraldSoft
    DisciplineLevel.ONE_MISSED -> AppColors.Yellow to AppColors.YellowSoft
    DisciplineLevel.TWO_MISSED -> AppColors.Orange to AppColors.OrangeSoft
    DisciplineLevel.THREE_MISSED -> AppColors.Brown to AppColors.BrownSoft
    DisciplineLevel.MANY_MISSED -> AppColors.Red to AppColors.RedSoft
}

@Composable
fun CalendarScreen(
    month: YearMonth,
    activePrayerDateKey: LocalDate,
    currentTime: LocalTime,
    dailyPrayers: DailyPrayers,
    monthHistory: Map<LocalDate, List<Boolean>>,
    onChangeMonth: (Long) -> Unit,
    onToggleDayPrayer: (LocalDate, PrayerType) -> Unit
) {
    val today = activePrayerDateKey
    var selectedDate by remember(month) {
        mutableStateOf(if (YearMonth.from(today) == month) today else month.atDay(1))
    }

    val daysInMonth = remember(month) {
        (1..month.lengthOfMonth()).map { month.atDay(it) }
    }
    val greenDays = remember(monthHistory, today) {
        monthHistory.entries.count { (date, checks) -> !date.isAfter(today) && checks.count { it } == 5 }
    }

    val canGoNextMonth = month.isBefore(YearMonth.from(today))
    val selectedChecks = monthHistory[selectedDate] ?: List(5) { false }
    val level = DisciplineLevel.fromChecks(selectedChecks)
    val (solidColor, softColor) = level.colors()
    val missedNames = PrayerType.entries.filterIndexed { i, _ -> !selectedChecks[i] }.map { it.title }
    val monthFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy") }
    val dayFmt = remember { DateTimeFormatter.ofPattern("d-MMMM") }

    val isSelectedToday = selectedDate == today
    val isSelectedPast = selectedDate.isBefore(today)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onChangeMonth(-1) }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Oldingi oy", tint = Color.White)
                }
                Text(
                    text = month.format(monthFmt).replaceFirstChar { it.uppercase() },
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                IconButton(onClick = { onChangeMonth(1) }, enabled = canGoNextMonth) {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "Keyingi oy",
                        tint = if (canGoNextMonth) Color.White else Color.White.copy(alpha = 0.25f)
                    )
                }
            }

            Text(
                text = "Yashil: $greenDays kun",
                color = Color(0xFF6EE7B7),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppColors.EmeraldSoft)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        // Calendar Grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(AppColors.GlassSurface)
                .border(1.dp, AppColors.GlassBorder, RoundedCornerShape(22.dp))
                .padding(12.dp)
        ) {
            val weekDays = listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh", "Ya")
            Row(modifier = Modifier.fillMaxWidth()) {
                weekDays.forEach { w ->
                    Text(
                        text = w,
                        color = AppColors.Muted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            val firstOffset = month.atDay(1).dayOfWeek.value - 1
            val gridCells = List<LocalDate?>(firstOffset) { null } + daysInMonth

            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.heightIn(max = 260.dp)
            ) {
                items(gridCells) { date ->
                    if (date == null) {
                        Spacer(Modifier.height(36.dp))
                    } else {
                        val isFuture = date.isAfter(today)
                        val checks = monthHistory[date] ?: List(5) { false }
                        val (solid, soft) = DisciplineLevel.fromChecks(checks).colors()
                        val isSel = date == selectedDate

                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .alpha(if (isFuture) 0.32f else 1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isFuture) Color.White.copy(alpha = 0.04f) else soft)
                                .border(
                                    width = if (isSel) 2.dp else 1.dp,
                                    color = when {
                                        isFuture -> Color.White.copy(alpha = 0.12f)
                                        isSel -> Color.White
                                        else -> solid.copy(alpha = 0.8f)
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = !isFuture) { selectedDate = date },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${date.dayOfMonth}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // Selected Day Details Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(AppColors.GlassSurface)
                .border(1.dp, AppColors.GlassBorder, RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${selectedDate.format(dayFmt)} tafsiloti",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (isSelectedPast) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Qulflangan",
                            tint = AppColors.Muted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = level.label,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(softColor)
                        .border(1.dp, solidColor, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Text(
                text = when {
                    missedNames.isEmpty() -> "Barcha 5 mahal namoz o‘qilgan!"
                    isSelectedPast -> "O‘qilmaganlar (qulflangan): ${missedNames.joinToString(", ")}"
                    else -> "O‘qilmaganlar: ${missedNames.joinToString(", ")}"
                },
                color = if (missedNames.isEmpty()) Color(0xFF6EE7B7) else Color(0xFFFDA4AF),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PrayerType.entries.forEach { prayer ->
                    val ok = selectedChecks[prayer.index]
                    val prayerUnlocked = isSelectedToday &&
                        (today != LocalDate.now() || !currentTime.isBefore(dailyPrayers.timeFor(prayer)))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (prayerUnlocked || isSelectedPast) 1f else 0.45f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (ok) AppColors.EmeraldSoft else AppColors.RedSoft)
                            .border(
                                1.dp,
                                if (ok) AppColors.Emerald else AppColors.Red,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = prayerUnlocked) {
                                onToggleDayPrayer(selectedDate, prayer)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${if (ok) "✓" else "✕"} ${prayer.title}",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
