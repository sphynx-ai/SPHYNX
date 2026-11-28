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

