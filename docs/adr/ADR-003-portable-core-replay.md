# ADR-003: Независимое Kotlin-ядро и запись/replay с начала проекта

- Status: Accepted
- Date: 2026-12-26

## Context

Алгоритмы надо изменять и проверять на одинаковых реальных поездках, независимо от Android и наличия автомобиля.

## Alternatives

Монолит Android с вычислениями внутри callbacks; core без Android и общая timestamped measurement pipeline; запись только вычисленной траектории вместо исходных входов.

## Decision

Предпочесть независимое Kotlin/JVM computation core с подменяемыми входами и временем, Android shell для hardware/UI, запись входов/выходов и воспроизводимый replay с масками.

## Rationale and consequences

Потребуется явный договор времени, ресурсов и качества, privacy и воспроизводимость. Результаты не заменяют реальный hardware gate. Gradle модули, формат recording и SDK выбираются отдельно.

## Согласованное направление (2026-12-27)

Владелец согласовал начальное разбиение на два Gradle-модуля `navigation-core` (pure Kotlin/JVM) и `app` (Android shell), тестирование ядра на Linux и использование Recorder/Replay. Дополнительно необходимы отладка сбора OBD-II и симулятор поездки, потенциально доступный и на Android, и для ядра. Владелец также согласовал последовательную event-driven модель с одним владельцем состояния сессии и независимым I/O; [P0 execution model](../architecture/contracts/P0_EXECUTION.md) — Draft конкретных интерфейсов. Позднее владелец согласовал третий модуль `host-tools` как самостоятельный Linux/JVM CLI для SIM/replay/диагностики с общим ядром, уточнив исходное разбиение на два модуля. Отдельно согласуются точные API/форматы и CI/quality gates. Владелец принял принцип и модульные границы при последовательном согласовании P0; 2026-12-27 дополнительно разрешил реализацию P0-A. Статус Accepted относится к архитектурному принципу, не к каждой детализации интерфейса и не к фактической реализации.

2026-12-27: владелец уточнил политику записи: RELEASE без журнала по умолчанию, RELEASE_RECORDING — основные метрики, DIAGNOSTIC — полная телеметрия. Восстановление активной поездки независимо от профиля. См. [контракт](../architecture/systems/recorder-replay.md#рабочие-профили-записи-runtime).

## Current specification and requirements

[Requirements](../REQUIREMENTS.md). Проект решения зафиксирован в [TODO первичного дизайна](../../todos/TODO_001_INITIAL_DESIGN/TODO.md), конкретные контракты и последующие implementation scope ещё требуют принятия.

- [measurement-coordination](../architecture/systems/measurement-coordination.md#l3-measurement-coordination)
- [recorder-replay](../architecture/systems/recorder-replay.md#l3-recorder-replay)
- [android-runtime](../architecture/systems/android-runtime.md#l3-android-runtime)
