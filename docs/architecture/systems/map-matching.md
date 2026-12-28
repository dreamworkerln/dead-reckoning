# Привязка к дороге / Route-Constrained DR / multi-hypothesis

## L2 map-matching

- Design: Draft
- Implementation: Planned
- Verification: Not tested
- Scope: Привязка к дороге / Route-Constrained DR / multi-hypothesis; предлагаемый механизм, до реализации.

### Purpose and capabilities

Сначала прогресс по известному маршруту, затем ограниченный поиск по произвольному дорожному графу, сохраняя неоднозначность.

### Owner and boundaries

Road matcher; владеет набором дорожных гипотез, не свободным DR и не графом. Фактических исходников пока нет.

### Interfaces

Distance/yaw increments, free/fused estimates, graph, optional intended route → candidates(edge, offset, direction, weight, uncertainty), off-graph/ambiguous state.

### Reuse / extension points

Общее состояние по ребру для route и road режимов; Beam Search начальный кандидат, HMM или particle filter — альтернативы.

### Architecture references

Требования: DR-09, DR-10 — [REQUIREMENTS](../../REQUIREMENTS.md). Общие инварианты: [Measurement contract](../contracts/MEASUREMENT_CONTRACT.md).

| Role | Reference |
| --- | --- |
| Specification | [L3 map-matching](#l3-map-matching) |
| Source | None: реализация отсутствует |
| Tests | None: тесты ещё не созданы |
| Evidence | None: проверки поведения не проводились |
| ADR | [ADR-002](../../adr/ADR-002-road-constrained.md) |

## L3 map-matching

Черновой технический контракт; статусы и scope общие с L2. До реализации уточнить и согласовать API, параметры и критерии.

### Дорожное состояние

`RoadPosition(edgeId, offsetMeters, direction)` в конкретной версии графа. offset — длина вдоль геометрии от канонического начала, direction — направление движения. Для направленного графа использовать единообразный edge orientation, не дублировать противоположный смысл direction. Двигаемся на измеренное signed distance с переходом по допустимым рёбрам, учитывая остаток шага. Geoposition вычисляется из полилинии. Изменение tangent дороги сравнивается с yaw; повороты — возможные anchors продольной координаты, но не точные фиксированные точки без uncertainty.

На перекрёстках сравнивать расстояние до узла, ожидаемую геометрию/угол и фактическую последовательность yaw/движения, one-way, ограничения, route prior. Не принуждать автомобиль идти по запланированному маршруту. Для примера правый поворот +87° поддерживает допустимый +90°, но не отменяет другие признаки и неопределённость. Простая привязка к ближайшей дороге как единственный критерий отвергается.

### Несколько гипотез

Оценка содержит `RoadPosition`, heading, неопределённость position/offset и weight. Beam Search: породить successors, продвинуть вдоль графа, оценить совместимость измерений, нормализовать веса, отсечь маловероятные ветви в bounded beam. Вероятностный смысл weights, likelihood, pruning/merging и max beam size — TBD. Сохранять неоднозначность при близких кандидатах; off-graph состояние/свободная траектория и re-acquisition обязательны, иначе ошибочная привязка самоподтверждается. GNSS fix может изменить веса, но не считать fused estimate и исходный fix независимыми доказательствами. Не использовать движение по map prior как бесспорную gyro calibration.

### Проверка

Известный маршрут, расходящиеся дороги с одинаковым углом, близкие параллельные участки, круговой перекрёсток, разворот, route deviation, отсутствующая дорога, возвращение на граф, ограничение beam, отсутствие GNSS. Метрики: правильное ребро/доля времени, along-track и position error, неоднозначность и ложная уверенность, recovery; отдельно route и arbitrary graph.
