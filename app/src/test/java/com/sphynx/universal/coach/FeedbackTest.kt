package com.sphynx.universal.coach

import com.sphynx.universal.DecisionKind
import com.sphynx.universal.EngineSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackTest {

    private fun rec(kind: DecisionKind, urgency: Recommendation.Urgency = Recommendation.Urgency.HIGH) = Recommendation(
        Recommendation.Horizon.TACTICAL, kind, urgency, 0.8f, EngineSource.RULES, 0L, 5_000L)

    private fun marks(book: Feedback.Book, k: Feedback.Key, helpful: Int, not: Int): Feedback.Book {
        var b = book
        repeat(helpful) { b = b.mark(k, true) }
        repeat(not) { b = b.mark(k, false) }
        return b
    }

    @Test fun countsAndRoundTrip() {
        val k = Feedback.Key("ENGAGE", "early game")
        val b = marks(Feedback.Book(), k, 2, 3)
        assertEquals(Feedback.Stats(2, 3), b.of(k))
        assertEquals(5, b.total)
        val again = Feedback.Book.decode(b.encode())
        assertEquals(b.stats, again.stats)
    }

    @Test fun decodeIgnoresBrokenParts() {
        val b = Feedback.Book.decode("ENGAGE/mid game=1,2;broken;FARM/late=x,1;RETREAT/early game=-1,2;POKE/early game=3,0")
        assertEquals(2, b.stats.size)
        assertEquals(Feedback.Stats(1, 2), b.of(Feedback.Key("ENGAGE", "mid game")))
        assertEquals(0, Feedback.Book.decode(null).total)
    }

    @Test fun fewMarksAreShownButNeverReorder() {
        val k = Feedback.Key("ENGAGE", "mid game")
        val b = marks(Feedback.Book(), k, 0, 4)
        val out = Feedback.rank(listOf(rec(DecisionKind.ENGAGE), rec(DecisionKind.FARM)), "mid game", b)
        assertEquals(DecisionKind.ENGAGE, out[0].rec.kind)
        assertFalse(out[0].demoted)
        assertTrue(out[0].line.contains("helpful 0 of 4 (a small sample)"))
    }

    @Test fun rejectedKindMovesDownAndSaysSo() {
        val k = Feedback.Key("ENGAGE", "mid game")
        val b = marks(Feedback.Book(), k, 1, 5)
        val out = Feedback.rank(listOf(rec(DecisionKind.ENGAGE), rec(DecisionKind.FARM)), "mid game", b)
        assertEquals(listOf(DecisionKind.FARM, DecisionKind.ENGAGE), out.map { it.rec.kind })
        assertTrue(out[1].demoted)
        assertTrue(out[1].line.contains("moved down: you marked it helpful 1 of 6"))
        // another stage is not affected
        val other = Feedback.rank(listOf(rec(DecisionKind.ENGAGE), rec(DecisionKind.FARM)), "late game", b)
        assertEquals(DecisionKind.ENGAGE, other[0].rec.kind)
    }

    @Test fun criticalAdviceIsNeverMovedDown() {
        val k = Feedback.Key("RETREAT", "mid game")
        val b = marks(Feedback.Book(), k, 0, 10)
        val out = Feedback.rank(listOf(rec(DecisionKind.RETREAT, Recommendation.Urgency.CRITICAL), rec(DecisionKind.FARM)), "mid game", b)
        assertEquals(DecisionKind.RETREAT, out[0].rec.kind)
        assertFalse(out[0].demoted)
    }

    @Test fun helpfulKindKeepsItsPlace() {
        val k = Feedback.Key("ENGAGE", "mid game")
        val b = marks(Feedback.Book(), k, 6, 1)
        val out = Feedback.rank(listOf(rec(DecisionKind.ENGAGE), rec(DecisionKind.FARM)), "mid game", b)
        assertEquals(DecisionKind.ENGAGE, out[0].rec.kind)
        assertTrue(out[0].line.endsWith("helpful 6 of 7"))
    }
}
