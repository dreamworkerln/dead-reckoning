# DR-1D/P0 — модель выполнения и границы модулей (L3)

- Design: Draft
- Implementation: Planned
- Verification: Not tested
- Scope: первый шаг технического проектирования P0, общая модель исполнения live / replay / simulation. Не разрешение на написание кода. Владелец 2026-12-27 принял последовательную event-driven модель с одним владельцем состояния и независимым I/O, затем уточнил разбиение до трёх Gradle-модулей. Конкретный API, форма запуска, параметры остаются Draft.

## Границы модулей

Границы трёх модулей приняты владельцем в scope TODO_002 P0-A; это разрешение на wiring инфраструктуры, не принятие всех последующих API.

Зависимости `app` → `navigation-core` и `host-tools` → `navigation-core`; обратных зависимостей и связи app ↔ host-tools нет. Предлагаемая структура (имена пакетов рабочие, не требование к числу классов):

```text
navigation-core/            Kotlin/JVM
  measurement/              normalized inputs, ordering, quality
  obd/                      shared pure ELM/OBD parser, transaction/poller state and effects (H1)
  odometry/                 direct counter / speed integrator, scale
  route/                    canonical route, import parsing, editor/validation
  guidance/                 navigation state, threshold events, re-anchor
  session/                  state and processing of session input events
  recording/                recording schema / replay event decoding
  simulation/               synthetic source, separate ground truth
  src/test/                 JVM tests, host replay/simulation tests
app/                        Android
  obd/                      Android byte transport and execution of shared OBD effects
  sensors/                  optional Android measurement adapters
  runtime/                  foreground service, workers, session dispatch
  storage/                  local files, quotas, export
  ui/                       control, route editor, state presentation
  audio/                    TTS / notification delivery
host-tools/                 Kotlin/JVM executable for Linux
  cli/                      command parsing and dispatch
  runtime/                  host event loop, file/time adapters
  diagnostics/              host byte transport, shared OBD effect runner, diagnostic commands
```

