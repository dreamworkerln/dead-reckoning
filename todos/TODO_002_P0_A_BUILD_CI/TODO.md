# P0-A: инфраструктура Kotlin/JVM и Android, единый CI

## Metadata

```json
{
  "id": "TODO_002",
  "origin_findings": ["REVIEW_001/F001", "REVIEW_001/F002", "REVIEW_001/F003", "REVIEW_001/F004", "REVIEW_002/F001"],
  "title": "P0-A: инфраструктура Kotlin/JVM и Android, единый CI",
  "design": "ACCEPTED",
  "execution": "PARTIAL",
  "verification": "INCONCLUSIVE",
  "created": "2026-12-27",
  "updated": "2026-12-28",
  "architecture_coverage": {
    "impact": "NONE",
    "mechanisms": [
      {
        "id": "android-runtime",
        "action": "AFFECTED"
      },
      {
        "id": "measurement-coordination",
        "action": "AFFECTED"
      },
      {
        "id": "recorder-replay",
        "action": "AFFECTED"
      }
    ],
    "result": "NOT_RUN",
    "assessment": "#architecture-coverage"
  },
  "milestone": "DR-1D/P0",
  "related_adrs": [
    {
      "id": "ADR-003",
      "relation": "IMPLEMENTS",
      "scope": "Пока только инфраструктура модульных границ app/host-tools/navigation-core согласно принятому принципу ADR-003"
    }
  ],
  "validation_gates": [
    {
      "id": "BUILD",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/AAR_LOCAL_FULL.md"
    },
    {
      "id": "QUALITY",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/AAR_LOCAL_FULL.md"
    },
    {
      "id": "CI_PARITY",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/AAR_LOCAL_FULL.md"
    },
    {
      "id": "LOCAL_FULL",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/AAR_LOCAL_FULL.md"
    },
    {
      "id": "SERVER_FULL",
      "required": true,
      "result": "NOT_RUN"
    }
  ],
  "blockers": [
    {
      "reason": "REVIEW_003 GREEN на 7e7e30d. AC-06 ожидает ручного Full итоговой dev по поручению владельца",
      "since": "2026-12-29"
    }
  ]
}
```

## Description

Подготовить воспроизводимую инфраструктуру сборки и проверок для согласованного первого PoC, без реализации навигационных механизмов.


## Scope

