package com.sphynx.universal.coach

import com.sphynx.universal.ObjectiveInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Phase 15 V4: context features from the match history
class ContextFeaturesTest {

    private val objectives = listOf(ObjectiveInfo("first", "First objective", 120), ObjectiveInfo("big", "Big objective", 480))
    private fun e(t: MatchContext.Type, at: Long, d: String) = MatchContext.Event(t, at, null, d, "test")

    @Test fun momentumPressureObjectiveAndStage() {
        val c = MatchContext()
        c.add(e(MatchContext.Type.ENEMY_DOWN, 100_000, "1")); c.add(e(MatchContext.Type.ENEMY_DOWN, 110_000, "2"))
        c.add(e(MatchContext.Type.ALLY_DOWN, 115_000, "1")); c.add(e(MatchContext.Type.ENEMY_DOWN, 1_000, "old"))
        c.observe(150_000, 400)
        val f = ContextFeatures.features(c, 150_000, 400, objectives, enemiesMissing = 3, missingForSec = 20)
        assertEquals(1, f.momentum)                          // the old one is outside the 2-minute window
        assertEquals("Big objective", f.nextObjective); assertEquals(80, f.objectiveInSec)
        assertEquals(ContextFeatures.Stage.EARLY, f.stage)
        assertTrue(f.lines.contains("3 enemies missing for 20 s (minimap)"))
        assertTrue(f.lines.first().startsWith("momentum +1 in the last 2 min"))
        assertTrue(!f.stale)
    }

    @Test fun unknownAndStale() {
        val c = MatchContext()
        val f = ContextFeatures.features(c, 10_000, null, objectives, null, null)
        assertNull(f.momentum); assertNull(f.nextObjective); assertEquals(ContextFeatures.Stage.UNKNOWN, f.stage); assertTrue(f.lines.isEmpty())
        c.add(e(MatchContext.Type.ENEMY_DOWN, 1_000, "1"))
        assertEquals("(out of date)", ContextFeatures.features(c, 20_000, 600, objectives, null, null).lines.last())
        assertEquals(ContextFeatures.Stage.MID, ContextFeatures.stage(600, objectives))
        assertEquals(ContextFeatures.Stage.LATE, ContextFeatures.stage(1000, objectives))
    }
}
