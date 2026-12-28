# System cards (L2)

Карточки: назначение, возможности, owner, интерфейсы, зависимости, reuse,
статус, ссылки на точный контракт, исходники, тесты и evidence. Добавлять в
[SYSTEM_MAP](../SYSTEM_MAP.md). Для небольшого компонента обзор может быть
первым разделом [спецификации](../specifications/README.md).

Добавлять адресуемый `## L2 <id>` в [SYSTEM_MAP](../SYSTEM_MAP.md);
единая схема описана в [DOCUMENTATION](../../development/DOCUMENTATION.md).

## Planned mechanisms (Draft)

- [Автомобильная одометрия / OBD-II](vehicle-odometry.md#l2-vehicle-odometry)
- [Координация измерений / event stream](measurement-coordination.md#l2-measurement-coordination)
- [Оценка ориентации / IMU / ZARU](attitude-estimation.md#l2-attitude-estimation)
- [Свободный двумерный DR / кинематический прогноз](free-dead-reckoning.md#l2-free-dead-reckoning)
- [Гибридная оценка / GNSS correction / calibration](gnss-fusion.md#l2-gnss-fusion)
- [Offline OSM road graph / routing data](road-graph.md#l2-road-graph)
- [Привязка к дороге / Route-Constrained DR / multi-hypothesis](map-matching.md#l2-map-matching)
- [Recorder / Replay / экспериментальная инфраструктура](recorder-replay.md#l2-recorder-replay)
- [Путевой счётчик / guidance / события манёвра](navigation-guidance.md#l2-navigation-guidance)
- [Android runtime / UI / Bluetooth and sensor adapters](android-runtime.md#l2-android-runtime)
- [Создание и импорт маршрута / providers](route-input.md#l2-route-input)
- [Выбор и построение маршрута на карте OSM](route-planning.md#l2-route-planning)
- [Симулятор поездки / synthetic trip](trip-simulator.md#l2-trip-simulator)
