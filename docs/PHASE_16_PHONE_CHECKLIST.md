# Combined phone checklist: Phases 9–16 (release candidate, version 38.87)

One test session for everything built since Phase 8 (owner, 2026-11-28: "I will test everything on phone later on"). Each phase's own checklist holds the full steps; this page is the order to run them in and the short form of each.

## 0. Before you start

1. On the phone, in the project folder: `git checkout sphynx-test-branch`, then `git pull`. Rebuild and install.
2. The Home page shows version **38.87**. What's new lists the Phase 9–16 entries as "needs a phone check".
3. Every new switch is **off**: Supervised coach, Coach follows my marks, automatic online requests. Dry run is **on**.

## 1. Phase 9 — Model Lab (`docs/PHASE_9_MODEL_LAB_PLAN.md` section 7)

The Model page lists your models with their facts. Downloading from Hugging Face asks first, and shows progress and the declared phone class. Assigning a model to a job, and removing one, behave as the guide says (`docs/PHASE_9_MODEL_LAB_GUIDE.md`).

## 2. Phase 10 — Benchmarks and evaluation (`docs/PHASE_10_BENCHMARK_PLAN.md` section 7)

1. Review the evaluation sets (`docs/PHASE_10_EVAL_SETS.md`).
2. Run the strategy test (Gemma 4 E2B) and the fight test (the tactical model).
3. Run the heat run. Then upload the results from Debug data.

These runs give Phases 11, 12 and 16 their first measured evidence.

## 3. Phase 11 — Model pairing (`docs/PHASE_11_PAIRING_PLAN.md` section 6, steps 1–7)

RECOMMENDED PAIRS shows low confidence before the Phase 10 runs, and medium after them. *Use this pair…* asks first. No pair has two GGUF models. The pair export reaches Recordings and gets uploaded.

## 4. Phase 12 — Coach and gates (`docs/PHASE_12_COORDINATION_PLAN.md` section 6, steps 1–6)

- In a match: NOW / STRATEGY coach lines, or "COACH · no recommendation (…)".
- After a practice match: the coach audit export.
- The gate line reads "observe only" until the Phase 10 test is reviewed.
- Turning *Supervised coach* on changes nothing until its gates pass.
- After a match: LAST MATCH REVIEW appears.
- In Ranked or Classic, the coach only advises.

## 5. Phase 13 — MLBB intelligence (`docs/PHASE_13_MLBB_PLAN.md` section 7, steps 1–7)

- Library → Emblems: 7 sets with icons, and they still show offline.
- Emblem lines elsewhere say "No Wiki-supported recommendation".
- META SOURCES shows the official page as not available, with its link.
- RECOMMENDED COMPOSITIONS respects the draft.
- ROTATIONS shows the plans for the current time.
- PRO MATCH HUB says no source is connected.

## 6. Phase 14 — adapter SDK

Nothing to test on the phone: Phase 14 runs in CI only.

## 7. Phase 15 — Advanced intelligence (`docs/PHASE_15_INTELLIGENCE_PLAN.md` section 8, steps 1–8)

- The perception check refuses without a reviewed set, and reports per class with one.
- A `CONTEXT ·` line appears in a 5v5 match.
- The gank `WARNING` line and the floating panel's `GANK RISK …% · N near (experimental)` appear; nothing is tapped because of them.
- Marking advice and *Coach follows my marks* work.
- Nothing appears to mark in Solo practice vs Computer.
- *Clear my marks* clears the counts.

## 8. Phase 16 — release candidate

1. Read `docs/PHASE_16_SECURITY_PRIVACY_REVIEW.md` finding **F1** and choose where debug uploads go: (a) make the repository private, (b) a separate private repository, or (c) accept it as it is.
2. Read `docs/PHASE_16_RC_REPORT.md`, section 4 (known issues) and section 7 (recommendation).
3. Rollback check (section 5): note the version, and confirm that calibration and keys come back from `Output` / `Input` after a reinstall. Only if you choose to try it.

## 9. Reporting

- Upload the debug data from the Debug data page.
- Then tell Claude which steps passed and which failed: each failure with the step number and what you saw.
- Only the phases you report as passing go to `main`, with your approval.
