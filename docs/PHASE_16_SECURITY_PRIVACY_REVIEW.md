# Phase 16, step R1 — Security and privacy review (2026-11-28)

**Scope:** the app as on `sphynx-test-branch` at v38.83, the repository, and its CI. **Method:** reading the manifest, build files, the network and storage code, and the repository's settings through the GitHub API. Text searches were run for key patterns (GitHub, Hugging Face, AWS, OpenAI-style and Google API keys). No dynamic testing and no phone were used. It builds on `docs/PHASE_5_PERMISSIONS_AND_DATA.md` (permissions, data flows, retention), which stays the detailed record.

## 1. Findings

| # | Severity | Finding | Evidence | Action |
|---|---|---|---|---|
| **F1** | **High (privacy). Owner decision; blocks any release** | **The debug uploads go to a public repository.** `GitHubUpload` sends the Recordings folder to the `recordings-for-debugging` branch of `sphynx-ai/SPHYNX`, and that repository is **public** (`visibility: public`, checked 2026-11-28). The uploads hold session videos of the game screen, which can show other players' names and chat, plus logs and training pictures. Phase 5 finding D2 asked that this branch be kept private; on a public repository it cannot be. | `core/GitHubUpload.kt` (`REPO`, `BRANCH`); the GitHub API repository record; the branch exists with recent "Debug data" and "Training pictures" commits | The owner chooses one: (a) make the repository private; (b) send uploads to a separate **private** repository (a one-line change of `REPO`, plus a token with access to it); or (c) keep it public and accept the exposure. Removing what is already in the public history needs a history rewrite, which is the owner's call. Nothing was changed here |
| F2 | Medium (supply chain), **fixed in R1** | The release signing file `release.properties` and key-store files (`*.jks`, `*.keystore`) were not ignored by Git, so a signing password could be committed by mistake. None is committed today (`git ls-files`). | `.gitignore` before R1 | Added to `.gitignore` |
| F3 | Medium (release). Known issue | The **release** build turns on code shrinking (`isMinifyEnabled = true`) with only the default rules (`proguard-rules.pro` is the template). CI builds only the debug APK, so the shrunk build has **never been built or run**. The native bridges (the llama.cpp JNI code, TensorFlow Lite / LiteRT and LiteRT-LM) could break once shrunk. | `app/build.gradle.kts` `buildTypes.release`; `.github/workflows` (`assembleDebug` only) | Before any release: build `assembleRelease` in CI, add keep rules for the JNI classes, and run the lifecycle tests on that build. Listed in the RC known-issues register |
| F4 | Medium (store policy). Owner, before a store release | `MANAGE_EXTERNAL_STORAGE` is a restricted permission on Google Play (Phase 5 D4). | manifest | Fine for the owner's own installs. Before a store release, move to the folder picker / MediaStore |
| F5 | Info | The accessibility service sends touches to the game. It stays behind the switches (all off by default), Dry run (on by default) and the Phase 12 gates. Game terms and anti-cheat policy decide whether it may be used outside practice. | `controller/AccessibilityController`; `universal/autonomy/AutonomyGates` (`BOUNDED_LOCKED`) | Owner and game policy; the release recommendation keeps automation out of any public release |

## 2. Checks that passed

| Area | Result | Evidence |
|---|---|---|
| Keys in the repository | **None.** The only matches are placeholders in a unit test (`SettingsSnapshotTest`) and in the bundled Claude API documentation | key-pattern search over `.kt`, `.kts`, `.json`, `.xml`, `.md`, `.ipynb` |
| Keys in backups | Not backed up: `cfg.xml` (which holds the keys) is left out of cloud backup and device transfer | `res/xml/data_extraction_rules.xml`, `res/xml/backup_rules.xml`, `BackupRulesTest` (Phase 5 D1) |
| Keys in exports and uploads | The settings snapshot leaves keys out (`SettingsSnapshotTest`). The upload reads only the Recordings folder, never `Input` (where the key files are) | `core/GitHubUpload.kt` (`Storage.dir(SessionRecorder.FOLDER)`) |
| Transport | Every destination in the code uses HTTPS; there is no `http://` endpoint | URL search over `app/src/main/java` |
| Exported components | Only the launcher activity. Both services have `exported="false"`, and the accessibility service needs `BIND_ACCESSIBILITY_SERVICE` | manifest |
| Defaults | Every feature switch is off on a new install. The safe guards are on: Dry run, and quick buy requiring full HP and gold. GPU is on, as a speed setting | `core/Settings.kt` (only `gpu`, `dry_run`, `qb_full`, `qb_gold` default to true) |
| Network use without a tap | Automatic online requests are off by default (`auto_online`), and the weekly meta refresh runs only when a key is present (Phase 5 D3) | `core/Settings.kt` |
| Offline-first | Local models (LiteRT-LM, llama.cpp) need no network. The cloud providers (Groq, Gemini, Cerebras) are optional and need the owner's key | Phases 6–8 |
| Autonomy | Bounded autonomy is locked in code. Supervised mode is off, gated and for practice only | `AutonomyGates.BOUNDED_LOCKED = true` (Phase 12) |

## 3. Not covered

- No penetration test, no dynamic analysis, and no review of third-party native libraries beyond their pinned versions.
- No check of the game's current terms of service; that is the owner's to confirm before any release (F5).
