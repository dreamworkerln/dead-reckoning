# ADR index

| ID | Title | Status | Current specification | Supersedes / superseded by |
| --- | --- | --- | --- | --- |
| [ADR-001](ADR-001-odometry-first.md) | Автомобильная одометрия вместо двойного интегрирования IMU | Accepted | [L3 vehicle-odometry](../architecture/systems/vehicle-odometry.md#l3-vehicle-odometry) | — |
| [ADR-002](ADR-002-road-constrained.md) | Ограничение дорожным графом и несколько гипотез | Draft | [L3 road-graph](../architecture/systems/road-graph.md#l3-road-graph) | — |
| [ADR-003](ADR-003-portable-core-replay.md) | Независимое Kotlin-ядро и запись/replay с начала проекта | Accepted | [L3 measurement-coordination](../architecture/systems/measurement-coordination.md#l3-measurement-coordination) | — |
| [ADR-004](ADR-004-continuous-fusion.md) | Непрерывная коррекция Dead Reckoning по GNSS | Draft | [L3 gnss-fusion](../architecture/systems/gnss-fusion.md#l3-gnss-fusion) | — |
| [ADR-005](ADR-005-unified-route-format.md) | Единый внутренний формат маршрута | Accepted | [Route JSON v1](../architecture/contracts/ROUTE_FORMAT.md) | — |

Сохранять ID при миграции. Формат новых файлов `ADR-NNN-topic.md`, уникальный
числовой ID, не переиспользовать старый номер. Решение и исторический контекст
не перезаписывать задним числом; superseded ADR остаётся со ссылкой на замену.
Текущие нормы — [specifications](../architecture/specifications/README.md) и
[contracts](../architecture/contracts/README.md).

Обратный поиск active/archive TODO: `python3 tools/tasks.py related-adr ADR-001`
(подставить фактический ID). Отношения хранятся в TODO, не в отдельном реестре.
См. [TODO policy](../development/TODO_MANAGEMENT_POLICY.md#architecture-coverage-and-adr-traceability).
