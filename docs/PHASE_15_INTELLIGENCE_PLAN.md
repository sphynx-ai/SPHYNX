# Phase 15 — Advanced Game Intelligence: audit and execution plan

**Status:** **APPROVED by the owner 2026-11-28**, together with Phases 11–16. Autonomy stays at the Phase 12 limit: a supervised mode, off by default. Everything new in this phase is **advice only** and labelled **experimental** until measured. IN PROGRESS.
**Based on:** `sphynx-test-branch` at v38.75 (built), read from the code. No phone was used for this plan.

## 1. Role for this phase (roadmap 3.1)

- **Primary role:** Principal Game AI and Multimodal Computer Vision Research Engineer.
- **Supporting roles:** Computer Vision Specialist; MOBA Strategy Researcher; Temporal/Contextual AI Engineer; Decision Systems Researcher; Mobile ML Optimization Engineer; Evaluation Scientist.
- **Mission:** advance the five work packages' Phase 15 portions, with measurable datasets and baselines, keeping experimental outputs clearly apart from validated ones.
  - WP-01: perception;
  - WP-02: temporal context;
  - WP-03: strategy and tactics;
  - WP-04: coaching;
  - WP-05: adaptive and predictive intelligence.

## 2. What exists (verified by reading the code)

| Part | State |
|---|---|
| Perception | `vision/`: minimap colour analysis, the YOLO minimap and screen detectors (`ObjectDetector`, `ScreenDetector`), hero / monster / tower readers, death timers, KDA and level readers |
| Fusion and tracking (13.12) | `universal/TargetFusion`: one list of enemy targets from map icons, screen sightings and covered arcs. It keeps identity across frames, keeps occluded targets for a bounded time, never creates a target from a partial arc alone, and requires map backing for screen-only targets. `universal/CombatRange`: own-range and monster-leash geometry. `vision/Track`: enemy tracks with velocity |
| Datasets | `learning/DatasetCollector` / `ScreenDatasetCollector`: minimap and screen pictures with YOLO labels drawn automatically, for review in Roboflow |
| Temporal | Phase 12 `MatchContext` (events, gaps, staleness) |
| Coaching | The Phase 12 coordinator, shadow mode and post-match review |
| Gaps | No perception **metrics** (precision, recall, tracking quality, calibration) and no evaluation of the detectors against reviewed labels on the phone. No replayable tracking fixtures for overlap and occlusion. No contextual features beyond events. No enemy-whereabouts prediction or gank-risk warning. No feedback capture for adaptation. No record of the companion-technology research (WP-04) |

## 3. Plan (one PR each, version +1 each)

