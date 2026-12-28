# Architecture — overview (L1)

**Design:** Draft. **Implementation:** Planned. **Verification:** Not tested.

## Принцип

Скорость/одометрия автомобиля определяет величину перемещения; гироскоп и акселерометр смартфона (6-осевая IMU) — изменение ориентации; дорожный граф ограничивает допустимые траектории; GNSS предоставляет внешнюю абсолютную привязку. Главный выигрыш — не интегрировать ускорение дважды для определения пути, а опираться на автомобиль. При уверенной привязке дорожное состояние становится одномерным вдоль ребра, но глобальная оценка остаётся двумерной и допускает выход с графа.

## Логический поток данных

```mermaid
flowchart TD
  O[OBD-II read adapter] --> M[measurement-coordination]
  I[IMU / Android SensorManager] --> M
  G[GNSS / Android location] --> M
  S[trip-simulator / virtual source] --> M
  M --> R[recorder-replay]
  M --> A[attitude-estimation]
  M --> V[vehicle-odometry / distance integrator]
  V --> D[free-dead-reckoning]
  V --> H[map-matching]
  V --> N[navigation-guidance]
  A --> D
  D --> F[gnss-fusion]
  A --> F
  V --> F
  F -. calibrated scale for future intervals .-> V
  M --> F
  F --> H[map-matching]
  A --> H
  D --> H
  P[road-graph] --> H
  P --> Q[route-planning / future offline OSM]
  Q --> T
  H --> N
  F --> N
  T[route-input / authoring and import] --> N
  T -. intended route .-> H
  N --> U[android-runtime / UI / voice]
  V --> R
  H --> R
  F --> R
  N --> R
```

Схема логическая: входы Android предоставляются через адаптеры runtime; replay заменяет live input на том же входном контракте координатора. Сырые данные от OBD проходят координатор до интегратора; прямой счётчик и интеграл являются альтернативными источниками одного delta. Калибровка GNSS применяется к будущим интервалам без обратной модификации уже накопленного пробега (offline пересчёт — отдельно). Free DR служит независимой от map baseline; калибровка в baseline фиксируется в настройках сравнения, чтобы не использовать скрытую GNSS коррекцию в DR-only режиме. Прогноз свободного DR ведётся независимо от проекции на карту, а hybrid-оценка и дорожные гипотезы имеют явно разделённое владение. Первоначально используются автомобильная одометрия, временная координация, ввод/импорт маршрута, подсказки, runtime и опциональная запись; IMU/GNSS можно записывать в диагностическом профиле до включения их в расчёт.

## Границы и зависимости

- Kotlin/JVM core: pure computation, модели измерений/состояния, прогноз, оценивание, дорожные гипотезы и guidance; без Android API, доступа к аппаратуре и UI. Часы и входы подменяемы.
- Android shell: Bluetooth, SensorManager, LocationManager, foreground service, permissions, Compose UI и голосовое оповещение. Адаптеры передают измерения, не определяют навигационное положение.
- Road graph: независимое офлайн-хранилище направленных рёбер, геометрии и ограничений; карта для отображения — отдельное представление; формат/рендерер пока не выбран. Будущий [route-planning](architecture/systems/route-planning.md#l2-route-planning) строит маршрут на телефоне из локального графа по выбранным на карте точкам.
- Ввод, внешние поставщики и локальное построение преобразуют результат в [Route JSON v1](architecture/contracts/ROUTE_FORMAT.md), не зависящий от формата поставщика; geometry и segments независимы. Guidance работает с проверенным локальным планом, не с сервисом импорта.
- Recorder/replay: фиксирует входы и вычисленные события; воспроизводит исходные входы через тот же контракт, не управляет реальным автомобилем. Владелец также запросил симулятор поездки и отладку сбора OBD-II. Предложение: synthetic trip generator и replay как разные источники общего measurement pipeline; host-side OBD diagnostic probe проверяет реальный адаптер отдельно. Scope P0 (1D simulator на Linux/JVM и Android, остановки/стоянка, задержки/разрывы, ускорение времени) согласован; технические детали в [trip-simulator](architecture/systems/trip-simulator.md#l3-trip-simulator).
- Согласованное 2026-12-27 Gradle-разбиение P0: три модуля — `navigation-core` (Kotlin/JVM, независим от Android; вычислители, модели, route-input/versioned provider parsers и события), `app` (Android, I/O, UI, FGS/TTS), `host-tools` (самостоятельный Linux/JVM CLI + локальный JSONL API для LIVE/SIM/REPLAY и OBD-диагностики, будущий внешний Qt GUI). Обе оболочки зависят от одной реализации ядра и симулятора. На дальнейших этапах отдельные `obd`, `sensors`, `road-graph`, `map-matching`, `recorder`, `replay` могут выделяться по необходимости, а не заранее. Это проектное решение, не существующие пути. Первый шаг технического проектирования — [P0 execution model](architecture/contracts/P0_EXECUTION.md), один последовательный владелец состояния, общий поток событий для live/replay/simulation; предложение на согласование.

## Режимы и деградация

DR-1D, свободный DR-2D, привязка к известному маршруту, дорожный DR и hybrid — возрастающие возможности одной архитектуры. GNSS не переключает прогноз полностью off/on: при хорошем сигнале он корректирует, при отсутствии прогноз продолжает работу с растущей неопределённостью. Отдельно возможны неинициализированное положение, неоднозначная дорога, потеря/возврат OBD, уход с графа, перемещение телефона и потеря абсолютной привязки. Правила качества общие: [measurement contract](architecture/contracts/MEASUREMENT_CONTRACT.md).

## Навигация

- [System Map](architecture/SYSTEM_MAP.md) — канонический реестр механизмов и их статусов.
- [ADR](adr/README.md) — черновые решения и альтернативы.
- [Requirements](REQUIREMENTS.md) — продуктовый scope и план проверки.
- [TODO первичного дизайна](../todos/TODO_001_INITIAL_DESIGN/TODO.md) — согласование и вопросы; [Roadmap](../ROADMAP.md) — этапы.

Репозиторий содержит пустой Android-каркас и инструменты методологии. Производственных Kotlin-исходников, Gradle-конфигурации и тестов нет. Ни одна подсистема приложения не реализована.
