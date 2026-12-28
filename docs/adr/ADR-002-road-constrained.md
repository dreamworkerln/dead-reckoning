# ADR-002: Ограничение дорожным графом и несколько гипотез

- Status: Draft
- Date: 2026-12-26

## Context

Свободный DR накапливает боковую ошибку от yaw drift. Геометрия дороги ограничивает допустимые положения, но ближайшая дорога может быть неверной.

## Alternatives

Только свободные координаты; nearest-edge snap; известный маршрут; гипотезы по графу (Beam Search/HMM/particle filter).

## Proposed decision

Движение вдоль ребра и переходы по графу; сначала известный маршрут, затем несколько гипотез с возможностью off-graph. Beam Search — первый кандидат после прототипа; сохранять независимый free DR.

## Rationale and consequences

Дорожные ограничения снижают дрейф при верном ребре, но карта не является истинным положением. Необходимы неопределённость, bounded branching и recovery. Не обещать десятки км без проверки.

## Current specification and requirements

[Requirements](../REQUIREMENTS.md). Проект решения зафиксирован в [TODO первичного дизайна](../../todos/TODO_001_INITIAL_DESIGN/TODO.md), согласование ещё требуется.

- [road-graph](../architecture/systems/road-graph.md#l3-road-graph)
- [map-matching](../architecture/systems/map-matching.md#l3-map-matching)
