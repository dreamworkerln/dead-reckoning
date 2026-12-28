# Свободный двумерный DR / кинематический прогноз

## L2 free-dead-reckoning

- Design: Draft
- Implementation: Planned
- Verification: Not tested
- Scope: Свободный двумерный DR / кинематический прогноз; предлагаемый механизм, до реализации.

### Purpose and capabilities

Двумерный прогноз по длине перемещения и изменению курса; baseline для сравнения с дорожным режимом.

### Owner and boundaries

Free DR estimator; владеет независимой траекторией от заданного initial state. Фактических исходников пока нет.

### Interfaces

Distance delta, relative yaw/heading, initialization, quality → ENU position/course/uncertainty snapshots.

### Reuse / extension points

Core pure Kotlin, пригоден для replay; не встроен в map UI и не подменяется snap-to-road.

### Architecture references

Требования: DR-06 — [REQUIREMENTS](../../REQUIREMENTS.md). Общие инварианты: [Measurement contract](../contracts/MEASUREMENT_CONTRACT.md).

| Role | Reference |
| --- | --- |
| Specification | [L3 free-dead-reckoning](#l3-free-dead-reckoning) |
| Source | None: реализация отсутствует |
| Tests | None: тесты ещё не созданы |
| Evidence | None: проверки поведения не проводились |
| ADR | [ADR-001](../../adr/ADR-001-odometry-first.md) |

## L3 free-dead-reckoning

Черновой технический контракт; статусы и scope общие с L2. До реализации уточнить и согласовать API, параметры и критерии.

### Модель и начальные условия

Требуется исходная географическая позиция и курс (надёжный GNSS fix/course во время движения вперёд, известное направление дороги или ручные данные). Без них возможна только относительная траектория; не заявлять абсолютные координаты. Плоскость ENU и правило смены локального origin выбираются с учётом длины поездок.

На шаге при валидном signed distance и yaw increment: `psi_next = normalize(psi + delta_psi)`; `psi_mid = psi + delta_psi/2`; `E_next = E + delta_s * sin(psi_mid)`; `N_next = N + delta_s * cos(psi_mid)`. Использовать согласованные времена speed/attitude, дробить интервалы при необходимости. Проекция горизонтального расстояния на уклоне при необходимости уточняется наклоном; эффект оценивается, не маскируется. При неизвестном reverse применить [общий контракт](../contracts/MEASUREMENT_CONTRACT.md).

### Ошибки

Накапливать неопределённость расстояния, курса и позиции с учётом biases, пропусков и качества. Постоянное угловое смещение даже на прямой превращает оценку в кривую; для скорости v и постоянного bias b (рад/с), отклонение поперёк прямой `v/b * (1 - cos(b*t))`, вдоль `v/b * sin(b*t)`; предел b→0 даёт прямую. Например b=0.05°/с за 5 минут даёт 15° ошибки курса (иллюстрация, не измерение). При неполноте датчиков не выдавать точную координату.

### Проверка

Детерминированные straight/turn/stop curves, угол через ±π, signed reverse, неизвестная начальная привязка, разрывы; сравнить вычисления с аналитикой и replay, сохранять свободную траекторию как независимый baseline.
