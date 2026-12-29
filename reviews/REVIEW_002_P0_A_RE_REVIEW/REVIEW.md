# P0-A independent re-review of F001–F004

## Metadata

```json
{
  "id": "REVIEW_002",
  "title": "P0-A independent re-review of F001–F004",
  "type": "CODE_REVIEW",
  "status": "COMPLETE",
  "verdict": "RED",
  "reviewer": "ChatGPT (independent of P0-A implementation)",
  "review_mode": "INDEPENDENT",
  "created": "2026-12-29",
  "updated": "2026-12-29",
  "target": {
    "repository": "dreamworkerln/dead-reckoning",
    "commit": "eed9719bf2414a3a84ded3d0f16b889c0f7bd9ad",
    "checkout": "CLEAN",
    "branch": "p0-a-review-fixes"
  },
  "base": {
    "commit": "e16ad96d2b6aded73f0ab575a177d4b8c84de7d8",
    "reason": "Parent of exact reviewed correction commit; prior reviewed PR source merged here."
  },
  "previous_reviews": [
    "REVIEW_001"
  ],
  "related_todos": [
    "TODO_002"
  ]
}
```

## Scope

Exact correction revision eed9719; reassess REVIEW_001/F001–F004 and regressions in the touched gates and baseline. CI migration to master/dev outside scope.

## Governing Contracts

TODO_002 AC-01–06; P0_EXECUTION module boundaries; BUILD, TESTING, CODING_STANDARDS at target revision; REVIEWER, REVIEW_MANAGEMENT_POLICY and WF-15.

## Target and evidence identity

