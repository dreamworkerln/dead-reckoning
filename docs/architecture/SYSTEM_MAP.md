# System Map (L1)

Канонический реестр самостоятельных архитектурных механизмов, а не классов
или файлов. Читать перед проектированием; отсутствие строки не доказывает
отсутствие кода. Стабильный ID сохраняется при рефакторинге. Регистрировать
новый механизм до реализации и ссылаться на его адресуемый L2-раздел.
Правила: [DOCUMENTATION](../development/DOCUMENTATION.md).

## Mechanisms

| ID | Mechanism / aliases | Owner / boundary | Implementation | L2 |
| --- | --- | --- | --- | --- |
| vehicle-odometry | Автомобильная одометрия / OBD-II | Vehicle input adapter + distance integrator; владеют соответственно соединением и путевым счётчиком | Partial | [L2 vehicle-odometry](systems/vehicle-odometry.md#l2-vehicle-odometry) |
| measurement-coordination | Координация измерений / event stream | Measurement coordinator; владеет временным порядком и метаданными потока, не состоянием оценки | Partial | [L2 measurement-coordination](systems/measurement-coordination.md#l2-measurement-coordination) |
| attitude-estimation | Оценка ориентации / IMU / ZARU | Attitude estimator; владеет оценкой монтажной ориентации, курса относительного поворота и gyro bias | Planned | [L2 attitude-estimation](systems/attitude-estimation.md#l2-attitude-estimation) |
| free-dead-reckoning | Свободный двумерный DR / кинематический прогноз | Free DR estimator; владеет независимой траекторией от заданного initial state | Planned | [L2 free-dead-reckoning](systems/free-dead-reckoning.md#l2-free-dead-reckoning) |
| gnss-fusion | Гибридная оценка / GNSS correction / calibration | Hybrid estimator; владеет корректируемым состоянием и параметрами калибровки, отдельно от free DR baseline | Planned | [L2 gnss-fusion](systems/gnss-fusion.md#l2-gnss-fusion) |
| road-graph | Offline OSM road graph / routing data | Road graph store/importer; владеет versioned graph и spatial index, не дорожной гипотезой | Planned | [L2 road-graph](systems/road-graph.md#l2-road-graph) |
| map-matching | Привязка к дороге / Route-Constrained DR / multi-hypothesis | Road matcher; владеет набором дорожных гипотез, не свободным DR и не графом | Planned | [L2 map-matching](systems/map-matching.md#l2-map-matching) |
| recorder-replay | Recorder / Replay / экспериментальная инфраструктура | Recording and replay subsystem; владеет сессиями записи, входным потоком replay и provenance | Planned | [L2 recorder-replay](systems/recorder-replay.md#l2-recorder-replay) |
| navigation-guidance | Путевой счётчик / guidance / события манёвра | Guidance state machine; владеет целями, остатком пути и однократными alert events | Partial | [L2 navigation-guidance](systems/navigation-guidance.md#l2-navigation-guidance) |
| android-runtime | Android runtime / UI / Bluetooth and sensor adapters | Android service / UI boundary; владеет permissions, lifecycle, I/O adapters и выдачей уведомлений | Planned | [L2 android-runtime](systems/android-runtime.md#l2-android-runtime) |
| route-input | Route authoring / versioned import providers / editor | Route input owner; владеет черновиком, проверкой и преобразованием в подтверждённый план, не progress сессии | Partial | [L2 route-input](systems/route-input.md#l2-route-input) |
| trip-simulator | Synthetic trip simulation / virtual car | Simulator owner; владеет виртуальным временем, ground truth и генерацией наблюдений, не состоянием навигации | Planned | [L2 trip-simulator](systems/trip-simulator.md#l2-trip-simulator) |
| route-planning | Offline OSM map route planning | Route planner вычисляет путь по графу; Android UI отображает карту и выбирает точки; route-input подтверждает черновик | Planned | [L2 route-planning](systems/route-planning.md#l2-route-planning) |

## Navigation

[System cards](systems/README.md) · [Specifications](specifications/README.md) ·
[Cross-cutting contracts](contracts/README.md) · [Architecture](../ARCHITECTURE.md)

При удалении/замене механизма сохранять его ID и историческую запись в
необязательной таблице `Retired mechanisms` согласно DOCUMENTATION.
