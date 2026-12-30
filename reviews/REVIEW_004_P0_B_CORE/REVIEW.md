# P0-B independent JVM navigation core review

## Metadata

```json
{
  "id": "REVIEW_004",
  "title": "P0-B independent JVM navigation core review",
  "type": "CODE_REVIEW",
  "status": "COMPLETE",
  "verdict": "RED",
  "reviewer": "ChatGPT (independent of P0-B implementation)",
  "review_mode": "INDEPENDENT",
  "created": "2026-12-29",
  "updated": "2026-12-29",
  "target": {
    "repository": "dreamworkerln/dead-reckoning",
    "commit": "8e2af4e221ca84e98dcd899bcdd69792ce925271",
    "checkout": "CLEAN",
    "branch": "dev"
  },
  "base": {
    "commit": "42a6d6ddc7af59ae5b548da072f76ca01c9114dd",
    "reason": "Accepted P0-A dev baseline, before P0-B changes."
  },
  "related_todos": [
    "TODO_003"
  ]
}
```

## Scope

P0-B AC-01–08, delta 42a6d6d..8e2af4e; pure JVM route, normalized input/odometry/freshness, calibration, guidance, reanchor and deterministic state. No hardware/CLI/UI/recording implementation.

## Governing Contracts

TODO_003 AC-01–08, P0_EXECUTION, MEASUREMENT_CONTRACT, ROUTE_FORMAT, L3 measurement-coordination/vehicle-odometry/navigation-guidance/route-input, ADR-001/003/005 and WF-10.

## Target and evidence identity

- Exact target commit `8e2af4e221ca84e98dcd899bcdd69792ce925271`, tree `7bb44ac5dd9aba05c56ce2922aa9eccd0de9cc84`, observed local dev and origin/dev. Parent `1d39727dbf019694f20999077d93103ae3ea6d2a` is Full-tested source; the final delta changes only three TODO/evidence/inventory Markdown files. Reviewed 22-file P0-B delta from closed A baseline, all six new core source files, relevant tests and accepted contracts, not only coverage results.
- Author original local Full log available, SHA256 `7a4d4f9c029b628157243181e6ed7e2e2817cc520a79ec17c4b74fa9e8a26a0d` matches compact CORE.md evidence; actual qualityFixtures, coverage LINE 308/311, BRANCH 222/254, three successful Gradle phases, full: PASS. No independent Full rerun.
- Independently extracted exact committed source to an isolated temporary directory. Structural checks: 77 Markdown / 10 TODO / 3 REVIEW, zero formal errors. Offline Gradle 8.13 `-PhostOnly=true :navigation-core:test` succeeded (24 existing JUnit tests, including BuildSmoke). Kotlin daemon IPC unavailable in sandbox, ordinary compiler fallback succeeded. Added four independent tests only in disposable archive; actual JVM test execution failed all four for precise assertion reasons. Independently called compiled classes from Java to confirm output values, not a reimplemented algorithm.

## Findings

### F001 — Measurement lifetime boundary is lost at start and disconnect

```json
{"id":"F001","severity":"HIGH","confidence":"VERIFIED","type":"DEFECT","origin":"INTRODUCED","acceptance_blocking":true}
```

**Location:** target `SessionReducer.kt:16–32, 49–50`, `Odometry.kt:73–79, 103–125`, `MeasurementUpdate.kt:3–18`, all under navigation-core/src/main/kotlin/org/deadreckoning/core.

**Governing Contract:** TODO_003 AC-02/04, P0_EXECUTION accepted logical ordering and identity, L3 odometry confirmed gap policy and guidance start baseline. First new valid observation after break is baseline; no bridging a known discontinuity or integrating movement before active start. Late observations must not masquerade as fresh post-break data.

**Failure Scenario:** a session starts at 10 s; a packet observed at 9.5 s arrives at 10.1 s, age 0.6 s (< S=1 s). It is accepted as baseline and a 10.5 s packet integrates a full 1 s at 10 m/s. Physical and route path are 10 m, although at most 5 m occurred after active start. Separately with S=1/G=2 s, receive speed at 0, explicit disconnect at 1 s, old packet observed 0.9 s arrives 1.1 s with old source/epoch. It is accepted, connected becomes true, and sample at 1.2 s of that epoch integrates 3 m across the known disconnect. Current complete=false correctly preserves uncertainty but does not prevent this invalid known-path increment or false connection state.

**Impact:** ordinary delivery latency from virtual or later OBD source can include pre-trip or discontinuous movement in raw/physical and route progress; stale old callback falsely re-establishes connection. This undermines simulator test truth, route offsets, calibration totals and recovery. No claim about actual hardware occurrence or measured latency.

**Evidence:** [four independent JVM tests and actual outputs](evidence/BOUNDARY_CASES.md), two temporal tests fail with precise assertions, confirmed separately via public JVM API.

**Acceptance Criteria:** preserve temporal/session/source boundary separately from nullable integration baseline; reject pre-start data or apply provably clipped interval without counting pre-start distance. Once explicit disconnect/timebase break/loss accepted, do not accept previous-generation callbacks as valid post-break readings or bridge pre-break/post-break observations; first admissible genuinely new sample establishes baseline. Preserve accepted stale-within-G behavior, order, deterministic replay, independent connected/freshness/completeness. Add tests pre-start, old packet after disconnect/timebase reset and new epoch, including same logical timestamp with different sequence, and valid post-break controls. Keep time normalization/adapter responsibilities explicit; no guessed live timing parameters.

### F002 — Known off-route calibration is accepted as suitable

```json
{"id":"F002","severity":"HIGH","confidence":"VERIFIED","type":"DEFECT","origin":"INTRODUCED","acceptance_blocking":true}
```

