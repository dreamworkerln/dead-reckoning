# P0-I: интеграционные испытания и приёмка DR-1D

## Metadata

```json
{
  "id": "TODO_010",
  "title": "P0-I: интеграционные испытания и приёмка DR-1D",
  "design": "DRAFT",
  "execution": "OPEN",
  "verification": "NOT_RUN",
  "created": "2026-12-28",
  "updated": "2026-12-28",
  "architecture_coverage": {
    "impact": "NONE",
    "mechanisms": [
      {
        "id": "vehicle-odometry",
        "action": "REUSE"
      },
      {
        "id": "measurement-coordination",
        "action": "REUSE"
      },
      {
        "id": "navigation-guidance",
        "action": "REUSE"
      },
      {
        "id": "recorder-replay",
        "action": "REUSE"
      },
      {
        "id": "trip-simulator",
        "action": "REUSE"
      },
      {
        "id": "route-input",
        "action": "REUSE"
      },
      {
        "id": "android-runtime",
        "action": "REUSE"
      }
    ],
    "result": "NOT_RUN",
    "assessment": "#architecture-coverage"
  },
  "milestone": "DR-1D/P0",
  "depends_on": [
    "TODO_002",
    "TODO_003",
    "TODO_004",
    "TODO_005",
    "TODO_006",
    "TODO_007",
    "TODO_008",
    "TODO_009"
  ],
  "related_adrs": [
    {
      "id": "ADR-001",
      "relation": "AFFECTED_BY",
      "scope": "Actual odometry source, calibration and reference evidence."
    },
    {
      "id": "ADR-003",
      "relation": "AFFECTED_BY",
      "scope": "Common core, SIM/replay and platform test equivalence."
    },
    {
      "id": "ADR-005",
      "relation": "AFFECTED_BY",
      "scope": "Confirmed normalized route and provider/offline local evidence."
    }
  ],
  "validation_gates": [
    {
      "id": "SOFTWARE_FULL",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "LINUX_SIM_REPLAY",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "ANDROID_SIM_UI",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "RECOVERY_PROFILES",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "IMPORT_OFFLINE_USE",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "HARDWARE_STATIONARY",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "ROAD_ODOMETRY",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "ROAD_GUIDANCE",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "VOICE_DELIVERY",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "REPRODUCIBLE_EVIDENCE",
      "required": true,
      "result": "NOT_RUN"
    }
  ]
}
```

## Description

