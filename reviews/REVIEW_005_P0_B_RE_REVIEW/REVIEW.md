# P0-B independent re-review of core boundary corrections

## Metadata

```json
{
  "id": "REVIEW_005",
  "title": "P0-B independent re-review of core boundary corrections",
  "type": "CODE_REVIEW",
  "status": "COMPLETE",
  "verdict": "GREEN",
  "reviewer": "ChatGPT (independent of P0-B implementation)",
  "review_mode": "INDEPENDENT",
  "created": "2026-12-30",
  "updated": "2026-12-30",
  "target": {
    "repository": "dreamworkerln/dead-reckoning",
    "commit": "cdc1d0fe527f38be6b5d4f7e94b9e7d35575959e",
    "checkout": "CLEAN",
    "branch": "dev"
  },
  "base": {
    "commit": "8e2af4e221ca84e98dcd899bcdd69792ce925271",
    "reason": "Reviewed P0-B baseline before REVIEW_004 remediation."
  },
  "previous_reviews": [
    "REVIEW_004"
  ],
  "related_todos": [
    "TODO_003"
  ]
}
```

## Scope

Exact correction delta 8e2af4e..cdc1d0f; REVIEW_004/F001–F003 and targeted regression of affected core boundaries. Hardware, CLI, UI, recording and release excluded.

## Governing Contracts

TODO_003 AC-02/03/04/06/07; P0_EXECUTION, MEASUREMENT_CONTRACT, odometry and guidance L3, REVIEW_004 acceptance criteria and WF-15.

## Target and evidence identity

- Exact commit cdc1d0fe527f38be6b5d4f7e94b9e7d35575959e, tree 1c9fe2888ab946f0fc45fe3b6c253e2b877cc425, parent 8e2af4e221ca84e98dcd899bcdd69792ce925271, observed dev and origin/dev in local Git. Reviewed 16-file delta, production changes, modified existing tests, added regressions, affected L3 docs, and reciprocal finding triage. Developer worktree has untracked Python cache only; tested a clean committed archive.
- Author original local Full log accessible with SHA256 0bf83f108d4c18201d6f1fd23e76fa5443a55916413060a8b5e300efc9d449fc exactly matching handoff. Actual three successful Gradle phases, LINE 337/340, BRANCH 248/278, full: PASS. Baseline negative-test log accessible, four tests failed; previous independent REVIEW_004 establishes those same failure scenarios. No Full rerun by reviewer.
- Independent archived run offline Gradle 8.13, hostOnly, Kotlin in-process: 33/33 actual JVM JUnit tests, no failures or errors, including the four original boundary tests and five additional lifetime tests. Further direct Java calls to independently compiled archived production Kotlin classes, seven checks, all PASS. No code change in candidate.

## Previous Findings Reassessment

```json
{
  "REVIEW_004/F001": {"result": "FIXED", "evidence": "evidence/BOUNDARY_VERIFICATION.md"},
  "REVIEW_004/F002": {"result": "FIXED", "evidence": "evidence/BOUNDARY_VERIFICATION.md"},
  "REVIEW_004/F003": {"result": "FIXED", "evidence": "evidence/BOUNDARY_VERIFICATION.md"}
}
```

## Findings

No findings established.

## Validation

| Scope | Independent result | Limit |
| --- | --- | --- |
| Exact target and diff | verified | local Git |
| Archive docs/tasks/reviews | PASS 79/10/4 | structural only |
| Full JVM test suite | 33/33 PASS | actual offline host-only Gradle |
| Original four negative boundary tests | 4/4 PASS after repair | prior fails independently recorded in REVIEW_004 |
| New LifetimeTest | 5/5 PASS | covers epoch/break, calibration and rollback |
| Additional actual public-API controls | 7/7 PASS | independent Java harness; precise result checks |
| Author local Full | log hash matches; PASS | reviewed evidence, not independent Full rerun |
| Server | NOT_RUN | not requested or needed for this dev acceptance |

## Assessment

**GREEN for the targeted P0-B re-review, all three findings FIXED.** The changes address causes rather than only the original assertions:

- F001: Start records inclusive lower observation-time bound; explicit disconnect/timebase break retires accepted stable-source epochs, even if freshness timeout removed the integration baseline. Restored checkpoint preserves lifetime. Prior-generation or pre-boundary observations cannot recreate the baseline or integrate across explicit break. New epoch establishes a baseline, later eligible interval accumulates normally; known-gap completeness remains false. Ordinary freshness gap does not retire epoch, consistent with the distinction between observational silence and transport reconnect. Existing tests' changed reconnect epoch inputs match the newly documented adapter contract rather than dropping path checks. Stable source identity, normalized session time and monotonically increased epoch on reconnect are obligations of the future adapter/generator, especially source epochs not yet observed by the core; this review does not certify external delivery or real transport.
- F002: referenceValid is independent of physical completeness and remains false after OffRoute, even after reanchor and recovered TRACKING; position-changing Reanchor also invalidates reference. New session can establish fresh reference. Prior coefficient remains unchanged on rejected calibration. Existing 9.8/10 calibration control remains green. No profile persistence or actual reference accuracy claim.
- F003: measure builds candidate snapshot and commits only on success; error returns pre-measure state after mandatory time/quality advancement. Actual overflow retains raw/physical, baseline/generation, lifetime, progress/ledger and no voice/events, deterministic retry verified, valid same-time next observation integrates correctly.

All prior established P0-B blockers now resolved. Combined earlier scope review and this re-review support engineering acceptance recommendation. Owner decides formal acceptance. TODO_003 currently still IMPLEMENTED/PASS with gate links to older CORE.md; before closure author must append exact current Full compact evidence, independent REVIEW_005 basis and DoD/owner decision, preserve historical claims for earlier revision, reconcile metadata and inventory. No gate may imply tests of an unexamined new production revision. Do not run server CI or change master; user-approved dev policy remains. C is next after the owner accepts B; this review itself does not close B or authorize C implementation.

## Limitations

Delta re-review, not a fresh exhaustive system audit. No independent local Full rerun, remote/server CI, actual Bluetooth/OBD, real vehicle, Android UI, simulator CLI, recording or release checks. Future C/H must honor normalized clock, stable source ID and epoch on reconnection, bounded source registry/delivery at input boundary; no hardware thresholds chosen from synthetic tests. No production edits or Git mutation.
