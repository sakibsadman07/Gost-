package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GridConfig
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GhostRed
import com.example.ui.theme.GuardEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SlateOutline

enum class CellVisualState {
    NORMAL,
    BLOCKED,
    RESPONSIVE,
    DEAD_CANDIDATE
}

@Composable
fun GridOverlayCanvas(
    cellStates: Map<Int, CellVisualState>,
    hitCounts: Map<Int, Int> = emptyMap(),
    safeCornerLabel: String,
    livePreviewMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier.fillMaxSize()) {
        val cellWidth = size.width / GridConfig.COLS
        val cellHeight = size.height / GridConfig.ROWS
        val inset = if (livePreviewMode) 0f else 1.5.dp.toPx()
        val cornerRadius = if (livePreviewMode) CornerRadius.Zero else CornerRadius(4.dp.toPx(), 4.dp.toPx())

        for (row in 0 until GridConfig.ROWS) {
            for (col in 0 until GridConfig.COLS) {
                val index = GridConfig.cellIndex(row, col)
                val left = col * cellWidth
                val top = row * cellHeight
                val isSafeCorner = GridConfig.isEmergencySafeCell(row, col)
                val state = cellStates[index] ?: CellVisualState.NORMAL

                val fillColor = when {
                    isSafeCorner -> ElectricCyan.copy(alpha = if (livePreviewMode) 0.14f else 0.10f)
                    state == CellVisualState.BLOCKED -> GhostRed.copy(alpha = if (livePreviewMode) 0.56f else 0.68f)
                    state == CellVisualState.RESPONSIVE -> GuardEmerald.copy(alpha = 0.52f)
                    state == CellVisualState.DEAD_CANDIDATE -> SafetyAmber.copy(alpha = 0.62f)
                    else -> Color.Transparent
                }

                if (fillColor != Color.Transparent) {
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(left + inset, top + inset),
                        size = Size(
                            (cellWidth - inset * 2f).coerceAtLeast(1f),
                            (cellHeight - inset * 2f).coerceAtLeast(1f)
                        ),
                        cornerRadius = cornerRadius
                    )
                }

                if (!livePreviewMode && state == CellVisualState.BLOCKED) {
                    drawRoundRect(
                        color = GhostRed,
                        topLeft = Offset(left + inset, top + inset),
                        size = Size(
                            (cellWidth - inset * 2f).coerceAtLeast(1f),
                            (cellHeight - inset * 2f).coerceAtLeast(1f)
                        ),
                        cornerRadius = cornerRadius,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                val hits = hitCounts[index] ?: 0
                if (hits > 0 && !isSafeCorner) {
                    val badge = if (hits > 99) "99+" else hits.toString()
                    val measured = textMeasurer.measure(
                        text = badge,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            left + (cellWidth - measured.size.width) / 2f,
                            top + (cellHeight - measured.size.height) / 2f
                        )
                    )
                }
            }
        }

        // Draw crisp tactical grid lines unless livePreviewMode is active
        val lineColor = if (livePreviewMode) SlateOutline.copy(alpha = 0.18f) else SlateOutline.copy(alpha = 0.48f)
        val strokeWidth = if (livePreviewMode) 0.5.dp.toPx() else 1.dp.toPx()

        for (c in 1 until GridConfig.COLS) {
            val x = c * cellWidth
            drawLine(
                color = lineColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = strokeWidth
            )
        }
        for (r in 1 until GridConfig.ROWS) {
            val y = r * cellHeight
            drawLine(
                color = lineColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = strokeWidth
            )
        }

        // Highlight permanent Emergency Safe Corner (bottom-right 2x2)
        val safeLeft = (GridConfig.COLS - GridConfig.EMERGENCY_CORNER_COLS) * cellWidth
        val safeTop = (GridConfig.ROWS - GridConfig.EMERGENCY_CORNER_ROWS) * cellHeight
        val safeWidth = GridConfig.EMERGENCY_CORNER_COLS * cellWidth
        val safeHeight = GridConfig.EMERGENCY_CORNER_ROWS * cellHeight

        drawRoundRect(
            color = ElectricCyan.copy(alpha = 0.9f),
            topLeft = Offset(safeLeft + 2.dp.toPx(), safeTop + 2.dp.toPx()),
            size = Size(
                (safeWidth - 4.dp.toPx()).coerceAtLeast(1f),
                (safeHeight - 4.dp.toPx()).coerceAtLeast(1f)
            ),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(
                width = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
            )
        )

        val safeLabelMeasured = textMeasurer.measure(
            text = safeCornerLabel,
            style = TextStyle(
                color = ElectricCyan,
                fontSize = 10.sp,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            )
        )
        drawText(
            textLayoutResult = safeLabelMeasured,
            topLeft = Offset(
                safeLeft + (safeWidth - safeLabelMeasured.size.width) / 2f,
                safeTop + (safeHeight - safeLabelMeasured.size.height) / 2f
            )
        )
    }
}
