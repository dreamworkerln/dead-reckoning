# P0-B boundary evidence

Target 8e2af4e221ca84e98dcd899bcdd69792ce925271, clean archive, actual Kotlin/JVM on cached Gradle 8.13 and JDK 17. First run offline hostOnly :navigation-core:test: BUILD SUCCESSFUL, 24 existing test methods. In sandbox Kotlin daemon IPC failed; compiler fallback completed successfully. Added IndependentBoundaryTest.kt in disposable archive only; second run offline hostOnly :navigation-core:test --tests '*IndependentBoundaryTest': four tests, four failed as below. Also invoked the exact independently compiled archived source classes using public Java API, with the same observations and explicit time; actual output matched. No alternative implementation of integration.

## F001: session and source boundary

S=1 s, G=2 s, speeds 10 m/s, logical time and observation time in seconds, converted exactly from integer nanoseconds.

| Event | logical time | observation timestamp | Expected | Actual |
| --- | --- | --- | --- | --- |
| Start | 0 | — | active | active |
| Measure | 0 | 0 | baseline (epoch 0) | baseline |
| Disconnect | 1 | — | disconnected, no bridge | disconnected |
| Late Measure from old epoch | 1.1 | 0.9 | reject; disconnected | accepted, connected=true, baseline=0.9 |
| Measure old epoch | 1.2 | 1.2 | no integration across disconnect | raw=3 m, complete=false |

Exact test output: BREAK delayed.error=null connected=true baseline=Speed(observedNs=900000000, value=10.0, source=speed, epoch=0) raw_after=3.0. Failure: Pre-disconnect callback was accepted, expected not null. The sample age is only 0.2 s, not stale by configured S; the missing constraint is the lifetime boundary. A valid new epoch after break should be first baseline, not a bridge.

| Event | logical time | observation timestamp |
| --- | --- | --- |
| Start | 10 | — |
| Measure 10 m/s | 10.1 | 9.5 |
| Measure 10 m/s | 10.5 | 10.5 |

Expected at most 5 m after start (zero if rejecting first sample), actual raw/progress=10 m. Failure: Counts distance before session start. First packet accepted, observed 0.5 s before Start, received age 0.6 s. Neither constrained nor clipped.

## F002: calibrate with known invalid route reference

Start; speed at 0 and 1 s both 10 m/s; OffRoute at 1 s; Calibrate(referenceM=20) immediately. Expected reject CALIBRATION, k remains 1. Actual error=null, complete=true, guidance=UNCERTAIN, k=2.0. Physical completeness rightly independent; route reference suitability is not. Actual JUnit failure expected CALIBRATION but was null.

## F003: numeric rejection commits partial update

Single route length Double.MAX_VALUE; Start 0; speed 1e307 at t=0; reanchor 1.7e308 at t=0; second speed 1e307 at t=1 s. S/G 10 s. Input values finite and accepted in target; representable physical delta, unrepresentable new progress. Expected error and unchanged measurement-derived fields. Actual VALUE, raw=1.0E307 physical=1.0E307 gen=2 before=1, progress unchanged 1.7E308. JUnit failure expected raw 0.0, actual 1.0E307. Synthetic extreme fixture, not real speed.

## Reproduction code

Add this test only to a disposable candidate checkout under navigation-core/src/test/kotlin/org/deadreckoning/core/IndependentBoundaryTest.kt. Uses the existing Trip/SECOND fixture and production API; no modifications to production code.

```kotlin
package org.deadreckoning.core

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class IndependentBoundaryTest {
    @Test
    fun disconnectDoesNotAcceptPreBreakSampleAsNewBaseline() {
        val trip = Trip(1000.0, timing = Timing(SECOND, 2 * SECOND))
        trip.speed(0, 10.0)
        trip.send(SECOND, Command.Disconnect)
        val delayed = trip.send(SECOND + 100_000_000L, Command.Measure(Observation.Speed(900_000_000L, 10.0, "speed", 0)))
        val next = trip.send(SECOND + 200_000_000L, Command.Measure(Observation.Speed(SECOND + 200_000_000L, 10.0, "speed", 0)))
        println("BREAK delayed.error=${delayed.error} connected=${delayed.snapshot.path.connected} baseline=${delayed.snapshot.path.baseline} raw_after=${next.snapshot.path.rawM}")
        assertNotNull(delayed.error, "Pre-disconnect callback was accepted")
        assertFalse(delayed.snapshot.path.connected)
        assertEquals(0.0, next.snapshot.path.rawM)
    }

    @Test
    fun noCalibrationWithKnownOffRoute() {
        val trip = Trip(20000.0)
        trip.speed(0, 10.0)
        trip.speed(SECOND, 10.0)
        trip.send(SECOND, Command.OffRoute)
        val result = trip.send(SECOND, Command.Calibrate(20.0))
        println("OFFROUTE error=${result.error} complete=${result.snapshot.path.complete} guidance=${result.snapshot.progress.quality} k=${result.snapshot.path.factor}")
        assertEquals(Reject.CALIBRATION, result.error)
        assertEquals(1.0, result.snapshot.path.factor)
    }

    @Test
    fun rejectedOverflowDoesNotConsumePhysicalMeasurement() {
        val trip = Trip(Double.MAX_VALUE)
        trip.speed(0, 1.0e307)
        trip.send(0, Command.Reanchor(1.7e308))
        val before = trip.state
        val result = trip.speed(SECOND, 1.0e307)
        println("OVERFLOW error=${result.error} raw=${result.snapshot.path.rawM} physical=${result.snapshot.path.physicalM} gen=${result.snapshot.path.generation} before=${before.path.generation}")
        assertEquals(Reject.VALUE, result.error)
        assertEquals(before.path.rawM, result.snapshot.path.rawM)
        assertEquals(before.path.baseline, result.snapshot.path.baseline)
    }

    @Test
    fun delayedPreStartSampleDoesNotCountBeforeSessionStart() {
        val engine = SessionEngine()
        check(engine.selectRoute("trip", listOf(SegmentInput("NONE", 1000.0)), Destination.TARGET) == null)
        engine.prepare("run", Timing(SECOND, 2 * SECOND))
        engine.accept(Input("run", 0, 10 * SECOND, Command.Start))
        val first = engine.accept(Input("run", 1, 10 * SECOND + 100_000_000L, Command.Measure(Observation.Speed(9 * SECOND + 500_000_000L, 10.0, "speed", 0))))
        val second = engine.accept(Input("run", 2, 10 * SECOND + 500_000_000L, Command.Measure(Observation.Speed(10 * SECOND + 500_000_000L, 10.0, "speed", 0))))
        println("START before.error=${first.error} raw_after=${second.snapshot.path.rawM}")
        assertTrue(second.snapshot.path.rawM <= 5.0, "Counts distance before session start")
    }
}
```

Run `./gradlew --offline -PhostOnly=true :navigation-core:test --tests '*IndependentBoundaryTest'` with installed/cached distribution and dependencies.

## Author evidence

Original Full log SHA256 7a4d4f9c029b628157243181e6ed7e2e2817cc520a79ec17c4b74fa9e8a26a0d matches compact record for 1d39727. Actual qualityFixtures, LINE 308/311, BRANCH 222/254, full: PASS. Final 8e2af4e changes only TODO/evidence/inventory docs. Independent tests above additionally establish specific missed boundary cases, not failure of original test suite.
