# Cross-cutting contracts (L3)

Здесь помещаются принятые общие нормы, применимые к нескольким подсистемам:
зависимости, ownership/lifetime, модель исполнения, synchronization, resource
budgets, ошибки, диагностика, shutdown, security — по необходимости проекта.
Текущие предложения — Draft, не принятые нормы.

- [Measurement and estimate contract](MEASUREMENT_CONTRACT.md) — время, единицы, качество, состояния/ошибки, владение и ресурсы. Связанные компоненты: [SYSTEM_MAP](../SYSTEM_MAP.md).

- [Route JSON v1](ROUTE_FORMAT.md) — единая модель маршрута для поставщиков, редактора, guidance и будущего локального построения.

- [DR-1D/P0 execution model](P0_EXECUTION.md) — проект границ Kotlin-модулей и последовательной модели выполнения live/replay/simulation.

Shared L3 используется через ссылки из L2, не копированием норм.
См. [DOCUMENTATION](../../development/DOCUMENTATION.md).
