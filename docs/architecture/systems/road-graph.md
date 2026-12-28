# Offline OSM road graph / routing data

## L2 road-graph

- Design: Draft
- Implementation: Planned
- Verification: Not tested
- Scope: Offline OSM road graph / routing data; предлагаемый механизм, до реализации.

### Purpose and capabilities

Предварительно подготовленный граф автомобильных дорог, доступный без сети.

### Owner and boundaries

Road graph store/importer; владеет versioned graph и spatial index, не дорожной гипотезой. Фактических исходников пока нет.

### Interfaces

Offline package → directed vertices/edges with geometry/length/topology/restrictions; nearest/adjacent/point-at-offset queries.

### Reuse / extension points

Использовать общую геометрию всех вариантов map matching; visual tiles — отдельное представление, не нормативный граф. [route-planning](route-planning.md#l2-route-planning) использует этот же граф для построения маршрута по выбранным на карте точкам без сети; планировщик не владеет графом.

### Architecture references

Требования: DR-08 (граф), DR-15 (его потребитель route-planning) — [REQUIREMENTS](../../REQUIREMENTS.md). Общие инварианты: [Measurement contract](../contracts/MEASUREMENT_CONTRACT.md).

| Role | Reference |
| --- | --- |
| Specification | [L3 road-graph](#l3-road-graph) |
| Source | None: реализация отсутствует |
| Tests | None: тесты ещё не созданы |
| Evidence | None: проверки поведения не проводились |
| ADR | [ADR-002](../../adr/ADR-002-road-constrained.md) |

## L3 road-graph

Черновой технический контракт; статусы и scope общие с L2. До реализации уточнить и согласовать API, параметры и критерии.

### Граф и импорт

Из заранее скачанного OSM PBF на ПК или готового локального набора выделить разрешённые для автомобиля пути, узлы, направленные рёбра, полилинии, расстояния вдоль них, one-way и turn restrictions; связи моста/тоннеля не выводить только из пересечения координат. Сохранять версию источника/регион и build/import provenance, проверять совместимость пакета. Индекс для spatial queries и компактность нужны до больших регионов; формат хранения, лицензирование/атрибуция OSM и конкретные библиотеки TBD. Не считать edgeId постоянным между версиями графа, переинициализировать/мигрировать явно. Отображение OSM tile layer независимо от model graph; в первом 1D режиме не нужен ни граф, ни карта.

Операции: найти кандидаты в пределах uncertainty, получить длину/допустимые transitions, интерполировать географическую точку и tangent по offset, обнаружить отсутствие данных (не выдумывать ребро). Учитывать OSM неточность, парковки, новые дороги и неизвестные ограничения. Импорт начать с маленького региона, не требовать полноценного роутинга для первого known-route режима. Во втором PoC проверить, позволяют ли готовые движки получать ближайшие рёбра локального графа непосредственно, не дублируя их хранилище; сравнить доступ к геометрии, направлениям и топологии на обеих платформах по [программе сравнения](route-planning.md#отдельный-прототип-офлайн-карты).

### Проверка

Fixture graphs: geometry interpolation endpoints, polyline lengths, one-way, turn restrictions, crossings without junction, missing region, invalid/unsupported package and version; offline queries без сети. Проверить реальные фрагменты OSM и источники лицензирования перед распространением.
