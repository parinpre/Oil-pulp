package com.example.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FuelPrice
import com.example.ui.theme.PriceDown
import com.example.ui.theme.PriceUp
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun InteractiveOilChart(
    prices: List<FuelPrice>,
    modifier: Modifier = Modifier,
    movingAverages: List<Double>? = null,
    lang: String = "th",
    selectedPointListener: (FuelPrice?) -> Unit = {}
) {
    val themeOnSurface = MaterialTheme.colorScheme.onSurface
    val themePrimary = MaterialTheme.colorScheme.primary
    val themeOnPrimary = MaterialTheme.colorScheme.onPrimary
    val themeTertiary = MaterialTheme.colorScheme.tertiary

    if (prices.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Text(
                text = "No price records for this range",
                style = MaterialTheme.typography.bodyMedium,
                color = themeOnSurface.copy(alpha = 0.5f)
            )
        }
        return
    }

    // Dynamic scale calculations
    val pricesList = prices.map { it.price }
    val maxPrice = (pricesList.maxOrNull() ?: 100.0)
    val minPrice = (pricesList.minOrNull() ?: 0.0)
    val priceRange = maxPrice - minPrice

    // Padding values for chart boundaries to accommodate labels
    val paddingLeft = 110f
    val paddingRight = 40f
    val paddingTop = 60f
    val paddingBottom = 70f

    // Track touch interactions
    var touchX by remember { mutableStateOf<Float?>(null) }
    val textMeasurer = rememberTextMeasurer()

    val labelStyle = TextStyle(
        color = themeOnSurface.copy(alpha = 0.6f),
        fontSize = 10.sp
    )
    val tooltipStyle = TextStyle(
        color = themeOnPrimary,
        fontSize = 11.sp
    )

    // Average price calculation
    val averagePrice = pricesList.average()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(prices) {
                detectTapGestures(
                    onTap = { offset ->
                        touchX = offset.x
                    }
                )
            }
            .pointerInput(prices) {
                detectDragGestures(
                    onDragStart = { offset ->
                        touchX = offset.x
                    },
                    onDrag = { change, _ ->
                        touchX = change.position.x
                        change.consume()
                    },
                    onDragEnd = {
                        touchX = null
                        selectedPointListener(null)
                    }
                )
            }
    ) {
        val width = size.width
        val height = size.height

        val chartWidth = width - paddingLeft - paddingRight
        val chartHeight = height - paddingTop - paddingBottom

        if (chartWidth <= 0 || chartHeight <= 0) return@Canvas

        val stepX = chartWidth / (prices.size - 1).coerceAtLeast(1)

        // Helper to map index and price to X, Y screen coordinates
        fun getCoordinates(index: Int, price: Double): Offset {
            val x = paddingLeft + (index * stepX)
            // Prevent division by zero if priceRange is 0
            val fraction = if (priceRange > 0.0) (price - minPrice) / priceRange else 0.5
            val y = paddingTop + chartHeight - (fraction * chartHeight).toFloat()
            return Offset(x, y)
        }

        // Draw horizontal grid lines (Y-axis grid)
        val gridCount = 4
        for (i in 0..gridCount) {
            val fraction = i.toFloat() / gridCount
            val gridPrice = minPrice + fraction * priceRange
            val gridY = paddingTop + chartHeight - (fraction * chartHeight).toFloat()

            // Grid Line
            drawLine(
                color = Color.LightGray.copy(alpha = 0.15f),
                start = Offset(paddingLeft, gridY),
                end = Offset(width - paddingRight, gridY),
                strokeWidth = 1.dp.toPx()
            )

            // Y-axis price label
            val priceLabel = String.format("%.2f THB", gridPrice)
            val measuredText = textMeasurer.measure(priceLabel, style = labelStyle)
            drawText(
                textLayoutResult = measuredText,
                topLeft = Offset(10f, gridY - measuredText.size.height / 2f)
            )
        }

        // Draw historic average line (dashed)
        val avgY = paddingTop + chartHeight - (if (priceRange > 0.0) (averagePrice - minPrice) / priceRange else 0.5 * chartHeight).toFloat()
        drawLine(
            color = themePrimary.copy(alpha = 0.5f),
            start = Offset(paddingLeft, avgY),
            end = Offset(width - paddingRight, avgY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        )

        val avgLabel = String.format("Avg: %.2f", averagePrice)
        drawText(
            textLayoutResult = textMeasurer.measure(avgLabel, style = labelStyle),
            topLeft = Offset(paddingLeft + 10f, avgY - 45f)
        )

        // Build the line path and area path
        val linePath = Path()
        val areaPath = Path()

        prices.forEachIndexed { index, priceObj ->
            val point = getCoordinates(index, priceObj.price)
            if (index == 0) {
                linePath.moveTo(point.x, point.y)
                areaPath.moveTo(point.x, point.y)
            } else {
                linePath.lineTo(point.x, point.y)
                areaPath.lineTo(point.x, point.y)
            }
        }

        // Complete the area path for elegant gradient filling
        if (prices.isNotEmpty()) {
            val lastPoint = getCoordinates(prices.size - 1, prices.last().price)
            val firstPoint = getCoordinates(0, prices.first().price)
            areaPath.lineTo(lastPoint.x, paddingTop + chartHeight)
            areaPath.lineTo(firstPoint.x, paddingTop + chartHeight)
            areaPath.close()
        }

        // Draw glowing gradient background
        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    themePrimary.copy(alpha = 0.35f),
                    themePrimary.copy(alpha = 0.02f)
                ),
                startY = paddingTop,
                endY = paddingTop + chartHeight
            )
        )

        // Draw the primary trend line
        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(
                colors = listOf(themePrimary, themeTertiary, PriceUp)
            ),
            style = Stroke(
                width = 3.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Draw the moving average trend line if provided
        if (movingAverages != null && movingAverages.size == prices.size) {
            val maPath = Path()
            movingAverages.forEachIndexed { index, maValue ->
                val point = getCoordinates(index, maValue)
                if (index == 0) {
                    maPath.moveTo(point.x, point.y)
                } else {
                    maPath.lineTo(point.x, point.y)
                }
            }
            drawPath(
                path = maPath,
                color = themeTertiary,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                )
            )
        }

        // Draw date markers on X-axis (e.g. first, middle, last points)
        val xIndices = when {
            prices.size <= 3 -> prices.indices.toList()
            else -> listOf(0, prices.size / 2, prices.size - 1)
        }

        xIndices.forEach { index ->
            val priceObj = prices[index]
            val point = getCoordinates(index, priceObj.price)

            // Re-format "yyyy-MM-dd" into standard shorter dates like "08 Jul" or "08/07"
            val shortDate = try {
                val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val outputFormat = SimpleDateFormat("dd MMM", Locale.US)
                val date = inputFormat.parse(priceObj.date)
                if (date != null) outputFormat.format(date) else priceObj.date
            } catch (e: Exception) {
                priceObj.date
            }

            val measuredText = textMeasurer.measure(shortDate, style = labelStyle)
            drawText(
                textLayoutResult = measuredText,
                topLeft = Offset(point.x - measuredText.size.width / 2f, paddingTop + chartHeight + 10f)
            )
        }

        // Highlights for Max / Min points
        val maxIndex = prices.indexOfFirst { it.price == maxPrice }
        val minIndex = prices.indexOfFirst { it.price == minPrice }

        if (maxIndex != -1) {
            val maxPoint = getCoordinates(maxIndex, maxPrice)
            drawCircle(
                color = PriceUp,
                radius = 6.dp.toPx(),
                center = maxPoint
            )
            drawCircle(
                color = Color.White,
                radius = 3.dp.toPx(),
                center = maxPoint
            )
        }

        if (minIndex != -1 && minIndex != maxIndex) {
            val minPoint = getCoordinates(minIndex, minPrice)
            drawCircle(
                color = PriceDown,
                radius = 6.dp.toPx(),
                center = minPoint
            )
            drawCircle(
                color = Color.White,
                radius = 3.dp.toPx(),
                center = minPoint
            )
        }

        // Draw Tooltip / Vertical Line on User Interacting
        touchX?.let { xValue ->
            // Restrict interacting zone
            val boundedX = xValue.coerceIn(paddingLeft, paddingLeft + chartWidth)
            val relativeIndex = ((boundedX - paddingLeft) / stepX).roundToInt().coerceIn(0, prices.size - 1)

            val hoverPoint = prices[relativeIndex]
            val pointOffset = getCoordinates(relativeIndex, hoverPoint.price)

            // Callback to update parent widget
            selectedPointListener(hoverPoint)

            // Draw selection guide line
            drawLine(
                color = themeOnSurface.copy(alpha = 0.4f),
                start = Offset(pointOffset.x, paddingTop),
                end = Offset(pointOffset.x, paddingTop + chartHeight),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
            )

            // Glowing core dot
            drawCircle(
                color = themePrimary,
                radius = 8.dp.toPx(),
                center = pointOffset
            )
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx(),
                center = pointOffset
            )

            // Display floating tooltip box
            val maVal = movingAverages?.getOrNull(relativeIndex)
            val displayName = com.example.util.Trans.getFuelDisplayName(hoverPoint.fuelType, lang)
            val unit = com.example.util.Trans.getFuelUnit(hoverPoint.fuelType)
            val tooltipText = if (maVal != null) {
                "$displayName\nPrice: ${hoverPoint.price} $unit\nMA: $maVal $unit\n${hoverPoint.date}"
            } else {
                "$displayName\n${hoverPoint.price} $unit\n${hoverPoint.date}"
            }
            val measuredTooltip = textMeasurer.measure(tooltipText, style = tooltipStyle)

            val tooltipSize = measuredTooltip.size
            val boxWidth = tooltipSize.width.toFloat() + 30f
            val boxHeight = tooltipSize.height.toFloat() + 20f

            // Adjust box placement so it doesn't clip off the screen boundaries
            val tooltipX = (pointOffset.x - boxWidth / 2f).coerceIn(10f, width - boxWidth - 10f)
            val tooltipY = (pointOffset.y - boxHeight - 20f).coerceIn(10f, height - boxHeight - 10f)

            // Rounded background box
            drawRoundRect(
                color = themePrimary.copy(alpha = 0.95f),
                topLeft = Offset(tooltipX, tooltipY),
                size = Size(boxWidth, boxHeight),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )

            // Tooltip text drawing
            drawText(
                textLayoutResult = measuredTooltip,
                topLeft = Offset(tooltipX + 15f, tooltipY + 10f)
            )
        }
    }
}
