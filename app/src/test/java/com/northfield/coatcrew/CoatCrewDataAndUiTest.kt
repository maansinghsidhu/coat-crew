package com.northfield.coatcrew

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.northfield.coatcrew.data.ai.AiPrepAssessor
import com.northfield.coatcrew.data.local.AppPreferencesStore
import com.northfield.coatcrew.data.local.CoatCrewDatabase
import com.northfield.coatcrew.data.local.toDomain
import com.northfield.coatcrew.data.local.toEntity
import com.northfield.coatcrew.domain.engine.PaintTakeoffEngine
import com.northfield.coatcrew.domain.model.CanvasZone
import com.northfield.coatcrew.domain.model.PaintBid
import com.northfield.coatcrew.domain.model.PaintSurface
import com.northfield.coatcrew.domain.model.SurfaceMode
import com.northfield.coatcrew.ui.components.BidDockBar
import com.northfield.coatcrew.ui.components.RoomUnfoldCanvas
import com.northfield.coatcrew.ui.theme.CoatCrewTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CoatCrewDataAndUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun roomDatabaseSavesAndRestoresBidWithSurfacesWithoutCascadeWipe() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<CoatCrewApplication>()
        val db = Room.inMemoryDatabaseBuilder(context, CoatCrewDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.paintBidDao()
            val bid = PaintBid(
                id = "bid_test_1",
                projectName = "Cedar Crest Remodel",
                clientName = "J. Kim",
                surfaces = listOf(
                    PaintSurface(id = "s1", name = "Kitchen"),
                    PaintSurface(id = "s2", name = "West Siding", mode = SurfaceMode.EXTERIOR),
                ),
            )
            dao.saveBidWithSurfaces(
                bid.toEntity(),
                bid.surfaces.mapIndexed { idx, s -> s.toEntity(bid.id, idx) },
            )
            dao.saveBidWithSurfaces(
                bid.copy(projectName = "Cedar Crest Updated").toEntity(),
                bid.surfaces.mapIndexed { idx, s -> s.toEntity(bid.id, idx) },
            )
            val loaded = dao.getBidWithSurfaces("bid_test_1")?.toDomain()
            assertEquals("Cedar Crest Updated", loaded?.projectName)
            assertEquals(2, loaded?.surfaces?.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun dataStorePersistsDynamicColorAndProPreviewSettings() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<CoatCrewApplication>()
        val store = AppPreferencesStore(context)
        store.setDynamicColor(true)
        store.setProPreviewOverride(true)
        val settings = store.settingsFlow.first()
        assertTrue(settings.dynamicColorEnabled)
        assertTrue(settings.proPreviewOverride)
    }

    @Test
    fun aiPrepAssessorReturnsDeterministicOfflinePreviewWhenFirebaseUnprovisioned() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<CoatCrewApplication>()
        val assessor = AiPrepAssessor(context)
        val result = assessor.assessPhoto(null, SurfaceMode.EXTERIOR)
        assertTrue(result.isOfflinePreview)
        assertEquals(SurfaceMode.EXTERIOR, result.detectedMode)
    }

    @Test
    fun roomUnfoldCanvasAndBidDockRenderAndCycleZoneCoats() {
        val bid = PaintBid(surfaces = listOf(PaintSurface(name = "Primary Suite")))
        val calc = PaintTakeoffEngine.calculateBid(bid)
        var cycledZone: CanvasZone? = null

        composeRule.setContent {
            CoatCrewTheme {
                RoomUnfoldCanvas(
                    surface = bid.surfaces.first(),
                    breakdown = calc.surfaceBreakdowns.first(),
                    onCycleZone = { cycledZone = it },
                )
                BidDockBar(
                    calculation = calc,
                    onOpenBidSheet = {},
                    onQuickSave = {},
                )
            }
        }

        composeRule.onNodeWithTag("canvas_room_unfold").assertIsDisplayed()
        composeRule.onNodeWithTag("zone_wall_north").performClick()
        assertEquals(CanvasZone.WALL_NORTH, cycledZone)
        composeRule.onNodeWithTag("btn_open_bid_sheet").assertIsDisplayed()
    }
}