2026-12-28 владелец принял [H1](../systems/vehicle-odometry.md#архитектура-общего-obd-ii-адаптера-h1): ELM/OBD parsing, transaction/poller policy и абстракция effects — общий pure JVM logic; платформы исполняют I/O и планируют таймеры по shared policy, без дублирования алгоритмов. Navigation session получает только нормализованные measurements/quality, не ELM bytes.

Это логические пакеты в `src/main/kotlin/<package>/`, а не отдельные Gradle-модули и не указание создать папки сейчас. UI, Bluetooth, HTTP/HTML retrieval, Android services/permissions, file I/O и TTS находятся за пределами вычислительного ядра. Чистое ядро разбирает уже полученные данные импорта, не открывает сетевые соединения. JVM host harness использует те же модели, engine, replay и simulator, с собственными адаптерами времени и файлов; не требует Android SDK или подключения к автомобилю для выполнения тестов логики. Фактический способ запуска Gradle/JVM, SDK, библиотеки сериализации и coroutine runtime уточняются отдельно. Владелец отдельно уточнил наличие самостоятельного Linux-симулятора и CI/тестирования/статанализа/метрик. Владелец согласовал отдельный запускаемый `host-tools` Kotlin/JVM CLI для симуляции, replay и диагностики, зависимый только от того же navigation-core. Одна реализация генератора, нормализации, session engine, odometry и guidance компилируется для JVM и Android; host и Android runtime не дублируют алгоритмы. Вопрос обсуждения quality gates и CI включён в техническое проектирование до реализации.

## Самостоятельная Linux-оболочка (согласовано)

`navigation-core` — одна библиотека на Kotlin/JVM, без Android API, а не отдельный процесс в Android. Linux `host-tools` загружает библиотеку в собственном JVM-процессе, Android включает библиотеку в APK и выполняет на ART в процессе приложения/его navigation service; едины исходники и логика, не обязательно бинарный артефакт. P0 предусматривает Linux LIVE/SIM/REPLAY через CLI и локальный JSONL API: команды, измерения, immutable snapshots, domain events, диагностика. Linux LIVE использует отдельный Bluetooth/ELM адаптер I/O с тем же общим контрактом, transport Classic/BLE проверяется на существующем устройстве; реальные OBD-тесты требуют отдельного разрешения. Qt/C++ GUI может быть отдельным клиентом JSONL процесса позже, без JNI, копии ядра или Android Studio. Qt не входит в P0. Точные схемы сообщений, запуск, ACL/локальный transport, таймауты/корреляция/ограничения и отмена требуют техпроектирования.

В Android SIM и Linux SIM один и тот же generator принимает один сценарий. Мост внешних виртуальных измерений Linux → Android не требуется для согласованного начального P0, может быть добавлен позже. Linux и Android в LIVE/SIM/REPLAY используют тот же session engine. Не обещать аппаратную совместимость Linux Bluetooth до практического preflight.

## Согласованный принцип: один владелец навигационного состояния

Не выполнять расчёт прогресса непосредственно из Bluetooth callback, датчиков, UI или TTS. Выбрать единый последовательный обработчик событий активной сессии, который один изменяет её состояние. `SessionEngine` — рабочее имя композиции существующих механизмов, а не новый независимый механизм; интегратор, coordinator и guidance сохраняют свои границы владения. Предлагаемый абстрактный вызов `accept(event) -> snapshot + domainEvents`; один вход может дать ноль или несколько событий. Внутри — синхронные короткие вычисления без ожидания ввода/вывода или системных часов. Не требуется отдельный OS thread для каждого вычислителя; внешняя Android-обвязка может реализовать последовательный dispatcher на корутинах, JVM — простым циклом. Выбор конкретного primitive позднее.

```mermaid
flowchart TD
  A[Live OBD and optional sensors] --> Q[Bounded input dispatcher]
  B[Replay source] --> Q
  C[Synthetic source] --> Q
  U[User commands / logical timer events] --> Q
  Q --> E[Single-owner session engine]
  E --> M[Measurement coordination]
  M --> O[Vehicle odometry]
  O --> G[Navigation guidance]
  E --> S[Immutable snapshots / domain events]
  S --> UI[UI]
  S --> V[TTS / notifications]
  Q --> R[Asynchronous recorder]
  S --> R
```

Ровно один выбранный источник `LIVE`, `REPLAY` или `SIMULATION` на сессию. Дополнительные Android sensors в LIVE — независимые источники расширенной записи в DIAGNOSTIC, не вход в DR-1D. `RELEASE`, `RELEASE_RECORDING` и `DIAGNOSTIC` — независимая настройка политики диагностики, не варианты времени/источника/сборки; единственная модель навигации. Симулятор и replay не подключаются к ECU; synthetic ground truth не используется для расчёта. Возможное переключение режима завершает текущую сессию, отменяет старые callbacks и создаёт новую identity. Критерий: одинаковые входы, конфигурация и логическое время → идентичные вычислительные результаты для каждого источника.

## Логический вход и время

События (имена концептуальны): SpeedObservation, DistanceCounterObservation, SourceStatus / Gap, TimeAdvance / timeout, Start / Stop, SelectRoute, Reanchor, CalibrationCommand. Измерения IMU/GNSS могут записываться отдельно в DIAGNOSTIC; будущая интеграция использует [measurement contract](MEASUREMENT_CONTRACT.md). Любой вход содержит identity сессии/источника, sequence, исходную временную отметку и согласованное логическое время в наносекундах; у команды — время её принятия. В LIVE использует монотонный clock внешней среды, для JVM подменяемый clock. UTC — метаданные, не расчёт. UI refresh не продвигает логическое время ядра. Истечение срока валидности скорости передаётся явным TimeAdvance/timeout даже при отсутствии новых наблюдений. Pause/ускорение replay/simulator меняют только wall-clock темп; логическое время не пересчитывается под темп исполнения.

Coordinator нормализует измерения, проверяет timebase/sequence, валидность и поздние данные. Стабильный sequence принятия + логическое время определяют порядок исполнения, включая команды, timeout, reset и события отказа. Reorder horizon и правила обработки поздних событий уточняются после теста источника; не сортировать задним числом уже обработанные команды. Не интегрировать отрицательные интервалы или ссылаться на будущие отсчёты. При разрыве не выдавать вымышленную нулевую скорость. Recorder в диагностическом профиле для воспроизведения фиксирует исходные события, решение о принятии/отбрасывании, порядок обработки, таймеры, команды и конфигурацию; режим точного replay повторяет принятый поток, а offline reprocessing сырых данных при иной политике — отдельный эксперимент. RELEASE не создаёт журнал; RELEASE_RECORDING сохраняет основные метрики (TBD), пригодность для replay зависит от их состава. Checkpoint активной поездки отделён от журнала; см. [recorder-replay](../systems/recorder-replay.md#восстановление-активной-поездки).

### Порядок событий и таймеры P0-B (согласовано 2026-12-28)

Один последовательный обработчик принимает события в порядке логического времени и sequence принятия. В LIVE не ждать искусственного закрытия группы событий одного timestamp; replay должен воспроизводить точный принятый порядок, включая таймеры, а не переупорядочивать историю. Идентификатор сессии и поколение последнего принятого измерения защищают таймеры freshness/gap от старых callbacks: несовпадающее поколение или завершённая сессия — no-op. Если на границе freshness новое валидное наблюдение обработано первым, старый таймер ничего не меняет; если expiry первым, stale наблюдаем до принятия свежего. Обе последовательности самостоятельны и детерминированы. UI/TTS может коалесцировать переходы, но не терять предусмотренную диагностическую трассу. Координатор проверяет реальный возраст наблюдения относительно времени принятия, не освежая состояние устаревшим пакетом. При advancement логического времени учитывать deadline даже если физический timer запоздал; не принимать поздние наблюдения задним числом для отмены подтверждённого gap. Конкретный hardware reorder horizon остаётся gated. Правила S/G — [vehicle-odometry](../systems/vehicle-odometry.md#свежесть-и-разрыв-p0-b); порядок применяется также к калькуляции/командам reanchor. Остальные части API сохраняют Draft.

## Границы I/O, ресурсы и состояние

Bluetooth запросы/ответы, файловая запись, голос и UI исполняются вне навигационного обработчика. Входные и выходные очереди ограничены, метрики потерь и backpressure не скрываются; потерю измерения отражать как gap/деградацию, команды остановки/управления нельзя молча терять. Политика приоритета команд и безопасной доставки gap при переполнении, размеры очередей и частоты — открытые параметры. UI читает последнее неизменяемое состояние (промежуточный экран можно пропустить), а логические события предупреждений имеют собственную идентичность; в записывающих профилях сохранять согласно политике записи независимо от пропуска кадра UI. Устаревшие голосовые подсказки не озвучивать. Остановка источника отменяет I/O и таймеры; при включённой записи writer завершает файл либо ставит incomplete; поздние callbacks прежней session ID игнорируются. Отказ записи не должен останавливать навигацию. Процедура безопасного закрытия и состояние процесса после crash уточняются отдельно.

## JSONL API P0 (проект вопроса №9)

2026-12-27 владелец согласовал направление вопроса №9: JSON/JSONL, локальный stdin/stdout API, общий typed command/event contract, deterministic replay и разделение режимов. Точная схема, ограничения и реализация остаются Draft. Для Linux `host-tools` предложен локальный дочерний процесс с JSONL через stdin/stdout: stdout только машинные ответы/события, stderr только служебные сообщения по политике профиля, без телеметрии в RELEASE. Это позволяет Python/CLI/позднему Qt клиенту управлять одним ядром без сети. В Android тот же typed command/event contract используется внутри процесса; доступный извне TCP/HTTP/socket server не нужен P0, внешний поток Linux → Android ранее исключён. Экспорт/импорт записи вручную, SIM/REPLAY доступны без оборудования. Не давать произвольного shell/ECU write/AT passthrough посредством навигационного API.

Версия API независима от версии recording/route/scenario. JSONL UTF-8, один объект на строку: `v`, `type`, `id` запроса, `command`, `args`; ответ с тем же `id`, явным ok/error code, событие с session/sequence/logical time/payload независимо от request-response. Handshake hello/status сообщает версии, capabilities и mode; команды selectRoute/start/stop/status/reanchor, SIM load/start/pause/resume/step/speed, REPLAY load/start/pause/resume/step/speed — рабочие названия, не окончательная схема. Доступность проверять по текущему режиму/состоянию, не подключаться к автомобилю из SIM/REPLAY. Не смешивать управление скоростью машины в сценарии и коэффициент воспроизведения времени. Успешный ответ означает принятие/результат конкретной команды, не факт внешнего hardware действия без завершённого evidence.

Один последовательный владелец, ограничение размера строки/очередей, корреляция и таймаут клиентских запросов, явная отмена/stop, EOF graceful close. Дублированный request ID не повторяет побочный эффект в текущем соединении (ограниченная история ID; истёкший ID не считать безусловно новым при повторе). Ошибочные версии/поля/команды возвращают структурированную ошибку, не меняют навигационное состояние. Snapshot может coalesce для медленного клиента, логические события не терять молча; при переполнении сообщить о разрыве и потребовать пересинхронизацию либо закрыть клиент. API — временный поток, не скрытый писатель поездок; сохранение управляется профилем. Проверить transcript в автоматических тестах, совпадение команды/ответа, отмену, версии, backpressure, teardown, одинаковые результаты Linux/Android. Точные лимиты и типы согласуются при реализации; формат записи — [recorder-replay](../systems/recorder-replay.md#форматы-поездки-p0-проект-вопроса-9).

### Виртуальное время и оболочки CLI P0-C (согласовано 2026-12-28)

Один virtual clock обслуживает движение, delivery, команды и таймеры. Real-time `rate=1`, положительный finite множитель и `max` (без wall-clock ожидания) изменяют только темп исполнения; CPU overload может замедлить исполнение, не пропускает logical events ради catch-up. `pause` замораживает логическое время, `resume` продолжает без catch-up за время паузы; `step` в PAUSED обрабатывает одно следующее запланированное логическое событие, включая delivery/таймер/transport transition, при необходимости продвигая clock до него. Порядок при равных timestamps детерминирован; после step остаётся PAUSED. `stop` отменяет pending deliveries/timers без фиктивного zero/EOF sample; control/EOF обслуживать между bounded batches даже на max. Повторный запуск требует новой сессии/явного reset. При естественном конце сценария не создавать observations после duration, ограниченно обработать pending deliveries, отметить FINISHED; отдельно учитывать непокрытый хвост и не экстраполировать truth. Расчётное TARGET_REACHED не прекращает SIM автоматически; one-shot runner явно завершает свою сессию, persistent API различает FINISHED и lifecycle поездки.

Две оболочки `host-tools`: one-shot `sim run` для человека/CI и долгоживущий `api` с локальным JSONL stdin/stdout для внешнего клиента. Обе используют общий generator, scheduler, session engine и typed command/event contract; Android позднее тот же generator/typed API внутри процесса. Никаких network server, реального ECU в SIM, второй модели на Python или интерактивного управления скоростью автомобиля в P0-C. Успешное выполнение сценария не равно успешному навигационному результату; stdout API — временный поток, не persistent журнал. Имена команд, точная schema, limits и exit codes проектируются отдельно.

### JSONL RPC v1 (согласовано 2026-12-28)

Владелец принял предложенный JSONL API и уточнил автоинкрементный Long ID у клиента. Это локальный RPC поверх JSONL с собственными envelopes, не обещание wire-совместимости с JSON-RPC 2.0.

**Wire:** UTF-8, одна JSON object на строку (LF, допускается CRLF), stdout API только JSONL, stderr служебные сообщения по политике профиля. Без сети, shell/ECU passthrough, автоматической выгрузки/журнала. API v1 независимо от scenario/route/recording versions. Strict JSON, no duplicate keys/nonfinite numbers, unknown command/fields/version — явная ошибка, не частичное применение. Handshake hello перед другими командами; version mismatch ответ/закрытие без выполнения. Время monotonic/session-relative ns передавать decimal string во избежание потери целых через JS; дистанции SI finite number, unknown value null с quality/status, не фиктивный ноль. Примерные wire envelopes:

```jsonl
{"v":1,"type":"request","id":1,"command":"hello","args":{}}
{"v":1,"type":"response","id":1,"ok":true,"result":{"apiVersion":1,"modes":["SIM"],"scenarioVersions":[1],"routeVersions":[1]}}
{"v":1,"type":"request","id":2,"command":"sim.load","args":{"path":"scenarios/urban-trip.json"}}
{"v":1,"type":"response","id":2,"ok":true,"result":{"scenarioId":"urban-trip-001","durationMs":220000}}
{"v":1,"type":"request","id":3,"command":"route.select","args":{"path":"routes/demo.json"}}
{"v":1,"type":"response","id":3,"ok":true,"result":{"routeId":"demo","distanceM":1100}}
{"v":1,"type":"request","id":4,"command":"sim.start","args":{"rate":"max"}}
{"v":1,"type":"response","id":4,"ok":true,"result":{"sessionId":"sim-1","simState":"RUNNING"}}
{"v":1,"type":"event","eventSeq":1,"event":"navigation.crossing","sessionId":"sim-1","logicalTimeNs":"90000000000","payload":{"targetId":"turn-2","cycle":1,"thresholdM":500,"remainingM":490}}
{"v":1,"type":"request","id":5,"command":"sim.step","args":{}}
{"v":1,"type":"response","id":5,"ok":false,"error":{"code":"INVALID_STATE","message":"step requires PAUSED"}}
```

Это иллюстрация envelope, не настоящий transcript или обещание конкретного crossing timestamp данного профиля. У каждого request ровно один коррелированный ответ на попытку обработки (при живом соединении); доменные events асинхронны и могут идти до/после response. `ok` подтверждает выполнение/принятие соответствующей команды, `sim.start` не обещает завершение. `eventSeq` монотонен в рамках соединения, отличен от core input/domain sequence/alert IDs, которые передаются отдельными полями при необходимости; одинаковое логическое время не означает одинаковые события. Ошибку нераспознаваемой строки выводить как protocol.error без id, oversized line закрывает соединение с явным failure, не пытаться бесконечно дренировать stdin.

**Команды:** `hello`, `status`, `route.select`, `sim.load`, `sim.start` (rate: number >0 либо "max"), `sim.pause`, `sim.resume`, `sim.step`, `sim.setRate`, `sim.stop`, `nav.reanchor` (валидный waypoint либо targetId+remainingM, не скрытая смена маршрута), `shutdown`. `hello/status` возвращают capabilities, версии, выбранный route/scenario, simState, lifecycle, logicalTimeNs, quality/progress и фактические negotiated limits; до появления текущих данных null/отсутствие с понятной семантикой. Load/select только вне активной сессии, атомарно после проверки ограниченного локального regular file; invalid не заменяет прежний snapshot. Paths только локальные, без URL/pipe/device. `sim.start` создаёт новую session, `sim.stop` отменяет source/timers и явно завершает принадлежащую SIM поездку (включая уже FINISHED); natural FINISHED отдельное событие, не подмена trip lifecycle. Mode LIVE/REPLAY до H/D — unsupported. `shutdown` завершает сессию и процесс, EOF — эквивалентное graceful close в рамках bounded timeout.

**Идентичность и повторы:** клиент назначает автоинкрементный `Long id` локально, начиная с 1 для hello. Wire id — положительный строго возрастающий JSON integer для новых команд в одном соединении; диапазон 1..9007199254740991 (safe integer для будущих JS-клиентов), внутри Kotlin/JVM `Long`. На достижении предела — новая сессия соединения, не wrap; retry использует прежний ID. Server не выдаёт IDs запросов; high-water mark + bounded cache ответов последних 256 IDs. Retry того же id с тем же payload возвращает прежний результат без повторного side effect; при pending дождаться существующего результата, conflicting payload — `ID_CONFLICT`, истёкший ID <= high water — `ID_EXPIRED` (никогда не выполнять как новый). На client timeout повторять тот же ID или проверять status, не считать таймаут отменой. Новый subprocess — новое соединение, не обещаем exactly-once между перезапусками. Версия и id валидируются отдельно от command; parseable valid id может потребляться ошибочным запросом, retry возвращает ту же ошибку. Не хранить бесконечно историю команд.

**События и backpressure:** `session.started/ended`, `sim.state/finished`, `navigation.crossing`, `navigation.targetChanged/targetReached`, `measurement.qualityChanged`, `navigation.reanchored`, `snapshot` (coalescible). Ground truth только явно synthetic SIM status/summary, не core input. Поток не обязан содержать все raw OBD samples; transient API не есть recording. Logical domain events не coalesce; ограниченная очередь, overflow — явная ошибка/разрыв с resync/закрытием, а не silent drop. Если stdout полностью блокирован, завершить с nonzero/I/O error по deadline; не обещать доставку terminal marker в уже не читаемый pipe. Отдельный writer и bounded batch обработки, чтобы reader/control/stop не зависели от wall-clock pacing. Не менять core state при ошибках API; не загружать произвольные shell commands. Snapshot и response указывают актуальное состояние, status не генерирует измерения.

**Стартовые resource limits (согласованы 2026-12-28):** JSONL line <=1 MiB в UTF-8 (без terminator), не более 64 pending requests, 256 cached replies с общим budget <=8 MiB (при вытеснении ID_EXPIRED), event queue <=1024 entries/4 MiB whichever first, I/O stall timeout 5 с, grace close до 2 с best effort; превышение явный отказ/разрыв. Handshake сообщает фактические лимиты. Файл сценария <=4 MiB, route <=16 MiB; отдельные структурные ограничения сценария (duration, count, pending deliveries, faults, seed/PRNG/rounding) уточнить C5. Не загружать большой route одним JSONL сообщением; обычная передача локального path достаточна для совместного subprocess. Default one-shot success exit 0 only for completed execution, input error 2, execution/I/O failure 1, interrupted run 130; fault expected и UNCERTAIN не сами по себе ошибка исполнения. Не делать ложный PASS: AC сравнивают domain assertions/ground truth отдельно.

**Проверки:** transcript fixtures request/response/event correlation, invalid version/fields/ID, duplicate/retry/expired/conflict, timer sequence deterministic at different rates, pause/step, stop/shutdown/EOF, overlimit input and non-reading client, no real ECU/socket server, CLI exit codes distinct from domain state. Дополнительные payload/state/error enums и структурные лимиты сценария уточнить до implementation, не заявлять реализованность без тестов.

## Альтернативы и критерии проверки

Отклоняем конкурирующее изменение состояния в callbacks разных потоков (сложность race, невозможность надёжного replay), и UI-driven tick как главное время интеграции (зависимость от частоты экрана/фона). Отдельно обсуждается точная стратегия приёма событий, не преждевременно выбирается mutex/actor library. Проверить последовательность и deterministic replay на одинаковых входах, независимо от скорости, состояния экрана и платформы; явные gaps, timeouts, дубликаты, повреждённые timestamp, cancel и очередь на маленьком искусственном лимите; подтверждённый маршрут, ручная привязка без сброса одометрии; после режима SIM не должно быть обращения к физическому ECU. Никаких production тестов ещё нет. Применимые [DR-1D D1-*](../../requirements/DR-1D.md), [measurement-coordination](../systems/measurement-coordination.md#l3-measurement-coordination), [android-runtime](../systems/android-runtime.md#l3-android-runtime), [recorder-replay](../systems/recorder-replay.md#l3-recorder-replay), [trip-simulator](../systems/trip-simulator.md#l3-trip-simulator). Связано с [ADR-003](../../adr/ADR-003-portable-core-replay.md).

### C5 · решение 2026-12-30

Для P0-C применять [сценарий SIM v1](../systems/trip-simulator.md#сценарий-sim-v1-принято-2026-12-30) с принятыми C4 лимитами и profile timing. В status и summary время доставки finishedAtNs отдельно от cutoffNs наблюдения. При отсутствии принятых данных cutoffNs и соответствующая дистанция null. Пакеты от предыдущего подключения не применять.

### P0-C · уточнения после REVIEW_006

В SIM поле quality.complete относится к пути с начала профиля до cutoffNs. Для полноты нужны firstObservedNs=0 и непрерывность пути по правилам P0-B. До первого принятого наблюдения firstObservedNs и cutoffNs равны null. Для неполного пути errorM равен null. Поля firstObservedNs и cutoffNs используют время наблюдения в наносекундах (decimal string). Доставка t=0 с допустимой задержкой сохраняет начало покрытия. Остаток tailM после cutoff показывается отдельно.

Пауза принадлежит одной сессии. Изменение rate и одиночный шаг приостанавливаемой поездки сохраняют паузу, sim.start создаёт новый отсчёт. Ошибка записи события прерывает соединение, отменяет поездку и исключает повторное использование истории соединения. Ошибка чтения локального файла допускает дальнейшие команды.
