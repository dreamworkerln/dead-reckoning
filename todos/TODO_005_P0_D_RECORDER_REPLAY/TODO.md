# P0-D: checkpoint, журнал поездок и детерминированный Replay

## Metadata

```json
{
  "id": "TODO_005",
  "title": "P0-D: checkpoint, журнал поездок и детерминированный Replay",
  "design": "DRAFT",
  "execution": "IN_PROGRESS",
  "verification": "NOT_RUN",
  "created": "2026-12-28",
  "updated": "2026-12-30",
  "architecture_coverage": {
    "impact": "CHANGE",
    "mechanisms": [
      {
        "id": "recorder-replay",
        "action": "EXTEND"
      },
      {
        "id": "measurement-coordination",
        "action": "REUSE"
      },
      {
        "id": "vehicle-odometry",
        "action": "REUSE"
      },
      {
        "id": "navigation-guidance",
        "action": "REUSE"
      },
      {
        "id": "route-input",
        "action": "REUSE"
      },
      {
        "id": "trip-simulator",
        "action": "REUSE"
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
    "TODO_003",
    "TODO_004"
  ],
  "related_adrs": [
    {
      "id": "ADR-003",
      "relation": "IMPLEMENTS",
      "scope": "Общие профили записи, checkpoint/restore, deterministic core Replay и host CLI/RPC."
    },
    {
      "id": "ADR-005",
      "relation": "IMPLEMENTS",
      "scope": "Неизменяемый локальный route snapshot и provenance в recordings/checkpoint."
    }
  ],
  "validation_gates": [
    {
      "id": "CHECKPOINT",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "PROFILES_SUMMARY",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "DIAGNOSTIC_STREAMS",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "REPLAY",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "STORAGE_FAILURES",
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

Общие механизмы восстановления, профили записи, потоковое сжатое хранение и воспроизведение вычислительного ядра.

## Scope

Пакет D из [плана P0](../TODO_001_INITIAL_DESIGN/TODO.md#предложенный-план-реализации-p0). Согласованные D1–D5: [recorder-replay L3](../../docs/architecture/systems/recorder-replay.md#l3-recorder-replay) — источник норм, [P0 execution](../../docs/architecture/contracts/P0_EXECUTION.md), [measurement contract](../../docs/architecture/contracts/MEASUREMENT_CONTRACT.md), [guidance](../../docs/architecture/systems/navigation-guidance.md#l3-navigation-guidance), [Route JSON v1](../../docs/architecture/contracts/ROUTE_FORMAT.md). D реализует общую Kotlin/JVM логику, storage boundary и host CLI/RPC; реальные Android callbacks/датчики, device storage/permissions, экран/голос и hardware gates — F/H/I.

- Единственный актуальный checkpoint во всех профилях, immutable route и state atomic commit, период 10 с при изменении, critical transitions, bounded latest-state writer, terminal marker/cleanup, restore с тем же tripId и явной новой epoch/uncertainty. Не сохранять телеметрию в checkpoint; допускаются только минимальные поля для recovery, и summary accumulators в recording profiles. No automatic backup/export. Не делать обычный журнал в RELEASE.
- Три runtime профиля, RELEASE default. RELEASE_RECORDING — D2 aggregate summary + route snapshot, без raw/time series; DIAGNOSTIC — тот же summary и D3 потоки, complete/capabilities/replay eligibility, no arbitrary device logging. Профиль выбирается до поездки. Реальные sources не симулировать как доступные без evidence.
- GZIP chunked JSONL, atomic finalized chunks, sequence/epoch/correlation/manifest/digests, streaming bounded recorder/reader, failure/backpressure, квоты D5 и локальные export/delete interfaces. Для DIAGNOSTIC no auto-delete, на лимите запись прекращается, навигация продолжается. RELEASE_RECORDING rotation только старых завершённых записей этого профиля. Active checkpoint и диагностический архив не кандидаты ротации.
- EXACT_CORE и COMPARE_CORE: повтор фактических normalized input events включая timers/restore, immutable source, actual/reference compare, first divergence, explicit incomplete/unsupported; host `replay run` и JSONL RPC `replay.*` reuse C. No real ECU, TTS, external sensors/network or automatic LIVE trip history. RAW_REPROCESS после H. Не делать второй engine или полноценный time-series DB, cloud sync, Qt GUI, Android UI, offline map, 2D/fusion.

## Reuse / Deduplication

2026-12-30 · База dev `99a8040cf4ff15912d6d61911ba5ff09c2f55740`. TODO_003 и TODO_004 CLOSED. В [SessionEngine](../../navigation-core/src/main/kotlin/org/deadreckoning/core/SessionEngine.kt) используются Snapshot, Input, Response, accept и restore. [Simulation](../../navigation-core/src/main/kotlin/org/deadreckoning/simulation/Simulation.kt) — источник синтетических входов и ожидаемых результатов. [Channel](../../host-tools/src/main/kotlin/org/deadreckoning/host/Channel.kt) и [Protocol](../../host-tools/src/main/kotlin/org/deadreckoning/host/Protocol.kt) задают рамки транспорта. Согласовать общие JSON-примитивы для JVM и host-tools с сохранением границ модулей. Для state нужны отдельные ограничения и строгие проверки. Постоянное хранилище и reader Replay на принятой базе отсутствуют.

## Acceptance Criteria (proposed)

Применимы [DR-1D](../../docs/requirements/DR-1D.md) D1-R01–03/A03/C01–02. Software tests D не подменяют Android/device/OBD gate.

- AC-01 (CHECKPOINT): во всех трёх профилях start, periodic 10 с при изменении, critical transitions, coalescing, route write once, bounded latest state и no per-sample disk write. Fake clock/store test, stationary no redundant writes при неизменном state; disk writer не блокирует core. Только recovery state, RELEASE не создаёт journal/telemetry. При failed commit явный status/age, прежний валидный checkpoint не уничтожается.
- AC-02 (CHECKPOINT): fault injection до/после temp/atomic replace, route hash mismatch, malformed/unknown schema, terminal marker/cleanup race, stale writer generation и повтор restore/discard. Restart с тем же tripId и новой epoch, физический пробег неполный при неизвестном интервале, guidance UNCERTAIN до корректной привязки; подтверждение continuity только synthetic direct profile. Ledger/cycle сохранён, исторические TTS не воспроизводятся, deliberate stop не возвращает завершённую поездку; на device отдельно F/I.
- AC-03 (PROFILES_SUMMARY): RELEASE без завершённых записей, RELEASE_RECORDING aggregate D2, DIAGNOSTIC тот же summary при одинаковых inputs; проверять время движения/стоянок/unknown, средние и max observed speed, физический путь vs route progress, gap/reanchor/calibration, finalize interrupted и повтор idempotent by tripId без duplicate journal. No invalid zero, no raw time series in release recording. Explicit delete/export locally, synthetic marked separately.
- AC-04 (DIAGNOSTIC_STREAMS): typed recorder принимает synthetic raw/normalized/output/IMU/GNSS/barometer/runtime fixtures согласно D3, каждый stream version/sequence/epoch/correlation, flags supported/unavailable, counters expected/written/lost. Канонические core inputs включают timers/commands/reject decisions at core boundary; upstream rejects отдельно. Outputs reference and initial state/config/route identity present. Нет влияния recording profile на accepted navigation algorithm, no unauthorized sensors/real hardware in D.
- AC-05 (STORAGE_FAILURES): independent gzip chunk rotation at 8 MiB uncompressed or 60 s or end, streaming no full uncompressed flash copy, manifest/index/digest/CRC, atomic finalized chunks. Validate truncated/corrupt, record count/order/hash, orphan `.part`/rename-index race, bounded decode/prefix analysis. Missing input prevents claiming whole EXACT, missing raw or outputs distinguishes eligibility/comparison. Bounded queue/slow writer/ENOSPC => explicit incomplete and continue nav.
- AC-06 (STORAGE_FAILURES): quota boundaries 256 MiB/1000 for RELEASE_RECORDING, 2 GiB diagnostic cumulative, 512 MiB free reserve, warning 80%, diagnostic stop on limit with explicit reason. Use small artificial limits to test paths without filling disk; include temp/queued budget, protect active/diag from rotation, export doesn't delete original, local explicit deletion only. Quota handling cannot guarantee free space against external writes; verify checkpoint/terminal failure visible. No upload.
- AC-07 (REPLAY): synthetic record→reload EXACT_CORE with same config/initial state/inputs and captured reference, replay 1×/max/step/pause produces equivalent semantic sequence/results/IDs under explicit numeric policy. Include gap, timers, rejected inputs and recorded restore epoch/checkpoint. No wall-clock dependent core/real I/O; no duplicate timers. Validate source immutability, mismatch version/config, partial prefix, missing mandatory inputs/reference, raw optional loss. Result match/mismatch/inconclusive, first differing seq/field/expected/actual. D1-R02/C01.
- AC-08 (REPLAY): COMPARE_CORE with deliberately changed k/config produces explicit diff without claiming EXACT; output/report separate from source. `replay` CLI/RPC shares C session/pacing/shutdown/state semantics; explicit unsupported raw reprocess/live mode, no history/ECU side effects. Preserve input and original reference digests; not use reference outputs as computed input.
- AC-09 (QUALITY, LOCAL_FULL): focused JVM/host integration tests and agreed Full including storage fault fixtures, CI quality gates and architecture coverage, real evidence/config/revision. Runtime size/write amplification/CPU/battery and actual Android permissions/process death/stream sources measure in F/I; no device PASS from synthetic test. Required checks unavailable => explicit blocker, not skip disguised as PASS.

## Plan

1. Accept scope/AC and detailed versioned state/manifest/input/output/index/summary schemas, numerical comparator policy, bounded writer/flush/queue limits and export/import semantics compatible with C RPC. Dependencies B, C CLOSED and explicit owner authorization.
2. Implement core snapshot serialization and checkpoint state/store + fake fault tests, summary/profile and terminal marker policy, then stream writer/chunk/quota/failure handling, no duplicate engine.
3. Implement immutable read/validate and EXACT/COMPARE runner + host CLI/RPC, deterministic fixtures from SIM; run focused tests and agreed local Full.
4. Update L2–L4 code/test/evidence links and architecture assessment, report blockers and actual software gates; defer physical collection/lifecycle checks to F/H/I.

## Architecture Coverage

Draft CHANGE for recorder-replay, reuse of registered B/C owners, Android runtime affected interface only. L1/L2/L3 linked in Scope; production D absent, no verification or implementation claim. Before implementation accept relevant scope and before closure check bidirectional L1–L4 with actual revision/evidence. Result NOT_RUN.

## Решение владельца от 2026-12-28

2026-12-28 владелец принял D1 checkpoint 10 с, D2 основные метрики, D3 диагностику, D4 EXACT/COMPARE, D5 GZIP и квоты. Первоначальный статус DRAFT / OPEN / NOT_RUN.


## Переход к P0-D

2026-12-30 · Владелец принял P0-C и разрешил переход к P0-D. Зависимости [B](../TODO_003_P0_B_NAVIGATION_CORE/TODO.md) и [C](../TODO_004_P0_C_SIM_HOST_CLI/TODO.md) выполнены. Начато проектирование. [D6 · проект контракта v1](evidence/D6_PROPOSAL.md) связывает AC-01–09 с действующим ядром и протоколом. D1–D5 действуют. На рассмотрение вынесены scope, AC-01–09, формат v1, числовая политика и лимиты. Дальнейшая реализация начинается с AC-01/02 после принятия карточки и технических параметров.