[I1 matrix](../../docs/requirements/DR-1D.md#матрица-интеграционной-приёмки-i1) and [I2 method/criteria](../../docs/requirements/DR-1D.md#дорожные-испытания-и-критерии-точности-i2) accepted as design decisions, [I3 accepted closure gate](../../docs/requirements/DR-1D.md#итоговая-матрица-доказательств-и-gate-завершения-p0-i3). Independent software and hardware acceptance for DR-1D first PoC, no map, 2D/fusion, offline router or automatic off-route detection. No new architecture or product code, fixes by responsible separately authorized task. All A–H closure/evidence required, no automatic release.

## Reuse / Deduplication

Current HEAD cea668f with local concurrent A work; smoke only in inspected app/core/host. Active TODO_001–009: initial design and A–H, no separate I. Reuse verified evidence at exact applicable revision and agreed test harness; I is integrative, not a second implementation/CI plan. No external/hardware action, REVIEW not activated. Recheck before testing.

## Acceptance Criteria (proposed)

- AC-01 SOFTWARE_FULL: A–H CLOSED with applicable verification/evidence and accepted architecture coverage. Canonical full plan/quality checks at exact revision/build, local and server gate evidence consistent where authorized per A; no quality_pending or suppressed mandatory failures. Focused software proofs per D1-*; not hardware PASS.
- AC-02 LINUX_SIM_REPLAY: all agreed C factors, independent ground truth, analytic integration and source/gap/reanchor/alert ledger; JSONL CLI and deterministic EXACT/COMPARE, same accepted stream/config/outputs across rate, fake transport error/cancel tests. Reuse applicable prior evidence, no claims beyond actual.
- AC-03 ANDROID_SIM_UI: same core/scenario with correct outputs, mapless dashboard/two distances/«Я тут», UI lifecycle and SIM pause, mode/profile distinctions and accessible offline voice degradation. Emulator+actual designated Android device checks per accepted F, not LIVE proof.
- AC-04 RECOVERY_PROFILES: each profile verified; RELEASE default, active checkpoint 10 s+critical no trip journal, RECORDING summary, DIAGNOSTIC full available streams/quotas/pressure and deterministic replay. Explicit stop vs system kill and manual restore, no duplicate instructions/invented distance; storage/privacy/export evidence.
- AC-05 IMPORT_OFFLINE_USE: actual supported Yandex/OSM import evidence (E authorization), normalized same route/editor/alternatives/errors, saved route offline without internet on actual app/host as appropriate, no new URL import promise offline.
- AC-06 HARDWARE_STATIONARY: separately authorized actual G/H Linux and Android single confirmed transport/source, read-only valid measurements cadence/RTT/errors/reconnect/stop, permission/FGS screen-off and device DIAGNOSTIC availability under accepted F/H; no road manipulations. Record real hardware/SDK, no substitute fake/Car Scanner history.
- AC-07 ROAD_ODOMETRY: frozen version/profiles/k from independent 10–15 km calibration, pre-registered ≥3 holdout runs across ≥2 known routes 5–20 km candidate, per-run signed/raw/calibrated distance error and uncertainties guard band vs T=max(50m,1% reference length); true observation coverage, no discarding failure due device, no adjusting holdout. Exact safe route/reference/run plan and tolerance confirmation before action, INCONCLUSIVE if insufficient.
- AC-08 ROAD_GUIDANCE: ≥3 eligible events per threshold candidate across holdout, logical and actual voice remaining-distance error per I2 (2km ±200m,1km ±100m,500m ±100m), independent reference uncertainty guard band and route bias/timing decomposition; expected suppression on gap, no false duplicate/obsolete command under applicable semantics. No deliberate wrong turns or driver interaction. No P0 true map location guarantee.
- AC-09 VOICE_DELIVERY: offline voice eligible logical processing ≤1s candidate, voice callback ≤2s from intent and accepted input ≤3s observed delivery candidate, independent audible evidence vs callbacks, denied/unavailable degraded status, actual audible distance gate AC-08, no app mic. Candidate thresholds pre-registered, report unobservable/inconclusive not PASS.
- AC-10 REPRODUCIBLE_EVIDENCE: exact revision/build/config/recipe/actual command+run, result/units/N/coverage/uncertainty/status/evidence locators and limitations per policy, bidirectional L1–L4 assessment, plaintext operating guide and limitations. Owner explicit acceptance of exact tested scope/revision separate closure, no automatic publication.

## Plan

1. Accept exact I card/AC, verify closure/evidence A–H applicable. Resolve open concrete designs and hardware profiles from G/H. Establish authorized software and device/road plans and reference uncertainty with owner; no action before permissions.
2. Run/reuse exact software/Android SIM/profile/import proofs; Full gate. Any failed mandatory scope stays failed until separately triaged/fixed/retested.
3. Authorized stationary device/vehicle evidence then safe independent calibration/holdout. Owner/passenger handles operation parked or preconfigured; no vehicle-induced unsafe tests. Preserve private raw data outside Git with compact sanitized evidence.
4. Evaluate independent I2 gates without post-hoc relaxation, prepare assessment/evidence and known limitations. Obtain explicit owner closure after mandatory gates; separate permission for publication/release. Second PoC offline maps/routing only new scoped task.

## Architecture Coverage

Proposed NONE for integration/verification; reuse registered owners and contracts, no production changes; NOT_RUN. Verify actual L1–L4 and evidence before acceptance. Findings requiring design/source changes go to appropriate separately approved task.

## Решение владельца / next action

I1/I2/I3 accepted as design decisions; concrete implementation/verification card remains proposed. DRAFT/OPEN/NOT_RUN; all A–H hard dependencies. No execution or publication authority. Exact physical recipe/threshold/reference capability needs confirmation before testing.
