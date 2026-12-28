# Гибридная оценка / GNSS correction / calibration

## L2 gnss-fusion

- Design: Draft
- Implementation: Planned
- Verification: Not tested
- Scope: Гибридная оценка / GNSS correction / calibration; предлагаемый механизм, до реализации.

### Purpose and capabilities

Непрерывный прогноз и коррекция абсолютной позиции/курса/масштаба скорости при достаточно надёжных GNSS измерениях.

### Owner and boundaries

Hybrid estimator; владеет корректируемым состоянием и параметрами калибровки, отдельно от free DR baseline. Фактических исходников пока нет.

### Interfaces

Timestamped GNSS fixes, motion increments, quality → fused position/course/uncertainty, calibration estimate k_v и bias estimate.

### Reuse / extension points

Допускается простой первый вариант коррекции и калибровки 1D; EKF — кандидат позднего этапа.

### Architecture references

Требования: DR-11 — [REQUIREMENTS](../../REQUIREMENTS.md). Общие инварианты: [Measurement contract](../contracts/MEASUREMENT_CONTRACT.md).

| Role | Reference |
| --- | --- |
| Specification | [L3 gnss-fusion](#l3-gnss-fusion) |
| Source | None: реализация отсутствует |
| Tests | None: тесты ещё не созданы |
| Evidence | None: проверки поведения не проводились |
| ADR | [ADR-004](../../adr/ADR-004-continuous-fusion.md) |

## L3 gnss-fusion

Черновой технический контракт; статусы и scope общие с L2. До реализации уточнить и согласовать API, параметры и критерии.

### Прогноз и коррекция

GNSS — измерение, а не переключатель навигатора. Дополнительные готовые сетевые/fused оценки записываются отдельно для будущего исследования коррекции, не считать их независимыми от GNSS и не принимать грубую сетевую оценку как точное положение. В P0 они не влияют на навигацию; собственная геолокация по идентификаторам сотовых вышек/Wi-Fi исключена из P0. При доступном fix продолжается прогноз, затем выполняется correction на timestamp наблюдения; при его отсутствии прогнозирует без коррекции с ростом неопределённости. Устаревший, плохо согласованный, невозможный скачок/низкая точность, неподходящий bearing на малой скорости — причины rejection/downweight. Проверять наличия Android accuracy fields и provider/time; сигнал сам по себе не гарантия корректного fix. Восстановление требует подтверждения, при большой подтверждённой ошибке допустима явная reinitialization, не скрытый прыжок.

Кандидат EKF: state `[E, N, psi, b_omega, k_v]`, prediction от gyro/odometry, observations GNSS position, speed, course при валидном движении. Полная модель covariance/process/measurement noise и корреляций TBD; не учитывать повторно gyro bias, если он уже обработан attitude backend. DR baseline не мутировать коррекциями этой ветви. Map hypotheses не являются независимым GNSS измерением — исключить повторное использование коррелированных данных.

Калибровка `k_v` по сопоставимым синхронизированным достаточно длинным интервалам надёжного GNSS и OBD; избегать интегрирования шума позиции при стоянке, использовать валидную GNSS speed/trajectory и оценку uncertainty. Ограничить обновление и принимать только валидный профиль; точность, пороги и адаптация TBD. Возможна начальная калибровка до появления EKF при записи поездок. Не применять поправку дважды или переносить её между автомобилями автоматически.

### Проверка

Synthetic noise/outliers/latency, outage masks 30 с / 5 мин / 30 мин / весь маршрут (исследовательские интервалы), recovery/reset, оценка k_v при известном смещении, неподвижность и смена источников. Replay с независимым reference и сравнение baseline; GNSS того же телефона — полезный, но не гарантированно независимый ground truth.
