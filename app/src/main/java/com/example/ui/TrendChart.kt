package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TransactionEntity
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun TrendChart(
    transactions: List<TransactionEntity>,
    budgetLimit: Double,
    modifier: Modifier = Modifier,
    lineColor: Color = SpotifyGreen,
    currencySymbol: String = "$"
) {
    if (transactions.isEmpty()) {
        Box(
            modifier = modifier
                .background(DarkSurfaceLight, RoundedCornerShape(12.dp))
                .border(1.dp, NeutralGray, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("NO TRANSACTION TREND DATA", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Add transactions to see timeline", color = TextSecondary, fontSize = 11.sp)
            }
        }
        return;
    }

    // Sort transactions by date timestamp
    val sortedRecent = remember(transactions) {
        transactions.sortedBy { it.dateTimestamp }
    }

    // We calculate cumulative spending trend to show progress over the month
    val cumulativeTxs = remember(sortedRecent) {
        var cumulativeTotal = 0.0
        sortedRecent.map { tx ->
            cumulativeTotal += tx.amount
            tx.copy(amount = cumulativeTotal) // Create artificial items with cumulative totals
        }
    }

    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    
    // Simple state to store coordinate points for interactivity lookup
    var pointCoordinates by remember { mutableStateOf<List<Offset>>(emptyList()) }

    val dateFormat = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()) }

    Box(
        modifier = modifier
            .background(DarkSurface, RoundedCornerShape(12.dp))
            .border(1.dp, NeutralGray, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header / selected info details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SPENDING ACCUMULATION TREND",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tap nodes to see timestamped spends",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                // Highlighting overlay
                if (selectedIndex != null && selectedIndex!! < sortedRecent.size) {
                    val originalTx = sortedRecent[selectedIndex!!]
                    val cumAmount = cumulativeTxs[selectedIndex!!].amount
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Spend: ${currencySymbol}${String.format("%.2f", originalTx.amount)}",
                            color = lineColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Total as of date: ${currencySymbol}${String.format("%.2f", cumAmount)}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main drawing Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .pointerInput(cumulativeTxs) {
                        detectTapGestures { pressOffset ->
                            if (pointCoordinates.isNotEmpty()) {
                                var closestIndex = 0
                                var minDistance = Float.MAX_VALUE
                                for (i in pointCoordinates.indices) {
                                    val point = pointCoordinates[i]
                                    val dist = abs(point.x - pressOffset.x) + abs(point.y - pressOffset.y)
                                    if (dist < minDistance) {
                                        minDistance = dist
                                        closestIndex = i
                                    }
                                }
                                // Max selection touch radius (approx 48dp translated to px)
                                if (minDistance < 150f) {
                                    selectedIndex = closestIndex
                                } else {
                                    selectedIndex = null
                                }
                            }
                        }
                    }
            ) {
                Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val paddingLeft = 40f
                    val paddingRight = 40f
                    val paddingTop = 30f
                    val paddingBottom = 40f

                    val chartWidth = size.width - paddingLeft - paddingRight
                    val chartHeight = size.height - paddingTop - paddingBottom

                    // Set up Y-axis boundaries
                    val maxTxValue = cumulativeTxs.maxOfOrNull { it.amount } ?: 0.0
                    val maxYValue = (maxTxValue.coerceAtLeast(budgetLimit) * 1.15).toFloat()
                    val minYValue = 0f

                    // Set up X-axis boundaries (timestamps)
                    val minTime = cumulativeTxs.first().dateTimestamp
                    val maxTime = cumulativeTxs.last().dateTimestamp
                    val timeRange = (maxTime - minTime).coerceAtLeast(1) // Avoid divide by zero

                    // Calculate point locations
                    val points = cumulativeTxs.mapIndexed { idx, tx ->
                        val xRatio = if (cumulativeTxs.size > 1) {
                            (tx.dateTimestamp - minTime).toFloat() / timeRange
                        } else {
                            0.5f // center single item
                        }
                        
                        val yRatio = (tx.amount.toFloat() - minYValue) / (maxYValue - minYValue)

                        Offset(
                            x = paddingLeft + (xRatio * chartWidth),
                            y = size.height - paddingBottom - (yRatio * chartHeight)
                        )
                    }
                    
                    pointCoordinates = points

                    // 1. Draw horizontal grid lines & Y labels (Limit, half, zero)
                    val gridSteps = 3
                    for (i in 0..gridSteps) {
                        val ratio = i.toFloat() / gridSteps
                        val yCoord = size.height - paddingBottom - (ratio * chartHeight)
                        
                        // Draw grid lines
                        drawLine(
                            color = NeutralGray.copy(alpha = 0.5f),
                            start = Offset(paddingLeft, yCoord),
                            end = Offset(size.width - paddingRight, yCoord),
                            strokeWidth = 1f
                        )
                    }

                    // 2. Draw standard budget limit boundary line
                    val limitYRatio = (budgetLimit.toFloat() - minYValue) / (maxYValue - minYValue)
                    val limitY = size.height - paddingBottom - (limitYRatio * chartHeight)
                    if (limitY in paddingTop..(size.height - paddingBottom)) {
                        drawLine(
                            color = ColorOverBudget.copy(alpha = 0.65f),
                            start = Offset(paddingLeft, limitY),
                            end = Offset(size.width - paddingRight, limitY),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 10f), 0f)
                        )
                    }

                    // 3. Draw gradient bounds below accumulation line
                    if (points.size > 1) {
                        val fillPath = Path().apply {
                            moveTo(points.first().x, size.height - paddingBottom)
                            for (p in points) {
                                lineTo(p.x, p.y)
                            }
                            lineTo(points.last().x, size.height - paddingBottom)
                            close()
                        }
                        
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.35f), Color.Transparent),
                                startY = points.minOf { it.y },
                                endY = size.height - paddingBottom
                            )
                        )
                    }

                    // 4. Draw the Bezier curves or connecting lines
                    if (points.size > 1) {
                        val strokePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 1 until points.size) {
                                val prevPoint = points[i - 1]
                                val currentPoint = points[i]
                                // Smooth Cubic Bezier handles
                                val controlPoint1 = Offset(prevPoint.x + (currentPoint.x - prevPoint.x) / 2f, prevPoint.y)
                                val controlPoint2 = Offset(prevPoint.x + (currentPoint.x - prevPoint.x) / 2f, currentPoint.y)
                                cubicTo(
                                    controlPoint1.x, controlPoint1.y,
                                    controlPoint2.x, controlPoint2.y,
                                    currentPoint.x, currentPoint.y
                                )
                            }
                        }
                        drawPath(
                            path = strokePath,
                            color = lineColor,
                            style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    } else if (points.size == 1) {
                        // Just 1 single dot
                        drawCircle(
                            color = lineColor,
                            radius = 8f,
                            center = points.first()
                        )
                    }

                    // 5. Draw interactive dot nodes
                    points.forEachIndexed { index, point ->
                        val isSelected = index == selectedIndex
                        val radius = if (isSelected) 14f else 8f
                        
                        // Core dot fill
                        drawCircle(
                            color = if (isSelected) Color.White else lineColor,
                            radius = radius,
                            center = point
                        )

                        // Outer glowing border
                        drawCircle(
                            color = if (isSelected) lineColor else lineColor.copy(alpha = 0.4f),
                            radius = radius + (if (isSelected) 8f else 4f),
                            center = point,
                            style = Stroke(width = 3f)
                        )
                    }
                }
            }

            // X-axis label formatting: Timestamps
            Row(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val startLabel = dateFormat.format(Date(cumulativeTxs.first().dateTimestamp))
                val endLabel = dateFormat.format(Date(cumulativeTxs.last().dateTimestamp))
                Text(startLabel, color = TextMuted, fontSize = 9.sp)
                if (cumulativeTxs.size > 2) {
                    val midIdx = cumulativeTxs.size / 2
                    val midLabel = dateFormat.format(Date(cumulativeTxs[midIdx].dateTimestamp))
                    Text(midLabel, color = TextMuted, fontSize = 9.sp)
                }
                Text(endLabel, color = TextMuted, fontSize = 9.sp)
            }

            // Limit details annotation
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp, 2.dp)
                        .background(ColorOverBudget.copy(alpha = 0.8f))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "BUDGET BORDER TARGET LIMIT (${currencySymbol}${String.format("%.0f", budgetLimit)})",
                    color = TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        // Expanded absolute tooltip overlay
        if (selectedIndex != null && selectedIndex!! < sortedRecent.size) {
            val originalTx = sortedRecent[selectedIndex!!]
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 35.dp)
                    .background(CardBackground, RoundedCornerShape(8.dp))
                    .border(1.dp, lineColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = originalTx.description, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Amount: ${currencySymbol}${String.format("%.2f", originalTx.amount)} • ${if (originalTx.isRecurring) "Recurring" else "Variable"}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(text = dateFormat.format(Date(originalTx.dateTimestamp)), color = TextMuted, fontSize = 9.sp)
                }
            }
        }
    }
}
