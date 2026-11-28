package com.sphynx.universal.predict

import java.util.Locale
import kotlin.math.hypot

/**
 * PHASE 15, step V5 (WP-05, WP-03): where unseen enemies probably are, and the risk of a gank. Each enemy's likely area
 * is a circle around its last sighting that grows with the time since (walking speed) and fades with age. The chance
 * that it is within [zone] of you is the share of that circle within reach, times the fading; the gank risk is the chance
 * that at least one is. These are likelihoods with a radius, never positions, and the estimate is **not calibrated**
 * on real matches yet: it is labelled experimental and is never acted on. Game-free and pure, unit-tested.
 */
object Whereabouts {

    data class LastSeen(val id: String, val x: Float, val y: Float, val ageMs: Long)
    data class Area(val id: String, val x: Float, val y: Float, val radius: Float, val pNear: Double)
    data class Risk(val risk: Double, val contributors: List<Area>, val warning: String?)

    const val BASE_RADIUS = 0.04f
    const val MAX_RADIUS = 0.4f
    const val MAX_AGE_MS = 45_000L
    const val WARN_AT = 0.5

    fun area(e: LastSeen, self: Pair<Float, Float>, speedPerSec: Float, zone: Float): Area {
        val r = minOf(MAX_RADIUS, BASE_RADIUS + speedPerSec * e.ageMs / 1000f)
        val d = hypot(e.x - self.first, e.y - self.second)
        // the share of the likely circle within reach of you (a 1-D approximation along the line between you)
        val share = ((r + zone - d) / (2 * r)).toDouble().coerceIn(0.0, 1.0)
        val fade = (1.0 - e.ageMs.toDouble() / MAX_AGE_MS).coerceIn(0.0, 1.0)
        return Area(e.id, e.x, e.y, r, share * fade)
    }

    /** The gank risk at [self] from the enemies' last sightings ([speedPerSec]: map units a second; [zone]: what counts as near). */
    fun risk(seen: List<LastSeen>, self: Pair<Float, Float>?, speedPerSec: Float, zone: Float = 0.12f): Risk {
        if (self == null || seen.isEmpty()) return Risk(0.0, emptyList(), null)
        val areas = seen.filter { it.ageMs in 0..MAX_AGE_MS }.map { area(it, self, speedPerSec, zone) }
        val risk = 1.0 - areas.fold(1.0) { acc, a -> acc * (1.0 - a.pNear) }
        val near = areas.filter { it.pNear >= 0.2 }.sortedByDescending { it.pNear }
        val warning = if (risk >= WARN_AT && near.size >= 2) String.format(Locale.US,
            "gank risk %.0f%%: %d enemies last seen near you (experimental, not calibrated)", risk * 100, near.size) else null
        return Risk(risk, near, warning)
    }
}
