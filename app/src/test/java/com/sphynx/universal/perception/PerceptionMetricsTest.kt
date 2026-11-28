package com.sphynx.universal.perception

import com.sphynx.universal.perception.PerceptionMetrics.Box
import com.sphynx.universal.perception.PerceptionMetrics.Frame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Phase 15 V1: perception metrics
class PerceptionMetricsTest {

    @Test fun iouAndDetection() {
        assertEquals(1.0, PerceptionMetrics.iou(Box(0, .5f, .5f, .2f, .2f), Box(0, .5f, .5f, .2f, .2f)), 1e-6)
        assertEquals(0.0, PerceptionMetrics.iou(Box(0, .1f, .1f, .1f, .1f), Box(0, .9f, .9f, .1f, .1f)), 1e-9)
        val labels = listOf(Box(0, .2f, .2f, .1f, .1f), Box(0, .6f, .6f, .1f, .1f), Box(1, .8f, .2f, .1f, .1f))
        val dets = listOf(Box(0, .2f, .21f, .1f, .1f, .9f), Box(0, .2f, .2f, .1f, .1f, .5f),  // the second is a duplicate: false positive
            Box(1, .1f, .9f, .1f, .1f, .4f))                                                 // wrong place: false positive; class 1 label missed
        val d = PerceptionMetrics.detection(listOf(labels to dets))
        assertEquals(1, d.perClass[0]!!.tp); assertEquals(1, d.perClass[0]!!.fp); assertEquals(1, d.perClass[0]!!.fn)
        assertEquals(0, d.perClass[1]!!.tp); assertEquals(1, d.perClass[1]!!.fp); assertEquals(1, d.perClass[1]!!.fn)
        assertEquals(0.5, d.perClass[0]!!.precision, 1e-9); assertEquals(0.5, d.perClass[0]!!.recall, 1e-9)
        assertEquals(1.0 / 3, d.total.precision, 1e-9)
        assertTrue(d.scored.first { it.score == 0.9f }.correct)
    }

    @Test fun calibration() {
        val perfect = List(10) { PerceptionMetrics.Scored(0.95f, true) } + List(10) { PerceptionMetrics.Scored(0.05f, false) }
        assertEquals(0.05, PerceptionMetrics.calibration(perfect).second, 1e-6)
        val over = List(10) { PerceptionMetrics.Scored(0.9f, it < 5) }                   // 90% sure, 50% right
        val (bins, ece) = PerceptionMetrics.calibration(over)
        assertEquals(1, bins.size); assertEquals(0.4, ece, 1e-6)
        assertTrue(PerceptionMetrics.calibration(emptyList()).second.isNaN())
    }

    @Test fun trackingCountsSwitchesPhantomsAndMisses() {
        val f = listOf(
            Frame(mapOf("A" to (0.1f to 0.1f), "B" to (0.5f to 0.5f)), mapOf(1 to (0.1f to 0.1f), 2 to (0.5f to 0.5f))),
            Frame(mapOf("A" to (0.12f to 0.1f), "B" to (0.5f to 0.52f)), mapOf(3 to (0.12f to 0.1f), 2 to (0.5f to 0.52f), 9 to (0.9f to 0.9f))),
            Frame(mapOf("A" to (0.14f to 0.1f), "B" to (0.5f to 0.54f)), mapOf(3 to (0.14f to 0.1f))))
        val t = PerceptionMetrics.tracking(f, gate = 0.05f)
        assertEquals(6, t.truths); assertEquals(5, t.matched); assertEquals(1, t.missed)
        assertEquals(1, t.phantoms); assertEquals(1, t.idSwitches)                         // A: track 1 then 3
        assertEquals(0.5, t.mota, 1e-9)
    }
}
