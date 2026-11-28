# Phase 16 — Release-candidate report (2026-11-28)

**Candidate:** `sphynx-test-branch` at the last Phase 16 version, built by CI. It is **not tagged, not published and not on `main`** (owner scope: "Candidate only"). It is installed only by the owner's own phone build.
**Labels:** VERIFIED (CI or a phone test the owner reported), MEASURED (a number taken on the owner's phone), NOT MEASURED, BLOCKED (waiting on something named).

## 1. Test report (R2)

| Suite | What it runs | Where | State |
|---|---|---|---|
| Unit tests | 698 JVM tests in 152 test files (counted at v38.84). They cover the universal core, the adapters, the coach, evaluation, pairing, autonomy gates, perception metrics, prediction, feedback and the architecture rules | CI job `build` (`testDebugUnitTest`), every PR | VERIFIED: green on every merged PR |
| Debug build | `assembleDebug` (arm64-v8a) | CI job `build` | VERIFIED |
| Native engine test | llama.cpp engine built for x86 and run on a tiny model | CI job `native-tests` | VERIFIED |
| Lifecycle tests | 3 instrumented tests on an Android 12 x86_64 emulator | CI job `lifecycle` | VERIFIED |
| Vulkan test APK | A separate build with llama.cpp's Vulkan backend (Phase 8 G8) | CI workflow `Vulkan test APK` | Built; phone re-test open |
| Architecture rules | ADR 0001 layer rules (baseline 0) and MLBB-name isolation | `ArchitectureRulesTest`, `SecondAdapterTest` | VERIFIED |
| **Release build** | `assembleRelease` (shrunk) | **not run anywhere** | **BLOCKED** (known issue K1) |
| **Phone tests** | the owner's checklists | the owner's phone | Phases 1–8: VERIFIED (owner reports). **Phases 9–16: pending** |

## 2. Compatibility report (R2)

| Area | Evidence | State |
|---|---|---|
| Devices | One phone: POCO X6 Pro (2311DRK48G), Android 16 (API 36), Dimensity 8300-Ultra, Mali-G615, 11.1 GB RAM (`docs/PHASE_5_RELIABILITY_AUDIT.md`) | VERIFIED on one device only. **No entry-level or other midrange or flagship device has been tested** |
| Android versions | minSdk 30 (Android 11), targetSdk 36; emulator Android 12 (lifecycle tests); phone Android 16 | Android 11, 13–15: NOT TESTED |
| ABI | arm64-v8a only | VERIFIED (build) |
| LiteRT-LM | Gemma 4 E2B on GPU and (experimental) NPU on the owner's phone (`docs/PHASE_7_LITERTLM_COMPAT.md`) | VERIFIED on one device |
| llama.cpp / GGUF | b12651, 4 threads, CPU (`docs/PHASE_8_GGUF_PLAN.md`) | VERIFIED on one device; Vulkan re-test open |
| Games | MLBB only; the demo adapter is test-only (`docs/PHASE_14_ADAPTER_ONBOARDING.md` section 3) | MLBB VERIFIED (Phases 5–9); no other game |
| Device-aware choice | Phase 11 recommender, from Phase 10 runs | NOT MEASURED (no Phase 10 runs uploaded yet) |

## 3. Performance results (R2)

| Measure | Result | Source | State |
|---|---|---|---|
| Gemma 4 E2B, LiteRT-LM GPU | 7.0–7.5 tokens/s | Phase 7 phone test | MEASURED |
| Gemma 4 E2B, LiteRT-LM NPU (experimental) | 5.3–5.4 tokens/s | Phase 7 phone test | MEASURED |
| llama.cpp b12651 vs the earlier build | 22.0 vs 13.4 tokens/s | Phase 8 phone test | MEASURED |
| Memory, both models loaded | app 2.7 GB, 3.2 GB of 11.1 GB free | Phase 5 snapshot | MEASURED (1 of 4 baselines) |
| Memory leak over repeated loads | none seen | Phase 8 phone test | MEASURED |
| Tactical budget (p90 ≤ 1000 ms) and strategic median | the Phase 10 harness and Phase 11 limits exist | — | NOT MEASURED |
| Detector precision / recall / time | the Phase 15 V2 check exists | — | NOT MEASURED (no reviewed set) |
| Sustained heat run, battery per hour | the Phase 10 heat run exists | — | NOT MEASURED |
| Start-up time | the Phase 5 start-up log exists | — | 3 of 4 Phase 5 baselines still to measure |

## 4. Known-issues register (R2)

| # | Issue | Severity | Owner of the decision | Gate |
|---|---|---|---|---|
| K0 | **Debug uploads go to a public repository** (security review F1) | High (privacy) | Owner | Blocks any release, and any sharing of the app |
| K1 | The shrunk release build has never been built; it has no keep rules for the native bridges (F3) | High (release) | Engineering, then the owner | Blocks a release build |
| K2 | Phases 9–16 have not been tested on a phone | High | Owner (phone test) | Blocks the release recommendation |
| K3 | One device only; no entry-level or flagship evidence | Medium | Owner (devices) | Blocks a "supported devices" claim |
| K4 | No Phase 10 evaluation results; evaluation sets not reviewed; so no pairing or autonomy gate has real evidence | Medium | Owner (review + runs) | Supervised mode stays inactive (it needs those gates) |
| K5 | Gank warning and context features are not calibrated on real matches | Medium | — | Labelled experimental; advice only |
| K6 | `MANAGE_EXTERNAL_STORAGE` is restricted on Google Play (F4) | Medium | Owner | Blocks a store release only |
| K7 | Official MLBB statistics: an undocumented API, not scraped; esports source not connected (Liquipedia blocks server IPs) | Low | Owner (source decision) | Those Meta cards stay "not connected" |
| K8 | Vulkan APK (Phase 8 G8) and tactical pictures after fix #120: phone re-tests open | Low | Owner | — |
| K9 | No voice output (companion research R9) | Low | Owner (scope) | Not in the approved roadmap |
| K10 | Automation (accessibility touches) and game policy (F5) | Policy | Owner | Automation stays out of any public release |

## 5. Rollback and recovery plan (R3)

- **On the phone:**
  - **Version rollback:** `git checkout` the last good commit of `sphynx-test-branch` (each PR is one merge commit with its own version), rebuild and install over the top. The app id stays `com.sphynx`, so the settings and the permissions are kept.
  - **Data recovery:**
    - calibration comes back from the `Output` backups;
    - keys come back from `Sphynx-Storage/Input`;
    - models stay in `Input`.

    None of these is in the app's private storage, so even an uninstall loses none of them (`docs/PHASE_5_PERMISSIONS_AND_DATA.md`).
  - **Feature rollback without a rebuild:** every new feature has a switch that is off by default: supervised coach, Coach follows my marks, automatic online requests, Drafter / Builder and the Player. The emergency stop and the power button on the floating icon stop the AI at once.
  - **Model rollback:** the Model page's role picker goes back to the previous model; a failed GPU load falls back to the CPU by itself (Phase 7 L4).
- **In the repository:**
  - A bad PR is undone with `git revert` of its merge commit, in a new PR into `sphynx-test-branch`. There is no force-push and no history rewrite.
  - `main` holds only phone-tested work, so it stays the known-good fallback.

## 6. Documentation index (R3)

| For | Document |
|---|---|
| Roadmap and current state | `docs/MASTER_DEVELOPMENT_PLAN.md` (section 9) |
| Architecture | `docs/adr/0001-layered-architecture.md`, `docs/PHASE_2_ARCHITECTURE_MAP.md`, `docs/contracts/UNIVERSAL_MATCH_STATE.md` |
| Adding a game | `docs/ADAPTER_GUIDE.md`, `docs/PHASE_14_ADAPTER_ONBOARDING.md` |
| Permissions and data | `docs/PHASE_5_PERMISSIONS_AND_DATA.md`, `docs/PHASE_16_SECURITY_PRIVACY_REVIEW.md` |
| Compatibility | `docs/UNIVERSAL_COMPATIBILITY.md`, `docs/PHASE_7_LITERTLM_COMPAT.md`, `docs/PHASE_8_GGUF_PLAN.md` |
| Model Lab | `docs/PHASE_9_MODEL_LAB_GUIDE.md` |
| Benchmarks and evaluation | `docs/PHASE_10_BENCHMARK_GUIDE.md`, `docs/PHASE_10_BENCHMARK_PROTOCOL.md`, `docs/PHASE_10_EVAL_SETS.md` |
| Model pairing | `docs/PHASE_11_PAIRING_METHOD.md`, `docs/PHASE_11_CONFIG_CATALOG.md` |
| Coach and autonomy | `docs/PHASE_12_COORDINATION.md`, `docs/PHASE_12_AUTONOMY_GATES.md` |
| MLBB intelligence | `docs/PHASE_13_MLBB_PLAN.md` |
| Advanced intelligence | `docs/PHASE_15_INTELLIGENCE_PLAN.md` (guide: section 6), `docs/PHASE_15_COMPANION_RESEARCH.md` |
| Brand | `docs/brand/` |

## 7. Release recommendation (R3)

**Recommendation: do not release yet. Keep the candidate on `sphynx-test-branch` for the owner's phone test.**

1. **First, the owner's decision on K0** (where debug uploads go). This applies now, whether or not there is a release.
2. **Then the phone test of Phases 9–16** (the combined checklist, section 8). Only tested work goes to `main`, by the owner's rule.
3. **Before any build for people other than the owner:**
   - fix K1: build the release in CI with keep rules, and run the lifecycle tests on it;
   - measure on at least one entry-level and one other device (K3);
   - decide on K6 and K10.
4. A public release, a tag, a store listing or a rollout each need the owner's explicit approval. None is prepared here.
