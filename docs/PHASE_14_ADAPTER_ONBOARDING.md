# Adding a game to Sphynx: adapter onboarding (Phase 14)

Sphynx's intelligence is game-free: `universal/` (the state contract, decisions, coach, evaluation, pairing, autonomy gates) and `ai/` work for any MOBA. A game enters only through its **adapter**. This document is the onboarding specification; `docs/ADAPTER_GUIDE.md` explains the adapter interface itself.

## 1. The steps

1. **The owner picks the target game.** The roadmap reserves this to the owner. No adapter is started without that decision.
2. **Feasibility report** (template below), one per game, in `docs/games/<game_id>_FEASIBILITY.md`. Any **No** answer is either solved or accepted by the owner before the work goes on.
3. **Adapter package** `adapters/<game_id>/`, which never touches `universal/`:
   - `<Game>Adapter : GameAdapter<S>`: the game's reading type `S`, `toUniversal`, and the capabilities it really has;
   - `<Game>Knowledge : GameKnowledge`: characters, roles, range, lanes, spells, items and objectives, each from a named source;
   - `<Game>Manifest`: the capability manifest (`universal/sdk/CapabilityManifest`), with **evidence** for every claim. A claim without evidence fails the check.
4. **Conformance tests** in `test/.../adapters/<game_id>/`, which must pass in CI:
   - `AdapterContractKit.check(adapter, samples)`, with a full reading and a "nothing read" reading;
   - `AdapterContractKit.manifest(adapter, manifest)`;
   - the game's own knowledge tests: names, roles and lanes against its source.
5. **Isolation:**
   - `ArchitectureRulesTest` (layer rules) and the `SecondAdapterTest` isolation check must stay green;
   - nothing game-specific goes into `universal/`. If the game needs a new concept, it is added to the universal contract in game-free terms, and the contract version is raised (`UniversalMatchState.SCHEMA_VERSION`).
6. **User-facing workflows on the phone:** capture and phase reading, coach advice, draft and build help, and post-match review, each checked against the phone checklist the phase writes.
7. **Support claim.** The game is listed as **supported** in the support matrix only after steps 4 and 6 pass: conformance plus a phone check (`CapabilityManifest.matrixLine`). Until then it is "conformance passed, not yet checked on a phone", or "not supported".

## 2. Feasibility report template

```markdown
# <Game> — feasibility report (<date>)

| Question | Answer | Evidence |
|---|---|---|
| Owner approved this target | yes / no | link to the decision |
| Platform: Android package, orientation, supported devices | | |
| Screen capture allowed by the game and its anti-cheat (no injection, no memory reading) | yes / no / unknown | the game's terms, section … |
| Automation / input: what the game's terms allow (advice only, or input) | | |
| Knowledge source (characters, items, objectives) and its licence | | URL, licence |
| Patch cadence and how knowledge updates reach the app | | |
| Statistics / esports sources, documented and permitted | | |
| Screen elements Sphynx needs (minimap, health bars, timers) and whether they can be read reliably | | sample screenshots |
| Which universal capabilities are expected (SupportStatus per capability) | | |
| Risks and open questions | | |
```

## 3. Support matrix (2026-11-28)

| Game | Adapter | Conformance | Phone check | Status |
|---|---|---|---|---|
| Mobile Legends: Bang Bang | `adapters/mlbb` (v1) | passes (`MlbbAdapterContractTest`, `CapabilityManifestTest`) | yes (Phases 5–9 checklists) | **supported** |
| SDK demo MOBA | `testing/SdkDemoAdapter`, **test sources only** | passes (`SecondAdapterTest`) | — (not a real game) | **not a game**: proves the core is game-free |
| any other MOBA | none | — | — | **not supported** (owner decision 2026-11-28: SDK only) |
