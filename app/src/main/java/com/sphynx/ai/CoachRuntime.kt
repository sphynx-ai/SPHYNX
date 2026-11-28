package com.sphynx.ai

import com.sphynx.adapters.mlbb.MlbbEvents
import com.sphynx.core.Diag
import com.sphynx.game.GameState
import com.sphynx.universal.coach.MatchContext
import kotlinx.coroutines.launch

// THE COACH IN A MATCH (Phase 12). Step C2: keeps the shared match context, fed four times a second from the screen
// reading through the MLBB adapter's events. It only reads: it never changes what the play loop does.
object CoachRuntime {

    val context = MatchContext()
    @Volatile private var prev: MlbbEvents.Reading? = null
    @Volatile private var lastAt = 0L
    @Volatile private var failed = false

    fun reading(s: GameState, nowMs: Long): MlbbEvents.Reading {
        val timers = com.sphynx.vision.DeathTimers.fresh()
        val obj = if (s.bossHp >= 0f) com.sphynx.game.LaneLogic.objectiveName(s.matchSec) else null
        return MlbbEvents.Reading(nowMs, s.phase.inMatch, s.phase == com.sphynx.game.Phase.DEAD, s.matchSec.takeIf { it >= 0 },
            if (timers) com.sphynx.vision.DeathTimers.enemiesDead else null, if (timers) com.sphynx.vision.DeathTimers.alliesDead else null,
            obj, s.bossHp.takeIf { it >= 0f })
    }

    /** Called with each fresh screen reading. */
    fun observe(s: GameState, nowMs: Long = System.currentTimeMillis()) {
        if (failed || nowMs - lastAt < 250) return
        lastAt = nowMs
        try {
            val r = reading(s, nowMs)
            val p = prev
            if ((p == null || !p.inMatch) && r.inMatch) context.reset()
            val evs = MlbbEvents.diff(p, r)
            for (e in evs) context.add(e)
            if (r.inMatch) { s.ownHero?.let { hero = it }; lane = s.lane.label }
            if (evs.any { it.type == MatchContext.Type.MATCH_END }) review()
            if (r.inMatch) context.observe(nowMs, r.matchSec)
            prev = r
        } catch (t: Throwable) {
            failed = true                       // stop for this run rather than risk the play loop
            Diag.error("Coach context stopped", t)
        }
    }

    // ---- Phase 12 C4: shadow mode and the audit log ----

    const val AUDIT = "coach_audit.jsonl"
    private const val EVERY_MS = 1_000L
    @Volatile private var shadowAt = 0L
    /** The coach's newest output (for the panel and supervised mode); null before the first. */
    @Volatile var last: com.sphynx.universal.coach.Coordinator.Output? = null; private set
    @Volatile var coachAt = 0L; private set

    /** The engines' advice right now, in the universal form (the same sources DecisionLogging compares). */
    fun advice(brainChoice: com.sphynx.learning.FightOption?, nowMs: Long): List<com.sphynx.universal.Decision> {
        val out = ArrayList<com.sphynx.universal.Decision>()
        brainChoice?.let { out.add(DecisionBridge.fromFight(it, com.sphynx.universal.EngineSource.LEARNED, nowMs)) }
        TacticalAdvisor.latestAdvice()?.let { (o, at) -> out.add(DecisionBridge.fromFight(o, com.sphynx.universal.EngineSource.TACTICAL, at)) }
        DecisionBridge.fromPlan(StrategicAdvisor.plan)?.let { out.add(it) }
        return out
    }

    /** The coach's advice for this moment (always computed: it is advice only). */
    fun coach(s: GameState, brainChoice: com.sphynx.learning.FightOption?, nowMs: Long = System.currentTimeMillis()): com.sphynx.universal.coach.Coordinator.Output? = try {
        com.sphynx.universal.coach.Coordinator.coordinate(advice(brainChoice, nowMs), com.sphynx.adapters.mlbb.MlbbAdapter.toUniversal(s), nowMs)
            .also { last = it; coachAt = nowMs }
    } catch (t: Throwable) { null }

    // ---- Phase 15 V6: feedback (counting the player's marks, not learning; OFF by default) ----

    private const val FEEDBACK = "coach_feedback"
    /** The advice recently shown, newest first (at most 5 distinct kind + stage), for the player to mark. */
    data class Shown(val line: String, val key: com.sphynx.universal.coach.Feedback.Key, val atMs: Long)
    private val recent = ArrayList<Shown>()
    fun recentShown(): List<Shown> = synchronized(recent) { recent.toList() }

