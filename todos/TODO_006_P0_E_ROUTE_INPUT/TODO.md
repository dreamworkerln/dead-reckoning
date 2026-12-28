# P0-E: редактор и импорт маршрутов Яндекс/OSM

## Metadata

```json
{
  "id": "TODO_006",
  "title": "P0-E: редактор и импорт маршрутов Яндекс/OSM",
  "design": "DRAFT",
  "execution": "OPEN",
  "verification": "NOT_RUN",
  "created": "2026-12-28",
  "updated": "2026-12-28",
  "architecture_coverage": {
    "impact": "CHANGE",
    "mechanisms": [
      {
        "id": "route-input",
        "action": "EXTEND"
      },
      {
        "id": "navigation-guidance",
        "action": "REUSE"
      },
      {
        "id": "recorder-replay",
        "action": "AFFECTED"
      },
      {
        "id": "android-runtime",
        "action": "AFFECTED"
      }
    ],
    "result": "NOT_RUN",
    "assessment": "#architecture-coverage"
  },
  "milestone": "DR-1D/P0",
  "depends_on": [
    "TODO_003"
  ],
  "related_adrs": [
    {
      "id": "ADR-005",
      "relation": "IMPLEMENTS",
      "scope": "Единый route format и versioned import/confirmation, no provider dependency in guidance."
    },
    {
      "id": "ADR-003",
      "relation": "AFFECTED_BY",
      "scope": "Pure JVM normalization/validation, external I/O adapters and Android boundary."
    }
  ],
  "validation_gates": [
    {
      "id": "MANUAL_EDITOR",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "IMPORT_FIXTURES",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "IMPORT_FAILURES",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "LOCAL_LIBRARY",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "LIVE_PROVIDER_PROBE",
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

Общий ручной и импортированный draft, два URL-адаптера, подтверждённый immutable route и локальная библиотека.

## Scope

Пакет E [плана P0](../TODO_001_INITIAL_DESIGN/TODO.md#предложенный-план-реализации-p0). Canonical [Route JSON v1](../../docs/architecture/contracts/ROUTE_FORMAT.md), [route-input](../../docs/architecture/systems/route-input.md#l3-route-input), [import rules](../../docs/architecture/contracts/ROUTE_FORMAT.md#правила-допуска-импорта-p0), принятые E1/E2. Зависимость B: переиспользовать валидный route snapshot и validator, не создать вторую модель. E реализует shared JVM domain editor/normalization, bounded provider fetch boundary и local store/interface; Android UI, share Intent, permission/runtime integration — F. Реальные network fetch только после отдельного разрешения и проверки условий сервиса.

- Ручная single distance и многоучастковый draft, UI presentation distance→maneuver нормализуется в action-at-start canonical model. Edit/add/delete/reorder, units m/km, diagnostics, geometry/stale dependent offsets invalidation, explicit confirm immutable snapshot, no runtime auto-mutation. Local explicit route library/import/export JSON v1, no trip history. Immutable route digest/identity для guidance/checkpoint/recorded copies.
- Два поставщика `YANDEX_MAPS` v1 и `OSM_OSRM` v1: verified URL schema, structured state-view / fixed OSRM Route API endpoint, no browser/JS/CAPTCHA bypass, alternatives and active selection, terminal/via/roundabout, unknown/missing/invalid length block. Провайдер не владеет core, offline confirmed snapshot после fetch; source provenance sanitized. No text import, geometry-only OsmAnd/offline map/routing позднее PoC2.
- Network I/O вне pure session, explicit request, deadline 20 с, decoded size 16 МиБ / total segments 10000 / coords 200000 (all alternatives), cancel and generation, old state unchanged on error. Exact whitelist/redirect bounds and source precision unknown tolerance before implementation, no automatic retry/data guessing, respect provider terms/rate limits. Local storage candidate accepted 16 МиБ/route, 128 МиБ/1000 entries, no auto-delete. Do not fetch or assume arbitrary untrusted URL.
- Non-goals: Android UI/actual share integration F, navigation algorithms B, recorder D, real OBD H, own routing engine/2D/map/NDK, background service syncing route, arbitrary short links or unsupported providers. No automatic route switch inside active session; reanchor remains guidance operation.

## Reuse / Deduplication

Локальное дерево поверх HEAD `cea668f3025755a045967dbe5176aa358ac0820f`, 2026-12-28: infrastructure smoke core/host/app, active TODO_001–005 cover design/A/B/C/D, нет отдельного implementation E. Review management not activated, remote not checked. Reuse route-input registered owner and B snapshot/validator, D copies; import providers adapters not new engine. Prior [route import probe](../TODO_001_INITIAL_DESIGN/evidence/ROUTE_IMPORT_PROBE.md) compact evidence supports existing fixtures, not a production test or authorization for new requests. Repeat dedup/Consistency Gate before code.

## Acceptance Criteria (proposed)

[DR-1D D1-I01–03](../../docs/requirements/DR-1D.md) and accepted L3 are normative. Software fixtures and live provider verification separate.

- AC-01 (MANUAL_EDITOR): single distance and multisegment draft, add/edit/delete/reorder, explicit terminal, positive finite lengths/units and validator; 16/168/261 → offsets 16/184/445 and internal DEPART+16/RIGHT+168/LEFT+261/ARRIVE. Round-trip UI row semantics without moving action/distance incorrectly, invalid/UNKNOWN not activatable. Route confirm immutable; edit geometry-affecting fields warns/invalidates spatial associations prior to confirmed logical plan.
- AC-02 (IMPORT_FIXTURES): sanitized reproducible YANDEX_MAPS fixture (structured JSON, explicit active index and per-response uuid, reorder/invalid/missing index) and OSM_OSRM fixture (URL points -> fixed Route API request, legs/steps/order, terminal/via and roundabout/exit). Expected normalized lengths/action/offsets/provenance match manually authored equivalent. Source alternative ambiguity asks choice. Do not treat OSRM recomputed route as exact original route/physical accuracy.
- AC-03 (IMPORT_FIXTURES, IMPORT_FAILURES): missing/nonfinite/negative/neterminal zero lengths, UNKNOWN, unsupported schema/provider/version, unresolved summary differences and rounding policy, geometry-only not valid DR-1D. Diagnostics by position, no silent fallback/drop/scaling, old confirmed snapshot stays unchanged. Exact source precision/rounding threshold per accepted rules, not arbitrary percentage.
- AC-04 (IMPORT_FAILURES): valid/invalid HTTPS URL/host/path/redirect tests, no arbitrary backend/credentials/JS, network unavailable, timeout/429/HTTP/captcha/schema/no route, deadline and decoded response/aggregate size boundaries, cancel/late response/BUSY with generation, bounded decode/parse. No auto retry; explicit diagnostics, no partial activation or stale response replacing current route. Use mock fetch for fixtures; no live network load testing.
- AC-05 (LOCAL_LIBRARY): explicit save/export/import validated route atomically, quotas 16 MiB/route+128 MiB/1000 entries, no auto-delete, old snapshot on failed write, no persistent raw response/hidden route history. Offline saved load/use without network, edits/deletes don't mutate active/checkpoint/trip identity, same route fields/digest. Confirm not auto-start. RELEASE can store explicit plans without creating trip journal.
- AC-06 (LIVE_PROVIDER_PROBE): separately authorized low-volume real import from both providers, document actual supported URL pattern/format/provenance and response/limits, terms/access and blockers. No guarantee source uptime/universal schema; offline fixture success alone not actual import PASS. If service forbids/unavailable, report blocker and propose scope revision, do not bypass.
- AC-07 (QUALITY, LOCAL_FULL): focused Kotlin/JVM unit/integration tests, accepted A quality/coverage/dependency gates and local Full on actual code/revision. Android interaction and physical tests F/I; no claims from smoke/checkers. Update L2–L4 implementation and evidence links, DoD.

## Plan

1. Accept scope/AC and applicable L3; lock exact URL patterns/whitelist, source format and unknown precision policy, error/persistence/API schema, fetch boundary and fixture policy. Prerequisite B CLOSED, explicit authority for code/local tests, network probe separately.
2. Reuse route model/validator, implement draft editor/local library and tested normalization of each provider offline; use synthetic/error fixtures and prior permitted sanitized evidence.
3. Implement bounded cancellable fetch adapter(s) behind same domain interface; verify live provider probes only under owner permission and source constraints. Local confirm/load works offline. Complete focused tests and agreed Full/architecture assessment, evidence; UI integration F.

## Architecture Coverage

Draft CHANGE on route-input, existing guidance snapshot reused, recorder/Android boundary affected. L1/L2/L3 linked above; L4 E absent. NOT_RUN, verify actual sources/tests and bidirectional references before closure. No separate route engine, no new own offline router.

## Решение владельца / next action

2026-12-28 ранее приняты оба URL providers, terminal/alternative/invalid/limits, затем E1 manual editor/library/immutable active route и E2 network workflow/offline/quotas. Конкретная implementation TODO и exact adapter/storage boundaries на согласовании. DRAFT/OPEN/NOT_RUN; B hard dependency. Не разрешение на код или live provider calls.
