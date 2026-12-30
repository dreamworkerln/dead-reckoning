# P0-C independent SIM and JSONL RPC engineering review

## Metadata

```json
{
  "id": "REVIEW_006",
  "title": "P0-C independent SIM and JSONL RPC engineering review",
  "type": "CODE_REVIEW",
  "status": "COMPLETE",
  "verdict": "RED",
  "reviewer": "ChatGPT (independent of P0-C implementation)",
  "review_mode": "INDEPENDENT",
  "created": "2026-12-30",
  "updated": "2026-12-30",
  "target": {
    "repository": "dreamworkerln/dead-reckoning",
    "commit": "43a2a2453d64bd028de290b0ec6a491eb4133c6b",
    "checkout": "CLEAN",
    "branch": "dev"
  },
  "base": {
    "commit": "f2552f0c91605dec53e4ae18fe2729c76fb584b4",
    "reason": "Accepted P0-B baseline before P0-C."
  },
  "related_todos": [
    "TODO_004"
  ]
}
```

## Scope

TODO_004 exact P0-C delta f2552f0..43a2a24; virtual timeline, truth comparison, host lifecycle, protocol and bounded I/O; no hardware/UI/recording/release.

## Governing Contracts

TODO_004 AC-01–07, C4/C5, P0_EXECUTION, trip-simulator, P0-B lifetime contract, WF-10.

## Target and evidence identity

- Exact commit `43a2a2453d64bd028de290b0ec6a491eb4133c6b`, tree `3006d6d4a3cbb8c63ad3ea7d6ebdb29514f1fa42`, local dev and origin/dev match. Author worktree ../dr-core has only untracked Python caches. Source parent `ba56fdbd28264175eb9cdaff155c0388d108324d`; final four files are task/evidence/progress/inventory, no source changes. Reviewed SIM scheduler, host command/transport/serialization and lifetime boundaries against accepted C4/C5.
- Author original Full log `/tmp/drC-full.log` SHA256 `de11b0761a4da9363ac218a9bc21dbca75307c1e663c491822f4515ab08d7eaf` matches evidence; three successful Gradle phases, core LINE 586/591 and BRANCH 447/556, full: PASS. No separate independent Full rerun.
- Clean committed archive structural validation: 84 Markdown, 10 TODO, 5 REVIEW, no errors. Independent archive Gradle 8.13 offline hostOnly in-process compiler: 43 core + 11 host tests passed, zero failures/errors/skips; installDist built from the exact committed target. All three negative probes reproduced on independently rebuilt archive distribution, after initial verification against author distribution. Independently reran ideal and faults examples; results match author evidence. No candidate modification. See [boundary evidence](evidence/BOUNDARY_VERIFICATION.md).

## Findings

### F001 — Missing initial measurement interval is reported as complete odometry

```json
{"id":"F001","severity":"HIGH","confidence":"VERIFIED","type":"DEFECT","origin":"INTRODUCED","acceptance_blocking":true}
```

**Location:** navigation-core simulation `Simulation.kt:57–69, 105–116`, `Timeline.kt:104–119`; interaction with core `MeasurementUpdate.kt:22–23`, `Odometry.kt:49–73`; host `Status.kt:35–70`.

**Governing Contract:** TODO_004 AC-01/02, accepted C5 completion and L3 trip-simulator: compare truth on corresponding measurement coverage, mark unknown intervals, do not report an unmeasured gap as measurement error. Start baseline rule of B remains valid: no invented distance before first sample.

**Failure Scenario:** constant 10 m/s from 0 to 2000 ms; period 200 ms, silent DROP [0,1000), no latency/jitter, default S/G. First accepted observation at 1000 ms establishes baseline; next five accepted readings integrate 10 m. Full truth and cutoff truth are 20 m. CLI reports quality.complete=true, errorM=-10, tailM=0; five initial samples were dropped and no observation covers initial 1000 ms. No speed/quantization error was configured.

**Impact:** a missing prefix is classified as numerical odometry bias, and a partial trip passes as complete. Ground-truth calibration/analysis of faults would give misleading results. This is a SIM coverage/comparison issue; do not make B invent the missing physical distance.

**Evidence:** [F001 actual one-shot CLI output](evidence/BOUNDARY_VERIFICATION.md).

**Acceptance Criteria:** track initial accepted observation and its coverage, separately from delivery clock and final cutoff. When initial interval is unknown, explicitly expose incomplete coverage and do not claim a whole-prefix signed error (null or a separately labelled comparable covered-interval error plus explicit missing prefix). Handle no accepted data, first observation >0 due to drop/reorder/rejected delayed initial sample, late delivery of actual t=0 sample, and nonaligned end. Preserve ideal 1100 m error=0, short gaps per B, and independent physical/progress/ground truth; add regression tests.

### F002 — Pause state leaks into next simulation session

```json
{"id":"F002","severity":"HIGH","confidence":"VERIFIED","type":"DEFECT","origin":"INTRODUCED","acceptance_blocking":true}
```

**Location:** host-tools `Status.kt:75–108` (Pacing), `SimulationHost.kt:60–74, 109–145`.

