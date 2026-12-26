package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LemonGreen
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Original GO-ANALYSIS geometric vector brand mark + wordmark.
 * Renders crisply on both Midnight Navy (dark) and White (light) backgrounds.
 */
@Composable
fun GoAnalysisLogo(
    modifier: Modifier = Modifier,
    symbolSize: Dp = 36.dp,
    showWordmark: Boolean = true,
    showTagline: Boolean = false,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GoAnalysisSymbol(modifier = Modifier.size(symbolSize))
        if (showWordmark) {
            Column(verticalArrangement = Arrangement.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "GO",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (symbolSize >= 44.dp) 22.sp else 17.sp,
                        letterSpacing = 0.5.sp,
                        color = ElectricBlue,
                    )
                    Text(
                        text = "-ANALYSIS",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (symbolSize >= 44.dp) 22.sp else 17.sp,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (showTagline) {
                    Text(
                        text = "GLOBAL AI MARKET INTELLIGENCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                    )
                }
            }
        }
    }
}

@Composable
fun GoAnalysisSymbol(
    modifier: Modifier = Modifier,
) {
    val accentBlue = ElectricBlue
    val accentGreen = LemonGreen
    val outlineTone = MaterialTheme.colorScheme.onSurface

    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val stroke = w * 0.13f

            val gBrush = Brush.linearGradient(
                colors = listOf(accentBlue, Color(0xFF5A91FF)),
                start = Offset(0f, h),
                end = Offset(w * 0.6f, 0f),
            )
            val oBrush = Brush.linearGradient(
                colors = listOf(accentGreen, accentBlue),
                start = Offset(w * 0.4f, h),
                end = Offset(w * 0.95f, h * 0.15f),
            )
            val gStroke = Stroke(width = stroke, cap = StrokeCap.Round)
            val oStroke = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round)
            val trendPath = Path().apply {
                moveTo(w * 0.18f, h * 0.64f)
                lineTo(w * 0.36f, h * 0.48f)
                lineTo(w * 0.54f, h * 0.53f)
                lineTo(w * 0.88f, h * 0.14f)
            }
            val trendStroke = Stroke(width = w * 0.06f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val arrowPath = Path().apply {
                moveTo(w * 0.72f, h * 0.16f)
                lineTo(w * 0.89f, h * 0.12f)
                lineTo(w * 0.87f, h * 0.29f)
            }
            val arrowStroke = Stroke(width = w * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val arcTopLeftG = Offset(w * 0.08f, h * 0.22f)
            val arcTopLeftO = Offset(w * 0.40f, h * 0.22f)
            val arcSize = Size(w * 0.50f, h * 0.56f)

            onDrawBehind {
                drawArc(
                    brush = gBrush,
                    startAngle = 35f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = arcTopLeftG,
                    size = arcSize,
                    style = gStroke,
                )
                drawArc(
                    brush = oBrush,
                    startAngle = 15f,
                    sweepAngle = 295f,
                    useCenter = false,
                    topLeft = arcTopLeftO,
                    size = arcSize,
                    style = oStroke,
                )
                drawPath(
                    path = trendPath,
                    color = outlineTone,
                    style = trendStroke,
                )
                drawPath(
                    path = arrowPath,
                    color = accentGreen,
                    style = arrowStroke,
                )
                drawCircle(color = accentGreen, radius = w * 0.045f, center = Offset(w * 0.36f, h * 0.48f))
                drawCircle(color = accentBlue, radius = w * 0.04f, center = Offset(w * 0.54f, h * 0.53f))
            }
        },
    )
}
