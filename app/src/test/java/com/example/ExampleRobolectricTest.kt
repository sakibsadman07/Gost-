package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.BlockMapRepository
import com.example.model.GridConfig
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Ghost Touch Blocker", appName)
    }

    @Test
    fun `repository saves blocked cells safely and supports bilingual switching`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = BlockMapRepository(context)

        val emergencyIdx = GridConfig.cellIndex(GridConfig.ROWS - 1, GridConfig.COLS - 1)
        val candidate = (0..150).toSet() + emergencyIdx

        repo.saveBlockedCells(candidate)
        repo.setLanguage(AppLanguage.BENGALI)
        repo.setShowOverlayTint(true)

        val loaded = repo.getCurrentConfig()
        assertEquals(GridConfig.MAX_BLOCKED_CELLS, loaded.blockedCells.size)
        assertFalse(emergencyIdx in loaded.blockedCells)
        assertEquals(AppLanguage.BENGALI, loaded.language)
        assertTrue(loaded.showOverlayTint)
    }
}