- Exact commit and tree: `eed9719bf2414a3a84ded3d0f16b889c0f7bd9ad`, `56e6150030f16e2b893cd9c9697202cf7ba80dae`; parent `e16ad96d2b6aded73f0ab575a177d4b8c84de7d8`. Independently extracted committed archive, not the current dirty project or migration worktree.
- [Server Full run 52370728292](https://github.com/dreamworkerln/dead-reckoning/actions/runs/52370728292), [job 161985956540](https://github.com/dreamworkerln/dead-reckoning/actions/runs/52370728292/job/161985956540): independently retrieved successful run and job log using GitHub API. Checkout reports exact SHA above. Log records 69 Markdown / 10 TODO / 1 REVIEW and seven Python tests; actual Gradle qualityFixtures, warnings 14 and 15, error 16 as expected, successful builds and full: PASS. No new server run.
- Author reports local Full PASS at same SHA. Original local full log unavailable to reviewer; no new local Full was executed. Selected local checks and real Gradle graph fixture independently executed.
- [Prior review](../REVIEW_001_P0_A_PR1/REVIEW.md) retained unchanged. This review covers the requested correction, not the later approved Fast/Full and branch-policy migration.

## Previous Findings Reassessment

```json
{
  "REVIEW_001/F001": {"result": "FIXED", "evidence": "evidence/REASSESSMENT.md"},
  "REVIEW_001/F002": {"result": "PARTIALLY_FIXED", "finding": "F001"},
  "REVIEW_001/F003": {"result": "FIXED", "evidence": "evidence/REASSESSMENT.md"},
  "REVIEW_001/F004": {"result": "FIXED", "evidence": "evidence/REASSESSMENT.md"}
}
```

## Findings

### F001 — Artifact-level Android boundary check loses AAR packaging

```json
{"id":"F001","severity":"HIGH","confidence":"VERIFIED","type":"DEFECT","origin":"UNKNOWN","acceptance_blocking":true}
```

**Location:** target `tools/module-graph.gradle.kts:18–20`, `tools/quality.py:25–32`, `tools/quality_fixtures.py:22–62`.

**Governing Contract:** TODO_002 AC-02, P0_EXECUTION pure JVM core/host, previous REVIEW_001/F002 acceptance criteria for resolved identity/artifact checks.

**Failure Scenario:** a Maven module whose group is not one of the known Android groups resolves an actual AAR in navigation-core. The graph exports only component ID display names (GAV, no filename). The checker tests endswith(".aar") on that string, not on resolved artifacts. The fixture obtains a real runtime AAR, but the boundary checker accepts it.

**Impact:** the exact previous com.google.android API dependency bypass and expected-edge defect are fixed, but Android archive dependencies outside listed groups escape the intended guard. Current production dependencies are not shown to be contaminated. This is a narrower remaining failure of a mandatory architectural gate, not a build failure or assertion about arbitrary third-party JAR contents.

**Evidence:** [independent real Gradle AAR reproduction](evidence/REASSESSMENT.md). Gradle 8.13 offline executed moduleGraph and artifactProof successfully; output contains `navigation-core runtimeClasspath org.example:android-archive:1.0`, resolved file `android-archive-1.0.aar`, and actual production boundaries() returned normally. The modified fixture and local repository are isolated test data, not source modifications.

**Acceptance Criteria:** retain existing group/edge checks; check actual resolved artifact identity/type or extension in the relevant JVM configurations, including a declared external AAR under arbitrary group (do not ban ordinary unrelated JVM jars). Reject actual AAR in core and host, check direct and transitive paths where applicable; prove via real negative fixture and valid JVM positive control. Preserve unresolved/file checks and exercise their negative cases. Do not equate GAV suffix with artifact filename. Keep the fix in the independently agreed new Git/CI workflow, without unauthorized push, master merge, or additional Full execution.

## Validation

| Scope | Independent result | Limit |
| --- | --- | --- |
| Exact SHA/tree and server Full log | PASS, confirmed SHA and full: PASS | author run, not new execution |
| Committed docs/tasks/reviews | 69/10/1, zero formal errors | publication defect fixed; structural checks not acceptance |
| Python tests | 7/7 PASS | original parity mutation independently rejected |
| Known Android API and module edge fixtures | expected rejection | Python tests; author real Gradle fixture observed in server Full |
| Actual resolved AAR fixture | Gradle PASS, checker incorrectly accepts | new blocking evidence; isolated local Maven repo |
| SourceMetrics/Detekt complexity 11/12/14/15/16 | expected gate behavior | direct analyzers, not whole local Full |
| Author local Full | reported PASS | exact original log not available to reviewer, not rerun |

## Assessment

**RED — P0-A cannot yet be closed.** Three prior findings fixed; F002 partly fixed, with one concrete blocking artifact-level bypass remaining. The corrected original Android GAV, module edge and complexity behavior are meaningful improvements. Successful CI and build are acknowledged. The finding is not grounds for wholesale redesign of the gate or rollback.

AC-01 publication/build evidence improved; AC-02 still blocked by REVIEW_002/F001; AC-03 complexity finding fixed; AC-04 prior parity finding fixed; AC-05 author Local Full reported PASS, no independent re-run or original local log; AC-06 server Full confirmed PASS on exact candidate. TODO_002 should be updated against exact evidence and obsolete historical gate/blocker statuses reconciled before closure; do not silently assign acceptance or overwrite original review. Further normal development uses the newly approved workflow; old automatic Full triggers on reviewed revision are not assessed as newly authorized policy. Developer may continue its separate approved migration; integrate the narrowly scoped graph repair into Full with regression coverage. Operator decides next Full/review and acceptance; do not publish temporary branches or merge master as part of this review.

## Limitations

Delta re-review; no comprehensive arbitrary Android API bytecode detection, dependency-security audit, full local build, navigation code, device, Bluetooth, vehicle, or OBD execution. Reproduction used genuine offline Gradle resolution of a structurally valid synthetic AAR rather than a downloaded Android implementation. It demonstrates missing packaging detection, not a present production AAR. Existing local Full claim is not independently verified from its original log. No Git reference mutation, merge, commit, push or new remote CI.

## Finding Triage

```json
{"F001":{"disposition":"TRACKED","todos":["TODO_002"]}}
```