| Step | Work | Changes play? |
|---|---|---|
| V1 | **Perception metrics (WP-01):** `universal/perception/PerceptionMetrics`, pure and tested. Detection precision, recall and F1 per class, matched by IoU. Tracking quality: identity switches, phantom and missed targets per frame. Confidence calibration: reliability bins and expected calibration error | No |
| V2 | **Perception check on the phone (WP-01):** runs the minimap detector over a **reviewed** labelled set the owner puts in `Sphynx-Storage/Input/perception_eval/` (images + YOLO labels, for example exported from Roboflow after review). It reports precision, recall, F1 and calibration per class, exported to Recordings. Without a reviewed set it says so | No (the owner starts it) |
| V3 | **Tracking fixtures (13.12 item 8):** replayable sequences for marker overlap with your own icon, temporary occlusion, crossing targets and screen-only phantoms, run through `TargetFusion` with the V1 tracking metrics. Thresholds are set as regression tests | No |
| V4 | **Temporal context features (WP-02):** `universal/coach/ContextFeatures` turns the match history into momentum (kills over the last 2 minutes), map pressure (enemies missing and for how long), objective windows (from the adapter's objectives) and the match stage. Pure and tested; the coach shows them as evidence lines | Only the coach's text |
| V5 | **Prediction and gank warning (WP-05, WP-03):** `universal/predict/Whereabouts` gives each enemy's likely area from its last sighting, the time since, and a movement speed, with a growing uncertainty radius. A **gank-risk** estimate for your position. Shown by the coach as an **experimental** warning with its confidence. Evaluated on fixtures; never acted on | Only the coach's text |
| V6 | **Feedback and adaptation (WP-05):** a *helpful / not helpful* mark on the coach's advice, kept offline. Per kind of advice and context, the coach shows how often you marked it helpful and lowers the rank of advice you keep rejecting, saying so. No claim that a model "learns". The switch is **off by default** | Only the order of the coach's lines, when on |
| V7 | **Companion and coaching research (WP-04):** `docs/PHASE_15_COMPANION_RESEARCH.md` records what current sources show about gaming-AI companions (Razer's included), **without assuming access to proprietary APIs**. Requirements are derived and mapped to what Sphynx already does (floating panel, coach lines, post-match review). Plus the gank warning on the floating panel (advice only) | Only the panel text |
| V8 | **Guide, experimental register, phone checklist and closing** | No |

## 4. Acceptance criteria (roadmap section 6, the Phase 15 portions)

- [ ] Visual recognition and tracking evaluated with documented fixtures and datasets: precision/recall, tracking quality, confidence calibration, failure cases (V1–V3). **V3 in code (v38.78):** `TrackingFixturesTest`: four deterministic sequences through `TargetFusion`, scored with the tracking metrics and kept as regression limits. (1) An enemy under your icon: 0 identity switches, 0 phantoms, at most 1 miss. (2) Two enemies crossing 0.07 apart: at most 1 switch, 0 phantoms, MOTA at least 0.9. (3) A screen-only monster through `keepScreenEnemy`: at most 10 phantom frames. (4) Specks next to your icon: 0 phantoms. **V2 in code (v38.77):** `ai/PerceptionCheck` + `YoloDetector.detectPicture` (the minimap detector over a reviewed YOLO set in `Input/perception_eval`; per-class precision/recall, calibration error, time per picture; exported to Recordings; refuses without a reviewed set). **V1 in code (v38.76):** `universal/perception/PerceptionMetrics` (IoU-matched precision/recall/F1 per class, reliability bins and expected calibration error, tracking misses / phantoms / identity switches / MOTA; tested).
- [ ] Temporal state tested for ordering, missing events, stale data and transitions (Phase 12 C2, plus V4). **V4 in code (v38.79):** `universal/coach/ContextFeatures` (momentum over 2 min, missing enemies, next objective from the adapter's objectives, stage; provenance per line; out-of-date marker; tested), `CoachRuntime.contextLine` in the companion advice.
- [ ] Strategic and tactical outputs evaluated against documented baselines (Phase 10, plus V5 fixtures); action stays behind the autonomy gate (Phase 12).
- [ ] Companion/coaching capabilities supported by current source evidence (V7). **V7 done (v38.82):** `docs/PHASE_15_COMPANION_RESEARCH.md` (public sources on Razer AVA / Game Co-AI, NVIDIA G-Assist, SenpAI, GGQ, Xbox Copilot and Play Games Sidekick; no proprietary API assumed; requirements R1–R10 mapped to Sphynx; voice is a gap left to the owner) and the gank warning on the floating panel (`CoachRuntime.gankPanelLine`, advice only).
- [ ] Adaptive/predictive recommendations evaluated, with sample sizes and confidence disclosed (V5, V6). **V5 in code (v38.80):** `universal/predict/Whereabouts` (a likely circle per enemy, growing with time at walking speed and fading by 45 s; gank risk = the chance at least one is within reach; a warning only with 2+ contributing enemies and a risk of at least 50%; labelled experimental and not calibrated; tested on fixtures), `GameMemory.sightings`, `CoachRuntime.gankLine` in the companion advice. Calibration needs real matches; the V1 calibration metric is ready for it. **V6 in code (v38.81):** `universal/coach/Feedback` (helpful / not helpful per kind of advice and match stage; shown with the sample size, "a small sample" under 5 marks; reordering only with 5+ marks under 30% helpful; critical advice never moved; tested), `CoachRuntime.panelLines` / `mark`, the Coach card's marks list and the switch "Coach follows my marks" (off by default). Nothing is kept to mark in Solo practice vs Computer. Counting only, no model is changed.
- [ ] Confidence, provenance, freshness, limitations and fallback exposed for each capability (V4–V7).
- [ ] Experimental components labelled; device cost measured on the phone (Phase 10 harness for the models; V2 timing for the detector).

## 5. Risks

- **Ground truth:** the automatic labels come partly from the detector itself, so measuring against them would be circular. V2 therefore accepts only a set the owner has reviewed, and says so when there is none.
- **Prediction honesty:** whereabouts are likelihoods with a radius, not positions. They stay experimental and are never acted on.
