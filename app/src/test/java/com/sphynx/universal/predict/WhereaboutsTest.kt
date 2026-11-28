package com.sphynx.universal.predict

import com.sphynx.universal.predict.Whereabouts.LastSeen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Phase 15 V5: whereabouts and gank risk behave as they must (the fixtures; calibration waits for real matches)
class WhereaboutsTest {

    private val me = 0.5f to 0.5f
    private val speed = 0.025f

    @Test fun theAreaGrowsAndFades() {
        val fresh = Whereabouts.area(LastSeen("a", 0.55f, 0.5f, 1_000), me, speed, 0.12f)
        val old = Whereabouts.area(LastSeen("a", 0.55f, 0.5f, 30_000), me, speed, 0.12f)
        assertTrue(old.radius > fresh.radius)
        assertTrue(fresh.pNear > old.pNear)                       // older sightings count less
        assertEquals(0.0, Whereabouts.area(LastSeen("a", 0.95f, 0.95f, 1_000), me, speed, 0.12f).pNear, 1e-9)   // far away
        assertEquals(Whereabouts.MAX_RADIUS, Whereabouts.area(LastSeen("a", 0f, 0f, 44_000), me, speed, 0.12f).radius, 1e-6f)
    }

    @Test fun twoEnemiesCloseAndRecentWarn() {
        val r = Whereabouts.risk(listOf(LastSeen("a", 0.55f, 0.5f, 2_000), LastSeen("b", 0.45f, 0.55f, 3_000), LastSeen("c", 0.9f, 0.1f, 2_000)), me, speed)
        assertTrue(r.risk >= Whereabouts.WARN_AT)
        assertEquals(setOf("a", "b"), r.contributors.map { it.id }.toSet())
        assertTrue(r.warning!!.contains("2 enemies") && r.warning!!.contains("experimental"))
    }

    @Test fun oneEnemyOrOldOrFarDoesNotWarn() {
        assertNull(Whereabouts.risk(listOf(LastSeen("a", 0.55f, 0.5f, 2_000)), me, speed).warning)
        assertNull(Whereabouts.risk(listOf(LastSeen("a", 0.55f, 0.5f, 44_000), LastSeen("b", 0.45f, 0.5f, 44_000)), me, speed).warning)
        assertEquals(0.0, Whereabouts.risk(listOf(LastSeen("a", 0.95f, 0.95f, 1_000)), me, speed).risk, 1e-9)
        assertEquals(0.0, Whereabouts.risk(emptyList(), me, speed).risk, 0.0)
        assertEquals(0.0, Whereabouts.risk(listOf(LastSeen("a", 0.5f, 0.5f, 1_000)), null, speed).risk, 0.0)
    }
}
