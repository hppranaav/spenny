package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun ProgressWheel(
    spent: Double,
    budget: Double,
    statusColorHex: String,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 12.dp,
    centerTitle: String? = null,
    currencySymbol: String = "$",
    centerValueFormatter: (Double) -> String = { "${currencySymbol}${String.format("%.0f", it)}" }
) {
    val progressFraction = if (budget > 0) (spent / budget).toFloat() else 0f
    
    // Smooth progress animation
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceAtMost(2f), // Let it wrap slightly past 100% (max 200%) to indicate extreme spend
        animationSpec = tween(durationMillis = 1000),
        label = "progress"
    )

    val indicatorColor = Color(android.graphics.Color.parseColor(statusColorHex))
    
    // Background track color with dark opacity
    val trackColor = Color(android.graphics.Color.parseColor(statusColorHex)).copy(alpha = 0.15f)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Draw the circular tracks
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val sizeMin = size.minDimension
            val radius = (sizeMin - strokeWidth.toPx()) / 2f
            
            // Draw background track (full circle)
            drawCircle(
                color = trackColor,
                radius = radius,
                style = Stroke(width = strokeWidth.toPx())
            )
            
            // Draw progress arc starting from top (-90 degrees)
            val sweepAngle = (animatedProgress * 360f).coerceAtMost(360f)
            
            drawArc(
                color = indicatorColor,
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )

            // If over budget, draw a beautiful secondary neon halo or outer warning line
            if (progressFraction > 1f) {
                val outerStroke = strokeWidth.toPx() * 0.25f
                val outerRadius = radius + strokeWidth.toPx() * 0.8f
                drawCircle(
                    color = ColorOverBudget.copy(alpha = 0.4f),
                    radius = outerRadius,
                    style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                )
            }
        }

        // Central text summaries
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(16.dp)
        ) {
            if (centerTitle != null) {
                Text(
                    text = centerTitle.uppercase(),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = centerValueFormatter(spent),
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(1.dp))
            
            val percentText = "${String.format("%.0f", progressFraction * 100)}%"
            Text(
                text = percentText,
                color = indicatorColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "/ ${centerValueFormatter(budget)}",
                color = TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
