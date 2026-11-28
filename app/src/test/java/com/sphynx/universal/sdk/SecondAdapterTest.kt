package com.sphynx.universal.sdk

import com.sphynx.testing.AdapterContractKit
import com.sphynx.testing.SdkDemoAdapter
import com.sphynx.universal.Decision
import com.sphynx.universal.DecisionKind
import com.sphynx.universal.EngineSource
import com.sphynx.universal.autonomy.AutonomyGates
import com.sphynx.universal.coach.Coordinator
import com.sphynx.universal.coach.MatchContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// Phase 14 K2: the universal core runs with a second (test-only) adapter, and names no MLBB knowledge itself
class SecondAdapterTest {

    private fun r(hp: Float?, enemies: Int, allies: Int = 1, minions: Int = 2) = SdkDemoAdapter.Reading(true, 400, hp, enemies, allies, minions, "ann")

    @Test fun theDemoAdapterPassesTheKitAndItsManifest() {
        val samples = listOf(r(0.8f, 1), r(null, 0, 0, 0), SdkDemoAdapter.Reading(false, -1, null, 0, 0, 0, null))
        assertEquals(emptyList<String>(), AdapterContractKit.check(SdkDemoAdapter, samples))
        assertEquals(emptyList<String>(), AdapterContractKit.manifest(SdkDemoAdapter, SdkDemoAdapter.manifest()))
        assertTrue(SdkDemoAdapter.manifest().matrixLine(conformancePassed = true).contains("not yet checked on a phone"))
    }

    @Test fun theCoreCoachesTheDemoGame() {
        val u = SdkDemoAdapter.toUniversal(r(0.8f, 1))
        val o = Coordinator.coordinate(listOf(Decision(DecisionKind.ENGAGE, EngineSource.TACTICAL, 400_000, 1000, 0.8f),
            Decision(DecisionKind.GROUP, EngineSource.STRATEGIC, 400_000, 30_000, 0.7f)), u, 400_100)
        assertEquals(DecisionKind.ENGAGE, o.actionable!!.kind)
        assertTrue(o.strategic!!.experimental)                         // this game's strategic advice is only experimental
        val low = SdkDemoAdapter.toUniversal(r(0.1f, 2))
        assertNull(Coordinator.coordinate(listOf(Decision(DecisionKind.ENGAGE, EngineSource.TACTICAL, 400_000, 1000, 0.9f)), low, 400_100).actionable)
        val c = MatchContext(); c.add(MatchContext.Event(MatchContext.Type.OBJECTIVE_TAKEN, 1, 300, "drake", "demo screen"))
        assertTrue(c.summary(2).contains("objective taken"))
        assertEquals(AutonomyGates.Stage.OBSERVE, AutonomyGates.evaluate(AutonomyGates.Evidence()).stage)
    }

    @Test fun theUniversalCodeNamesNoMlbbKnowledge() {
        val heroes = com.sphynx.game.HeroDb.allNames
        val words = heroes + com.sphynx.game.SpellDb.names + listOf("Turtle", "Lord", "MLBB", "Mobile Legends")
        val found = File("src/main/java/com/sphynx/universal").walkTopDown().filter { it.isFile && it.name.endsWith(".kt") }.flatMap { f ->
            f.readLines().mapIndexedNotNull { i, l ->
                val t = l.trimStart()
                if (t.startsWith("*") || t.startsWith("/*") || t.startsWith("//")) return@mapIndexedNotNull null
                val strings = Regex("\"([^\"]*)\"").findAll(l.substringBefore("//")).map { it.groupValues[1] }.toList()
                words.firstOrNull { w -> strings.any { s -> Regex("\\b" + Regex.escape(w) + "\\b", RegexOption.IGNORE_CASE).containsMatchIn(s) } }
                    ?.let { "${f.name}:${i + 1}: $it" }
            }
        }.toList()
        assertTrue("The universal code names MLBB knowledge:\n" + found.joinToString("\n"), found.isEmpty())
    }
}
