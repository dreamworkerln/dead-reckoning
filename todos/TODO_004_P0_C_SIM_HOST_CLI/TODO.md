# P0-C: симулятор поездки и Linux CLI/JSONL RPC

## Metadata

```json
{
  "id": "TODO_004",
  "title": "P0-C: симулятор поездки и Linux CLI/JSONL RPC",
  "design": "ACCEPTED",
  "execution": "CLOSED",
  "verification": "PASS",
  "created": "2026-12-28",
  "updated": "2026-12-30",
  "architecture_coverage": {
    "impact": "CHANGE",
    "mechanisms": [
      {
        "id": "trip-simulator",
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
      }
    ],
    "result": "PASS",
    "assessment": "#architecture-coverage"
  },
  "milestone": "DR-1D/P0",
  "depends_on": [
    "TODO_003"
  ],
  "related_adrs": [
    {
      "id": "ADR-003",
      "relation": "IMPLEMENTS",
      "scope": "Общий Kotlin/JVM generator/session, подменяемое время и Linux CLI, Android reuse позднее."
    },
    {
      "id": "ADR-005",
      "relation": "IMPLEMENTS",
      "scope": "Использовать принятый внутренний route snapshot, не вводить вторую модель маршрута."
    }
  ],
  "validation_gates": [
    {
      "id": "SIM_TRUTH",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/ACCEPTANCE.md"
    },
    {
      "id": "SIM_FAULTS",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/ACCEPTANCE.md"
    },
    {
      "id": "DETERMINISM",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/ACCEPTANCE.md"
    },
    {
      "id": "CLI_RPC",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/ACCEPTANCE.md"
    },
    {
      "id": "RESOURCE_BOUNDS",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/ACCEPTANCE.md"
    },
    {
      "id": "QUALITY",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/ACCEPTANCE.md"
    },
    {
      "id": "LOCAL_FULL",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/ACCEPTANCE.md"
    }
  ]
}
```

## Description

Общий детерминированный виртуальный источник OBD с ground truth, one-shot CLI и локальный JSONL RPC для управления SIM.

## Scope

