# P0-C independent re-review of SIM coverage, pacing and transport failure

## Metadata

```json
{
  "id": "REVIEW_007",
  "title": "P0-C independent re-review of SIM coverage, pacing and transport failure",
  "type": "CODE_REVIEW",
  "status": "COMPLETE",
  "verdict": "GREEN",
  "reviewer": "ChatGPT (independent of P0-C implementation)",
  "review_mode": "INDEPENDENT",
  "created": "2026-12-30",
  "updated": "2026-12-30",
  "target": {
    "repository": "dreamworkerln/dead-reckoning",
    "commit": "e07c4f9d8cc3fa77935e5743bcbf19aa3f3598b4",
    "checkout": "CLEAN",
    "branch": "dev"
  },
  "base": {
    "commit": "43a2a2453d64bd028de290b0ec6a491eb4133c6b",
    "reason": "REVIEW_006 RED target before corrections."
  },
  "previous_reviews": [
    "REVIEW_006"
  ],
  "related_todos": [
    "TODO_004"
  ]
}
```

## Scope

Exact correction delta 43a2a24..e07c4f9 and REVIEW_006 F001–F003; affected SIM measurement comparison, host pacing/session lifetime, RPC terminal output failure, file I/O and regression tests. No hardware/UI/recording/release.

## Governing Contracts

TODO_004 AC-01–07, accepted C4/C5 and P0_EXECUTION, trip-simulator, P0-B lifetime contract, WF-10/WF-15, REVIEW_006 acceptance criteria.

## Target and evidence identity

- Exact commit `e07c4f9d8cc3fa77935e5743bcbf19aa3f3598b4`, tree `f4eb7e03d10288c718aa27160cc9f1d485598e1e`, observed local dev and origin/dev. Source parent `5076a4a1f521d81873e7ecbb30149abe77eca0cc` tree `ccd29d8e6f1422b20e9b03d541e2bd3c3ee41b35`; the two subsequent commits change six files, all policy, task/progress/evidence documentation. Reviewed 18-file delta and surrounding production states and tests. Author worktree only has untracked Python cache; independent tests in archived exact commit.
- Author original local Full log `/tmp/drC-fix-full.log` SHA256 `0dc02d28fc3d3b1a8e5d9eef14f4f13fa2288abefb41e3fad467566c64dd720f` matches evidence; three successful Gradle phases, core LINE 590/596, BRANCH 453/562, full: PASS. No separate independent Full rerun. Author evidence states CPU mask tightened during this Full after operator's new instruction.
- Independent archived structural checks PASS 85 Markdown/10 TODO/5 REVIEW (archive predates publication of REVIEW_006); CPU budget MAX−2, available 8, mask 0–5, Gradle --no-daemon, --offline, --max-workers=6, Kotlin in-process, hostOnly. Archive test results and repeated probes recorded separately below.

## Previous Findings Reassessment

```json
{
  "REVIEW_006/F001": {"result": "FIXED", "evidence": "evidence/BOUNDARY_VERIFICATION.md"},
  "REVIEW_006/F002": {"result": "FIXED", "evidence": "evidence/BOUNDARY_VERIFICATION.md"},
  "REVIEW_006/F003": {"result": "FIXED", "evidence": "evidence/BOUNDARY_VERIFICATION.md"}
}
```

## Findings

No findings established.

## Validation

| Scope | Independent result | Limit |
| --- | --- | --- |
| Exact correction and metadata-only final delta | verified | local Git |
| Archive docs/tasks/reviews | PASS 85/10/5 | structural only |
| JVM test suite | 64/64 PASS (45 core + 19 host) | independent offline build of committed archive, 0 failures/errors/skips |
| F001 coverage probes | PASS 8 controls including original DROP, reordered t=0, no accepted, delayed t=0, nonaligned end, ideal/faults | actual installDist CLI |
| F002 session lifecycle | PASS 10 successive paused stop/restart cycles, then positive-rate finish; contiguous eventSeq and clean shutdown | actual persistent subprocess; fake-clock controls in suite |
| F003 output failure and file error | PASS count and byte budget, terminated session, no retry after lost start/reanchor/stop/shutdown events, correct drain; recoverable missing file/id retry; default-limit blocked subprocess exits 1 in 2.788 s | actual JVM classes and subprocess, small controlled limits |
| Author local Full evidence | original log hash matches; PASS | not independent Full rerun |
| Server/hardware | NOT_RUN | outside scope |

## Assessment

**GREEN for targeted P0-C re-review; F001–F003 all FIXED.** The corrections address the causal paths:

- F001: firstObservedNs is set only when actual core acceptance succeeds, not when sample is scheduled or delivered; SIM completeness is gated on first accepted observation at 0 and B's path continuity. Comparisons no longer mislabel unmeasured prefix as measured error. Independent DROP output gives measured 10 m, cutoff truth 20 m, complete=false, error null and explicit firstObservedNs=1 s. Late delivery of t=0 and route/nonaligned tail controls remain correct. Zero accepted observations remain unknown. Ground truth stays independent and B's path is unchanged.
- F002: Pacing.newSession clears pausedAt before reset; active rate/step reset intentionally preserves active pause. Actual 10 cycles with pause, rate change, step, stop then sim-11 at rate 1000 finish with 11 accepted, 20 m, zero comparison error, valid event ordering. Fake-clock regression and ordinary single-cycle process regression pass.
- F003: EventWriteFailure bypasses recoverable Protocol IOException response, cancels session and marks connection closing; receive rejects any future request even same id. BoundedWriter checks byte budget before increment and rolls back failed enqueue. Actual small-limit overflow while session.started is pending closes session, disables further ticking, drains only previously accepted packets, rejects later send and retries. Byte rejection drains cleanly. Injected real IOException at reanchor/stop/shutdown similarly terminates. Actual default-limit unread stdout returns nonzero. File open errors remain atomic, recoverable, cached by same id; next request succeeds. Channel finally cancels active run without claiming terminal event at a failed transport. This is connection failure, not a promise of event delivery or side-effect rollback across process death.

Together with REVIEW_006's initial scope and author Full evidence, targeted re-review supports recommending P0-C for operator acceptance. TODO_004 remains IMPLEMENTED until owner decision. Before formal closure, integrate review history with exact target/evidence and update gates/inventory/owner checkpoint; retain previous RED and Full evidence. Do not start D before authorized transition. No server CI/master operation.

## Limitations

Targeted correction re-review, not a fresh exhaustive system audit. All validation synthetic local JVM; no independent Full rerun, Android integration/UI, actual OBD/Bluetooth, recording/replay, server or release. No production code change, Git ref manipulation, merge, commit, push or TODO closure.