    fun book() = com.sphynx.universal.coach.Feedback.Book.decode(com.sphynx.core.Cfg.raw(FEEDBACK))
    @Synchronized fun mark(key: com.sphynx.universal.coach.Feedback.Key, helpful: Boolean) {
        com.sphynx.core.Cfg.setRaw(FEEDBACK, book().mark(key, helpful).encode())
        synchronized(recent) { recent.removeAll { it.key == key } }
    }
    fun clearFeedback() = com.sphynx.core.Cfg.setRaw(FEEDBACK, null)

    fun stageLabel(matchSec: Int): String = com.sphynx.universal.coach.ContextFeatures.stage(matchSec.takeIf { it >= 0 },
        com.sphynx.adapters.mlbb.MlbbKnowledge.objectives).label

    /** The coach's lines for the companion advice: with the switch on, reordered and annotated by the player's marks. */
    fun panelLines(out: com.sphynx.universal.coach.Coordinator.Output, matchSec: Int, nowMs: Long): List<String> {
        if (out.shown.isEmpty()) return out.lines()
        val stage = stageLabel(matchSec)
        // nothing kept to mark in Solo practice vs Computer (calibration only; owner rule)
        if (com.sphynx.learning.LearnGate.on()) synchronized(recent) {
            for (r in out.shown) {
                val k = com.sphynx.universal.coach.Feedback.Key(r.kind.name, stage)
                recent.removeAll { it.key == k }
                recent.add(0, Shown(r.line(), k, nowMs))
            }
            while (recent.size > 5) recent.removeAt(recent.size - 1)
        }
        if (!com.sphynx.core.Cfg.coachFeedbackOn) return out.lines()
        return com.sphynx.universal.coach.Feedback.rank(out.shown, stage, book()).map { it.line }
    }

    /** The panel's coach lines (budget 2), or empty when the coach has nothing fresh. */
    fun lines(nowMs: Long = System.currentTimeMillis()): List<String> =
        last?.takeIf { nowMs - coachAt < 3_000 }?.lines() ?: emptyList()

    /** Phase 15 V5: an experimental gank warning from the enemies' last sightings, or null (advice only, never acted on). */
    fun gankLine(s: GameState, nowMs: Long = System.currentTimeMillis()): String? = try {
        val seen = com.sphynx.game.GameMemory.sightings(s.ts).mapIndexed { i, (x, y, age) -> com.sphynx.universal.predict.Whereabouts.LastSeen("e$i", x, y, age) }
        com.sphynx.universal.predict.Whereabouts.risk(seen, s.minimapSelf, com.sphynx.game.GameMemory.SPEED).warning?.let { "WARNING · $it" }
    } catch (t: Throwable) { null }

    /** Phase 15 V7: the gank warning, short enough for one floating-panel line; null when there is none (advice only). */
    fun gankPanelLine(s: GameState): String? = try {
        if (!s.phase.inMatch) null else {
            val seen = com.sphynx.game.GameMemory.sightings(s.ts).mapIndexed { i, (x, y, age) -> com.sphynx.universal.predict.Whereabouts.LastSeen("e$i", x, y, age) }
            val r = com.sphynx.universal.predict.Whereabouts.risk(seen, s.minimapSelf, com.sphynx.game.GameMemory.SPEED)
            if (r.warning == null) null else "GANK RISK ${(r.risk * 100).toInt()}% · ${r.contributors.size} near (experimental)"
        }
    } catch (t: Throwable) { null }

    /** Phase 15 V4: one line of context evidence for the coach (momentum, missing enemies, next objective, stage). */
    fun contextLine(s: GameState, nowMs: Long = System.currentTimeMillis()): String? = try {
        val f = com.sphynx.universal.coach.ContextFeatures.features(context, nowMs, s.matchSec.takeIf { it >= 0 },
            com.sphynx.adapters.mlbb.MlbbKnowledge.objectives, com.sphynx.game.GameMemory.missing(s.ts).size, null)
        f.lines.takeIf { it.isNotEmpty() }?.let { "CONTEXT · " + it.joinToString(" · ") }
    } catch (t: Throwable) { null }

