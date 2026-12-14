package com.example

import com.example.model.GridConfig
import com.example.model.SafeZoneConfig
import com.example.model.SafeZoneCorner
import com.example.model.SafeZoneSize
import com.example.model.ToggleResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GridConfigTest {

    @Test
    fun `max blocked cells never exceeds 40 percent`() {
        assertEquals(288, GridConfig.TOTAL_CELLS)
        assertEquals(115, GridConfig.MAX_BLOCKED_CELLS)
        assertTrue(GridConfig.percentageOfScreen(GridConfig.MAX_BLOCKED_CELLS) <= 40f)
    }

    @Test
    fun `configurable safe zone sizes and corners protect exact cells`() {
        val topLeftLarge = SafeZoneConfig(size = SafeZoneSize.LARGE, corner = SafeZoneCorner.TOP_LEFT)
        val rect = GridConfig.safeZoneRect(topLeftLarge)
        assertEquals(0, rect.startRow)
        assertEquals(0, rect.startCol)
        assertEquals(3, rect.endRowInclusive)
        assertEquals(3, rect.endColInclusive)

        val protectedIdx = GridConfig.cellIndex(3, 3)
        assertTrue(GridConfig.isEmergencySafeIndex(protectedIdx, topLeftLarge))
        assertEquals(
            ToggleResult.EmergencyCornerProtected,
            GridConfig.tryToggleCell(emptySet(), protectedIdx, topLeftLarge)
        )

        // Old bottom-right corner is now blockable when SAFE zone moved to top-left
        val bottomRightIdx = GridConfig.cellIndex(23, 11)
        assertFalse(GridConfig.isEmergencySafeIndex(bottomRightIdx, topLeftLarge))
        val toggle = GridConfig.tryToggleCell(emptySet(), bottomRightIdx, topLeftLarge)
        assertTrue(toggle is ToggleResult.Updated && bottomRightIdx in toggle.cells)
    }

    @Test
    fun `findCleanestCorner avoids corner containing ghost hits`() {
        val ghostHits = setOf(
            GridConfig.cellIndex(23, 11), // bottom-right
            GridConfig.cellIndex(23, 0),  // bottom-left
            GridConfig.cellIndex(0, 11)   // top-right
        )
        val cleanest = GridConfig.findCleanestCorner(
            ghostCells = ghostHits,
            size = SafeZoneSize.SMALL,
            currentCorner = SafeZoneCorner.BOTTOM_RIGHT
        )
        assertEquals(SafeZoneCorner.TOP_LEFT, cleanest)
    }

    @Test
    fun `safety cap prevents adding 116th cell`() {
        val full = (0 until GridConfig.MAX_BLOCKED_CELLS).toSet()
        val result = GridConfig.tryToggleCell(full, 200)
        assertEquals(ToggleResult.SafetyCapReached, result)
    }

    @Test
    fun `mergeCellsIntoRects covers exact set of blocked cells`() {
        val cells = setOf(
            GridConfig.cellIndex(0, 0),
            GridConfig.cellIndex(0, 1),
            GridConfig.cellIndex(1, 0),
            GridConfig.cellIndex(1, 1),
            GridConfig.cellIndex(5, 3)
        )
        val rects = GridConfig.mergeCellsIntoRects(cells)
        assertEquals(2, rects.size)

        val expanded = mutableSetOf<Int>()
        for (rect in rects) {
            for (r in rect.startRow..rect.endRowInclusive) {
                for (c in rect.startCol..rect.endColInclusive) {
                    expanded.add(GridConfig.cellIndex(r, c))
                }
            }
        }
        assertEquals(cells, expanded)
    }

    @Test
    fun `swipe interpolation captures intermediate cells`() {
        val visited = GridConfig.cellsAlongSegment(
            x0 = 10f,
            y0 = 10f,
            x1 = 1190f,
            y1 = 10f,
            widthPx = 1200f,
            heightPx = 2400f
        )
        assertEquals(GridConfig.COLS, visited.size)
        for (c in 0 until GridConfig.COLS) {
            assertTrue(GridConfig.cellIndex(0, c) in visited)
        }
        assertFalse(GridConfig.cellIndex(1, 0) in visited)
    }
}
