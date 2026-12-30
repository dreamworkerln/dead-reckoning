# Independent boundary verification — exact P0-C source

Target 43a2a2453d64bd028de290b0ec6a491eb4133c6b, source parent ba56fdbd28264175eb9cdaff155c0388d108324d. The three experiments initially ran using the author's existing Linux JVM installDist in ../dr-core (no source changes). Author Full log integrity checked; separate committed archive for independent Gradle tests. All three probes then reproduced with the rebuilt exact-target archive installDist. Fixtures and probes are synthetic, local and use no real OBD.

## F001 — initial drop

Scenario (route is shipped host-tools/examples/route.json):

```json
{"schemaVersion":1,"id":"initial-drop","seed":"12345","speedProfile":[{"timeMs":0,"speedMps":10},{"timeMs":2000,"speedMps":10}],"sampling":{"periodMs":200},"faults":[{"type":"DROP","fromMs":0,"toMs":1000}]}
```

`host-tools/build/install/host-tools/bin/host-tools sim run --scenario /tmp/dr-c-initial-drop.json --route host-tools/examples/route.json --rate max`.

Actual exit 0. Selected actual fields (remaining fields omitted):

```json
{"accepted":6,"rejected":0,"dropped":5,"scheduled":11,"cutoffNs":"2000000000","finishedAtNs":"2000000000","cutoffTruthM":20.0,"truthM":20.0,"physicalM":10.0,"tailM":0.0,"errorM":-10.0,"quality":{"complete":true,"connected":true,"freshness":"FRESH","guidance":"TRACKING"},"simState":"FINISHED"}
```

Independent oracle: 10 m/s × 2 s = 20 m; first observed time 1 s, five consecutive 200 ms intervals each 2 m, hence actual integrated 10 m correct; initial 10 m not observed. Expected missing prefix indicated, no full-prefix complete/error claim.

## F002 — stop while paused and restart

Same scenario without faults, id restart, API process and synchronous response correlation, drain stdout concurrently. IDs 1–10 sequential from hello through shutdown:

| Command | Actual correlated status |
| --- | --- |
| hello, sim.load, route.select | IDLE |
| sim.start rate=1 | sim-1 RUNNING, logical 0 |
| sim.pause | sim-1 PAUSED, logical 0 |
| sim.stop | sim-1 STOPPED |
| sim.start rate=1000 | sim-2 RUNNING, logical 0 |
| status after 600 ms | sim-2 RUNNING, logical 0 ns, accepted 1 |
| sim.setRate rate=max | sim-2 RUNNING |
| status after 300 ms | sim-2 FINISHED, logical 2000000000 ns, accepted 11 |
| shutdown | STOPPED, exit 0 |

Virtual 2 s at 1000× nominally needs 2 ms plus processing. 600 ms later still stuck at first timestamp, not simply slower playback. Source proves elapsed pinned by stale pausedAt; max bypasses time budget, explaining recovery.

## F003 — output overflow during RPC

Independent Java harness compiles against actual installDist Kotlin jars. Use BoundedWriter(sink, 1, 1048576), sink whose first write blocks on a latch; count down a second latch after each flush. Protocol(SimulationHost(emit=writer.send), History()) with same no-fault scenario and route. Execute hello/load/select; call writer.send("first"), wait until first write is blocked, enqueue "second". Execute sim.start with id=4 rate=1 before releasing sink. The real queue overflows inside session.started emission.

Observed actual RPC result:
```json
{"error":{"code":"IO_ERROR","message":"io error"},"id":4,"ok":false,"type":"response","v":1}
```
Actual protocol closing=false, host status RUNNING session=sim-1. Release sink, wait for both flushes. writer.checkWriter succeeds; writer.send(start response) succeeds. RPC status id=5 succeeds, sim-1 ACTIVE/RUNNING. writer.drain throws OUTPUT_STALLED. Actual sink contents: first, second, id=4 error response; no session.started event ever emitted. The protocol is the same one Channel invokes before writer.send(response), so a freed queue slot permits subsequent responses despite loss of non-coalescible event. The small-limit harness controls scheduling rather than depending on random OS pipe timing. It does not assert that every production overflow follows this path; the reproducible path violates terminal failure semantics.

## Reproduction files

Temporary probes (not production or tracked test changes): /tmp/dr-c-review-probe.py, /tmp/DrCBackpressure.java. Regression tests should be added by implementer in existing suites, including default-size subprocess tests and fake-clock controls. Temporary paths may expire; the procedures and exact outputs above preserve compact evidence.

## Independent archived build and positive controls

Offline Gradle 8.13, `--max-workers=2 -Pkotlin.compiler.execution.strategy=in-process -PhostOnly=true :navigation-core:test :host-tools:test :host-tools:installDist`: BUILD SUCCESSFUL, 12 tasks executed, 43 core + 11 host tests, zero failures/errors/skips. Archive structural checks 84/10/5 PASS.

With freshly built executable, ideal: accepted=1101, truth=physical=cutoffTruth=1100 m, errorM=0, complete=true, TARGET_REACHED. Faults: accepted=1068, truth=cutoffTruth=1100 m, physical=1050 m, errorM=null, complete=false, UNCERTAIN. Repeated F001/F002/F003 reproduced as above. Original log /tmp/dr-sim-review.log, probe /tmp/dr-c-review-archive-probe.log (temporary).