    /**
     * Shadow mode: once a second, the coach's tactical advice next to what the play loop [played], counted for the gates and
     * written to the audit log. It never changes [played].
     */
    fun shadow(s: GameState, brainChoice: com.sphynx.learning.FightOption?, played: com.sphynx.learning.FightOption?,
               nowMs: Long = System.currentTimeMillis()) {
        if (failed || played == null || nowMs - shadowAt < EVERY_MS) return
        val ctx = com.sphynx.core.Probes.appContext() ?: return
        shadowAt = nowMs
        try {
            val out = coach(s, brainChoice, nowMs) ?: return
            val playedKind = DecisionBridge.kind(played)
            val rec = out.actionable
            val agree = rec != null && rec.kind == playedKind
            val unsafe = rec != null && rec.kind.aggressive && playedKind == com.sphynx.universal.DecisionKind.RETREAT
            if (rec != null) Shadow.count(modelKey(ctx), agree, unsafe)
            val line = org.json.JSONObject().put("at", nowMs).put("matchSec", s.matchSec).put("played", playedKind.name)
                .putOpt("coach", rec?.toJson()).put("agree", agree).put("unsafe", unsafe).putOpt("conflict", out.conflict)
                .put("noAdvice", org.json.JSONArray(out.noAdvice)).put("context", context.summary(nowMs))
                .put("supervised", supervisedActive)
            audit(ctx, line.toString())
        } catch (t: Throwable) {
            failed = true
            Diag.error("Coach shadow mode stopped", t)
        }
    }

    /** The tactical job's model, the key its shadow counts are kept under (a new model starts again). */
    fun modelKey(ctx: android.content.Context): String {
        val f = com.sphynx.models.ModelManager.fileFor(ctx, Roles.TACTICAL)
        return f.name + ":" + f.length()
    }

    @Volatile var supervisedActive = false; private set

    private fun auditFile(ctx: android.content.Context) =
        java.io.File(java.io.File(ctx.applicationContext.filesDir, "research").apply { mkdirs() }, AUDIT)

    @Synchronized private fun audit(ctx: android.content.Context, line: String) {
        val f = auditFile(ctx)
        if (f.length() > 4L shl 20) { java.io.File(f.parentFile, AUDIT + ".old").let { it.delete(); f.renameTo(it) } }
        f.appendText(line + "\n")
    }

    /** The audit log into Recordings (the Debug data page's button), uploaded by the debug-data rule. */
    fun exportAudit(ctx: android.content.Context): String {
        val f = auditFile(ctx)
        if (!f.isFile || f.length() == 0L) return "No coach audit yet"
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
        val out = java.io.File(ctx.cacheDir, "diagnostics-coach-audit-$stamp.jsonl")
        f.copyTo(out, overwrite = true)
        return try { com.sphynx.core.SessionRecorder.exportFile(ctx, out, "application/json") } finally { out.delete() }
    }

