# Координация измерений / event stream

## L2 measurement-coordination

- Design: Draft
- Implementation: Planned
- Verification: Not tested
- Scope: Координация измерений / event stream; предлагаемый механизм, до реализации.

### Purpose and capabilities

Общий вход live и replay, единые единицы, provenance и качество.

### Owner and boundaries

Measurement coordinator; владеет временным порядком и метаданными потока, не состоянием оценки. Фактических исходников пока нет.

### Interfaces

Одометрия, Android IMU/GNSS, replay samples → нормализованные timestamped observations, source/gap events.

### Reuse / extension points

Единый event envelope, не отдельные часы в каждом алгоритме.

### Architecture references

Требования: DR-03 — [REQUIREMENTS](../../REQUIREMENTS.md). Общие инварианты: [Measurement contract](../contracts/MEASUREMENT_CONTRACT.md).

| Role | Reference |
| --- | --- |
| Specification | [L3 measurement-coordination](#l3-measurement-coordination) |
| Specification | [P0 execution model](../contracts/P0_EXECUTION.md) |
| Source | None: реализация отсутствует |
| Tests | None: тесты ещё не созданы |
| Evidence | None: проверки поведения не проводились |
| ADR | [ADR-003](../../adr/ADR-003-portable-core-replay.md) |

## L3 measurement-coordination

Черновой технический контракт; статусы и scope общие с L2. До реализации уточнить и согласовать API, параметры и критерии.

### Контракт и обработка

Следовать [общему контракту](../contracts/MEASUREMENT_CONTRACT.md). Сохранять оригинальный timestamp и sequence/идентификатор, нормализованное время и задержку; отдельно фиксировать reset и смену источника. Упорядочивание не должно скрывать поздние данные: допустимый reorder horizon/late-drop policy согласовать после измерений. Публиковать частоту, gaps, возраст измерения и ошибки источника. Live/Replay используют один интерфейс подачи событий; вычисления зависят от времени события, а не скорости воспроизведения. UI получает immutable snapshot, не очередь сырой IMU. Не возвращать поддельный отсчёт скорости при сбое.

Согласованный для P0-B порядок принятия и поколения таймеров: [P0 execution](../contracts/P0_EXECUTION.md#порядок-событий-и-таймеры-p0-b-согласовано-2026-12-28). Пороги качества и правила пропуска: [vehicle-odometry](vehicle-odometry.md#свежесть-и-разрыв-p0-b).

### Проверка

Fake clock, асинхронные потоки с разной частотой, reorder/duplicate/reset, задержка OBD, backpressure и остановка; сравнение результатов для одного потока в live-like и replay режиме. Пределы очередей, частоты и политика потерь пока TBD.
