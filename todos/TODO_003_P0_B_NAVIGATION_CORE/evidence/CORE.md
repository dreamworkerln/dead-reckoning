# P0-B · JVM

Локальные синтетические данные. Один вызов accept на событие, sessionId run, время ns. Источники Speed (м/с), Counter (м с признаком непрерывности). Реальные OBD параметры остаются за G/H. Проверка ./tools/ci.sh full. Классы тестов RouteTest, OdometryTest, FreshnessTest, GuidanceTest, SessionTest.

## P0-B · local Full

Revision 1d39727dbf019694f20999077d93103ae3ea6d2a, ./tools/ci.sh full exit 0. JDK 17, Gradle 8.13, API 36, build-tools 35.0.0. SHA-256 лога 7a4d4f9c029b628157243181e6ed7e2e2817cc520a79ec17c4b74fa9e8a26a0d. Воспроизведение из корня: ./tools/ci.sh full с JDK и SDK по BUILD.md. Нормализованные данные задаются внутри JUnit, время в наносекундах.

| AC | Проверка | Результат |
| --- | --- | --- |
| 01 | RouteTest | Границы 0/16/184/445, атомарный отказ |
| 02–03 | OdometryTest | 100/50/0 м, дробления, сбросы и замена k по raw 9800 м |
| 04 | FreshnessTest | S=1 с, G=2 с и S=G, ±1 нс, обе очередности, timer, gap |
| 05 | GuidanceTest, SessionTest | 20 м/с × 85 с, G=90 с, один актуальный intent, три crossing |
| 06 | GuidanceTest, SessionTest | 120/115/100 м при physical=20 м, uncertain после gap, повторный cycle |
| 07 | GuidanceTest | Совпадение маршрута по значению, снимков, ledger и событий при replay |
| 08 | Full | 24 JVM-теста ядра, включая 1 smoke, ноль ошибок. Kover LINE 308/311, BRANCH 222/254. |

Отчёты: navigation-core/build/test-results/test, navigation-core/build/reports/kover/report.xml, build/reports/modules.tsv, build/reports/metrics.tsv. Все обязательные проверки Full прошли. Синтетические интервалы не задают настройки реального автомобиля. Если отметка внутри интервала абсолютного счётчика, разделение дистанции неизвестно, прогресс UNCERTAIN. Для replay передавать исходный порядок Input, одинаковый snapshot и Timing. SLF4J backend, хранение и протокол CLI вне ядра.