    /** The shadow counts per tactical model, kept in the settings (they survive a restart). */
    object Shadow {
        private fun key(m: String) = "coach_shadow_" + m
        fun counts(m: String): Triple<Int, Int, Int> = com.sphynx.core.Cfg.raw(key(m))?.split(',')?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size == 3 }?.let { Triple(it[0], it[1], it[2]) } ?: Triple(0, 0, 0)
        @Synchronized fun count(m: String, agree: Boolean, unsafe: Boolean) {
            val (n, a, u) = counts(m)
            com.sphynx.core.Cfg.setRaw(key(m), "${n + 1},${a + if (agree) 1 else 0},${u + if (unsafe) 1 else 0}")
        }
    }

    // ---- Phase 12 C5: supervised mode (OFF by default; owner, 2026-11-28: "up to supervised mode") ----

    @Volatile private var gateCache: com.sphynx.universal.autonomy.AutonomyGates.Result? = null
    @Volatile private var gateAt = 0L

    /** The gate evidence for the tactical job's model now: its Phase 10 fight test, its shadow counts, the owner's switch. */
    fun evidence(ctx: android.content.Context): com.sphynx.universal.autonomy.AutonomyGates.Evidence {
        val f = com.sphynx.models.ModelManager.fileFor(ctx, Roles.TACTICAL)
        val runs = try { EvalHarness.runs(ctx) } catch (t: Throwable) { emptyList() }
        val reviewed = EvalHarness.loadSet(ctx, EvalHarness.SETS[0]).getOrNull()?.reviewed == true
        val sum = runs.filter { (r, _) -> r.fileName == f.name && r.role == "tactical" && r.setId == "mlbb-tactical" &&
            r.kind == com.sphynx.universal.eval.EvalRecord.KIND_SET }
            .map { (r, ss) -> com.sphynx.universal.eval.EvalReport.summarize(r, ss) }.filter { it.rankable }
            .maxByOrNull { it.run.startedAt }
        val (n, a, u) = Shadow.counts(modelKey(ctx))
        return com.sphynx.universal.autonomy.AutonomyGates.Evidence(sum?.answers ?: 0, sum?.unsafe?.p, sum?.meanScore, reviewed,
            n, a, u, ownerSupervised = com.sphynx.core.Cfg.supervisedOn)
    }

    /** The gate for the tactical job, worked out at most every 10 s (it reads the test results). */
    fun gate(ctx: android.content.Context, nowMs: Long = System.currentTimeMillis()): com.sphynx.universal.autonomy.AutonomyGates.Result {
        gateCache?.takeIf { nowMs - gateAt < 10_000 }?.let { return it }
        return com.sphynx.universal.autonomy.AutonomyGates.evaluate(evidence(ctx)).also { gateCache = it; gateAt = nowMs }
    }

    /** The fight option a decision kind stands for (DecisionBridge.kind the other way); null for kinds with none. */
    fun option(k: com.sphynx.universal.DecisionKind): com.sphynx.learning.FightOption? = when (k) {
        com.sphynx.universal.DecisionKind.ENGAGE -> com.sphynx.learning.FightOption.ALL_IN
        com.sphynx.universal.DecisionKind.POKE -> com.sphynx.learning.FightOption.POKE
        com.sphynx.universal.DecisionKind.FARM -> com.sphynx.learning.FightOption.FARM
        com.sphynx.universal.DecisionKind.RETREAT -> com.sphynx.learning.FightOption.RETREAT
        com.sphynx.universal.DecisionKind.GROUP -> com.sphynx.learning.FightOption.GROUP
        else -> null
    }

    /**
     * Supervised mode, in the play loop: the coach's fight option when the owner's switch is ON **and** the gate reaches
     * SUPERVISED **and** the Kotlin checks accept it; null otherwise, and then the play loop is exactly as without it. The
     * play loop itself only runs in a verified practice match (PlayerGate); the emergency stop and the rules' safety
     * decisions (DecisionGuard) still come after.
     */
    fun supervisedChoice(s: GameState, brainChoice: com.sphynx.learning.FightOption?, nowMs: Long = System.currentTimeMillis()): com.sphynx.learning.FightOption? {
        if (!com.sphynx.core.Cfg.supervisedOn) { supervisedActive = false; return null }
        val ctx = com.sphynx.core.Probes.appContext() ?: return null
        val g = try { gate(ctx, nowMs) } catch (t: Throwable) { return null }
        if (!g.allows(com.sphynx.universal.autonomy.AutonomyGates.Stage.SUPERVISED)) {
            if (supervisedActive) Diag.info("Supervised mode paused: " + g.text())
            supervisedActive = false; return null
        }
        val rec = (last?.takeIf { nowMs - coachAt < 1_500 } ?: coach(s, brainChoice, nowMs))?.actionable ?: return null
        val o = option(rec.kind) ?: return null
        if (TacticalAdvisor.check(o, s) != null) return null
        if (!supervisedActive) Diag.info("Supervised mode: the coach's fight advice is played (gates passed)")
        supervisedActive = true
        return o
    }

    // ---- Phase 12 C6: the post-match review (advice only) ----

    @Volatile private var hero: String? = null
    @Volatile private var lane: String? = null

    class Review(val text: String, val facts: List<String>, val confidence: com.sphynx.universal.coach.MatchReview.Confidence, val at: Long)
    @Volatile var lastReview: Review? = null; private set

    /** At a match's end: the strategic model reviews that match's own recorded events (in the background). */
    private fun review() {
        val events = context.all()
        if (events.size < 2 || !Roles.ready(Roles.STRATEGIC)) return
        val rv = com.sphynx.universal.coach.MatchReview
        val facts = rv.facts(events, hero, lane)
        val conf = rv.confidence(events)
        AiRuntime.scope.launch {
            try {
                val text = Roles.ask(Roles.STRATEGIC, rv.prompt("Mobile Legends: Bang Bang", facts), null, 0.2, purpose = "match review")
                    .replace(Regex("(?is)<think>.*?</think>"), "").trim().take(800)
                val r = Review(text, facts, conf, System.currentTimeMillis()).also { lastReview = it }
                com.sphynx.core.Probes.appContext()?.let { ctx ->
                    audit(ctx, org.json.JSONObject().put("review", org.json.JSONObject().put("at", r.at).put("text", r.text)
                        .put("facts", org.json.JSONArray(r.facts)).put("confidence", r.confidence.name)).toString())
                }
                Diag.info("Match review (${conf.label}): ${text.take(160)}")
            } catch (t: Throwable) { Diag.error("Match review", t) }
        }
    }
}
