# P0-H: Kotlin OBD-II adapter и LIVE

## Metadata

```json
{
  "id": "TODO_009",
  "title": "P0-H: Kotlin OBD-II adapter и LIVE",
  "design": "DRAFT",
  "execution": "OPEN",
  "verification": "NOT_RUN",
  "created": "2026-12-28",
  "updated": "2026-12-28",
  "architecture_coverage": {
    "impact": "CHANGE",
    "mechanisms": [
      {
        "id": "vehicle-odometry",
        "action": "EXTEND"
      },
      {
        "id": "android-runtime",
        "action": "EXTEND"
      },
      {
        "id": "measurement-coordination",
        "action": "REUSE"
      },
      {
        "id": "recorder-replay",
        "action": "REUSE"
      },
      {
        "id": "navigation-guidance",
        "action": "REUSE"
      },
      {
        "id": "trip-simulator",
        "action": "REUSE"
      }
    ],
    "result": "NOT_RUN",
    "assessment": "#architecture-coverage"
  },
  "milestone": "DR-1D/P0",
  "depends_on": [
    "TODO_003",
    "TODO_004",
    "TODO_007",
    "TODO_008"
  ],
  "related_adrs": [
    {
      "id": "ADR-001",
      "relation": "IMPLEMENTS",
      "scope": "Verified source, speed/validated direct counter input, no double odometry."
    },
    {
      "id": "ADR-003",
      "relation": "IMPLEMENTS",
      "scope": "Common pure transaction/poller and platform I/O effect boundary."
    }
  ],
  "validation_gates": [
    {
      "id": "TRANSACTION",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "PARSER",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "SCHEDULER",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "MEASUREMENT_TIME",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "RECOVERY",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "HOST_LIVE",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "ANDROID_LIVE",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "QUALITY",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "LOCAL_FULL",
      "required": true,
      "result": "NOT_RUN"
    }
  ]
}
```

## Description

[H1–H3 accepted design decisions](../../docs/architecture/systems/vehicle-odometry.md#архитектура-общего-obd-ii-адаптера-h1) and [P0 execution](../../docs/architecture/contracts/P0_EXECUTION.md). One shared pure Kotlin/JVM ELM framing, OBD semantic parser and monotonic scheduler/state machine; actual transport effects in Android/host. Integration of one confirmed physical transport after G, Linux/Android LIVE with existing F service, shared measurement contract, D persistence and no new navigation engine. G Python stays research. No BLE/extra transports in P0 unless confirmed required, no map/fusion/new Gradle module, no ECU writes or arbitrary OEM scans. Actual numeric params and source profile after G/I evidence.

## Reuse / Deduplication

HEAD cea668f local concurrent A work; smoke source only, active TODO_001–008 covers design/A–G; no prior H implementation. Existing vehicle-odometry, measurement/coordinator, F runtime and D3 recording boundaries; sanitized historical log and G probe evidence for fixtures. Full H closure requires B/C/F/G; potential independent early Linux software part after B/C/G only by separate scoped authority, no bypass of full H gates. D/E/A transitive via F.

## Acceptance Criteria (proposed)

- AC-01 TRANSACTION: shared state machine, bounded init and per-transaction framing, one outstanding, strict absolute deadline and prompt+write success, one result per attempt; fragmented data, echo, coalescing, invalid/trailing orphan, late and partial writes/errors, timeout ±1 ns and delayed timers, no stale epoch.
- AC-02 PARSER: standard valid speed/0, source aware CAN parser, correct SI, multiple responder positive/pending and ambiguous/conflicting values, NO DATA vs negative/pending/unsupported/framing, no invalid-to-zero, allowlist only, no arbitrary command passthrough. Car Scanner sanitized fixtures and G evidence, not actual vehicle PASS.
- AC-03 SCHEDULER: absolute monotonic slots, skip busy, no backlog/catch-up, priority odometry, no unsupported optional polling, one writer, profile/config changes recorded. Actual rates from G, no highest nominal promise.
- AC-04 MEASUREMENT_TIME: actual host chunk timestamps, distinguish selected payload from prompt/parse/accept, approved versioned estimate after G, no fabricated ECU timestamp; quality age and B S/G/gap rules, canonical accepted input replay exact, no physical accuracy claimed from synthetic. Diagnostic trace, RECORDING summary, RELEASE no raw/journal.
- AC-05 RECOVERY: separate connection/protocol/sample quality, complete semantic NO DATA vs lost sync, bounded retry/backoff/new epoch and verified init; no late callback or old bytes accepted, flapping budget/cancel, stop/permission/disabled adapter, no automatic trip end/start, unknown physical gap stays unknown.
- AC-06 HOST_LIVE: authorized actual Linux transport/ELM supported source and measured rate/RTT, stationary controlled disconnect/reconnect, graceful stop, explicit quality, fixture parity; no claim hardware from Python alone.
- AC-07 ANDROID_LIVE: authorized actual Android FGS and same source with screen-off/notification/permission loss and stop, actual rate/latency/gaps/diagnostic collection as permitted; physical sensor capabilities and voice/foreground noted, real road accuracy I separate. No competing Linux/Android connections.
- AC-08 QUALITY/LOCAL_FULL: agreed A gates, targeted JVM/Android tests plus actual Full, architecture evidence, no lowering quality checks. Document G/H/I evidence boundaries.

## Plan

1. Accept exact card/AC/affected contracts and live profile after G, confirm actual prerequisites and local implementation/verification permissions.
2. Implement shared protocol, state machine/parser/poller/effects + fake transport/regressions. Then confirmed host and Android adapters with existing runtime/core interfaces.
3. Stationary device/vehicle evidence under separate authority; no driving or unsafe on-road manipulation. Persist compact evidence and actual remaining limitations; I reference/holdout and dynamic tests separate.
4. Full and acceptance review; no closure while mandatory hardware gates unverified.

## Architecture Coverage

Draft CHANGE existing vehicle-odometry and Android owner, shared contracts reused. L1/L2/L3 linked, L4 H absent; NOT_RUN, verify bidirectional source/test/evidence references before closure.

## Решение владельца / next action

H1–H3 accepted at design level 2026-12-28; exact code/AC and G profile not yet accepted. DRAFT/OPEN/NOT_RUN, no code, hardware, CI/push authority. Wait G and prerequisites.
