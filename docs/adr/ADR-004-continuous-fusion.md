# ADR-004: Непрерывная коррекция Dead Reckoning по GNSS

- Status: Draft
- Date: 2026-12-26

## Context

Спутниковые измерения доступны не постоянно, и при возвращении могут быть ненадёжными. Сопоставление GNSS и OBD даёт шанс калибровать scale speed.

## Alternatives

Переключать GPS-only/DR-only; безусловно snap к первому fix; непрерывный prediction с валидируемыми corrections (простой estimator или EKF).

## Proposed decision

Не останавливать прогноз при GNSS; измерение корректирует оценку/калибровку при подтверждённом качестве. EKF — кандидат позднего этапа, не принятый алгоритм.

## Rationale and consequences

Нужно учитывать timestamp, uncertainty, outliers, возможную корреляцию дорожной/спутниковой оценки и реинициализацию. Начальная калибровка масштаба возможна ранее.

## Current specification and requirements

[Requirements](../REQUIREMENTS.md). Проект решения зафиксирован в [TODO первичного дизайна](../../todos/TODO_001_INITIAL_DESIGN/TODO.md), согласование ещё требуется.

- [gnss-fusion](../architecture/systems/gnss-fusion.md#l3-gnss-fusion)