**Governing Contract:** TODO_004 AC-03/04/06, P0_EXECUTION C4: new sim.start creates a new session, old session lifetime is ended/cancelled, ordinary positive rate advances virtual clock, pause only affects active simulation.

**Failure Scenario:** start scenario at rate 1, pause while RUNNING, stop, start same scenario in new session at rate 1000. Second session is RUNNING, consumes t=0 acquisition/observation but does not advance to future timestamps. On actual CLI a 2 s virtual scenario at rate 1000 is still RUNNING logicalTimeNs=0, accepted=1 after 600 ms wall time; switching to max causes it to finish. Pacing.reset preserves pausedAt from previous session, freezing elapsed=0 forever.

**Impact:** ordinary stop/restart in future Linux UI or client hangs logical trip indefinitely despite RUNNING status, while max mode can mask the defect.

**Evidence:** [F002 actual RPC subprocess transcript](evidence/BOUNDARY_VERIFICATION.md).

**Acceptance Criteria:** separate fresh-session reset from rate changes and step reset within an active pause. New sim.start must have clean unpaused pacing regardless of old state; preserve no wall-clock catch-up on resume, rate changes while paused, and deterministic logical trace. Add fake-clock lifecycle regressions and subprocess restart positive-rate control; prove stop/shutdown remain bounded.

### F003 — Output overflow swallowed by command handler, leaving an unannounced state change

```json
{"id":"F003","severity":"HIGH","confidence":"VERIFIED","type":"DEFECT","origin":"INTRODUCED","acceptance_blocking":true}
```

**Location:** host-tools `Channel.kt:93–112, 141–165`, `Protocol.kt:39–66`, `SimulationHost.kt:60–74, 131–135, 157–175`.

**Governing Contract:** TODO_004 AC-04/05/06 and C4 P0_EXECUTION: queue overflow is explicit connection failure/resync/close; non-coalescible events do not disappear into an ordinary failed command; invalid/failed command must not appear atomic when effects already occurred. Resource accounting must be bounded and truthful.

**Failure Scenario:** actual BoundedWriter with small count=1 and controlled blocking sink: one packet in flight, one queued, then sim.start triggers session.started emission. send throws OUTPUT_OVERFLOW after incrementing waiting bytes; Protocol catches generic IOException and replies to id=4 with IO_ERROR, despite active simulation now RUNNING, session sim-1. Protocol.closing=false. After sink resumes, writer.checkWriter passes, the error response is accepted, and status(id=5) returns success with live sim-1. Lost session.started cannot be recovered by same-id retry. At later drain, leaked accounting gives OUTPUT_STALLED even after actual queued packets transmitted.

**Impact:** event loss/misleading request result, live partially-mutated session after queue failure, retry cache stores ordinary IO_ERROR for side-effecting operation, and failure can be deferred indefinitely until close instead of terminating transport. A production queue can reach analogous full state under backpressure; the small-limit probe tests its actual overflow path, not a claim about a real vehicle.

**Evidence:** [F003 controlled actual BoundedWriter/Protocol JVM probe](evidence/BOUNDARY_VERIFICATION.md).

**Acceptance Criteria:** treat transport writer failures during domain event emission as terminal connection failure; propagate/latch output overflow distinctly from file/command IO_ERROR, no continued RPC success on corrupted event stream. Cancel session/timers and best-effort drain within agreed deadlines, nonzero process exit when event cannot be delivered; do not pretend terminal marker was delivered. Make byte accounting correct on failed enqueue incl. count and byte limits. Test overflow inside state-changing RPC (start/reanchor/stop), recovery of sink after temporary block, and real default-limit process boundary; ordinary invalid local file errors remain recoverable/atomic and retry semantics unchanged.

## Validation

| Scope | Independent result | Limit |
| --- | --- | --- |
| Exact target and baseline | verified | local Git; no network fetch |
| Structural validation | PASS 84/10/5 | committed archive |
| Author local Full evidence | log hash matches; PASS | parent source, final metadata-only delta |
| Independent JVM tests | 54/54 PASS (43 core + 11 host; 0 failures, errors or skips) | offline host-only archive |
| Three additional negative probes | 3 defects reproduced | independent archived JVM distribution, subprocess and controlled writer |
| Timer/delivery/epoch semantics | inspected | production code, existing tests; no new blocker established for tie-order or reconnect |
| Server/hardware | NOT_RUN | outside scope |

## Assessment

**RED — do not close P0-C/TODO_004.** Core architecture is a useful basis: separate analytical truth, streaming deterministic scheduler, B reused, local-only host and bounded transport design. Full and coverage are genuine but do not cover the above lifetime/coverage/backpressure paths. AC-01/02 blocked by F001; AC-03/04/06 by F002; AC-04/05/06 by F003. AC-07's author evidence is verified, not equivalent to engineering acceptance. Targeted remediation within TODO_004 and regression controls, preserve review history, revalidate and request independent review at exact new revision. Do not start D assuming C accepted. Local Fast normal dev integration; no server CI or master changes. Owner decides follow-up.

## Limitations

Targeted review of committed delta, not exhaustive fuzz/long-duration/real hardware testing. Actual Bluetooth/OBD, Android UI, recording, REPLAY and release outside scope. No independent Full run. No production changes, Git ref changes, merge, commits, push or TODO closure.
