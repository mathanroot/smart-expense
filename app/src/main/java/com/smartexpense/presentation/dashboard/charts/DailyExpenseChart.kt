package com.smartexpense.presentation.dashboard.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartexpense.core.utils.CurrencyFormatter
import com.smartexpense.data.model.DailySpending
import com.smartexpense.ui.theme.BrandPrimary
import com.smartexpense.ui.theme.BrandSecondary

@Composable
fun DailyExpenseChart(
    dailyData: List<DailySpending>,
    modifier: Modifier = Modifier
) {
    if (dailyData.isEmpty() || dailyData.all { it.amount <= 0.0 }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No expenses recorded for this period",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val maxAmount = (dailyData.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(100.0)
    val animationProgress = remember { Animatable(0f) }

    LaunchedEffect(dailyData) {
        animationProgress.snapTo(0f)
        animationProgress.animateTo(1f, animationSpec = tween(durationMillis = 800))
    }

    val isScrollable = dailyData.size > 10
    val chartModifier = if (isScrollable) {
        val totalWidth = (dailyData.size * 34).dp
        Modifier
            .horizontalScroll(rememberScrollState())
            .width(totalWidth)
    } else {
        Modifier.fillMaxWidth()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = chartModifier) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val canvasWidth = size.width
                val canvasHeight = size.height - 24.dp.toPx()
                val barCount = dailyData.size
                val barSpacing = if (isScrollable) 8.dp.toPx() else 12.dp.toPx()
                val totalSpacing = barSpacing * (barCount + 1)
                val barWidth = ((canvasWidth - totalSpacing) / barCount).coerceAtLeast(8.dp.toPx())

                dailyData.forEachIndexed { index, item ->
                    val barLeft = barSpacing + index * (barWidth + barSpacing)
                    val barRatio = ((item.amount / maxAmount) * animationProgress.value).toFloat().coerceIn(0.02f, 1f)
                    val barHeight = canvasHeight * barRatio
                    val barTop = canvasHeight - barHeight

                    val brush = Brush.verticalGradient(
                        colors = if (item.amount > 0) listOf(BrandPrimary, BrandSecondary) else listOf(Color.DarkGray, Color.Gray)
                    )

                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }

            // Labels row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                dailyData.forEach { item ->
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
