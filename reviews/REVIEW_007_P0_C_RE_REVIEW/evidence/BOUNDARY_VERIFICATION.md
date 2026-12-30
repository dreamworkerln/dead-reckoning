# Independent re-review boundary verification

Exact archived source e07c4f9d8cc3fa77935e5743bcbf19aa3f3598b4 (tree f4eb7e03d10288c718aa27160cc9f1d485598e1e). Original REVIEW_006 RED target 43a2a2453d64bd028de290b0ec6a491eb4133c6b. Actual new JVM distribution, no source changes. CPU affinity 0–5 from eight available (MAX−2) for independent compilation, tests and subprocesses; no concurrent additional builds/tests. Gradle 8.13 --no-daemon --offline --max-workers=6 -Pkotlin.compiler.execution.strategy=in-process -PhostOnly=true :navigation-core:test :host-tools:test :host-tools:installDist. BUILD SUCCESSFUL in 2m22s; 12 tasks executed. JUnit XML: navigation-core 45 tests, host-tools 19, zero failures/errors/skips. Archive structural checks 85/10/5 PASS.

Author Full original /tmp/drC-fix-full.log SHA256 0dc02d28fc3d3b1a8e5d9eef14f4f13fa2288abefb41e3fad467566c64dd720f confirmed three successful Gradle phases and full: PASS, core 590/596 line, 453/562 branch. Final delta after 5076a4a contains task/evidence/policy/progress docs only. Independent Full not rerun.

## F001 coverage

Actual one-shot CLI with 10 m/s from 0 to 2000 ms and 200 ms period, route host-tools/examples/route.json. Use scenario schema v1, seed "12345"; default timing S=1000/G=2000 ms. Values below independently asserted. Times reported are observation times, not delivery times.

| Fixture | First observed (ns) | Cutoff (ns) | Physical m | Complete | Error m | Tail m |
| --- | --- | --- | ---: | --- | --- | --- |
| DROP [0,1000) | 1000000000 | 2000000000 | 10 | false | null | 0 |
| DELAY [0,100) +300 ms | 200000000 | 2000000000 | 18 | false | null | 0 |
| All latency 1000 ms, no accepted | null | null | 0 | false | null | null |
| All latency 300 ms | 0 | 2000000000 | 20 | true | 0 | 0 |
| Duration 1050 ms, otherwise ideal | 0 | 1000000000 | 10 | true | 0 | 0.5 |
| No faults | 0 | 2000000000 | 20 | true | 0 | 0 |

Reordered first observation rejected once; all delay=S case 11 rejected. Valid delayed t=0 case finishedAtNs=2300000000. Ideal supplied 220 s scenario accepted 1101, physical=1100, error=0; supplied faults scenario physical=1050, complete=false, error=null. Prefix absent from observed coverage stays unknown, not bias.

## F002 pacing

Actual JSONL CLI process, normal response id correlation and concurrent stdout drain. After hello/sim.load/route.select, consecutive 10 rounds of start(rate=1), pause, setRate(30), step, stop, checking each phase and session identity. Then start(rate=1000) on same 2 s constant scenario. Assert FINISHED within 3 s, session sim-11, accepted 11, logicalTimeNs 2000000000, physical=20, error=0. Shutdown STOPPED exit 0. Observed 65 domain events, contiguous eventSeq. Author's new fake-clock test and dedicated one-cycle subprocess regression independently pass.

## F003 transport and retry

Separate Java harness calling actual BoundedWriter, Protocol and SimulationHost classes. Same blocked-sink/count=1 as REVIEW_006: first write blocked on latch, second queued, then sim.start id=4 event emission. Assert real IOException OUTPUT_OVERFLOW, closing=true, STOPPED, waitNs=Long.MAX_VALUE. Release sink, drain succeeds, exact sink output "first\nqueued\n" (no invented event or success/IO_ERROR reply). Same id and new status both reject CONNECTION_CLOSED; further writer.send rejects OUTPUT_OVERFLOW even with capacity now available. Separate byteLimit=4/count=2, first "abc\n" in flight, next "x\n" rejected; exact drain output "abc\n", no accounting leak.

For each of nav.reanchor (waypoint=1), sim.stop and shutdown, start a fresh host, inject real IOException BROKEN_PIPE at emit. Verify exception propagates, STOPPED and closing=true, same-id retry rejects CONNECTION_CLOSED. These fault-injections exercise actual production command/emit code.

Actual subprocess local missing file sim.load: IO_ERROR, exact response repeat for same id, original state equal, next status success. Also actual default-limit unread stdout process: hello/load long valid 9000-character scenario id/select, flood statuses 4..899, do not read stdout, subprocess exit code 1 with I/O failure stderr within 2.788 seconds. Original output cannot be claimed delivered.

## Reproduction artifacts

Temporary local probe scripts /tmp/dr-c-rereview-probe.py and /tmp/DrCBackpressureFixed.java; compile Java against fresh archive installDist lib jars, run with scenario/route paths. Logs /tmp/dr-c-rereview-gradle.log, /tmp/dr-c-rereview-probe.log, /tmp/dr-c-rereview-transport.log. These paths may expire; compact procedure and observations above preserved. Twelve Python probe checks and five Java checks all passed. Synthetic tests only.