**Location:** `Odometry.kt:81–85`, `SessionReducer.kt:51, 54–57`.

**Governing Contract:** TODO_003 AC-03; L3 odometry manual calibration explicitly prohibits changing factor on incomplete data, loss of reference marks or mismatch with selected route; D1-V04, invalid/unsuitable calibration preserves profile.

**Failure Scenario:** valid speed 10 m/s at t=0 and t=1 s yields raw 10 m. Explicit OffRoute sets progress UNCERTAIN but leaves physical complete=true (correctly independent). Calibrate(referenceM=20) succeeds, k changes 1→2 even though route/reference is explicitly invalidated. Calibration examines raw completeness only, not calibration/reference suitability.

**Impact:** wrong scale contaminates all later corrected distances and guidance, despite explicit knowledge that reference route no longer matches. Physical completeness should not be conflated with validity of calibration reference.

**Evidence:** [independent JVM test](evidence/BOUNDARY_CASES.md): expected Reject.CALIBRATION; actual error=null, complete=true, guidance=UNCERTAIN, factor=2.0.

**Acceptance Criteria:** distinguish physical completeness from suitability of the calibration interval/route/source/anchors, reject invalidated or interrupted reference and leave prior k unchanged. Explicitly specify how new eligible independent calibration session can be established; do not make a late reanchor alone prove entire reference interval. Preserve successful raw 9.8 km→10 km test, repeated replacement vs double multiplication, future-only application, software/hardware distinction. UI/profile storage remains outside B.

### F003 — Overflow rejection commits physical state before failing guidance

```json
{"id":"F003","severity":"MEDIUM","confidence":"VERIFIED","type":"DEFECT","origin":"INTRODUCED","acceptance_blocking":true}
```

**Location:** `MeasurementUpdate.kt:30–40, 43–60`, `SessionReducer.kt:36–43`.

**Governing Contract:** TODO_003 scope explicit errors without partial state change, owner-approved finite/overflow checks and AC-02/06/07.

**Failure Scenario:** route length Double.MAX_VALUE is valid under current API, reanchor to 1.7e308 m, accepted initial speed 1e307 m/s, second sample at +1 s yields finite raw and corrected distance 1e307, but progress+delta overflows. integrate copies updated physical path and baseline/generation before navigate calls advanceGuidance and rejects VALUE. Response reports error while physically consuming the sample.

**Impact:** caller cannot reason that rejected input did not update measurement state; snapshot has raw/physical increased, generation incremented, unchanged progress. Replay reproduces inconsistent transition rather than correct failure handling. Synthetic numerical stress case; do not interpret as plausible vehicle speeds. Finite representability and rejection are explicit accepted requirements.

**Evidence:** [independent JVM test](evidence/BOUNDARY_CASES.md): error VALUE, old raw/physical=0, returned raw/physical=1e307, generation 1→2; progress unchanged.

**Acceptance Criteria:** preflight all affected numerical results and commit measurement-derived updates atomically, or clearly reject unacceptable finite ranges at boundary before accepting input. On numerical failure do not consume observation/baseline/generation or integrated distance; justified logical-time freshness advancement may remain separate. Verify exact state, output error and deterministic repetition for overflow, plus valid controls including route position near finite limit. No suppressing tests/metrics or relaxing overflow contract.

## Validation

| Scope | Independent result | Limit |
| --- | --- | --- |
| Exact target and baseline/delta | verified | local Git, no new remote operation |
| Existing JVM tests | 24 PASS | clean archive, offline hostOnly Gradle, Kotlin fallback |
| Author Full, coverage | original log hash matched, PASS (99.0% line, 87.4% branch) | test source on parent, final metadata-only delta, no Full rerun |
| Existing reanchor, analytical path, route and freshness fixtures | PASS as part of suite | not exhaustive transition coverage |
| Four additional boundary tests | 4 FAIL as described | new disposable test only; no production edits |
| Direct public API probe | reproduced all four results | JVM compiled archived production source |
| Archive docs/tasks/reviews | PASS 77/10/3 | not approval |

## Assessment

**RED — do not close TODO_003 P0-B yet.** Three established blockers (four failing scenarios). Core architecture is a useful foundation: simple pure JVM engine, validated route, independent path and progress, accepted analytical reanchor examples, stale/gap tests, ledger and deterministic replay examples, all current tests/Full green. Coverage measures exercised code, not completeness of boundary semantics. AC-02/04 blocked by F001; AC-03 by F002; finite/atomic rejection and affected AC-02/06/07 by F003. AC-01 and tested analytical reanchor/crossing behavior verified; no further blocker established in these paths. No claim that every possible trace, numeric condition or future direct-counter hardware case is covered.

Recommend targeted remediation in TODO_003 (no duplicate tasks), preserve independent review history and exact evidence, add four regression scenarios and appropriate positive controls, run local checks per accepted workflow and re-review exact new revision. Do not start implementation C assuming B closed. Local Fast normal dev integration; no new server CI, no master release; operator to authorize remediation/validation as required. A acceptance and historical reviews remain untouched.

## Limitations

Targeted P0-B engineering review; no hardware, Android UI, simulator CLI, disk replay, route import, OBD transport or arbitrary concurrency/long-run resources claims. No independently re-run Full; Full log matched author evidence on source parent, final delta docs only. New test files and Java harness confined to temporary archive, not production repository. No Git reference mutation, merge, commits, publication or server CI.

## Finding Triage

```json
{"F001":{"disposition":"TRACKED","todos":["TODO_003"]},"F002":{"disposition":"TRACKED","todos":["TODO_003"]},"F003":{"disposition":"TRACKED","todos":["TODO_003"]}}
```
