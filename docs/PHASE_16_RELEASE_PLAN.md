# Phase 16 — Optimization, Validation and Production Readiness: release candidate (owner scope: candidate only)

**Status:** **APPROVED by the owner 2026-11-28**, together with Phases 11–15. **Owner decision: "Candidate only".** This phase prepares the release candidate on `sphynx-test-branch`, with its reports, the known-issues register and a release recommendation. **Nothing goes to `main`, nothing is published, tagged or deployed**; release and rollout stay the owner's decision. **All steps R1–R4 built (v38.84–v38.87). The recommendation is: do not release yet** (RC report section 7). Phone test pending.
**Based on:** `sphynx-test-branch` at v38.83 (built), read from the code. No phone was used for this plan.

## 1. Role for this phase (roadmap 3.1)

- **Primary role:** Principal Android Performance, Security, Reliability and Release Engineer.
- **Supporting roles:** Android QA Lead; Mobile Security Auditor; Performance Engineer; Accessibility Specialist; Release/Documentation Manager.
- **Mission:** show, with evidence, how far the complete product is from release quality, and state plainly what blocks a release.

## 2. Plan (one PR each, version +1 each)

| Step | Work |
|---|---|
| R1 | This plan, plus the **security and privacy review** (`docs/PHASE_16_SECURITY_PRIVACY_REVIEW.md`): permissions, exported components, network destinations, keys and backups, uploads, signing. Small in-scope fixes: signing secrets kept out of Git |
| R2 | **Test, compatibility and performance report and known-issues register** (`docs/PHASE_16_RC_REPORT.md`): what CI runs, the device evidence that exists, the measured results and the gaps, every open defect or gate |
| R3 | **Rollback and recovery plan, documentation index, release recommendation** (in the RC report) |
| R4 | **Record correction and the combined phone checklist** for Phases 11–16: the real PR numbers in the closing records, and one checklist for the owner's phone test |

## 3. Acceptance criteria (roadmap deliverables)

- [x] Release candidate: `sphynx-test-branch` at the final Phase 16 version, built by CI. Not tagged and not published (owner scope) (R4). **Done (v38.87):** the candidate is `sphynx-test-branch` at v38.87; phone checklist `docs/PHASE_16_PHONE_CHECKLIST.md`; the PR numbers in the Phase 11, 12 and 15 records and in What's new are corrected (`WhatsNew.BUNDLED_PRS` names #147 and #150, the PRs that brought several steps).
- [ ] Compatibility and test reports (R2). **Done (v38.85):** `docs/PHASE_16_RC_REPORT.md` sections 1–2.
- [ ] Security / privacy review (R1). **Done (v38.84):** `docs/PHASE_16_SECURITY_PRIVACY_REVIEW.md` (F1 waits for the owner; F2 fixed).
- [ ] Performance results: what is measured, and what is not yet (R2). **Done (v38.85):** section 3 (four measured on one phone; the rest not measured).
- [ ] Known-issues register (R2). **Done (v38.85):** section 4 (K0–K10).
- [ ] User / developer documentation index (R3). **Done (v38.86):** RC report section 6.
- [ ] Rollback / recovery plan (R3). **Done (v38.86):** RC report section 5.
- [ ] Release recommendation (R3). **Done (v38.86):** RC report section 7: do not release yet.

## 4. Risks

- **The reports cannot replace the phone test.** Phases 9–15 have not yet been tested on a phone; the recommendation says so.
- **Owner decisions block a release** (the security review, finding F1, and the known issues). They are listed rather than decided here.

## 5. Closing record

| Step | Version | PR | State |
|---|---|---|---|
| R1 plan, security and privacy review | 38.84 | #161 | Done (F1 waits for the owner) |
| R2 test, compatibility, performance report, known issues | 38.85 | #162 | Done |
| R3 rollback plan, documentation index, recommendation | 38.86 | #163 | Done |
| R4 record correction, combined phone checklist | 38.87 | #164 | Done |

Only the release candidate is prepared. Nothing is on `main`, tagged, published or deployed. The owner's phone test and decision come next.
