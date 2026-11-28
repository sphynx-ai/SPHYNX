package com.sphynx.universal.perception

import com.sphynx.universal.TargetFusion
import com.sphynx.universal.TargetFusion.Observation
import com.sphynx.universal.TargetFusion.Source
import com.sphynx.universal.perception.PerceptionMetrics.Frame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Phase 15 V3 (13.12 item 8): replayable tracking sequences through TargetFusion, scored with PerceptionMetrics.
// Each scenario is generated deterministically (10 frames a second); its thresholds are regression limits.
class TrackingFixturesTest {

    private val me = 0.40f to 0.60f
    private data class Step(val ms: Long, val truth: Map<String, Pair<Float, Float>>, val obs: List<Observation>)

    private fun run(steps: List<Step>): PerceptionMetrics.Tracking {
        val f = TargetFusion()
        val frames = steps.map { s -> Frame(s.truth, f.update(s.ms, me, s.obs).associate { it.id to (it.x to it.y) }) }
        return PerceptionMetrics.tracking(frames, gate = 0.06f)
    }

    @Test fun anEnemyWalkingUnderYourIconKeepsItsIdentity() {
        // the enemy walks from the right through your icon: full icon, then only arcs (covered), then the icon again
        val steps = (0 until 30).map { i ->
            val x = 0.55f - i * 0.01f; val p = x to 0.60f
            val near = kotlin.math.abs(x - me.first) < 0.05f
            Step(i * 100L, mapOf("A" to p), if (near) listOf(Observation(x + 0.01f, 0.61f, Source.PARTIAL_ARC)) else listOf(Observation(x, 0.60f, Source.MAP_ICON)))
        }
        val t = run(steps)
        assertEquals(0, t.idSwitches); assertEquals(0, t.phantoms)
        assertTrue("missed ${t.missed}", t.missed <= 1)
    }

    @Test fun twoEnemiesCrossingAreNotSwappedMoreThanOnce() {
        val steps = (0 until 30).map { i ->
            // 0.07 apart at the crossing: inside the 0.09 tracking gate, outside the 0.05 merge gate
            val a = (0.20f + i * 0.02f) to 0.30f; val b = (0.78f - i * 0.02f) to 0.37f
            Step(i * 100L, mapOf("A" to a, "B" to b), listOf(Observation(a.first, a.second, Source.MAP_ICON), Observation(b.first, b.second, Source.MAP_ICON)))
        }
        val t = run(steps)
        assertTrue("identity switches ${t.idSwitches}", t.idSwitches <= 1)
        assertEquals(0, t.phantoms); assertTrue(t.mota >= 0.9)
    }

    @Test fun aScreenOnlyMonsterNeverBecomesALastingEnemy() {
        // a jungle monster with a red HP bar: the screen reports it for 3 s and no map icon ever backs it. As in the app,
        // a screen sighting passes TargetFusion.keepScreenEnemy first (first seen at 0, far from you, no map backing).
        val steps = (0 until 30).map { i ->
            val keep = TargetFusion.keepScreenEnemy(0L, i * 100L, mapConfirmedNear = false, distToYou = 0.33f, hp = 0.8f)
            Step(i * 100L, emptyMap(), if (keep) listOf(Observation(0.70f, 0.75f, Source.SCREEN)) else emptyList())
        }
        val t = run(steps)
        assertTrue("phantom frames ${t.phantoms}", t.phantoms <= 10)       // gone within about 0.8 s, never a lasting enemy
    }

    @Test fun specksNextToYourIconAreNeverEnemies() {
        val steps = (0 until 20).map { i -> Step(i * 100L, emptyMap(), listOf(Observation(0.42f, 0.61f, Source.PARTIAL_ARC), Observation(0.39f, 0.58f, Source.PARTIAL_ARC))) }
        assertEquals(0, run(steps).phantoms)
    }
}
