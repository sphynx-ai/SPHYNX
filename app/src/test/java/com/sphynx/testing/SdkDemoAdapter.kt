package com.sphynx.testing

import com.sphynx.universal.Capability
import com.sphynx.universal.CapabilitySet
import com.sphynx.universal.CharacterRole
import com.sphynx.universal.GameAdapter
import com.sphynx.universal.GameKnowledge
import com.sphynx.universal.LanePosition
import com.sphynx.universal.MatchPhase
import com.sphynx.universal.ObjectiveInfo
import com.sphynx.universal.Side
import com.sphynx.universal.SupportStatus
import com.sphynx.universal.UniversalMatchState
import com.sphynx.universal.UnitKind
import com.sphynx.universal.UnitState
import com.sphynx.universal.sdk.CapabilityManifest

// PHASE 14, step K2: a second adapter, in the tests only (never in the app), for a small made-up MOBA. It proves the
// universal core runs with a game that is not MLBB: different characters, lanes and objectives, and a different set of
// capabilities (strategic advice only experimental). No real game is claimed (owner decision 2026-11-28: SDK only).
object SdkDemoAdapter : GameAdapter<SdkDemoAdapter.Reading> {

    /** What the made-up game's screen reader reports (null / -1 = not read). */
    data class Reading(val inMatch: Boolean, val timeSec: Int, val hp: Float?, val enemies: Int, val allies: Int, val minions: Int,
                       val character: String?)

    override val gameId = "sdk_demo"
    override val displayName = "SDK demo MOBA (test only)"
    override val adapterVersion = 1
    override val capabilities = CapabilitySet(mapOf(
        Capability.SCREEN_PHASE to SupportStatus.PARTIAL, Capability.UNIT_HEALTH to SupportStatus.PARTIAL,
        Capability.TACTICAL_ADVICE to SupportStatus.PARTIAL, Capability.STRATEGIC_ADVICE to SupportStatus.EXPERIMENTAL))

    private val roster = mapOf("Ann" to CharacterRole.MAGE, "Borr" to CharacterRole.TANK, "Cael" to CharacterRole.MARKSMAN,
        "Dova" to CharacterRole.ASSASSIN, "Eru" to CharacterRole.SUPPORT, "Fyn" to CharacterRole.FIGHTER)

    override val knowledge = object : GameKnowledge {
        override val characters = roster.keys.toList()
        override fun matchCharacter(raw: String?) = raw?.trim()?.let { r -> characters.firstOrNull { it.equals(r, ignoreCase = true) } }
        override fun role(character: String?) = roster[character] ?: CharacterRole.UNKNOWN
        override fun ranged(character: String?) = role(character).let { it == CharacterRole.MAGE || it == CharacterRole.MARKSMAN || it == CharacterRole.SUPPORT }
        override val lanes = listOf(LanePosition("top", "Top"), LanePosition("jungle", "Jungle"), LanePosition("mid", "Mid"),
            LanePosition("bot", "Bottom"), LanePosition("support", "Support"))
        override val spells = listOf("Blink", "Heal")
        override val items = listOf("Iron Boots", "Spark Wand")
        override val objectives = listOf(ObjectiveInfo("drake", "Drake", 300), ObjectiveInfo("titan", "Titan", 1200))
    }

    override fun toUniversal(state: Reading): UniversalMatchState = UniversalMatchState(gameId, state.timeSec.coerceAtLeast(0) * 1000L,   // an unread clock (-1) is not a negative time
        if (state.inMatch) MatchPhase.IN_MATCH else MatchPhase.UNKNOWN, state.timeSec.takeIf { it >= 0 },
        self = state.hp?.let { UnitState(Side.SELF, UnitKind.CHARACTER, knowledge.matchCharacter(state.character), health = it) },
        units = List(state.enemies) { UnitState(Side.ENEMY, UnitKind.CHARACTER) } + List(state.allies) { UnitState(Side.ALLY, UnitKind.CHARACTER) } +
            List(state.minions) { UnitState(Side.ENEMY, UnitKind.MINION) },
        capabilities = capabilities)

    fun manifest() = CapabilityManifest.of(this, mapOf(Capability.SCREEN_PHASE to CapabilityManifest.Evidence.UNIT_TEST,
        Capability.UNIT_HEALTH to CapabilityManifest.Evidence.UNIT_TEST, Capability.TACTICAL_ADVICE to CapabilityManifest.Evidence.UNIT_TEST),
        unsupported = listOf("everything: a made-up game for the tests"), sourceNotes = listOf("no sources: made up"))
}
