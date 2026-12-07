package uz.namoz.zikr.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.namoz.zikr.domain.ZikrItem
import uz.namoz.zikr.ui.theme.AppColors
import kotlin.math.PI
import kotlin.math.sin

private val jarColors = listOf(
    Color(0xFF38BDF8),
    Color(0xFF34D399),
    Color(0xFFA78BFA),
    Color(0xFFFBBF24),
    Color(0xFFFB7185),
    Color(0xFF22D3EE)
)

@Composable
fun ZikrScreen(
    items: List<ZikrItem>,
    onIncrement: (Int) -> Unit,
    onDecrement: (Int) -> Unit
) {
    var openJarId by remember { mutableStateOf<Int?>(0) }
    val haptic = LocalHapticFeedback.current
    val totalToday = items.sumOf { it.count }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Kunlik Zikrlar (6 ta idish)",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Har kuni 00:00 da yangilanadi • +1 dan 100 gacha",
                    color = AppColors.Muted,
                    fontSize = 12.sp
                )
            }
            Text(
                text = "$totalToday / 600",
                color = Color(0xFF7DD3FC),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x3338BDF8))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            items(items, key = { it.id }) { item ->
                val isOpen = openJarId == item.id
                val color = jarColors[item.id % jarColors.size]
                val isDone = item.isCompleted

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(AppColors.GlassSurface)
                        .border(
                            width = 1.dp,
                            color = if (isDone) Color(0x9910B981) else AppColors.GlassBorder,
                            shape = RoundedCornerShape(22.dp)
                        )
                        .clickable { openJarId = if (isOpen) null else item.id }
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = item.name,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        minLines = 2,
                        maxLines = 2
                    )

                    Spacer(Modifier.height(6.dp))

                    OpenAquariumJar(
                        count = item.count,
                        limit = item.limit,
                        waterColor = color,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                    )

                    AnimatedVisibility(visible = isOpen) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.count > 0 && !isDone) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onDecrement(item.id)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("-1", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Button(
                                onClick = {
                                    if (!isDone) {
                                        haptic.performHapticFeedback(
                                            if (item.count + 1 >= item.limit) HapticFeedbackType.LongPress
                                            else HapticFeedbackType.TextHandleMove
                                        )
                                        onIncrement(item.id)
                                    }
                                },
                                enabled = !isDone,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDone) AppColors.Emerald else color,
                                    disabledContainerColor = AppColors.Emerald,
                                    contentColor = Color(0xFF06202A),
                                    disabledContentColor = Color(0xFF042F2E)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isDone) "To‘ldi ✓" else "+1",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    if (!isOpen) {
                        Text(
                            text = if (isDone) "Bajarildi ✓" else "Ochish uchun bosing",
                            color = if (isDone) Color(0xFF6EE7B7) else AppColors.Muted,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenAquariumJar(
    count: Int,
    limit: Int,
    waterColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = (count.toFloat() / limit.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350),
        label = "waterLevel"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val left = w * 0.12f
            val right = w * 0.88f
            val top = h * 0.12f
            val bottom = h * 0.90f
            val r = 16.dp.toPx()

            val tankClip = Path().apply {
                moveTo(left, top)
                lineTo(right, top)
                lineTo(right, bottom - r)
                quadraticTo(right, bottom, right - r, bottom)
                lineTo(left + r, bottom)
                quadraticTo(left, bottom, left, bottom - r)
                close()
            }

            clipPath(tankClip) {
                drawRect(color = Color.White.copy(alpha = 0.05f))

                if (animatedFraction > 0f) {
                    val waterY = bottom - (bottom - top) * animatedFraction
                    val wavePath = Path().apply {
                        moveTo(left, bottom)
                        lineTo(left, waterY)
                        val step = 6f
                        var x = left
                        while (x <= right) {
                            val y = waterY + sin(((x - left) / (right - left)) * 2 * PI + phase).toFloat() * 3.5f
                            lineTo(x, y)
                            x += step
                        }
                        lineTo(right, bottom)
                        close()
                    }
                    drawPath(wavePath, color = waterColor.copy(alpha = 0.65f))
                }
            }

            val outline = Path().apply {
                moveTo(left - 5f, top)
                lineTo(left, top)
                lineTo(left, bottom - r)
                quadraticTo(left, bottom, left + r, bottom)
                lineTo(right - r, bottom)
                quadraticTo(right, bottom, right, bottom - r)
                lineTo(right, top)
                lineTo(right + 5f, top)
            }
            drawPath(
                path = outline,
                color = Color.White.copy(alpha = 0.65f),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$count",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "/ $limit",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 10.sp
            )
        }
    }
}
