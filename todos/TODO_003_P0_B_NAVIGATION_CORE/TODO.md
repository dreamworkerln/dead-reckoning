# P0-B: вычислительное ядро DR-1D

## Metadata

```json
{
  "id": "TODO_003",
  "origin_findings": ["REVIEW_004/F001", "REVIEW_004/F002", "REVIEW_004/F003"],
  "title": "P0-B: вычислительное ядро DR-1D",
  "design": "ACCEPTED",
  "execution": "CLOSED",
  "verification": "PASS",
  "created": "2026-12-28",
  "updated": "2026-12-30",
  "architecture_coverage": {
    "impact": "CHANGE",
    "mechanisms": [
      {
        "id": "measurement-coordination",
        "action": "EXTEND"
      },
      {
        "id": "vehicle-odometry",
        "action": "EXTEND"
      },
      {
        "id": "navigation-guidance",
        "action": "EXTEND"
      },
      {
        "id": "route-input",
        "action": "EXTEND"
      }
    ],
    "result": "PASS",
    "assessment": "#architecture-coverage"
  },
  "milestone": "DR-1D/P0",
  "depends_on": [
    "TODO_002"
  ],
  "related_adrs": [
    {
      "id": "ADR-001",
      "relation": "IMPLEMENTS",
      "scope": "Путь автомобиля: проверенный direct counter или интеграл скорости; Принят принцип одометрии; точность оборудования проверяется отдельно."
    },
    {
      "id": "ADR-003",
      "relation": "IMPLEMENTS",
      "scope": "Pure JVM event-driven core, логическое время и воспроизводимый порядок."
    },
    {
      "id": "ADR-005",
      "relation": "IMPLEMENTS",
      "scope": "Внутренняя модель и проверка валидных сегментов Route JSON v1, без внешнего импорта."
    }
  ],
  "validation_gates": [
    {
      "id": "CORE_UNIT",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/ACCEPTANCE.md"
    },
    {
      "id": "CORE_DETERMINISM",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/ACCEPTANCE.md"
    },
    {
      "id": "QUALITY",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/ACCEPTANCE.md"
    },
    {
      "id": "LOCAL_FULL",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/ACCEPTANCE.md"
    }
  ]
}
```

## Description

Чистое Kotlin/JVM ядро, валидный маршрут, одометрия, калибровка, качество, прогресс и логические события навигации.

## Scope