Пакет C из [плана P0](../TODO_001_INITIAL_DESIGN/TODO.md#предложенный-план-реализации-p0). Reuse архитектуры [trip-simulator](../../docs/architecture/systems/trip-simulator.md#l3-trip-simulator), [P0 execution](../../docs/architecture/contracts/P0_EXECUTION.md), [JSONL RPC v1](../../docs/architecture/contracts/P0_EXECUTION.md#jsonl-rpc-v1-согласовано-2026-12-28) и [measurement contract](../../docs/architecture/contracts/MEASUREMENT_CONTRACT.md). Согласованный scope C1–C4 и предлагаемый [формат сценария C5](../TODO_001_INITIAL_DESIGN/TODO.md#вопрос-c5-окончательный-формат-сценария-v1-proposal) — основание; конкретные AC/limits C5 принять перед реализацией. P0-B является hard dependency, A — transitive; не ждать P0-G.

- Pure Kotlin/JVM generator в `navigation-core`: versioned scenario, piecewise-linear prescribed speed, independent analytical ground truth, virtual clock/event schedule и нормализованный synthetic source. Восемь факторов: polling interval, latency, jitter, quantization, scale error, DROP, disconnect, reconnect. Seeded jitter, explicit times/sequence/generation, streaming generation, bounded pending. Ядро B не получает ground truth; не дублировать одометрию в host-tools.
- `host-tools` реализует one-shot CLI `sim run` и долгоживущий JSONL RPC `api` с общей typed command/event pipeline, local files только, version/capabilities/IDs, atomic validation/selection, lifecycle и cancellation, machine-only stdout в API mode. Поддержка rate=1, multiplier/max, pause/resume/step, stop/shutdown/EOF; не смешивать clock pacing и speed profile. Summary показывает actual/expected status, measured/completeness и truth в сопоставимых временных границах. Отделить SIM completion от TARGET_REACHED/состояния поездки. RELEASE без автоматически сохранённого журнала; явный transient stdout по запросу не recorder.
- Не входят интерактивное управление автомобилем, реальный ELM327/OBD протокол, Linux Bluetooth/LIVE (H), файл поездки или полноценный REPLAY (D), editor/online import (E), Qt GUI или Android UI/lifecycle (F), remote API/network server, IMU/GNSS/2D/map. Android позднее использует generator из общего core, но проверка телефона отдельна. Не менять согласованные code quality rules без authority.

## Reuse / Deduplication

Локальная проверка дерева поверх HEAD `cea668f3025755a045967dbe5176aa358ac0820f`, 2026-12-28: `navigation-core/src` и `host-tools/src` содержат инфраструктурные smoke/Main и тесты, новых механизмов C нет. Активны TODO_001 (design), TODO_002 (build), TODO_003 (core); другой active/archive implementation task C не обнаружен, review management not activated. Reuse уже зарегистрированного trip-simulator и существующих owners A/B, JSONL transport — host-tools boundary согласно P0 execution, не вводить второго engine. Remote не проверялся. Перед реализацией повторить Consistency Gate по фактическому состоянию B и соседней работе.

## Acceptance Criteria

Канонические D1-S01–03/C01–02 из [DR-1D](../../docs/requirements/DR-1D.md) и L3 определяют требования; software C не заменяет hardware/Android gates. Принятые группы критериев:

- AC-01 (SIM_TRUTH): валидируемый versioned JSON scenario, сетка sampling независимо от ключевых точек. Aligned эталонная поездка 220 с, 200 ms, 1101 запланированных samples включая начало/конец, truth=1100 м. В идеальном профиле core measured path совпадает с аналитическим ground truth в пределах 0,001 м; стоянки не меняют путь/не повторяют alerts. Отдельно misaligned corners и конец вне сетки, не выдавать сравнение на разных cutoffs за ошибку измерителя. Route 400/400/300, terminal и overshoot отдельными fixtures. D1-S01/S03.
- AC-02 (SIM_FAULTS): все восемь факторов независимо проверяемы и управляемы; truth неизменен при изменении sampling/latency/jitter/quantization/scale/faults. Проверить deterministic seed, quantum ties, speedScale и timing delivery vs observation, reorder и monotonic accepted sequence. DROP не равен zero/disconnect, silent short dropout vs confirmed gap, disconnect/reconnect, half-open windows, overlapping rules и cancel старых deliveries. Приём/quality согласно B, no fake recovery. D1-S01–03/Q.
- AC-03 (DETERMINISM): один и тот же scenario/route/config/seed/generator version даёт одинаковые нормализованные inputs, accepted sequence и core snapshots/domain event IDs при real-time/ускорении/max и pause/step, если последовательность логических команд одинакова (статистику wall-clock и progress frames не сравнивать). Остановка logical clock не равна остановке машины; отсутствие UI не влияет на результаты; timer events на той же timeline. Независимый test oracle, no real wall-clock sleep in pure unit. D1-S02/C01/C02.
- AC-04 (CLI_RPC): one-shot запуск `sim run` из локальных файлов выводит информативный итог и корректные exit codes; successful execution не равно TARGET_REACHED или complete path; expected faults могут штатно дать UNCERTAIN. `api` выполняет согласованные команды hello/status/load/select/start/pause/resume/step/setRate/reanchor/stop/shutdown, stdout machine-only, stderr отдельно. Invalid/unknown request или file не меняет активный snapshot, LIVE/REPLAY до H/D unsupported; никакого network/ECU доступа. D1-S03/C01.
- AC-05 (CLI_RPC): negative/positive transcript fixtures для UTF-8/JSONL/version, client auto-increment positive Long safe-wire IDs, корреляция request/response, асинхронный eventSeq отдельно от core IDs, retry same payload идемпотентен, conflicting/expired IDs отвергаются, high-water mark не wrap в том же соединении. Status/quality и unknown значения однозначны; доменные события не теряются молча, bounded snapshot coalescing. Timeout клиента не повторяет side effects и не считается автоматической отменой.
- AC-06 (RESOURCE_BOUNDS): все согласуемые limits C4/C5 на границе/выше; файл/line/node/queue/count/pending checks до активации, не preallocate 2 млн samples, bounded batches в max mode, input/output stall и ошибка, EOF/shutdown/stop bounded graceful close, pending timers и deliveries отменены, stale callbacks прежней сессии игнорированы. Не зависнуть при клиенте, переставшем читать stdout; явный сбой, если terminal event невозможно доставить. Тестировать small-limit profiles, не выдавать фиктивное подтверждение доставки.
- AC-07 (QUALITY, LOCAL_FULL): фактические focused host JVM unit/integration tests и общий согласованный local Full для данного scope после B. Подтверждённое coverage/quality/architecture gates согласно A; evidence revision/config/commands; отсутствующие проверки не превращаются в PASS. Android integration software gate в F/I, server/hardware отдельно по полномочиям.

## Plan

1. Принять scope/AC, точную schema C5 (в том числе конкретную PRNG/version и стабильную mapping jitter, fault tie-order, resource limits), допроверить C4 payload enums/error codes и closures. Закрыть prerequisite B, получить поручение на реализацию C.
2. Создать scenario validation, independent truth oracle, streaming generator + fixtures восьми факторов, затем virtual clock scheduling/typed API с mock clock и контрольными traces.
3. Реализовать необходимые host CLI subcommands и JSONL RPC adapter, bounded queues, I/O errors, response correlation/ID cache, shutdown. Проверить one-shot и subprocess fixtures, не писать persistent trip logs по умолчанию.
4. Выполнить software gates, обновить L2 ссылки на реальные L4 source/tests и проверить архитектуру/DoD. Не утверждать Android/hardware acceptance.

## Architecture Coverage

CHANGE · PASS. В [SYSTEM_MAP](../../docs/architecture/SYSTEM_MAP.md) trip-simulator отмечен Partial. В L2/L3 есть ссылки на Simulation, Timeline, CLI, RPC, тесты и [проверки](evidence/LOCAL.md). Источник строит наблюдения и управляет временем. Ядро B через Snapshot.process сохраняет правила измерений, одометрии и guidance. Вход route проверяется SessionEngine при выборе. Эталон используется только для сравнения. Проверены ссылки от критериев к реализации и обратно от тестов к контракту C5.

## Решение владельца

2026-12-30 владелец принял C5 и AC-01–07 с [уточнениями](evidence/C5_REVIEW.md) через ChatGPT («принимаем»), затем прямо поручил реализацию. TODO_003 CLOSED, dev f2552f0. Предыдущий проект — [обсуждение C5](../TODO_001_INITIAL_DESIGN/TODO.md#вопрос-c5-окончательный-формат-сценария-v1-proposal).

## Consistency Gate

Сверены L1, L2/L3 trip-simulator, P0_EXECUTION, границы P0-B и offline host-tools. Используем единственный SessionEngine и нормализованные Observation.Speed, не добавляем второй навигатор. Сценарий не зависит от route. G/H и D вне scope. Контракт v1 фиксируется до кода.

## Result

AC-01–07 выполнены в согласованном объёме. Реализованы генератор SIM, аналитический эталон, виртуальная шкала, Linux CLI и JSONL API. [Первый прогон](evidence/LOCAL.md), [исправления и повторный Full](evidence/REVIEW_006_FIX.md), [точная ревизия, проверки и приёмка](evidence/ACCEPTANCE.md).

## Приёмка владельца

2026-12-30 · Владелец принял P0-C на `e07c4f9d8cc3fa77935e5743bcbf19aa3f3598b4`, разрешил закрыть TODO_004 и перейти к P0-D. [REVIEW_006](../../reviews/REVIEW_006_P0_C_SIM_CLI/REVIEW.md) RED сохранён. [REVIEW_007](../../reviews/REVIEW_007_P0_C_RE_REVIEW/REVIEW.md) GREEN подтвердил исправление F001–F003. Следующий этап — согласование контрактов TODO_005.
