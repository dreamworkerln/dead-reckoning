# P0-F: Android UI, SIM и runtime

## Metadata

```json
{
  "id": "TODO_007",
  "title": "P0-F: Android UI, SIM и runtime",
  "design": "DRAFT",
  "execution": "OPEN",
  "verification": "NOT_RUN",
  "created": "2026-12-28",
  "updated": "2026-12-28",
  "architecture_coverage": {
    "impact": "CHANGE",
    "mechanisms": [
      {
        "id": "android-runtime",
        "action": "EXTEND"
      },
      {
        "id": "navigation-guidance",
        "action": "REUSE"
      },
      {
        "id": "vehicle-odometry",
        "action": "REUSE"
      },
      {
        "id": "trip-simulator",
        "action": "REUSE"
      },
      {
        "id": "recorder-replay",
        "action": "REUSE"
      },
      {
        "id": "route-input",
        "action": "REUSE"
      },
      {
        "id": "measurement-coordination",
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
    "TODO_005",
    "TODO_006"
  ],
  "related_adrs": [
    {
      "id": "ADR-003",
      "relation": "IMPLEMENTS",
      "scope": "Android shell, shared JVM engine and source mode isolation, recorder/replay and I/O delivery."
    },
    {
      "id": "ADR-005",
      "relation": "AFFECTED_BY",
      "scope": "Shared normalized route, editor/import/library and explicit waypoint identity."
    }
  ],
  "validation_gates": [
    {
      "id": "NAVIGATION_UI",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "ROUTE_CALIBRATION_UI",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "SESSION_LIFECYCLE",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "PROFILE_RECOVERY",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "VOICE_DELIVERY",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "DIAGNOSTIC_ADAPTERS",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "ANDROID_TESTS",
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

Android application first PoC, no map. [F1–F3 Android runtime](../../docs/architecture/systems/android-runtime.md#l3-android-runtime), [P0 execution](../../docs/architecture/contracts/P0_EXECUTION.md), [DR-1D](../../docs/requirements/DR-1D.md). Reuse B core, C scenario, D recording/checkpoint/replay and E route editor/import/local library. A transitive dependency; early UI work only after separate agreed scope, no bypass of full F prerequisites.

- UI dashboard plus schematic of all maneuvers with two distances, selectable passed/upcoming waypoint and explicit «Я тут», current speed/quality/source and separate measured path/progress. Restore prompt before new session. Secondary route library/editor/import, profile/mode, calibration, history/settings.
- One session owner above shared engine, lifecycle/permission/notification/stop/checkpoint boundaries; LIVE service for actual connected device integrated after H, SIM/REPLAY foreground only, no fake FGS types or physical sensor substitution. Android SDK baseline from BUILD.
- Local offline TTS/focus, relevance/priority/expiry, trace separate from domain ledger. Diagnostic native sensor adapters with profile gating, actual capabilities, monotonic timestamp, bounded recorder integration; no influence on P0 odometry. Physical probes separate permission and H/I evidence.
- No maps, online routing beyond E, GNSS/IMU correction, NDK, real transport implementation, extra nav engine, or live vehicle operation in F. No arbitrary Android permissions or network voice.

## Reuse / Deduplication

HEAD cea668f3025755a045967dbe5176aa358ac0820f with local concurrent A work, 2026-12-28. Existing app MainActivity/manifest smoke, no F implementation; active TODO_001–006 cover design/A–E, no duplicate F. Reuse existing L1 owner android-runtime and core/recorder/source contracts; no new cross-cutting mechanism. Review management not activated, no remote access. Repeat gate before code.

## Acceptance Criteria (proposed)

- AC-01 NAVIGATION_UI: shared snapshot on ready/active/uncertain/reanchor/reached/end; 350/1150/3450/4000 m example, secondary previous segment 800/2300/550 m, changes follow core progress, passed points selectable, tap no mutation, confirmed reanchor leaves physical measured path unchanged, no actual-turn/off-route guarantee. Uncertain blocks misleading directions, no automatic trip end. Mode vs runtime profile distinct.
- AC-02 ROUTE_CALIBRATION_UI: use E editor/saved routes/import UI incl. share intents and cancellation; immutable confirmed plan, no auto-start/switch. Calibration separate measured raw segment vs reference, proposed k_v, reject incomplete/invalid, confirmation changes future intervals only; use B API and D storage rules. No provider live probe added by F.
- AC-03 SESSION_LIFECYCLE: one session, no duplicate engine on Activity recreation, SIM/REPLAY pause on foreground loss and resume without catch-up; explicit stop idempotent and resources cancelled. Fake transport lifecycle and effect of permission denial/revoke. LIVE type/notification/permission boundaries tested with doubles; actual service/ELM after H.
- AC-04 PROFILE_RECOVERY: all profiles default RELEASE, 10 s checkpoint plus critical transitions and D1 restore/decline/stop; process recreation/kill test, no auto restart, no unknown interval integration, ledger no duplicate, RELEASE no journal/raw trace. D3 quota/pressure failure visible while navigation continues.
- AC-05 VOICE_DELIVERY: local offline TTS capability check/fallback, focus denial, bounded one active plus one pending, multiple crossing coalesce only runtime delivery, stale/quality-loss/reanchor/stop/late callback cancellation and no historical alert replay. DIAGNOSTIC trace actual lifecycle separate from deterministic core; no TTS for accelerated SIM, default replay silent. Notification throttle and error/degradation. Timing candidates to be accepted.
- AC-06 DIAGNOSTIC_ADAPTERS: native sensors only LIVE+DIAGNOSTIC, no physical data in SIM/REPLAY core, unavailable/deny/gap explicit, timestamp/copy/native axes/units/provenance, rate/loss metrics, bounded recorder, cleanup; no magnetic compass or irrelevant data. Synthetic adapter tests and real stationary sensor/offline voice capability probe separately authorized, do not claim LIVE vehicle performance.
- AC-07 ANDROID_TESTS: instrumented/emulator scenarios for UI, permission, recovery and lifecycle; at least Android 16 test platform per BUILD, compatibility scope/lower SDK checks agreed before action; actual Android device evidence for permitted non-vehicle scenarios. Actual LIVE screen-off/reconnect/Task Manager/battery and real sampling under driving conditions remain H/I hardware gates, not silently PASS by F.
- AC-08 QUALITY/LOCAL_FULL: focused JVM/Android checks, agreed A quality and local Full on actual code/revision, architecture coverage and evidence, no checker-only acceptance.

## Plan

1. Accept scope/AC and applicable L3, exact UI toolkit/deps, adapter API, TTS parameters and device verification authority. Prerequisites B–E CLOSED, A transitive. No source changes before authorization.
2. Build dashboard and secondary flows on existing core, E and D. Integrate SIM/REPLAY and session lifecycle, test restore/profile rules.
3. Implement bounded TTS/notification and permission-aware diagnostic adapters, test with doubles and authorized stationary Android device probes. Do not select fake foreground types for SIM.
4. Complete agreed software gates/evidence and handoff LIVE hardware integration H/I; record unresolved hardware questions without masking them.

## Architecture Coverage

CHANGE android-runtime; reused domain owners above, L1/L2/L3 linked, L4 F absent. NOT_RUN, verify bidirectional references and actual sources/test evidence before closure.

## Решение владельца / next action

2026-12-28 F1–F3 accepted as design decisions, exact implementation card/AC/parameters still DRAFT. No code, Gradle, device, CI or network permission derived from this card.