Пакет A из [плана P0](../TODO_001_INITIAL_DESIGN/TODO.md#предложенный-план-реализации-p0). Сохранить архитектурные границы: `app → navigation-core`, `host-tools → navigation-core`, без обратных зависимостей и связи app ↔ host-tools; core pure Kotlin/JVM. [P0 execution contract](../../docs/architecture/contracts/P0_EXECUTION.md), [ADR-003](../../docs/adr/ADR-003-portable-core-replay.md), [BUILD candidate](../../docs/development/BUILD.md#кандидат-pinning-p0-a), [TESTING candidate](../../docs/development/TESTING.md#кандидат-конфигурации-ci-p0-a), [coding standards](../../docs/development/CODING_STANDARDS.md).

- Минимальные Gradle Kotlin DSL settings/build и version catalog, wrapper 8.13 с verification checksum, Kotlin 2.3.21, AGP 8.13.2, JVM target 17; используем установленный OpenJDK 17 и SDK platform 36, compile/target 36, min 33. Зафиксировать проверенные фактические версии и graph resolution/verification. Compose и runtime-библиотеки из кандидатов подключать только когда нужны smoke/продукту; не тащить debug runtime dependencies в release. Проверить AAR metadata/fixed SDK.
- Три модуля; минимальный JVM compile/unit smoke, минимальный запускаемый host CLI и Android shell только для проверки wiring/APK. Не выдавать skeleton за навигационную реализацию.
- Общие CI plan и entrypoint Fast/Full, GitHub workflow тонкий адаптер подготовки окружения/публикации отчётов; единые проверки, аргументы, зависимости, blocking/skip policy и автоматический parity test. Ориентир GitHub runner Ubuntu 22.04 x64 с доступностью проверенной при настройке. Точные триггеры/coverage и dependency/cache strategy утвердить перед кодом.
- Проверить JUnit, ktlint, Detekt (совместимость стабильного 1.23.8 с Kotlin 2.3.21 не доказана), Kover, Android Lint и недостающие машинные метрики. Зафиксировать версии, критерии, результаты положительных и отрицательных fixtures. При неподходящем инструменте предложить замену; не отключать обязательную проверку.
- Не создавать отдельные build types для трёх runtime-профилей поездки. Настройка реального recorder, simulator, импортов обоих URL-поставщиков, Bluetooth/ELM, guidance, UI маршрута, карты/роутинг, NDK, аппаратные испытания — вне этой задачи. Emulator/device-тесты полномасштабного приложения входят в дальнейшие пакеты; если gate ещё не применим к инфраструктурному scope, явно обозначить это, не удалять из будущего Full. Никаких Git-операций publication/branch switch/remote CI без отдельного разрешения.

## Acceptance Criteria

- AC-01: с указанным JDK и SDK сборка через versioned wrapper воспроизводимо разрешает зависимые артефакты и выполняет JVM tests, сборку обеих JVM целей, Android compile/lint/assemble минимального APK. Подтверждены фактические версии, wrapper checksum, разрешённый dependency graph, без динамических версий; чистый checkout воспроизводим. Gate BUILD.
- AC-02: три модуля имеют указанное направление зависимостей; автоматизированный regression намеренно вводит запрещённую связь (на изолированном fixture) и проверяет отказ; чистый core/host-only targeted run не требует Android API/устройства, возможность запуска без SDK проверена и ограничения Gradle configuration документированы. Gate QUALITY.
- AC-03: ktlint, статический анализ, Android Lint, метрики из TESTING и coverage реально проходят и генерируют машиночитаемые отчёты. Fixtures ниже/на/выше каждой согласованной границы подтверждают WARNING неблокирующий, ERROR блокирующий; отсутствующий обязательный инструмент не считается PASS. Отчёт покрытия проверяет line/branch на непустой fixture, предложенные 80/70 применяются к production core после появления его логики. Не приписывать empty scaffold покрытие 100%. Gate QUALITY.
- AC-04: локальный и серверный Full используют ровно один канонический план/исполнитель; тест паритета обнаруживает расхождение списка проверок/аргументов/политики блокировки/skip или server-only/local-only обязательной проверки. Fast отдельный профиль, targeted subset отдельно маркирован. Gate CI_PARITY.
- AC-05: после implementation запустить локальный Full для существующего scope, достоверно приложить отчёты и exact checkpoint; обязательные проверки не скрываются под skip из-за отсутствующих зависимостей. Gate LOCAL_FULL.
- AC-06: после отдельного разрешения на публикацию и remote CI проверить тот же Full на сервере и сопоставить plan, версии, scope и результат с локальным исполнением. Gate SERVER_FULL, до фактического подтверждения остаётся открытым. Не закрывать задачу по локальному smoke. Все gates NOT_RUN сейчас.

## Plan

1. Получить принятие области P0-A (в том числе module-boundary часть P0 execution/ADR-003; остальная система остаётся Draft), версии и критерии CI/coverage, разрешение на подготовку файлов, загрузку зависимостей и локальные сборки. Точное состояние SDK/JDK уже записано в BUILD.
2. Зафиксировать окружение сборки (JAVA_HOME, SDK root, разрешённый Gradle user home/cache, wrapper bootstrap и distribution checksum). Не менять системный Java или SDK; если сеть/права блокируют загрузку, сообщить о необходимом действии, не выдавать за успешную сборку.
3. Минимальный Gradle skeleton, тест wiring и APK compile/lint; без продуктовых алгоритмов.
4. Одна CI entrypoint/plan и thin workflow, конфигурация инструментов, boundary/parity/metric fixtures; выполнить выбранные targeted тесты.
5. Authorized local Full и отдельный серверный gate, compact evidence, обновление BUILD/TESTING, независимая валидация по согласованному процессу.

## Reuse / Deduplication

На локальном master HEAD `cea668f3025755a045967dbe5176aa358ac0820f` имеется uncommitted design baseline, TODO_001 — design-only; текущий поиск active/archive TODO и source/Gradle/workflow показал только TODO_001 и пустые app-каталоги, нет готовой сборки или второго CI. Использовать текущие tools/docs.py, tasks.py, reviews.py и принятые контракты; не переписывать методологию. Отдельная карточка отражает самостоятельный scope реализации инфраструктуры, не дублирует принятие всей будущей архитектуры. Локальные refs сверены, origin/master cached; удалённая проверка ID не выполнялась. Не считать будущие задачи разрешёнными по этому пакету.

## Architecture Coverage

Инфраструктурный scope не меняет механизмов навигации и не вводит нового владельца состояния. Затронуты module boundaries существующих проектных механизмов, runtime/core separation и возможность будущего replay; не реализовывать L4 этих механизмов. L1–L3 описаны заранее, общая модель исполнения пока Draft; принять применимый module-boundary scope перед кодом. При implementation сверить реальные Gradle/compiled dependencies, entrypoint, test scope и нормативы; результат оценки NOT_RUN. Не считать отсутствие будущего L4 ошибкой или доказательством реализованного поведения.

## Решение владельца

2026-12-27: владелец согласовал порядок P0, установил OpenJDK 17 и Android SDK 36, уточнил включение обоих URL-поставщиков маршрутов. Подготовка карточки P0-A — продолжение согласованного проектирования. Конкретный scope/AC этой implementation TODO, оставшиеся кандидаты CI и полномочия на код/загрузки/локальные и серверные проверки ожидают подтверждения. Не считать READY разрешением.

2026-12-27: владелец ответил «хорошо» на явное предложение утвердить TODO_002 и начать реализацию, включая загрузку Gradle-зависимостей, создание конфигурации сборки, тестирование и локальный CI. Приняты scope/AC этой карточки и границы трёх модулей в рамках P0-A; server CI, публикация и hardware остаются отдельно согласуемыми.


## Progress

- Done: минимальная Kotlin/JVM + Android Gradle конфигурация и smoke sources, CI plan/entrypoint/workflow, platform availability validation, verified-checksum bootstrap script и четыре Python tests; официальные checksums зафиксированы.
- Remaining: wrapper bootstrap (network BLOCKED), фактическая сборка/JVM test/APK, проверка resolution/verification/locking и совместимости анализатора, полный warning/error metrics + boundary fixtures + coverage gate + robust parity fixtures. Проверка структуры CI 4/4 PASS не закрывает CI_PARITY; pending guard блокирует Full/Fast. Локальный Full остановился до Gradle. Server gate требует отдельного разрешения.
- [Compact evidence](evidence/PARTIAL_CHECKPOINT.md). Следующий шаг: владелец запускает `./tools/bootstrap-gradle.sh` из обычного Linux terminal (или предоставляет verified ZIP), затем отдельно проверить возможности Gradle в агентской среде. Не считать подготовленные Gradle scripts валидированными.

2026-12-27: владелец выполнил bootstrap; локально проверены gradlew и официальный SHA-256 wrapper JAR, toolchain check PASS. Попытка запуска wrapper из агента с GRADLE_USER_HOME=.gradle/user-home остановилась при скачивании дистрибутива из-за SocketException (операция не позволена), до конфигурации Gradle. Следующий шаг — подготовить тот же project-local cache в пользовательском терминале и проверить targeted сборку.

2026-12-28: targeted build владельца FAIL на com.android.build.gradle.BaseExtension; внесена кандидатная поправка parent plugin classpath (AGP apply false в root). Локальное воспроизведение агентом невозможно из-за недоступного Gradle IPC socket даже в offline; повтор targeted build в терминале владельца обязателен. См. [evidence](evidence/PARTIAL_CHECKPOINT.md#configuration-failure-2026-12-28).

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

## 2026-12-28 · Codex · P0-A SERVER_FULL PASS

PR [#1](https://github.com/dreamworkerln/dead-reckoning/pull/1), head 9a6072ec944665be9a9859779026ce215d941a42. Исправлен вызов sdkmanager по пути от ANDROID_HOME после exit 127. На этой ревизии локальный ./tools/ci.sh full exit 0 в отдельном worktree, [Fast push](https://github.com/dreamworkerln/dead-reckoning/actions/runs/52358889025) и [Full pull_request](https://github.com/dreamworkerln/dead-reckoning/actions/runs/52358897523) success. Оба Full используют tools/ci.sh full. PR открыт, merge не выполнялся.

### 2026-12-28 · REVIEW_001 · remediation F001–F004

[Независимое ревью](../../reviews/REVIEW_001_P0_A_PR1/REVIEW.md) с исходным вердиктом RED. Все четыре замечания исправляются в TODO_002. F001 — опубликованные договорённости, карточки и evidence с исключением личных данных, локального чата, аппаратного probe и сырых экспериментов. F002 — разрешённые графы, обязательная связь с ядром, запрет платформенных артефактов и файлов, отказ при unresolved. F003 — проверка полного workflow, entrypoint и аргументов обоих профилей. F004 — порог Detekt 16 при включительной семантике и парные проверки сложности 14/15/16 в qualityFixtures. До повторного review приёмка открыта.

### 2026-12-29 · REVIEW_002/F001

[Повторное ревью](../../reviews/REVIEW_002_P0_A_RE_REVIEW/REVIEW.md) воспроизвело пропуск AAR. Проверка читает тип и имя разрешённых артефактов JVM. Для воспроизведения запустить ./gradlew qualityFixtures. Временный Maven-репозиторий содержит AAR с произвольной группой и контрольный JAR. Отдельно проверяются core и host-tools. Исторический server PASS на eed9719 относится к предыдущей ревизии. Для нового кандидата серверная проверка не запускалась.

### 2026-12-29 · Переход на dev

[REVIEW_003](../../reviews/REVIEW_003_P0_A_AAR_RE_REVIEW/REVIEW.md) GREEN и [локальный Full](evidence/AAR_LOCAL_FULL.md) на 7e7e30d подтверждают исправление F001. Для интеграции с обновлённым CI применяется локальный Fast. SERVER_FULL итоговой dev ожидает отдельного поручения. До проверки AC-06 задача открыта.
