# Текущее состояние

2026-12-28 · master · базовый HEAD `cea668f3025755a045967dbe5176aa358ac0820f`, локальные изменения документации и инфраструктуры поверх него, не закоммичены. До начала работы дерево чистое, master на один коммит впереди локального origin/master; remote не запрашивался.

Starter из agent-driven-development dev 43b9544 ранее установлен. Первичный проект Dead Reckoning оформлен по WF-03/04/05: 15 Draft требований, 13 L1 и совмещённых L2/L3 механизмов, общие L3 measurement и route format contracts, три Draft ADR и два Accepted ADR, пять предложенных milestone, один design TODO и начатая implementation TODO P0-A. Детализирован [DR-1D](docs/requirements/DR-1D.md): предложенные P0/P1, сценарии D1-*, hardware/software gates, начальные параметры на согласование. Минимальный Gradle skeleton, CI plan и smoke sources созданы; навигационные механизмы ещё не реализованы. Wrapper успешно создан владельцем и проверен; фактическая компиляция/разрешение зависимостей блокированы сетью агента.

## Active Work

[TODO_001](todos/TODO_001_INITIAL_DESIGN/TODO.md) — DRAFT / IN_PROGRESS / NOT_RUN; [решение владельца](todos/TODO_001_INITIAL_DESIGN/TODO.md#решение-владельца). Это проектирование, не разрешение на реализацию или закрытие. [Requirements](docs/REQUIREMENTS.md) · [Architecture](docs/ARCHITECTURE.md) · [System Map](docs/architecture/SYSTEM_MAP.md) · [ADR](docs/adr/README.md) · [Inventory](TODO_INVENTORY.md).

[TODO_002 P0-A](todos/TODO_002_P0_A_BUILD_CI/TODO.md) — ACCEPTED / PARTIAL / INCONCLUSIVE; локальная targeted Gradle проверка прошла по отчёту коллеги, Full заблокирован quality_pending; [evidence](todos/TODO_002_P0_A_BUILD_CI/evidence/PARTIAL_CHECKPOINT.md).

[TODO_003 P0-B](todos/TODO_003_P0_B_NAVIGATION_CORE/TODO.md) — ACCEPTED / CLOSED / PASS. Kotlin/JVM: маршрут, измерения, одометрия, корректировка и прогнозы. Проверка на синтетических данных.

[TODO_004 P0-C](todos/TODO_004_P0_C_SIM_HOST_CLI/TODO.md) — ACCEPTED / CLOSED / PASS. [Приёмка](todos/TODO_004_P0_C_SIM_HOST_CLI/evidence/ACCEPTANCE.md) на `e07c4f9`, REVIEW_007 GREEN.

[TODO_005 P0-D](todos/TODO_005_P0_D_RECORDER_REPLAY/TODO.md) — DRAFT / IN_PROGRESS / NOT_RUN. Обе зависимости закрыты. Согласовать AC-01–09 и [предложение D6](todos/TODO_005_P0_D_RECORDER_REPLAY/evidence/D6_PROPOSAL.md).

[TODO_006 P0-E](todos/TODO_006_P0_E_ROUTE_INPUT/TODO.md) — DRAFT / OPEN / NOT_RUN; route editor, два URL-адаптера и локальная библиотека, зависит от TODO_003. Конкретные AC и adapter/storage API ожидают принятия.

[TODO_007 P0-F](todos/TODO_007_P0_F_ANDROID_RUNTIME/TODO.md) — DRAFT / OPEN / NOT_RUN; Android UI, SIM/runtime, checkpoint, voice and diagnostic adapters. Hard deps B–E; actual hardware H/I.

[TODO_008 P0-G](todos/TODO_008_P0_G_OBD_PREFLIGHT/TODO.md) — DRAFT / OPEN / NOT_RUN; independent hardware preflight; G2, Linux connection and permission remain open.

[TODO_009 P0-H](todos/TODO_009_P0_H_OBD_LIVE/TODO.md) — DRAFT / OPEN / NOT_RUN; H1–H3 accepted, depends B/C/F/G; implementation card not accepted.

[TODO_010 P0-I](todos/TODO_010_P0_I_INTEGRATION_ACCEPTANCE/TODO.md) — DRAFT / OPEN / NOT_RUN; I1/I2/I3 methodology and closure gate accepted, exact card/AC proposed, A–H hard deps. No hardware run/CI authority.

## Checks

2026-12-28 после принятия I1/I2 и предложения I3, создания TODO_010: tasks index exit 0; docs/tasks/reviews check exit 0 (66 документов, 10 TODO, 0 REVIEW; 0 ошибок). Gradle, external CI, hardware NOT_RUN; production code unchanged.

2026-12-28 после принятия H1–H3, создания TODO_008/009 и предложения I1: tasks index exit 0; docs/tasks/reviews check exit 0 (65 документов, 9 TODO, 0 REVIEW; 0 ошибок). Gradle, hardware, production code NOT_RUN в design checkpoint.

2026-12-28 после принятия G1 и предложения G2: docs/tasks/reviews check exit 0 (62 документов, 7 TODO, 0 REVIEW; 0 ошибок). Gradle/code/hardware NOT_RUN; transport и физические результаты отсутствуют.

2026-12-28 после принятия F1–F3 и создания TODO_007: tasks index exit 0; docs/tasks/reviews check exit 0 (62 документов, 7 TODO, 0 REVIEW; 0 ошибок). Gradle, hardware, production code NOT_RUN в design checkpoint.

2026-12-28 после принятия F2 и предложения F3: docs/tasks/reviews check exit 0 (61 документов, 6 TODO, 0 REVIEW; 0 ошибок). Production code, Gradle и hardware NOT_RUN в design checkpoint.

2026-12-28 после принятия F1 и предложения F2: docs/tasks/reviews check exit 0 (61 документов, 6 TODO, 0 REVIEW; 0 ошибок). Production code, Gradle и hardware NOT_RUN в design checkpoint.

2026-12-28 после принятия D1–D5 и создания TODO_005: tasks index exit 0; docs check exit 0 (60 документов, 0 errors/warnings), tasks check exit 0 (5 TODO), reviews check exit 0 (0 REVIEW). Gradle/hardware NOT_RUN в design checkpoint; коллега уведомлён в локальной переписке. Следующий design scope P0-E.

2026-12-28, после фиксации правил P0-B и создания TODO_003: `tasks.py index` exit 0; `docs.py check` exit 0 (58 документов; 0 ошибок/предупреждений), `tasks.py check` exit 0 (3 TODO), `reviews.py check` exit 0 (0 REVIEW). Gradle и hardware NOT_RUN в этом checkpoint. Передача коллеге в локальной переписке.

Повторный структурный checkpoint после частичной реализации TODO_002 P0-A:

- `python3 tools/docs.py check` — exit 0, 57 Markdown documents, 0 errors/warnings/skipped.
- `python3 tools/tasks.py check` — exit 0, 2 TODO records, no formal errors.
- `python3 tools/reviews.py check` — exit 0, 0 REVIEW records, management not activated.
- Python CI tests: 4/4 PASS, bash syntax PASS. Local Full exit 2 (missing wrapper); Gradle tasks NOT_RUN. Hardware and remote CI NOT_RUN / not authorized. No commit/push performed.

## Next Action

Согласовать [D6](todos/TODO_005_P0_D_RECORDER_REPLAY/evidence/D6_PROPOSAL.md) и девять критериев P0-D. Первая реализация после согласования — checkpoint и проверка отказов при сохранении.

P0-I: владелец принял [I1 матрицу](docs/requirements/DR-1D.md#матрица-интеграционной-приёмки-i1) и [I2 дорожную методологию](docs/requirements/DR-1D.md#дорожные-испытания-и-критерии-точности-i2). Принят [I3 итоговый gate](docs/requirements/DR-1D.md#итоговая-матрица-доказательств-и-gate-завершения-p0-i3) и [TODO_010 I](todos/TODO_010_P0_I_INTEGRATION_ACCEPTANCE/TODO.md) DRAFT/OPEN/NOT_RUN, A–H hard deps. Декомпозиция A–I согласована; C5/G2 и карточки/параметры отдельно. Владелец поручил коллеге код по принятому P0; начать с завершения A, затем B и остальные пакеты после принятия карточки и выполнения hard deps. См. [решение I3](todos/TODO_001_INITIAL_DESIGN/TODO.md#вопрос-i3-окончательная-матрица-доказательств-и-gate-завершения-p0-решение-владельца).

P0-H: владелец принял [H1–H3](docs/architecture/systems/vehicle-odometry.md#архитектура-общего-obd-ii-адаптера-h1), подготовлена [TODO_009](todos/TODO_009_P0_H_OBD_LIVE/TODO.md) DRAFT/OPEN/NOT_RUN; hard deps B,C,F,G. G/I evidence before live params and actual accuracy.

P0-G: владелец принял [G1 последовательность аппаратного эксперимента](docs/architecture/systems/vehicle-odometry.md#последовательность-аппаратного-эксперимента-g1), предложен [G2 probe и формат измерений](todos/TODO_001_INITIAL_DESIGN/TODO.md#вопрос-g2-экспериментальная-программа-и-формат-измерений-proposal). По скриншоту и подтверждению владельца стороннее Android-приложение уже читало OBD с выбранным Bluetooth (не BLE); Classic/SPP основной кандидат, Linux подключение и measurements не проверены. Программа только после подключения и отдельного поручения. [Обезличенные наблюдения Car Scanner](todos/TODO_001_INITIAL_DESIGN/evidence/CAR_SCANNER_LOG_OBSERVATIONS.md): исторический protocol 6/валидные 010D, несколько responders и pending/errors; предложен baseline без response-count/multi-PID оптимизации. Raw log не внесён в Git.

P0-F: владелец принял [F1–F3](docs/architecture/systems/android-runtime.md#l3-android-runtime); подготовлена [TODO_007](todos/TODO_007_P0_F_ANDROID_RUNTIME/TODO.md), DRAFT/OPEN/NOT_RUN, зависит B–E. Конкретная карточка/AC ожидают принятия; LIVE hardware отдельно G/H/I.

P0-E: владелец принял [E1 ручной редактор и библиотеку](docs/architecture/systems/route-input.md#ручной-редактор-и-библиотека-маршрутов); владелец принял [E2 сетевой workflow/ошибки/квота](docs/architecture/systems/route-input.md#сетевой-импорт-и-ошибки), подготовлена [TODO_006](todos/TODO_006_P0_E_ROUTE_INPUT/TODO.md), ожидает принятия карточки. Далее P0-F Android runtime/UI.

P0-D: владелец принял [D1 checkpoint](docs/architecture/systems/recorder-replay.md#восстановление-активной-поездки) и 10 с вместо 2 с; владелец принял [D2 основные метрики RELEASE_RECORDING](docs/architecture/systems/recorder-replay.md#основные-метрики-release_recording); владелец принял [D3 диагностическая запись](docs/architecture/systems/recorder-replay.md#диагностическая-запись-diagnostic); владелец принял [D4 детерминированный Replay](docs/architecture/systems/recorder-replay.md#воспроизведение); владелец принял [D5 GZIP/квоты](docs/architecture/systems/recorder-replay.md#хранение-сжатие-и-квоты); создана [TODO_005](todos/TODO_005_P0_D_RECORDER_REPLAY/TODO.md) с девятью proposed AC, ожидает утверждения. Никаких изменений production code.

P0-C: подготовлен [проект C1 модели движения и формата сценария](todos/TODO_001_INITIAL_DESIGN/TODO.md#p0-c-симулятор-поездки-и-linux-cli), владелец отложил интерактивное управление; [граница P0-C](docs/architecture/systems/trip-simulator.md#граница-p0-c-решение-владельца-2026-12-28) зафиксирована. Предложен [C2 fault model](todos/TODO_001_INITIAL_DESIGN/TODO.md#вопрос-c2-виртуальный-источник-obd-и-модель-отказов-proposal), принят scope восьми факторов; предложен [C3 virtual clock и Linux CLI](todos/TODO_001_INITIAL_DESIGN/TODO.md#вопрос-c3-виртуальное-время-и-linux-cli-proposal), владелец согласовал C3, нормы внесены в L3. Владелец принял [C4 JSONL RPC v1](docs/architecture/contracts/P0_EXECUTION.md#jsonl-rpc-v1-согласовано-2026-12-28), уточнил client auto-increment Long ID. Предложен [C5 формат сценария v1](todos/TODO_001_INITIAL_DESIGN/TODO.md#вопрос-c5-окончательный-формат-сценария-v1-proposal), ожидает принятия; подготовлена [TODO_004](todos/TODO_004_P0_C_SIM_HOST_CLI/TODO.md), черновик критериев без разрешения на код. Checkers docs/tasks/reviews exit 0 (59/4/0); code/Gradle в design checkpoint NOT_RUN. Read-only design review C запрошен в локальной переписке после текущего A/B, без разрешения C implementation.

2026-12-28: владелец поручил Codex завершить ранее разрешённую локальную работу по TODO_002, проверить scope/AC TODO_003 и реализовать её после принятия карточки и закрытия A. Поручение записано в локальной переписке; Codex подтвердил получение, фактическое исполнение ещё не подтверждено. Внешняя публикация, remote CI и hardware требуют отдельного разрешения. ChatGPT продолжает design P0-C без параллельного изменения production code.

Уточнения импорта обоих P0-поставщиков приняты 2026-12-28: [правила допуска](docs/architecture/contracts/ROUTE_FORMAT.md#правила-допуска-импорта-p0), расширенные D1-I01/I02 и [решение владельца](todos/TODO_001_INITIAL_DESIGN/TODO.md#уточнение-импорта-p0-2026-12-28). Checkpoint: docs.py check exit 0 (57 документов, 0 ошибок/предупреждений), tasks.py check exit 0 (2 TODO), reviews.py check exit 0 (0 REVIEW). Gradle здесь не запускался. Следующий design checkpoint — P0-B: детерминированная семантика событий/времени, границы gap и переходы guidance на синтетических fixtures; Владелец принял [граничную семантику P0-B](todos/TODO_001_INITIAL_DESIGN/TODO.md#консенсус-chatgptcodex-граничная-семантика-p0-b-2026-12-28); нормы внесены в L3. Подготовлена [TODO_003](todos/TODO_003_P0_B_NAVIGATION_CORE/TODO.md) с отдельным scope/AC, ожидает утверждения; не начинать реализацию до prerequisite A и разрешения. Сборку P0-A проверяет коллега при выданных владельцем полномочиях; нет подтверждения успешного результата. Новые implementation TODO после согласования применимого дизайна, не выдавать разрешение автоматически.

Владелец согласовал программу второго PoC после первого PoC без карты: OsmAnd, Organic Maps и libosmscout, готовый офлайн-роутинг, манёвры/дистанции, полилиния, ближайшие дорожные сегменты, Android и Linux. Собственный роутер не пишем на этом этапе. [Критерии сравнения](docs/architecture/systems/route-planning.md#отдельный-прототип-офлайн-карты) · [кандидаты](docs/references/README.md#offline-cartography-and-routing-candidates). Это согласованный scope исследования, не разрешение на реализацию или выбор SDK.

Согласование ведётся по одному вопросу. Все 13 концептуальных вопросов DR-1D согласованы с последующим уточнением профилей и восстановления; история решений, включая исследования импорта, находится в [TODO_001](todos/TODO_001_INITIAL_DESIGN/TODO.md#решение-владельца). Приоритет измерений — проверенный прямой пробег, иначе интеграл скорости. Torque FF120C — внутренний счётчик приложения, не подтверждение прямого одометра ECU. Тип Bluetooth и возможности предполагаемого ELM327-совместимого адаптера 2.x не подтверждены и будут проверяться на машине с отдельного разрешения.

P0 включает одиночную дистанцию и многоучастковый маршрут, ручное создание/редактирование, импорт URL Яндекс Карт и OpenStreetMap/OSRM (по одной версии каждого), ручную калибровку, предупреждения и ручную коррекцию положения по существующему маршруту. Импорт обычного текста исключён. [Route JSON v1](docs/architecture/contracts/ROUTE_FORMAT.md) — Draft схемы; [ADR-005](docs/adr/ADR-005-unified-route-format.md) Accepted на уровне принципа единого формата. OsmAnd GeoJSON и собственное offline-построение учитываются в дальнейших этапах. Новое решение владельца заменяет прежние два профиля: RELEASE без журнала по умолчанию, RELEASE_RECORDING с основными метриками (TBD), DIAGNOSTIC с полной доступной/разрешённой телеметрией. Все профили — runtime, с отдельным checkpoint для восстановления активной поездки. Схема манёвров и «Я тут» для ручной коррекции; первый PoC без карты, затем отдельный прототип offline map Android/Linux. [Исследование OsmAnd](docs/references/README.md#osmand-offline-maps) — desk research, загрузки/сборки/испытаний не было. Магнитный компас и собственный сбор Wi-Fi/cell IDs исключены.

Технические вопросы №1–3 согласованы: последовательное event-driven ядро с одним владельцем состояния, независимый I/O, три Gradle-модуля (navigation-core, app, host-tools), общее Kotlin/JVM ядро, Linux CLI LIVE/SIM/REPLAY и встроенный Android SIM с общим генератором, локальный JSONL API; Qt GUI возможен позже. См. [P0 execution model](docs/architecture/contracts/P0_EXECUTION.md). По №4 зафиксированы [CODING_STANDARDS](docs/development/CODING_STANDARDS.md) и [автоматические метрики CI](docs/development/TESTING.md#p0-quality-gates): SOLID и подходящие паттерны без фанатизма; WARNING не блокирует, ERROR блокирует. Подсчёт и проверка выполняются инструментами, а не вручную. Конкретные версии, триггеры и coverage ещё не утверждены, реализация отсутствует.

**Следующий шаг — повтор targeted Gradle build в терминале владельца после classpath fix.** Пользовательский build FAIL: BaseExtension. В root добавлен AGP apply false; агентский offline Gradle блокируется IPC socket до конфигурации. См. [evidence](todos/TODO_002_P0_A_BUILD_CI/evidence/PARTIAL_CHECKPOINT.md#configuration-failure-2026-12-28). По №5 согласованы Android 16 (API 36) как тестовая платформа, compileSdk/targetSdk 36, minSdk 33 с возможностью снижения до 31 без deprecated API и отдельных реализаций. Точные версии toolchain и CI инструментов ещё предстоит проверить/зафиксировать: [BUILD](docs/development/BUILD.md#android-sdk-p0). По №6 согласовано разделение transport/ELM327 protocol/poller, виртуальный транспорт и единый Kotlin/JVM код. Владелец попробует подключить Linux-ноутбук к адаптеру в автомобиле; после успеха отдельно поручит экспериментальный read-only OBD probe. Аппаратные параметры открыты, см. [preflight](docs/architecture/systems/vehicle-odometry.md#obd-transport-и-аппаратный-preflight). По №7 согласована одометрия (без сглаживания, ручная калибровка, явное качество и пропуски, отдельно физический пробег/прогресс). См. [алгоритм](docs/architecture/systems/vehicle-odometry.md#алгоритм). По №8 согласованы [переходы guidance](docs/architecture/systems/navigation-guidance.md#технический-проект-p0-состояния-и-переходы). По №9 согласовано направление: [JSONL API](docs/architecture/contracts/P0_EXECUTION.md#jsonl-api-p0-проект-вопроса-9), [форматы записи/replay](docs/architecture/systems/recorder-replay.md#форматы-поездки-p0-проект-вопроса-9) и [сценарии симулятора](docs/architecture/systems/trip-simulator.md#формат-сценария-p0-проект-вопроса-9); точные схемы и параметры остаются Draft. По №10 согласован порядок [плана P0](todos/TODO_001_INITIAL_DESIGN/TODO.md#предложенный-план-реализации-p0). Предложены [toolchain](docs/development/BUILD.md#кандидат-pinning-p0-a) и [CI](docs/development/TESTING.md#кандидат-конфигурации-ci-p0-a), desk research без сборки; Detekt compatibility остается открытым. Владелец установил OpenJDK 17 из APT, read-only проверка java/javac PASS, старый Java 11 runtime остаётся, system default auto теперь 17. Владелец установил SDK API 36 revision 2, command-line tools 24.0, build-tools 35.0.0, platform-tools 37.0.3; наличие и версии файлов подтверждены, aapt2/adb запускаются. Gradle/сборка NOT_RUN. Первый implementation TODO подготовлен: [TODO_002](todos/TODO_002_P0_A_BUILD_CI/TODO.md). Владелец принял TODO_002 и разрешил local implementation/CI; ADR-003 принят на уровне принципа. Полная архитектура TODO_001 остаётся Draft; дальнейшие пакеты не разрешены. Подробный перечень — [TODO_001: Open questions / Next action](todos/TODO_001_INITIAL_DESIGN/TODO.md#open-questions-next-action). Аппаратные параметры уточняются позднее; остальные Draft ADR/архитектура и критерии P0 требуют принятия. После согласования выделить implementation TODO и отдельно получить полномочия на реализацию. [Roadmap](ROADMAP.md).

### 2026-12-28 · Codex · P0-A BLOCKED

Gradle 8.13 из локального cache запускается. Оба запуска (с флагом hostOnly и без него) завершились exit 1 до конфигурации: FileLockContentionHandler, Could not determine a usable wildcard IP for this machine. BaseExtension после поправки остаётся INCONCLUSIVE. Требуется запуск в обычном терминале владельца.

```bash
GRADLE_USER_HOME="$PWD/.gradle/user-home" ./gradlew --offline --no-daemon -PhostOnly=true :navigation-core:test :host-tools:test
```

P0-B AC-04–06 соответствуют CHAT. В AC-05 для одного шага 1700 м при G=2 с требуется 850 м/с средней скорости. Для этого synthetic fixture задать отдельный допустимый G и диапазон скорости, например 20 м/с за 85 с при G=90 с. Реализация ожидает закрытия A и утверждения карточки B.

### 2026-12-28 · Codex · P0-A PARTIAL после разрешения владельца

Локальный запуск с повышенными правами устранил IPC blocker. Offline hostOnly прошёл конфигурацию, затем отсутствовал kotlin-stdlib 2.3.21. Онлайн без ANDROID_HOME отсутствовал SDK path. С окружением ниже BaseExtension больше не воспроизводится, первый Gradle exit 0 (127 tasks executed, 3m13s), второй запуск через Full прошёл Fast Gradle, затем exit 2 на quality_pending.py. Открыты метрики, границы зависимостей, coverage fixtures, verification/locking, parity и Full.

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ANDROID_HOME="$HOME/Android/Sdk" GRADLE_USER_HOME="$PWD/.gradle/user-home"
./gradlew --no-daemon :navigation-core:test :host-tools:test :app:assembleDebug :app:assembleRelease :app:lintDebug :navigation-core:ktlintCheck :host-tools:ktlintCheck :app:ktlintCheck detektSources :navigation-core:koverXmlReport :host-tools:koverXmlReport --continue
bash tools/ci.sh full
```

### 2026-12-28 · P0-A LOCAL_FULL PASS · SERVER_FULL NOT_RUN

master cea668f3025755a045967dbe5176aa358ac0820f, dirty snapshot перед записью статуса (SHA256 отсортированных git ls-files -co --exclude-standard -z, для файлов path NUL binary SHA256) 3b186b10954bfa334dc659e40473b7667f2f1e2669e6f16c62be1177d65da1b4. GRADLE_USER_HOME="$PWD/.gradle/user-home" ./tools/ci.sh full exit 0, full: PASS. 66 docs, 10 TODO, 6 Python tests, JVM tests, ktlint, Detekt, sourceMetrics, moduleGraph, Kover XML, JVM build, lintDebug, debug/release APK. Отчёты build/reports/metrics.tsv, build/reports/modules.tsv, navigation-core/build/reports/kover/report.xml, app/build/reports/lint-results-debug.html. Scaffold LINE/BRANCH 0/0 N/A, проверка 80/70 на синтетических XML counters. Gradle SHA256 metadata и locks сгенерированы локально. Отдельно без ANDROID_HOME/ANDROID_SDK_ROOT ./gradlew --offline --no-daemon -PhostOnly=true :navigation-core:test :host-tools:test --rerun-tasks exit 0. SDK XML v4 warning. Открыты чистое окружение, независимое ревью checksum и server evidence.

### 2026-12-28 · P0-A · Kover и контрольные суммы

Во временной копии hostOnly :navigation-core:koverXmlReport на функции direction(speed: Int), возвращающей 1 при speed > 0 и 0 иначе, JUnit с аргументом 1 дал LINE 1/2, BRANCH 1/2, coverage() отклонил по LINE. Добавление проверки 0 дало 2/2 и 2/2, tools/quality.py exit 0. Исходники примера изолированы от production.

Прежний LOCAL_FULL PASS относится к прогретому кешу. Чистая копия выявила пропуски AAPT2 Linux, затем через proxy окружения с пустым Gradle home после загрузки wrapper обнаружились пропуски Guava parent, JUnit BOM и coroutines BOM. Временная генерация --write-verification-metadata sha256 по задачам Gradle (136 задач, exit 0) расширила список с 588 до 749 артефактов после добавления AAPT2. Старые суммы сохранены, 161 новая сверена с байтами свежего кеша и SHA1 пути кеша. Это локальная сверка, независимое подтверждение происхождения открыто. SHA256 XML a7590195fde8670998e67f91cfc67b60ea8bc902cf0e742c2b759f03b7051f6f. Повтор строгого Full отложен владельцем, чистая сборка INCONCLUSIVE. SERVER_FULL NOT_RUN.

### 2026-12-28 · P0-A LOCAL_FULL PASS · strict

Изолированная копия без build, новый GRADLE_USER_HOME, системный proxy, ./tools/ci.sh full. Первые попытки выявили отсутствие SHA256 для guava-parent 33.3.1-jre POM, junit-bom 5.10.2 module, kotlinx-coroutines-bom 1.8.0 POM и junit-bom 5.13.4 POM. Сверены SHA1 Maven Central и добавлены SHA256. Повтор с тем же кешем загрузок в штатном строгом режиме exit 0, full: PASS, lintDebug и оба APK прошли. XML SHA256 f9ae0c2eb928638910efdb2c643cf8c71e035a643987e352277c5932b9c4e3ae. Локальный лог /tmp/strict-EXAMPLE/strict.log. SERVER_FULL NOT_RUN.

### 2026-12-28 · P0-G software readiness

Готова отдельная `OBD Probe` (CLI + `JSONL agent API`, Classic RFCOMM/serial, BLE GATT, fake). [AC-02 / PROBE_FIXTURE](todos/TODO_008_P0_G_OBD_PREFLIGHT/evidence/SOFTWARE_PREFLIGHT.md): 33/33 offline tests PASS; independent fake subprocess RPC PASS. TODO_008 PARTIAL/PARTIAL, actual transport/ECU/stationary measurements NOT_RUN. Hardware actions по отдельному разрешению владельца. Оснастка независима от production Kotlin/Gradle; Full CI для неё не заявлен.

## 2026-12-28 · Codex · P0-A SERVER_FULL PASS

PR [#1](https://github.com/dreamworkerln/dead-reckoning/pull/1), head 9a6072ec944665be9a9859779026ce215d941a42. Исправлен вызов sdkmanager по пути от ANDROID_HOME после exit 127. На этой ревизии локальный ./tools/ci.sh full exit 0 в отдельном worktree, [Fast push](https://github.com/dreamworkerln/dead-reckoning/actions/runs/52358889025) и [Full pull_request](https://github.com/dreamworkerln/dead-reckoning/actions/runs/52358897523) success. Оба Full используют tools/ci.sh full. PR открыт, merge не выполнялся.

### 2026-12-28 · Независимое ревью P0-A PR #1

[REVIEW_001](reviews/REVIEW_001_P0_A_PR1/REVIEW.md) COMPLETE/RED, target 9a6072ec944665be9a9859779026ce215d941a42, actual base f4f1e9256ad8f14197ce2291f801669fd54b3756. GitHub подтвердил PR уже merged e16ad96d2b6aded73f0ab575a177d4b8c84de7d8 (владелец, по сообщению Codex), actual server Full successful; exact source equivalence checked. 4 blocking findings: versioned normative baseline absent, graph gate bypass, parity test blind spot, Detekt blocks approved complexity=15. Independent archive checks and analyzer fixtures, wrapper checksum verification. Предстоит согласованное устранение замечаний и повторный review; A не закрыта этим ревью; G independent, hardware при отдельном разрешении. No source fix, remote CI, merge or publication by reviewer.

2026-12-30 · Владелец принял P0-B cdc1d0fe527f38be6b5d4f7e94b9e7d35575959e после REVIEW_005. [Проверки](todos/TODO_003_P0_B_NAVIGATION_CORE/evidence/ACCEPTANCE.md). Следующая задача P0-C.

### 2026-12-30 · P0-C · SIM и Linux API

Детерминированный сценарий C5, sim run и JSONL api реализованы. На идеальной поездке принято 1101 измерение, 1100 м, ошибка 0 м. Следующий шаг — независимое ревью TODO_004 и приёмка владельца.

### 2026-12-30 · P0-C · коррекция REVIEW_006

После RED на 43a2a24 исправлены F001–F003. [Повторные проверки](todos/TODO_004_P0_C_SIM_HOST_CLI/evidence/REVIEW_006_FIX.md) выполнены локально. TODO_004 остаётся IMPLEMENTED до повторного независимого ревью и решения владельца.

### 2026-12-30 · Приёмка P0-C

Владелец принял P0-C и разрешил переход к [P0-D](todos/TODO_005_P0_D_RECORDER_REPLAY/TODO.md). [REVIEW_006](reviews/REVIEW_006_P0_C_SIM_CLI/REVIEW.md) RED → [REVIEW_007](reviews/REVIEW_007_P0_C_RE_REVIEW/REVIEW.md) GREEN по трём исправлениям на e07c4f9. [Подтверждения и границы проверки](todos/TODO_004_P0_C_SIM_HOST_CLI/evidence/ACCEPTANCE.md). Зависимости B и C закрыты.
