package com.example.model

import java.util.Locale
import kotlin.math.ceil
import kotlin.math.hypot

enum class SafeZoneSize(val span: Int) {
    SMALL(2),   // 2x2 = 4 cells
    MEDIUM(3),  // 3x3 = 9 cells
    LARGE(4);   // 4x4 = 16 cells

    companion object {
        fun fromName(name: String?): SafeZoneSize =
            entries.firstOrNull { it.name == name } ?: SMALL
    }
}

enum class SafeZoneCorner {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT;

    companion object {
        fun fromName(name: String?): SafeZoneCorner =
            entries.firstOrNull { it.name == name } ?: BOTTOM_RIGHT
    }
}

data class SafeZoneConfig(
    val size: SafeZoneSize = SafeZoneSize.SMALL,
    val corner: SafeZoneCorner = SafeZoneCorner.BOTTOM_RIGHT
) {
    val cellCount: Int get() = size.span * size.span
}

data class GridRect(
    val startRow: Int,
    val startCol: Int,
    val endRowInclusive: Int,
    val endColInclusive: Int
) {
    val rowSpan: Int get() = endRowInclusive - startRow + 1
    val colSpan: Int get() = endColInclusive - startCol + 1
}

object GridConfig {
    const val COLS = 12
    const val ROWS = 24
    const val TOTAL_CELLS = COLS * ROWS // 288
    const val MAX_BLOCKED_PERCENT = 40
    const val MAX_BLOCKED_CELLS = (TOTAL_CELLS * MAX_BLOCKED_PERCENT) / 100 // 115 (39.93%)

    fun cellIndex(row: Int, col: Int): Int = row * COLS + col

    fun rowOf(index: Int): Int = index / COLS

    fun colOf(index: Int): Int = index % COLS

    fun isValidCell(row: Int, col: Int): Boolean = row in 0 until ROWS && col in 0 until COLS

    fun safeZoneRect(safeZone: SafeZoneConfig = SafeZoneConfig()): GridRect {
        val span = safeZone.size.span
        val startRow = when (safeZone.corner) {
            SafeZoneCorner.TOP_LEFT, SafeZoneCorner.TOP_RIGHT -> 0
            SafeZoneCorner.BOTTOM_LEFT, SafeZoneCorner.BOTTOM_RIGHT -> ROWS - span
        }
        val startCol = when (safeZone.corner) {
            SafeZoneCorner.TOP_LEFT, SafeZoneCorner.BOTTOM_LEFT -> 0
            SafeZoneCorner.TOP_RIGHT, SafeZoneCorner.BOTTOM_RIGHT -> COLS - span
        }
        return GridRect(
            startRow = startRow,
            startCol = startCol,
            endRowInclusive = startRow + span - 1,
            endColInclusive = startCol + span - 1
        )
    }

    /**
     * Returns true when (row, col) falls inside the configured emergency SAFE zone corner.
     */
    fun isEmergencySafeCell(
        row: Int,
        col: Int,
        safeZone: SafeZoneConfig = SafeZoneConfig()
    ): Boolean {
        if (!isValidCell(row, col)) return false
        val rect = safeZoneRect(safeZone)
        return row in rect.startRow..rect.endRowInclusive &&
            col in rect.startCol..rect.endColInclusive
    }

    fun isEmergencySafeIndex(
        index: Int,
        safeZone: SafeZoneConfig = SafeZoneConfig()
    ): Boolean {
        if (index !in 0 until TOTAL_CELLS) return false
        return isEmergencySafeCell(rowOf(index), colOf(index), safeZone)
    }

    /**
     * Suggests the corner with the fewest detected ghost cells (preferring a completely clean corner).
     */
    fun findCleanestCorner(
        ghostCells: Set<Int>,
        size: SafeZoneSize,
        currentCorner: SafeZoneCorner
    ): SafeZoneCorner {
        return SafeZoneCorner.entries
            .sortedBy { corner ->
                val candidate = SafeZoneConfig(size = size, corner = corner)
                val hitsInCorner = ghostCells.count { isEmergencySafeIndex(it, candidate) }
                // Slight tie-breaker preference for moving away from currentCorner if tied
                hitsInCorner * 10 + if (corner == currentCorner) 1 else 0
            }
            .first()
    }

    /**
     * Enforces all safety invariants: valid bounds, never blocks the configured SAFE zone,
     * and never exceeds 40% (115/288 cells).
     */
    fun sanitizeBlockedCells(
        cells: Iterable<Int>,
        safeZone: SafeZoneConfig = SafeZoneConfig()
    ): Set<Int> {
        val result = linkedSetOf<Int>()
        for (idx in cells.sorted()) {
            if (idx in 0 until TOTAL_CELLS && !isEmergencySafeIndex(idx, safeZone)) {
                result.add(idx)
                if (result.size >= MAX_BLOCKED_CELLS) break
            }
        }
        return result
    }

