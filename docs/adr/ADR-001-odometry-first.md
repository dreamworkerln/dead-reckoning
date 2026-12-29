# ADR-001: Автомобильная одометрия вместо двойного интегрирования IMU

- Status: Accepted
- Date: 2026-12-26

## Context

У автомобиля есть OBD-II, у телефона IMU. Интегрирование ускорения дважды быстро накапливает ошибки; наличие точного одометра через стандартный PID не гарантировано.

## Alternatives

Чистая INS; GPS-only; интегрирование OBD скорости; прямой проверенный счётчик/колёсная одометрия.

## Proposed decision

Использовать автомобильную одометрию как основной источник пути, интеграл скорости базовый fallback, прямой источник при проверенной доступности. IMU отвечает за относительную ориентацию/углы, не штатный путь.

## Rationale and consequences

Меньше накопление ошибки расстояния от IMU; остаются scale error, latency, квантование и ограничения автомобиля/адаптера. Нужна calibration и реальный тест. Система не знает абсолютного начального курса из 6-axis IMU.

## Current specification and requirements

[Requirements](../REQUIREMENTS.md). Владелец принял принцип одометрии в составе TODO_003 от 2026-12-28. Фактический источник и параметры оборудования требуют проверки в G.

- [vehicle-odometry](../architecture/systems/vehicle-odometry.md#l3-vehicle-odometry)
- [attitude-estimation](../architecture/systems/attitude-estimation.md#l3-attitude-estimation)
- [free-dead-reckoning](../architecture/systems/free-dead-reckoning.md#l3-free-dead-reckoning)
