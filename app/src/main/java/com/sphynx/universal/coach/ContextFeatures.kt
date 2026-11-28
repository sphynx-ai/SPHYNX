package com.sphynx.universal.coach

import com.sphynx.universal.ObjectiveInfo

/**
 * PHASE 15, step V4 (WP-02): context features from the match history, as evidence for the coach. Momentum: enemies
 * minus allies down over the last [windowMs]. Map pressure: how many enemies are missing and for how long (given by the
 * caller from its tracking). The next objective window from the game's own objectives (the adapter's knowledge). The
 * match stage. Each feature says where it comes from, and the whole set is marked out of date when the history is.
 * Game-free and pure, unit-tested.
 */
object ContextFeatures {

    enum class Stage(val label: String) { EARLY("early game"), MID("mid game"), LATE("late game"), UNKNOWN("stage unknown") }

    data class Features(val momentum: Int?, val enemiesMissing: Int?, val missingForSec: Int?, val nextObjective: String?,
                        val objectiveInSec: Int?, val stage: Stage, val stale: Boolean, val lines: List<String>)

    /** The stage from the match clock: before the second objective appears early, before [lateFromSec] mid, then late. */
    fun stage(matchSec: Int?, objectives: List<ObjectiveInfo>, lateFromSec: Int = 15 * 60): Stage {
        if (matchSec == null || matchSec < 0) return Stage.UNKNOWN
        val second = objectives.map { it.fromMatchSec }.sorted().getOrNull(1) ?: lateFromSec / 2
        return when { matchSec < second -> Stage.EARLY; matchSec < lateFromSec -> Stage.MID; else -> Stage.LATE }
    }

    fun features(ctx: MatchContext, nowMs: Long, matchSec: Int?, objectives: List<ObjectiveInfo>, enemiesMissing: Int?, missingForSec: Int?,
                 windowMs: Long = 120_000): Features {
        val since = nowMs - windowMs
        val down = ctx.count(MatchContext.Type.ENEMY_DOWN, since); val lost = ctx.count(MatchContext.Type.ALLY_DOWN, since)
        val any = ctx.recent(nowMs, windowMs).isNotEmpty()
        val momentum = if (any) down - lost else null
        val next = matchSec?.takeIf { it >= 0 }?.let { s -> objectives.filter { it.fromMatchSec > s }.minByOrNull { it.fromMatchSec } }
        val st = stage(matchSec, objectives)
        val stale = ctx.stale(nowMs)
        val lines = listOfNotNull(
            momentum?.let { "momentum ${if (it > 0) "+" else ""}$it in the last ${windowMs / 60_000} min (enemies down $down, allies down $lost; death timers)" },
            enemiesMissing?.takeIf { it > 0 }?.let { "$it enemies missing" + (missingForSec?.let { s -> " for $s s" } ?: "") + " (minimap)" },
            next?.let { "${it.label} in ${it.fromMatchSec - matchSec!!} s (game timer)" },
            if (st != Stage.UNKNOWN) st.label else null,
        )
        return Features(momentum, enemiesMissing, missingForSec, next?.label, next?.let { it.fromMatchSec - matchSec!! }, st, stale,
            if (stale && lines.isNotEmpty()) lines + "(out of date)" else lines)
    }
}
