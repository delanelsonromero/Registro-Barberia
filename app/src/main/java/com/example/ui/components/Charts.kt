package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BarberiaPalette
import com.example.ui.viewmodel.DailyChartPoint
import com.example.ui.viewmodel.ServicePopularityStat

@Composable
fun WeeklyAppointmentsBarChart(
    points: List<DailyChartPoint>,
    modifier: Modifier = Modifier
) {
    val maxVal = (points.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEach { pt ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = pt.count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pt.count > 0) BarberiaPalette.PureWhite else BarberiaPalette.TextMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    val ratio = pt.count.toFloat() / maxVal.toFloat()
                    Canvas(
                        modifier = Modifier
                            .width(22.dp)
                            .height(100.dp)
                    ) {
                        // Track
                        drawRoundRect(
                            color = BarberiaPalette.CharcoalElevated,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                        if (pt.count > 0) {
                            val barHeight = (size.height * ratio).coerceAtLeast(8.dp.toPx())
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        BarberiaPalette.CrimsonPrimary,
                                        BarberiaPalette.CrimsonPressed
                                    )
                                ),
                                topLeft = Offset(0f, size.height - barHeight),
                                size = Size(size.width, barHeight),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = BarberiaPalette.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun HorizontalBarDistributionChart(
    items: List<ServicePopularityStat>,
    modifier: Modifier = Modifier
) {
    val maxCount = (items.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { item ->
            val fraction = (item.count.toFloat() / maxCount.toFloat()).coerceIn(0.05f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.serviceName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BarberiaPalette.PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${item.count} turnos",
                        style = MaterialTheme.typography.labelMedium,
                        color = BarberiaPalette.TextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(BarberiaPalette.CharcoalElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(BarberiaPalette.CrimsonPrimary, BarberiaPalette.StarGold)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun RatingDistributionBars(
    distribution: Map<Int, Int>,
    totalRatings: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        (5 downTo 1).forEach { star ->
            val count = distribution[star] ?: 0
            val fraction = if (totalRatings > 0) count.toFloat() / totalRatings.toFloat() else 0f
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$star ★",
                    style = MaterialTheme.typography.labelMedium,
                    color = BarberiaPalette.StarGold,
                    modifier = Modifier.width(34.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(9.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(BarberiaPalette.CharcoalElevated)
                ) {
                    if (fraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction.coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(BarberiaPalette.StarGold)
                        )
                    }
                }
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = BarberiaPalette.TextSecondary,
                    modifier = Modifier.width(24.dp)
                )
            }
        }
    }
}
