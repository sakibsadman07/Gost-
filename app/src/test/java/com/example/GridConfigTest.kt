package com.example

import com.example.model.GridConfig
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
    fun `any valid cell including bottom right corner can be toggled`() {
        val cornerIdx = GridConfig.cellIndex(23, 11)
        val result = GridConfig.tryToggleCell(emptySet(), cornerIdx)
        assertTrue(result is ToggleResult.Updated && cornerIdx in result.cells)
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
