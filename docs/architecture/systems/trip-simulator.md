# Симулятор поездки / synthetic trip / virtual car

## L2 trip-simulator

- Design: Accepted
- Implementation: Partial
- Verification: Partial
- Scope: согласованный DR-1D/P0 для Linux/JVM и Android; 2D, карта, IMU/GNSS позднее.

### Purpose and capabilities

Генерировать виртуальные измерения и независимую истинную траекторию для отладки навигации, предупреждений и отказов, без реального автомобиля. Остановки и длительная стоянка обязательны.

### Owner and boundaries

Simulator owner владеет синтетическим сценарием, его логическим временем и ground truth, формирует входные события. Не изменяет внутренний navigation state, не подменяет реальные аппаратные проверки. Replay воспроизводит ранее записанное, simulator создаёт новые детерминированные данные. Android UI предоставляет управление сценариями, не вторую модель физики.

### Interfaces

Profile of movement, speed/acceleration/stop/parking, optional route, fault schedule, seed/time control → timestamped observations, independent reference state, status. Подача в [measurement-coordination](measurement-coordination.md#l2-measurement-coordination), запись через [recorder-replay](recorder-replay.md#l2-recorder-replay). Реализация должна быть доступна при host JVM и Android test mode.

### Reuse / extension points

Один генератор и одна общая модель измерений, не платформенно разные симуляторы. Позднее расширить сценарии координатами, геометрией маршрута/карты, yaw, синтетическими IMU/GNSS, bias/шумом и ошибками привязки. Не включать в P0 полноценную динамику авто или граф OSM.

### Architecture references

Требования DR-14, DR-12 — [REQUIREMENTS](../../REQUIREMENTS.md), критерии D1-S01–03 — [DR-1D](../../requirements/DR-1D.md). Общие инварианты [Measurement contract](../contracts/MEASUREMENT_CONTRACT.md).

| Role | Reference |
| --- | --- |
| Specification | [L3 trip-simulator](#l3-trip-simulator) |
| Specification | [P0 execution model](../contracts/P0_EXECUTION.md) |
| Source | [Simulation](../../../navigation-core/src/main/kotlin/org/deadreckoning/simulation/Simulation.kt) |
| Source | [Timeline](../../../navigation-core/src/main/kotlin/org/deadreckoning/simulation/Timeline.kt) |
| Source | [CLI](../../../host-tools/src/main/kotlin/org/deadreckoning/host/Main.kt) |
| Source | [RPC](../../../host-tools/src/main/kotlin/org/deadreckoning/host/Protocol.kt) |
| Tests | [SimulationTest](../../../navigation-core/src/test/kotlin/org/deadreckoning/simulation/SimulationTest.kt) |
| Tests | [FaultTest](../../../navigation-core/src/test/kotlin/org/deadreckoning/simulation/FaultTest.kt) |
| Tests | [ApiTest](../../../host-tools/src/test/kotlin/org/deadreckoning/host/ApiTest.kt) |
| Tests | [ChannelTest](../../../host-tools/src/test/kotlin/org/deadreckoning/host/ChannelTest.kt) |
| Evidence | [P0-C](../../../todos/TODO_004_P0_C_SIM_HOST_CLI/evidence/ACCEPTANCE.md) |
| ADR | [ADR-003](../../adr/ADR-003-portable-core-replay.md) |

### Implementation scope

JVM P0-C. Профиль и генератор работают в navigation-core, один владелец host-tools передаёт команды SessionEngine. Примеры запуска и входные файлы доступны в [host-tools](../../../host-tools/README.md). Android SIM и проверка на автомобиле остаются отдельными этапами.

## L3 trip-simulator

Scope P0 согласован владельцем 2026-12-27; C5 принят 2026-12-30 для P0-C.

### Сценарий 1D

Виртуальный автомобиль движется по заданному профилю скорости и, при наличии маршрута, вдоль его суммарной длины. Профиль позволяет ускорение, торможение, стационарные интервалы (остановка, длительная стоянка), продолжение движения; при валидном stationary speed=0 эталонная дистанция не изменяется. Отдельно можно симулировать отключение или потерю исходных данных; отсутствие измерения не означает нулевую скорость. Управление логическим временем (ускорение, пауза simulation) не меняет физический смысл сценария. Ground truth и выдаваемые зашумлённые/квантованные observations разделены; ground truth не подаётся в алгоритм как обычный OBD. Сценарий, seed при наличии, параметры и версия записываются; алгоритм навигации должен получать один и тот же контракт измерений, что при live и replay. Модель задержки, разрывов, частоты и квантизации OBD — параметры сценария, не обещание характеристик реального адаптера.

### Безопасность и платформы

Linux/JVM — headless simulation/тест в отдельном `host-tools`; Android (устройство или эмулятор Android Studio) — явно обозначенный SIM режим с тем же generator и UI/guidance pipeline, та же реализация navigation-core. Начальная схема — локальный генератор внутри каждой оболочки, один сценарий входных событий, без зависимости Android от запущенного Linux процесса. Согласован Linux host-tools LIVE/SIM/REPLAY через CLI и локальный JSONL API; будущий внешний поток датчиков Linux → Android не требуется для P0. Qt GUI — возможный отдельный клиент, вне P0. См. [P0 execution model](../contracts/P0_EXECUTION.md#самостоятельная-linux-оболочка-согласовано). SIM не подключается к реальному ECU, не смешивается с live или replay; переход в другой режим завершает/переинициализирует сессию. Симулятор не подтверждает физический поворот автомобиля или точность реального OBD. Любой итог маркируется SYNTHETIC, не hardware evidence. Граница Android UI и чистого ядра соблюдается; конкретные форматы сценариев и API TBD.

### Формат сценария P0 (проект вопроса №9)

См. [сценарий v1](#сценарий-sim-v1-принято-2026-12-30). Не путать виртуальную скорость машины со скоростью выполнения сценария. Ground truth — аналитический интеграл заданного профиля, независимо от дискретных/задержанных/пропущенных observations; не передавать эталон ядру. При одинаковых scenario/seed/generator version/config получается одинаковый поток, изменение wall-clock playback multiplier не меняет исходные отметки времени. Неверные версии, отрицательные скорости для P0, неупорядоченные ключевые точки, невозможные интервалы/параметры отклонять до старта. Физические параметры реального автомобиля не выдумывать. Сценарий/результат маркировать SYNTHETIC; replay импортирует записанные inputs, не генерирует их повторно. [API](../contracts/P0_EXECUTION.md#jsonl-api-p0-проект-вопроса-9).

### Граница P0-C (решение владельца 2026-12-28)

P0-C реализует воспроизводимый сценарный режим; интерактивное изменение скорости виртуального автомобиля на ходу оставлено на следующий этап. Управление исполнением сценария (пауза/продолжение, изменение wall-clock темпа, пошаговое продвижение) не является интерактивным управлением автомобилем и остаётся предметом проектирования P0-C. Параметры формата, faults и pacing согласуются отдельно; не создавать отдельную модель движения для будущего интерактивного режима.

### Виртуальный OBD и модель отказов P0-C (scope согласован 2026-12-28)

Владелец принял восемь управляемых факторов: polling interval, latency, jitter, quantization, scale error, DROP, disconnect, reconnect. Случайные возмущения воспроизводимы по seed, версии генератора и параметрам. Моделируется нормализованный источник измерений, не протокол ELM327 и не точная работа ECU. Ground truth от профиля движения не зависит от перечисленных факторов. В silent DROP измерения отсутствуют, явный disconnect/reconnect — события источника, не нулевая скорость; delay сохраняет исходное время наблюдения и меняет время доставки. Ядро применяет уже согласованную [семантику freshness/gap](vehicle-odometry.md#свежесть-и-разрыв-p0-b). Формат, PRNG и лимиты определены в C5 ниже.

### Проверка

Постоянная скорость, разгон, торможение, короткая остановка, длительная стоянка, ускоренное время, пауза, fault injection, переходы через пороги/границы манёвров, сравнение ground truth и расчёта. Повтор одного сценария даёт стабильный поток и вывод при одинаковой конфигурации и логическом времени; проверка Android UI/test mode отдельно от численного ядра. Не использовать результаты simulator для закрытия физических OBD gates.

### Сценарий SIM v1 · принято 2026-12-30

: окончательный формат сценария v1 (proposal)

Один локальный UTF-8 JSON object, `schemaVersion: 1`, `id`, `seed` (decimal nonnegative Long string, default "0"), `speedProfile` (timeMs, speedMps; инварианты C1), `sampling` и optional `faults` (default empty). Route snapshot выбирается отдельно, scenario генератор не зависит от навигационной модели. Пример файла (сценарий 1100 м с controlled faults):

```json
{
  "schemaVersion": 1,
  "id": "urban-trip-001",
  "seed": "12345",
  "speedProfile": [
    {"timeMs": 0, "speedMps": 0},
    {"timeMs": 10000, "speedMps": 10},
    {"timeMs": 40000, "speedMps": 10},
    {"timeMs": 50000, "speedMps": 0},
    {"timeMs": 80000, "speedMps": 0},
    {"timeMs": 90000, "speedMps": 10},
    {"timeMs": 150000, "speedMps": 10},
    {"timeMs": 160000, "speedMps": 0},
    {"timeMs": 220000, "speedMps": 0}
  ],
  "sampling": {
    "periodMs": 200,
    "latencyMs": 80,
    "jitterMs": 20,
    "quantizationStepMps": 0.2777777777777778,
    "speedScale": 1.01
  },
  "faults": [
    {"type": "DROP", "fromMs": 20000, "toMs": 21200},
    {"type": "DISCONNECT", "fromMs": 120000, "toMs": 125000},
    {"type": "DELAY", "fromMs": 130000, "toMs": 131000, "extraDelayMs": 500}
  ]
}
```

**Sampling:** periodMs required; defaults latencyMs=0, jitterMs=0, speedScale=1, omitted quantizationStepMps = disabled. Values finite; speedScale positive, quantization step if present positive, `0 <= jitterMs <= latencyMs`; latency/jitter and faults ms integral. On regular grid compute true speed from profile, then multiply by scale, then quantize to nearest multiple (ties for nonnegative speed round toward higher multiple; this is synthetic rule, not claim about ECU). One deterministic jitter integer draw `[-jitterMs,+jitterMs]` for each scheduled sample index even if later dropped/disconnected; generatorVersion 1 uses SplitMix64, upper 63 bits, rejection of the incomplete upper bucket before modulo (2*jitterMs + 1), then subtract jitterMs. No wall-clock randomness. Observation t and delivery t + latency + jitter + extraDelay. Jitter not changing measurement grid. Core independently applies its own calibration/quality profile; scenario's speedScale deliberately differs from core k. Unknown/infinite numbers rejected; no fake observation produced on loss. Optional noise/bias or live PID behavior beyond this scope.

**Faults:** all windows `[fromMs,toMs)` inside [0,duration] with from<to. Scheduled observation at to is not suppressed by that fault. DROP silent, DISCONNECT interval emits disconnect at from and reconnect at to, cancels pending deliveries from old generation, prevents sampling inside window. Adjacent disconnect windows coalesce, overlap same type reject; across types precedence DISCONNECT > DROP > DELAY. DELAY adds nonnegative extraDelayMs selected by sample timestamp, may cause out-of-order deliveries. Stable order at equal times: source transitions first; scheduled acquisition; then delivery by (delivery time, generation/sample index), core timer events in predetermined chronological order (scenario deterministic, not grouping LIVE events). Exact tied timer/sample acceptance order is part of deterministic fixture; verify both sequences separately in B. Delayed events never roll back core history. Explicit invalid/duplicate/timebase reset and late packets after disconnect in separate deterministic unit fixtures, not extra default faults.

**Completion:** last profile point gives duration; acquire at regular grid 0, T, ... <= duration (so `floor(duration/T)+1` samples before faults, 220s at 200ms → 1101). No synthetic sample on nonaligned end or at profile breakpoints. Drain pending deliveries only to latest scheduled delivery within maxDelay (bounded); do not add post-duration movement; FINISHED separates scenario completion from trip goal and compare truth at corresponding measurement/coverage cutoff. Mark unknown interval/remaining tail explicitly.

**Resource bounds:** scenario JSON file <=4 MiB (C4), duration <=72 h, periodMs integer 1..60000, <=2 000 000 scheduled samples (including t=0), <=10000 speed keypoints and <=10000 fault windows, max combined delivery lag <=60000 ms, <=8192 pending observations (conservative grid bound `floor(maxLag/periodMs)+1`, reject incompatible parameters before run). Stream generation with bounded pending priority queue, no preallocate all samples. All ranges/overflow checks before changing active selection, invalid/unsupported version and oversized inputs fail atomically. Finite reasonable virtual speed and positive finite measurement scale, enforce no overflow during interpolation/quantization/integration; decide explicit physical-input bound only if needed (synthetic high values may be useful for stress fixtures).


Поле timing необязательно, по умолчанию staleMs=1000, gapMs=2000. Для SIM 0 < staleMs ≤ gapMs, целые ms. Дедлайны наблюдения S и G+1 ns, sample до таймера. Фактические настройки выводятся в status и summary. Применяется SplitMix64 и порядок [C5](../../../todos/TODO_004_P0_C_SIM_HOST_CLI/evidence/C5_REVIEW.md) с ULong, generatorVersion=1. При отключении удалить очередь, на reconnect увеличить epoch sim.speed. Не переполнять Long ns при расчёте horizon и deadline. Остановка часов после max(duration, last pending delivery). В summary отдельно время последнего принятого наблюдения, эталон на нём, полный эталон и непокрытый хвост.
