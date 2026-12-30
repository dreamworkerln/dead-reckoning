# Координация измерений / event stream

## L2 measurement-coordination

- Design: Draft
- Implementation: Partial
- Verification: Partial
- Scope: Координация измерений / event stream; предлагаемый механизм, до реализации.

### Purpose and capabilities

Общий вход live и replay, единые единицы, provenance и качество.

### Owner and boundaries

Measurement coordinator; владеет временным порядком и метаданными потока, не состоянием оценки. В P0-B реализована вычислительная часть.

### Implementation scope

Сериализованный вход содержит идентификатор сессии, sequence и монотонное время в нс. Нормализация аппаратных пакетов выполняется адаптерами. [SessionReducer](../../../navigation-core/src/main/kotlin/org/deadreckoning/core/SessionReducer.kt), [SessionEngine](../../../navigation-core/src/main/kotlin/org/deadreckoning/core/SessionEngine.kt), [MeasurementUpdate](../../../navigation-core/src/main/kotlin/org/deadreckoning/core/MeasurementUpdate.kt) и [FreshnessTest](../../../navigation-core/src/test/kotlin/org/deadreckoning/core/FreshnessTest.kt). Общие проверки переходов — [SessionTest](../../../navigation-core/src/test/kotlin/org/deadreckoning/core/SessionTest.kt). События принимает один владелец, снимки выдаются синхронно.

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
| Source | [Kotlin SessionReducer](../../../navigation-core/src/main/kotlin/org/deadreckoning/core/SessionReducer.kt) |
| Tests | [FreshnessTest](../../../navigation-core/src/test/kotlin/org/deadreckoning/core/FreshnessTest.kt) |
| Evidence | [Core JVM](../../../todos/TODO_003_P0_B_NAVIGATION_CORE/evidence/CORE.md) |
| ADR | [ADR-003](../../adr/ADR-003-portable-core-replay.md) |

## L3 measurement-coordination

Черновой технический контракт; статусы и scope общие с L2. До реализации уточнить и согласовать API, параметры и критерии.

### Контракт и обработка

Следовать [общему контракту](../contracts/MEASUREMENT_CONTRACT.md). Сохранять оригинальный timestamp и sequence/идентификатор, нормализованное время и задержку; отдельно фиксировать reset и смену источника. Упорядочивание не должно скрывать поздние данные: допустимый reorder horizon/late-drop policy согласовать после измерений. Публиковать частоту, gaps, возраст измерения и ошибки источника. Live/Replay используют один интерфейс подачи событий; вычисления зависят от времени события, а не скорости воспроизведения. UI получает immutable snapshot, не очередь сырой IMU. Не возвращать поддельный отсчёт скорости при сбое.

Согласованный для P0-B порядок принятия и поколения таймеров: [P0 execution](../contracts/P0_EXECUTION.md#порядок-событий-и-таймеры-p0-b-согласовано-2026-12-28). Пороги качества и правила пропуска: [vehicle-odometry](vehicle-odometry.md#свежесть-и-разрыв-p0-b).

### Проверка

Fake clock, асинхронные потоки с разной частотой, reorder/duplicate/reset, задержка OBD, backpressure и остановка; сравнение результатов для одного потока в live-like и replay режиме. Пределы очередей, частоты и политика потерь пока TBD.

### Граница отсчётов P0-B

[MeasurementLifetime](../../../navigation-core/src/main/kotlin/org/deadreckoning/core/MeasurementLifetime.kt) фиксирует нижнюю границу observedNs включительно по Start и явным разрывам. Для каждого стабильного source адаптер нормализует время в шкалу сессии и увеличивает epoch после разрыва. В пределах одной отметки времени порядок задаёт sequence. После break прежняя эпоха недействительна даже при пустой базе. Поколение таймера относится только к принятому отсчёту. Обычный таймер gap не свидетельствует о смене epoch. [Граничные проверки](../../../navigation-core/src/test/kotlin/org/deadreckoning/core/LifetimeTest.kt).
