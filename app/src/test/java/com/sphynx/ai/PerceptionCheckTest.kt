package com.sphynx.ai

import org.junit.Assert.assertEquals
import org.junit.Test

// Phase 15 V2: the reviewed set's YOLO labels are read as boxes; broken lines are skipped
class PerceptionCheckTest {
    @Test fun yoloLabels() {
        val b = PerceptionCheck.parseLabels("0 0.5 0.5 0.1 0.2\n\n3 0.1 0.2 0.05 0.05 extra\nbroken line\n2 x 0.1 0.1 0.1")
        assertEquals(listOf(0, 3), b.map { it.cls })
        assertEquals(0.2f, b[0].h, 1e-6f)
    }
}