Пакет B из [плана P0](../TODO_001_INITIAL_DESIGN/TODO.md#предложенный-план-реализации-p0). Применимы [общий measurement contract](../../docs/architecture/contracts/MEASUREMENT_CONTRACT.md), [P0 execution](../../docs/architecture/contracts/P0_EXECUTION.md), [Route JSON v1](../../docs/architecture/contracts/ROUTE_FORMAT.md), [measurement-coordination](../../docs/architecture/systems/measurement-coordination.md#l3-measurement-coordination), [vehicle-odometry](../../docs/architecture/systems/vehicle-odometry.md#l3-vehicle-odometry), [navigation-guidance](../../docs/architecture/systems/navigation-guidance.md#l3-navigation-guidance) и [route-input](../../docs/architecture/systems/route-input.md#l3-route-input). Не фиксировать неподтверждённые аппаратные свойства или live thresholds. Реализовать только вычислительную часть в `navigation-core`; сохранять существующие модульные границы и требования [coding standards](../../docs/development/CODING_STANDARDS.md).

- Логические события и один изменяющий состояние session engine: валидные normalized observations/команды/таймеры, immutable snapshot + domain events; никакого Android/I/O/wall-clock в ядре. Стабильная идентичность session/timebase/route/target/cycle; явный отказ команды без частичного изменения состояния.
- Внутренний валидный route snapshot: одиночная дистанция и многоучастковый маршрут, конечная цель, префиксные суммы, отказ непригодного плана (в т.ч. UNKNOWN/невозможная длина), неизменяемая подтверждённая модель. Без сетевых адаптеров, geometry rendering, editor UI и хранения маршрутов.
- Одометрия: трапеция по валидным speed observations, raw и corrected путь, независимый route progress, калибровка новым коэффициентом из полной raw дистанции; модель прямого счётчика только на синтетическом подтверждённом профиле непрерывности, без утверждения о доступности PID. Обработка качества, S/G, timebase/reset, source switch, пропуски без двойного учёта.
- Guidance: lifecycle, остаток до следующего манёвра, logical crossing, target reached/overshoot, no duplicate; ручная коррекция с отсечением трапеции вокруг отметки, сохранение physical total и k, повторное взведение будущих порогов согласно guidance cycle. Возвращать логические события и актуальный voice intent, не исполнять TTS. Состояние/ledger должно быть доступно для будущего checkpoint/replay без реализации хранения на этом этапе.
- Не входят SIM/CLI/JSONL внешнего процесса (C), запись и disk checkpoint/replay (D), импорт Яндекс/OSRM и редактор (E), Android shell/UI/lifecycle (F), реальные transport/OBD/live thresholds (G/H), карты, IMU/GNSS, NDK и дорожная приёмка. Не писать второй алгоритм для Android. Не расширять CI-профили/quality thresholds без согласования A.

## Reuse / Deduplication

На текущем dirty checkout поверх `cea668f3025755a045967dbe5176aa358ac0820f`: navigation-core содержит только BuildSmoke и его smoke test; не обнаружена реализация навигационных механизмов или иная implementation TODO для этого scope. [TODO_001](../TODO_001_INITIAL_DESIGN/TODO.md) — дизайн, [TODO_002](../TODO_002_P0_A_BUILD_CI/TODO.md) — инфраструктура; ни одна не дублирует B. Reuse/extend четырёх зарегистрированных механизмов, SessionEngine — композиция их owners, не самостоятельный новый L1. Не вводить собственную карту/роутер. Remote не проверялся. Перед реализацией повторить Consistency Gate, проверить актуальные локальные изменения и закрытие зависимости.

## Acceptance Criteria

Сценарии [DR-1D](../../docs/requirements/DR-1D.md#измеримые-критерии-dr-0105-и-dr-12-proposed) и согласованные L3 — источник норм; нижеследующие AC задают проверяемые выходы именно B. Отсутствие hardware не препятствует unit gates и не означает hardware PASS.

- AC-01 (CORE_UNIT): маршрут одной цели и нескольких сегментов валиден; префиксные суммы 16/168/261 → 0/16/184/445 м; неизвестный тип, отсутствующие/неположительные/нечисловые длины не активируются; невалидная команда не меняет прежний snapshot. Действие в начале сегмента, конечная цель отдельно. D1-I03, core-часть I02.
- AC-02 (CORE_UNIT): при 36 км/ч за 10 с с допустимым synthetic gap — 100 м; линейный 0→36 км/ч за 10 с — 50 м; ноль — 0 м. Разбиения профиля, duplicate/out-of-order, сброс счётчика/смена источника без двойного счёта; ошибка в аналитических fixtures не более 0,001 м. D1-V01/V02.
- AC-03 (CORE_UNIT): по полному raw 9,8 км и референсу 10 км вычислить k=10/9,8, повторная калибровка не умножает k повторно; прерванная, нулевая или неподходящая сессия сохраняет старый профиль. Новое k только для будущих интервалов. D1-V04 software portion; независимый holdout на автомобиле — I.
- AC-04 (CORE_UNIT, CORE_DETERMINISM): synthetic S=1 с, G=2 с и S=G, обе границы ±1 ns, sample/timer в обоих sequence, старый timer и duplicate/invalid/delayed, disconnect/timebase reset. Stale без gap не ломает непрерывную допустимую трапецию, confirmed gap не чинится свежей скоростью; первый отсчёт база, второй известный путь. Direct counter только при подтверждённой в fixture непрерывности. Возраст/connection/completeness/progress quality различимы; таймер качества работает без нового observation; не обещать automatic off-route detection. D1-Q01–04.
- AC-05 (CORE_UNIT): одиночная цель 10 км и путь 8,2 км → остаток 1,8 км; точная граница, overshoot, несколько целей за шаг; 2100→400 м → 3 logical crossings по убыванию threshold и 1 актуальный voice intent, без дублей при остановке/повторе. Старт ближе порога — start policy, не ложный crossing. Конечная цель не запускает новую автоматически. D1-G01–04.
- AC-06 (CORE_UNIT): команда reanchor сохраняет physical path/k/маршрут, обновляет progress. 0→20 м/с за 2 с, отметка 100 м при t=1 с → physical=20, progress=115 м; границы 120/100 м; при нескольких командах последняя по sequence; gap через отметку оставляет UNCERTAIN. Reanchor назад создаёт новый cycle с будущими порогами, повтор/restore не перевзводит; forward correction не генерирует crossing от перестановки. D1-G04, Q03; disk restore и UI в D/F.
- AC-07 (CORE_DETERMINISM): одна идентичная нормализованная последовательность + configuration + initial state даёт тот же порядок/ID и результаты при разных темпах подачи, включая таймеры, reject, reanchor. Разбиение линейного профиля даёт тот же measured path/progress и логические crossing IDs; голосовые intents могут отличаться. Host JVM unit tests без Android API, сети, телефона, системного времени и OBD. D1-C01/C02; Android и файловый replay отдельно в D/F/I.
- AC-08 (QUALITY, LOCAL_FULL): code/test coverage реальных production paths и согласованные проверки A, включая dependency boundaries; обязательные инструменты не скрыты под skip. Выполнить локальный Full для актуального scope после закрытия A, сохранить реальные compact reports с revision/config/commands. Серверный CI, если требуется согласно принятому workflow, по отдельному разрешению и gate I; не заменять hardware/software acceptance.

## Plan

1. Принять task scope/AC и применимые L3 и ADR-001 (принцип одометрии; фактический источник gated), уточнить оставшиеся детали command errors, serialized value model и resource bounds по применимости. Зависимость A должна быть CLOSED. Отдельное разрешение на код и локальные проверки.
2. Реализовать route model/validation и normalized event model, затем pure odometry/quality, guidance и session composition маленькими проверяемыми шагами; добавить fixtures совместно с механизмами.
3. Проверить CORE_UNIT/CORE_DETERMINISM и QUALITY/LOCAL_FULL. При недоступной проверке указать фактический blocker, не повышать verification. Обновить L2 ссылки на фактические L4 code/tests, проверить архитектурную полноту, scope и DoD.

## Architecture Coverage

CHANGE · PASS. Для measurement-coordination, vehicle-odometry, route-input и navigation-guidance сверены L1 SYSTEM_MAP и L2/L3 в Scope. L4: SessionEngine сериализует вход, SessionReducer проверяет время, MeasurementUpdate соединяет интеграл и guidance. В каждом L2 указаны Kotlin-файлы, тесты и [evidence](evidence/CORE.md). Механизмы остаются Partial за пределами JVM P0-B. Отдельная приёмка владельца ожидается.

## Result

AC-01–08 реализованы и проверены локально. [Итоговые отчёты](evidence/CORE.md). Владелец принял результат 2026-12-30.

## Решение владельца / next action

2026-12-28 владелец принял TODO_003, AC-01–08, применимые L3 и принцип одометрии ADR-001. [Граничные правила](../TODO_001_INITIAL_DESIGN/TODO.md#консенсус-chatgptcodex-граничная-семантика-p0-b-2026-12-28) действуют. Типизированные коды ошибок команд, явные типы и единицы, проверка конечности и переполнения обязательны. Для AC-05 синтетический профиль 20 м/с × 85 с при G=90 с. Реализация разрешена после закрытия TODO_002.

## REVIEW_004 · повторная проверка

[REVIEW_004](../../reviews/REVIEW_004_P0_B_CORE/REVIEW.md) RED на 8e2af4e. Прежняя проверка покрывала исходный набор AC. Три замечания отслеживаются здесь по итогам независимой перепроверки. IndependentBoundaryTest и LifetimeTest расширяют CORE_UNIT и CORE_DETERMINISM. Для чистого эталона после OffRoute нужна новая поездка с prepare и Start, сохранение профиля остаётся за внешним слоем.

## Приёмка владельца

2026-12-30 владелец принял P0-B на cdc1d0fe527f38be6b5d4f7e94b9e7d35575959e и поручил переход к P0-C. [REVIEW_005](../../reviews/REVIEW_005_P0_B_RE_REVIEW/REVIEW.md) подтвердило устранение всех блокеров. [Итоговые проверки](evidence/ACCEPTANCE.md).
