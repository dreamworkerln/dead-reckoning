# Android runtime / UI / Bluetooth and sensor adapters

## L2 android-runtime

- Design: Draft
- Implementation: Planned
- Verification: Not tested
- Scope: Android runtime / UI / Bluetooth and sensor adapters; предлагаемый механизм, до реализации.

### Purpose and capabilities

Управление поездкой, подключение, Android measurement collection, отрисовка и голос/notification с выключенным экраном.

### Owner and boundaries

Android service / UI boundary; владеет permissions, lifecycle, I/O adapters и выдачей уведомлений. Фактических исходников пока нет.

### Interfaces

Android/Bluetooth callbacks, user commands ↔ timestamped measurements/state/events; core интерфейсы не используют Android типы.

### Reuse / extension points

Kotlin + Jetpack Compose предложены; Android SDK virtual sensors и LocationManager; transport adapters по фактическому устройству.

### Architecture references

Требования: DR-05 — [REQUIREMENTS](../../REQUIREMENTS.md). Общие инварианты: [Measurement contract](../contracts/MEASUREMENT_CONTRACT.md).

| Role | Reference |
| --- | --- |
| Specification | [L3 android-runtime](#l3-android-runtime) |
| Specification | [P0 execution model](../contracts/P0_EXECUTION.md) |
| Source | None: реализация отсутствует |
| Tests | None: тесты ещё не созданы |
| Evidence | None: проверки поведения не проводились |
| ADR | [ADR-003](../../adr/ADR-003-portable-core-replay.md) |

## L3 android-runtime

Черновой технический контракт; статусы и scope общие с L2. До реализации уточнить и согласовать API, параметры и критерии.

### Lifecycle

Подключение адаптера и старт поездки — явные действия. Foreground service для длительной поездки с корректным service type/permissions под выбранный SDK, видимым уведомлением и возможностью остановки. Раздельные состояния connected/collecting/paused/disconnected/failed; контролировать cancellation, timeout, reconnect с ограниченным backoff, освобождение Bluetooth, sensors и записи. Не обещать фон при всех ограничениях Android/OEM; проверить экран off, process death, power restrictions, permission revoke. При незавершённой поездке восстанавливать checkpoint по [recorder-replay](recorder-replay.md#восстановление-активной-поездки). GPS/IMU записываются в DIAGNOSTIC по доступности/разрешениям, не обязательны для 1D. Не посылать ECU команды записи. Начальный Android SDK baseline и политика обратной совместимости — [BUILD](../../development/BUILD.md#android-sdk-p0); точные зависимости и проверки пока открыты.

### Android lifecycle и foreground service

2026-12-28 владелец согласовал F2.

Reuse/extend существующего owner android-runtime; адресная проверка app/src показывает только MainActivity build smoke и manifest, Android Service ещё нет. Не менять core, transport или recorder contracts и не добавлять второй navigation engine.

- LIVE: явный start из видимой Activity после проверки маршрута, runtime profile и применимых разрешений. Service владеет временем жизни одной активной сессии, transport, адаптерами, отменой, delivery и координацией checkpoint/recorder; алгоритмы и запись принадлежат соответствующим общим модулям. Activity подписана на immutable snapshot и посылает команды, не запускает вторую поездку при recreation/rotation. При home, блокировке экрана и уничтожении Activity активная сессия продолжается, пока ОС позволяет работу service. Повторный вход присоединяется к существующей сессии. Нет гарантии пережить OEM restrictions/kill; swipe recents проверить на телефоне. Никакого автоматического запуска после boot/kill.
- Для реального Bluetooth ELM327 — FGS type connectedDevice, FOREGROUND_SERVICE + FOREGROUND_SERVICE_CONNECTED_DEVICE, BLUETOOTH_CONNECT и BLUETOOTH_SCAN только при необходимости поиска; запрашивать runtime permissions по фактической операции. DIAGNOSTIC с реально включённым GNSS: дополнительно location type и соответствующие FGS/location permissions, начинать из видимого приложения; не запрашивать ACCESS_BACKGROUND_LOCATION по умолчанию. При denial/revoke/Bluetooth off показать состояние, отменить затронутый I/O, не подставлять измерения; loss/gap по core. Ограниченный последовательный reconnect с backoff, timeout и cancel, точные параметры в hardware preflight H.
- Постоянное системное уведомление LIVE: состояние поездки и подключение, ближайший манёвр при валидном progress, открытие dashboard, явное действие остановки поездки. POST_NOTIFICATIONS (API 33+) запросить по контексту; отказ не равен запрету запуска FGS, но уведомление может отсутствовать в шторке. Показать ограничение в UI, не рассчитывать на notification action при отказе. Не обновлять уведомление на каждом sample; cadence отдельно.
- Явное завершение из UI/notification использует один идемпотентный stop command: прекратить приём, запросить terminal commit по D1, завершить recorder согласно профилю, освободить I/O, убрать notification и завершить service. Системное Stop Android Task Manager/force stop/process death может не вызвать callbacks; это не равнозначно доказанному terminal commit. При следующем ручном открытии предложить восстановление checkpoint D1/отказ, не возобновлять поездку автоматически и не считать пропущенное время/путь измеренными. Отсутствие checkpoint/ошибка сохранения явно отражается. RELEASE не создаёт trip history.
- SIM/REPLAY на F: выполняются в видимом приложении, при уходе из foreground приостановить обработку/логическое время; при возвращении предложить продолжить без интеграции интервала паузы. Rotation не создаёт вторую сессию. Не использовать connectedDevice/location/dataSync формально для симулятора или replay; фон этих режимов — отдельное обоснование, если понадобится. Реальная screen-off проверка LIVE после H; synthetic lifecycle tests не считать hardware evidence.
- FGS сам по себе не обещает CPU wakefulness или отсутствие sample gaps. Screen-off проверка на реальном телефоне: cadence/freshness, пропуски, reconnect, battery; partial wake lock только если измерения обоснуют необходимость, строго в lifetime active I/O, отдельное согласование. Не требовать исключения из battery optimizations по умолчанию.
- Проверки F: Activity recreation/home/return, one session, SIM pause/resume, grant/deny/revoke с test doubles, явный stop и recovery checkpoint; LIVE screen-off/kill/Task Manager stop, actual Bluetooth permissions, OEM power behaviour и батарея — H/I hardware acceptance. Voice/diagnostic collection отдельно F3. Android 16/API 36 первая test platform, согласованная minSdk политика в BUILD; hardware и Gradle не запускались.

Официальные источники Android для выбора API: [FGS types](https://developer.android.com/develop/background-work/services/fgs/service-types), [user stopping](https://developer.android.com/develop/background-work/services/fgs/handle-user-stopping), [notification permission](https://developer.android.com/develop/ui/compose/notifications/notification-permission), [Bluetooth permissions](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions). Точная реализация/manifest остаются на согласовании.

### UI (концепция)

Главный экран: скорость, осталось до манёвра, крупный символ направления, прогресс, статус Bluetooth/качества, оценка погрешности и ETA при валидных данных. Настройки дистанции до начала движения, минимизация взаимодействий в пути; голос/notification. Например 87 км/ч и 1.8 км до поворота — иллюстрация, не зафиксированный дизайн и не реальная точность. Первый PoC — схема/список манёвров с дистанциями, выбор точки открывает увеличенную карточку с кнопкой «Я тут» ([guidance](navigation-guidance.md#ручное-восстановление-по-точке-маршрута)). Позже — визуальная карта с независимой raw DR и map/fused позицией (диагностический режим), неопределённостью и источниками; не представлять условную привязку как истину. Навигационное решение остаётся в guidance/core.

### Навигационный экран без карты

2026-12-28 владелец согласовал F1.

- Main navigation view: крупный указатель следующего манёвра + remaining distance, current observed speed with validity/stale, schematic ordered route below, текущая цель выделена. Optional route remaining/physical measured trip total as separate labels, no false coordinates or ETA without valid speed, no invented numeric confidence. Mode SIM/REPLAY clearly visible distinct from runtime RELEASE/RELEASE_RECORDING/DIAGNOSTIC; connection freshness and route progress quality distinct. UI reads immutable core snapshot and domain events, не интегрирует расстояние/таймеры второй раз. Примерные значения и layout не утверждённые требования к пикселям.
- Схема манёвров — вертикальная последовательность точек (не географическая карта), прошедшие расчётные границы приглушены и могут быть доступны для reanchor, активная/следующая цель prominent; Отображать одновременно расчётную дистанцию от текущего положения до каждой предстоящей точки (основное число, обновляется с progress) и фиксированную длину от предыдущей точки (вторичное число, например «+800 м от пред.»). Пример remaining 350 м, последующие участки 800/2300/550 м: накопленные остатки 350/1150/3450/4000 м, узловые смещения берутся из core snapshot/route, не интегрировать одометрию в UI. Для уже пройденных точек — расчётно пройдена, не отрицательная дистанция до предстоящего; при UNCERTAIN остатки помечать как недостоверные/последние сохранённые, не изображать точную позицию. Две дистанции обязательны; конкретный формат отображения и пиксельный layout оставить реализации. При выборе точки открыть увеличенную карточку с типом/названием и смещением от старта, действие «Я тут». Tap itself does not mutate state; явное подтверждение отправляет reanchor same route snapshot+waypoint identity, не заменяет план/physical path. Пройденные расчётно цели не означают фактический поворот. При сообщённом сходе/lost gap UNCERTAIN, no reliable maneuver prompts, возможность manual reanchor; пользователь безопасно взаимодействует на остановке, не требовать от водителя действий во время движения. Distinct from false automatic off-route detection.
- READY: выбрать/импортировать/создать route, source mode and runtime profile before start; RELEASE default, explicit SIM option (same shared scenario), реальный OBD подключается после H. ACTIVE: glanceable dashboard, schematic, visible stop/end action, no mandatory manual confirmations at each calculated turn. UNCERTAIN: status prominently with explanation and last saved/reference distance not claimed reliable, suppress unreliable commands. TARGET_REACHED: расчётное достижение без auto-end, предложить завершить или correction when safe. ENDED: return to ready, summary only if recording profile or transient live calculation, RELEASE no journal. Restore prompt D before starting new trip. Route editor/library, trip history/export and settings secondary screens, not clutter navigation view.
- F1 scope layout/UI model only; actual notification/voice delivery, Android lifecycle/foreground service/permission handling, diagnostic platform collection and compatibility testing separately F2/F3. Нормы lifecycle и delivery согласуются отдельно. Validate synthetic test traces: READY→ACTIVE→UNCERTAIN→reanchor→TRACKING→TARGET_REACHED→ENDED, selected waypoint before/after current, active point rolls forward by measured progression, actual screen never implies map knowledge or confirmed turn. Full Android UI implemented/tested only by separate F card.

### Голосовые подсказки и диагностическая телеметрия

2026-12-28 владелец согласовал F3.

Reuse/extend Android runtime (lifecycle/delivery, sensor I/O), navigation-guidance (logical alerts/ledger), recorder-replay D3 (storage/trace), existing measurement contract (units/time). App skeleton содержит только MainActivity/manifest; TTS/sensor adapters не реализованы. Не добавлять независимый guidance engine и не вводить IMU/GNSS correction в P0.

**Голос и уведомления.**

- Android TextToSpeech с локальным установленным голосом на языке интерфейса; проверка и короткая пробная фраза до поездки, режим offline (Voice.isNetworkConnectionRequired=false, фактическое испытание без интернета). Нет скачивания/сетевого fallback в поездке. Если voice/engine отсутствует, ошибка init, language unsupported, focus denied — UI показывает деградацию, navigation continues. Настройка mute/voice test независимо от runtime profile. LIVE TTS действует во всех трёх профилях. SIM при realtime 1x — явная опция, по умолчанию silent; ускоренный SIM, step и REPLAY по умолчанию без TTS; host CLI не использует Android TTS.
- Core формирует однократные crossing intents на принятых порогах 2000/1000/500 м, не менять ledger из delivery. Android runtime получает intent + latest immutable snapshot, не проверяет свои пороги. При одновременных crossing сохранить все logical events по D, произнести не более одного актуального для текущего target/cycle при валидном progress, с оставшейся оценочной дистанцией на момент отправки (округление presentation). Не выдавать инструкцию на уже расчётно пройденный манёвр; никаких новых порогов или подтверждения фактического поворота.
- Кандидат bounded scheduler: один активный utterance + один pending, latest eligible maneuver заменяет менее актуальный; priority quality lost/critical guidance warning > valid current maneuver > informational status. Не произносить снова одно и то же состояние по каждому sample/reconnect attempt; переходы качества distinct. При UNCERTAIN/reanchor/target change/stop/mute инвалидировать устаревшие pending и остановить активную неверную подсказку (старая уже услышанная часть не отзывается). Перед speak повторно проверить trip/target/cycle/quality, proposed lifetime maneuver intent 5 с wall monotonic от receipt; если устарел — drop, без ретроспективной озвучки. При новом eligible intent не прерывать более приоритетное предупреждение потери качества; не блокировать core. Ограниченный watchdog TTS, candidate 10 с на utterance, поздние callbacks игнорировать по generation/ID; точные timeout/формат фраз проверить экспериментально.
- AudioAttributes USAGE_ASSISTANCE_NAVIGATION_GUIDANCE + CONTENT_TYPE_SPEECH; кратковременный audio focus через AudioFocusRequest, кандидат GAIN_TRANSIENT_MAY_DUCK, освобождение сразу после utterance/cancel/failure. Не прерывать звонки и не обходить focus/DND; результат/ducking/маршрутизация зависит от устройства и аудиосистемы. Stop/shutdown освобождают TTS/focus. UtteranceProgressListener даёт observed start/done/error/stop; это не подтверждает, что водитель услышал. DIAGNOSTIC сохраняет delivery trace (intent ID, enqueue/start/done/drop timestamps/reason); RELEASE ничего из него в trip log; RELEASE_RECORDING только принятый D2 aggregate schema, не raw trace.
- Foreground notification update: предложен 1 Гц максимум для периодического обновления, немедленно при важных state/target/quality transitions с coalescing; не делать новое звуковое уведомление на каждом обновлении; отделить visual state от spoken guidance. Пауза/stop F2 отменяют voice.

**DIAGNOSTIC platform collection.**

- Только LIVE + DIAGNOSTIC регистрирует физические Android navigation sensors; RELEASE и RELEASE_RECORDING не запускают IMU/GNSS для P0, не записывают эти потоки. SIM/REPLAY работают с соответствующим synthetic/recorded provenance, не подмешивать физический телефон; live lifecycle/runtime metadata отделены. Никаких platform GNSS/IMU данных на вход DR-1D. Privacy scope D3 (без магнитометра/compass, Wi-Fi/cell IDs, microphone/audio, VIN/credentials и сторонних данных).
- Кандидат requested rates для первого hardware preflight (не hardware guarantees): calibrated accelerometer + gyroscope по 100 Гц; uncalibrated counterparts по 100 Гц при наличии (bias fields отдельно); gravity, linear acceleration и game rotation vector по 50 Гц; barometer 5 Гц; GNSS fixes 1 Гц request, 5–10 Гц отдельный capability experiment; satellite status/raw GNSS measurements на поддерживаемой системной cadence. Battery/thermal/screen/permission lifecycle transitions и начальное состояние, periodic battery/thermal candidate 10 с при изменении/доступности. Не запрашивать HIGH_SAMPLING_RATE_SENSORS в baseline. Actual rate/jitter/gaps measured, requested != achieved; нет обещания частоты телефона. Rate/stream selection diagnostic setup before run; actual sampling and supported fields recorded.
- SensorManager / LocationManager native APIs, без обязательной зависимости Google Play services; GNSS/GPS provider и доступная system/fused оценка различимы по provenance; системный fused output не независимый ground truth. При denied/revoke/disabled/unsupported stream — manifest status и explicit gap, остальные продолжают. Coordinate/accuracy/raw fields по D3, никаких вымышленных значений. Sensor native frame (phone axes) + sensor metadata, не интерпретировать как car frame и не калибровать на лету; хранить event monotonic ns и arrival monotonic ns в общей epoch, clock mapping/accuracy по measurement contract; UTC только provenance.
- Независимые bounded collectors → общий recorder D3, immutable copy of callback values; не делать I/O на callback/core thread, не писать/flush на каждый sample. Counters per stream, missing/gaps/backpressure, replay-critical core events имеют приоритет; size budget D5 (2 ГиБ diagnostics, 512 МиБ reserve) без auto-delete, на quota/I/O failure видимая неполнота и graceful recorder stop, navigation continues. После first run измерить raw bytes/hour, compressed bytes/hour, CPU/battery и achieved rates; не утверждать заранее сжатие/время записи. Logger не создаёт trip history в RELEASE; active checkpoint отдельно D1.
- F verification: fake TTS callbacks late/error/reorder, max one active/pending, multi-crossing, movement beyond target before speak, quality loss mid-speech, reanchor/stop/restore/no duplicate, focus denial, offline voice absent, notification throttle. Fake platform collectors: profile gate, unavailable/permission loss, timestamp and sequence, bounded pressure and close, no sensor use in core. Real device probe direct permission + offline TTS, actual sensor rates, storage/thermal/battery, screen-off LIVE after H, no claiming hardware from synthetic. Конкретные численные частоты, размеры очереди и timeout остаются стартовыми кандидатами для отдельного подтверждения; принята архитектура ограниченной очереди и политика доставки.

Android API references: [TextToSpeech](https://developer.android.com/reference/android/speech/tts/TextToSpeech), [Voice](https://developer.android.com/reference/android/speech/tts/Voice), [UtteranceProgressListener](https://developer.android.com/reference/android/speech/tts/UtteranceProgressListener), [audio focus](https://developer.android.com/media/optimize/audio-focus), [sensor overview and rate limits](https://developer.android.com/develop/sensors-and-location/sensors/sensors_overview), [sensor/GNSS references](../../references/README.md#android-location-and-sensors).

### Проверка

Instrumented tests и физический телефон/OBD: permissions/grant/deny/revoke, screen off, adapter disconnect/reconnect, stop, process death/recovery, notification/voice delivery, no duplicate alert. Проверить требования Android версии по официальным источникам при выборе SDK; UI не считается полностью реализованным по макету.