    fun tryToggleCell(
        current: Set<Int>,
        index: Int,
        safeZone: SafeZoneConfig = SafeZoneConfig()
    ): ToggleResult {
        if (index !in 0 until TOTAL_CELLS) {
            return ToggleResult.Updated(current)
        }
        if (isEmergencySafeIndex(index, safeZone)) {
            return ToggleResult.EmergencyCornerProtected
        }
        return if (index in current) {
            ToggleResult.Updated(current - index)
        } else if (current.size >= MAX_BLOCKED_CELLS) {
            ToggleResult.SafetyCapReached
        } else {
            ToggleResult.Updated(current + index)
        }
    }

    fun mergeWithCap(
        existing: Set<Int>,
        additions: Iterable<Int>,
        safeZone: SafeZoneConfig = SafeZoneConfig()
    ): MergeResult {
        val cleanExisting = sanitizeBlockedCells(existing, safeZone)
        val merged = cleanExisting.toMutableSet()
        var capped = false
        for (idx in additions) {
            if (idx in 0 until TOTAL_CELLS &&
                !isEmergencySafeIndex(idx, safeZone) &&
                idx !in merged
            ) {
                if (merged.size >= MAX_BLOCKED_CELLS) {
                    capped = true
                    break
                }
                merged.add(idx)
            }
        }
        return MergeResult(cells = merged, wasCapped = capped)
    }

    fun percentageOfScreen(cellCount: Int): Float =
        (cellCount.coerceIn(0, TOTAL_CELLS).toFloat() / TOTAL_CELLS.toFloat()) * 100f

    fun formatPercent(cellCount: Int): String =
        String.format(Locale.US, "%.1f", percentageOfScreen(cellCount))

    /**
     * Merges blocked cells into horizontal row runs, then merges adjacent rows
     * with identical column spans into taller rectangles to minimize WindowManager views.
     */
    fun mergeCellsIntoRects(
        blockedCells: Set<Int>,
        safeZone: SafeZoneConfig = SafeZoneConfig()
    ): List<GridRect> {
        val safe = sanitizeBlockedCells(blockedCells, safeZone)
        if (safe.isEmpty()) return emptyList()

        val rowRuns = mutableListOf<GridRect>()
        for (r in 0 until ROWS) {
            var c = 0
            while (c < COLS) {
                if (cellIndex(r, c) in safe) {
                    val startC = c
                    while (c + 1 < COLS && cellIndex(r, c + 1) in safe) {
                        c++
                    }
                    rowRuns.add(GridRect(r, startC, r, c))
                }
                c++
            }
        }

        val mergedVertical = mutableListOf<GridRect>()
        val used = BooleanArray(rowRuns.size)
        for (i in rowRuns.indices) {
            if (used[i]) continue
            used[i] = true
            var current = rowRuns[i]
            for (j in i + 1 until rowRuns.size) {
                if (!used[j]) {
                    val candidate = rowRuns[j]
                    if (candidate.startRow == current.endRowInclusive + 1 &&
                        candidate.startCol == current.startCol &&
                        candidate.endColInclusive == current.endColInclusive
                    ) {
                        current = current.copy(endRowInclusive = candidate.endRowInclusive)
                        used[j] = true
                    }
                }
            }
            mergedVertical.add(current)
        }
        return mergedVertical
    }

    fun pointToCellIndex(x: Float, y: Float, widthPx: Float, heightPx: Float): Int? {
        if (widthPx <= 0f || heightPx <= 0f) return null
        val col = ((x / widthPx) * COLS).toInt().coerceIn(0, COLS - 1)
        val row = ((y / heightPx) * ROWS).toInt().coerceIn(0, ROWS - 1)
        return cellIndex(row, col)
    }

    /**
     * Interpolates along fast swipe segments so moving fingers don't skip grid cells.
     */
    fun cellsAlongSegment(
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        widthPx: Float,
        heightPx: Float
    ): Set<Int> {
        if (widthPx <= 0f || heightPx <= 0f) return emptySet()
        val dist = hypot((x1 - x0).toDouble(), (y1 - y0).toDouble()).toFloat()
        val cellMinDim = minOf(widthPx / COLS, heightPx / ROWS).coerceAtLeast(1f)
        val steps = ceil((dist / (cellMinDim * 0.4f)).toDouble()).toInt().coerceIn(1, 64)
        val visited = mutableSetOf<Int>()
        for (step in 0..steps) {
            val t = step.toFloat() / steps.toFloat()
            val px = x0 + (x1 - x0) * t
            val py = y0 + (y1 - y0) * t
            pointToCellIndex(px, py, widthPx, heightPx)?.let { visited.add(it) }
        }
        return visited
    }
}

sealed interface ToggleResult {
    data class Updated(val cells: Set<Int>) : ToggleResult
    data object SafetyCapReached : ToggleResult
    data object EmergencyCornerProtected : ToggleResult
}

data class MergeResult(
    val cells: Set<Int>,
    val wasCapped: Boolean
)
