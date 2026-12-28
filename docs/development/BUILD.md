# Build and environment

Заполнить после проверки проекта: поддерживаемые платформы, toolchain и версии,
зависимости/lockfiles, команды configure/build/test/package, режимы сборки,
ограничения среды, runtime/target различия и способ идентификации бинарника.
Если Git SHA/dirty state и build metadata нужны для воспроизводимости,
встраивать/передавать их проверяемым способом, неизвестные значения отмечать
явно. Не выдавать host build за target/hardware verification.

Ссылки на реальные конфиги и скрипты добавлять после проверки пути.
Versioned experiment recipe, build pins и compact results — по [EVIDENCE_POLICY](EVIDENCE_POLICY.md).

Пустой starter: конкретная сборка не настроена. Согласованы Kotlin/JVM navigation-core и host-tools, Android app; [проект CI/quality gates](TESTING.md#p0-quality-gates) предусматривает локальные и серверные профили, точные версии toolchain, Gradle wrapper, команды, зависимости и pinning подлежат отдельному согласованию. Не выдавать проект команд за рабочую сборку.

## Android SDK P0

2026-12-27 владелец подтвердил тестовый смартфон Android 16 (build BP2A, по сообщению владельца) и согласовал начальный baseline:

| Параметр | Значение |
| --- | --- |
| compileSdk | 36 |
| targetSdk | 36 |
| minSdk | 33 (Android 13) |

Старые версии поддерживать по возможности без отдельных реализаций и обращения к deprecated API в собственном коде. Рассмотреть снижение minSdk до 31 (Android 12), если подтвердится совместимость реально используемого транспорта, всех необходимых API и зависимостей без deprecated вызовов; отдельное согласование и проверки. В частности, безопасные перегрузки Bluetooth GATT введены в API 33 ([Android BluetoothGatt](https://developer.android.com/reference/android/bluetooth/BluetoothGatt), [BluetoothGattCallback](https://developer.android.com/reference/android/bluetooth/BluetoothGattCallback)); [Android 16 SDK](https://developer.android.com/about/versions/16/setup-sdk). Не заявлять поддержку Android 13–16 до соответствующих проверок.

Предложенный toolchain — OpenJDK 17 LTS, Kotlin 2.x, Gradle Wrapper, совместимая стабильная AGP, Compose, coroutines, kotlinx.serialization, CLI build без обязательного IDE, без NDK для P0. Точные совместимые версии и CI-плагины определить перед настройкой. Локальный preflight: OpenJDK 11.0.24, ADB найден, Gradle/Kotlin CLI в PATH не найдены, Android SDK не обнаружен в проверенных стандартных путях/переменных. Ничего не установлено, сборка не настроена.


## Кандидат pinning P0-A

Desk research и локальный read-only preflight 2026-12-27; предложение на согласование, не фактические установленные версии или PASS сборки. Цель: стабильная совместимая связка с API 36, без обязательной IDE/NDK и без перехода на AGP 9 с изменённой моделью Kotlin. Не требуется выбирать последнюю версию каждого инструмента независимо.

| Компонент | Кандидат | Основание |
| --- | --- | --- |
| JDK / Java toolchain / JVM target | OpenJDK 17 LTS из системного APT, target 17; установленная версия 17.0.21.1+2-1~22.04.1 | [AGP 8.13 compatibility](https://developer.android.com/build/releases/agp-8-13-0-release-notes), [Gradle compatibility](https://docs.gradle.org/current/userguide/compatibility.html). JDK не определяет minSdk; использование Java APIs отдельно проверяется Android Lint. |
| Gradle Wrapper | 8.13 | AGP 8.13 baseline; закрепить distribution URL, SHA-256 и wrapper files; системный Gradle не нужен после bootstrap. |
| AGP | 8.13.2 | [Release notes](https://developer.android.com/build/releases/agp-8-13-0-release-notes): API до 36.1, JDK 17, Gradle 8.13, R8 8.13.19 для Kotlin 2.3. |
| Kotlin / compiler plugins | 2.3.21 | [KGP compatibility](https://kotlinlang.org/docs/gradle-configure-project.html): 2.3.20–2.3.21 поддерживают Gradle 7.6.3–9.3.0 и AGP до 9.0.0. Compose/serialization compiler plugins той же версии. |
| Android SDK | platform 36, build-tools 35.0.0 (AGP default), min 33 | Согласованный SDK baseline выше, версия build-tools из AGP release notes. CLI tools/platform-tools закрепить фактические версии и доступность; emulator image выбирается отдельно. |
| Compose | BOM 2025.12.00, Material 3 | Стабильный [декабрьский релиз](https://developer.android.com/blog/posts/whats-new-in-the-jetpack-compose-december-release), согласованный compileSdk 36 не повышать только ради новой библиотеки. Проверить AAR metadata и minSdk фактического графа. [Compose compiler plugin](https://developer.android.com/develop/ui/compose/bom) совпадает по версии с Kotlin. |
| kotlinx.coroutines | 1.10.2 | [Releases](https://github.com/Kotlin/kotlinx.coroutines/releases/tag/1.10.2), только необходимые артефакты, test/debug зависимости не включать в release runtime. |
| kotlinx.serialization JSON | 1.11.0 | [Release](https://github.com/Kotlin/kotlinx.serialization/releases/tag/v1.11.0) основан на Kotlin 2.3.20. |

Фиксация зависимостей: Gradle Kotlin DSL, единый version catalog, точные версии без dynamic ranges/SNAPSHOT, verification metadata/checksums и dependency locking там, где разрешение графа поддерживает это. Этап A включает проверку чистой сборки и минимального теста JVM/Android, фактического графа и совместимости; не заменять эти проверки чтением таблиц. Android-specific зависимости (Activity, Lifecycle, AndroidX test) закреплять до подключения по проверенному compileSdk/minSdk. IDE опциональна. Обновления security patches — контролируемая отдельная правка с повторным CI, не заморозка уязвимой версии навсегда.

Локальный preflight 2026-12-27 после установки владельцем: Linux Mint 21.1 (jammy), APT openjdk-17-jdk 17.0.21.1+2-1~22.04.1, java и javac 17.0.21.1; JDK /usr/lib/jvm/java-17-openjdk-amd64. Java 11 runtime 11.0.24 сохранён и запускается по полному пути; системный java автоматически переключился на 17 (alternatives auto), сам агент не менял настройку. Для проекта явно задать JAVA_HOME, не полагаться на /usr/lib/jvm/default-java (указывает на 11). ADB в PATH, Python 3.10.12; Gradle, kotlinc, sdkmanager не найдены в PATH, JAVA_HOME/ANDROID_HOME/ANDROID_SDK_ROOT пустые; /usr/lib/android-sdk содержит только platform-tools, нет platform API 36/android.jar. Android SDK не найден в проверенных пользовательских путях. Ни один Gradle/Android build не запускался. Ограничения/кандидаты CI — [TESTING](TESTING.md#кандидат-конфигурации-ci-p0-a).


### Подготовка Android SDK

Предложение: пользовательский SDK в `$HOME/Android/Sdk`, без sudo, официальный [Command line tools only](https://developer.android.com/studio#command-tools), bootstrap по [sdkmanager](https://developer.android.com/tools/sdkmanager), platform `platforms;android-36`, `build-tools;35.0.0` согласно выбранному AGP, `platform-tools`. Для интерактивного bootstrap допустим поставляемый sdkmanager (текущая документация также предлагает новый Android CLI; переход на него не является изменением Android API приложения). Точные версии command-line/platform tools и license acceptance проверить/зафиксировать после установки; лицензии принимает владелец, не агент без отдельного разрешения. Полный IDE, NDK и emulator image не нужны для первого JVM/compile этапа. Существующий системный ADB не удалять. SDK установлен владельцем; результаты проверки ниже. Запуски build и установки агентом не выполнялись.


2026-12-27: владелец установил SDK с новым Android CLI (сообщённая версия 1.1.17205650), использовал `android --no-metrics --sdk="$ANDROID_HOME" sdk install platforms/android-36 build-tools/35.0.0 platform-tools` вместо deprecated sdkmanager. Локально read-only проверены файлы/source.properties в $HOME/Android/Sdk: command-line tools 24.0, Android 16 SDK platform API 36 revision 2 (android.jar существует), build-tools 35.0.0 (aapt2 version 2.19-11948202), platform-tools 37.0.3 (adb version 37.0.3-16887417), каталог licenses присутствует. JDK javac 17.0.21.1 повторно подтверждён. Это availability/version check, не компиляция и не Android/runtime/hardware evidence. Фактическое принятие каждой лицензии, dependency resolution, сборка и CI подлежат проверке в P0-A. Android CLI metrics отключать флагом --no-metrics; android init не требуется. [Документация Android CLI](https://developer.android.com/tools/agents/android-cli).


## P0-A: текущая инфраструктура

2026-12-27, partial: после разрешения владельца созданы `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, три Gradle-модуля с минимальным scaffold marker и тестами; [TODO_002](../../todos/TODO_002_P0_A_BUILD_CI/TODO.md). Compose и остальной runtime сознательно не подключены к smoke. Файлы Gradle ещё не оценены самим Gradle (нет wrapper JAR/скриптов, сеть из sandbox недоступна к services.gradle.org и Maven Central). Не заявлять build PASS и не принимать dependency graph без фактического resolution. Для initial wrapper используем [tools/bootstrap-gradle.sh](../../tools/bootstrap-gradle.sh) — скачивает (или принимает локальный ZIP) Gradle 8.13, проверяет SHA-256 дистрибутива и сгенерированного wrapper JAR по [официальным checksums](https://gradle.org/release-checksums/), затем копирует скрипты/JAR. `gradle/wrapper/gradle-wrapper.properties` уже содержит pin. Bootstrap не запускался успешно; запуск владельцем в обычном терминале либо передача проверяемого ZIP разблокирует следующий этап.

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export ANDROID_HOME="$HOME/Android/Sdk"
./tools/bootstrap-gradle.sh
./gradlew --version
# только targeted development: проверка scaffold, не Full CI
./gradlew --no-daemon :navigation-core:test :host-tools:test :app:assembleDebug
```

Dependency verification metadata/locking, совместимость Detekt/Kotlin и полноценный Gradle smoke ещё не подтверждены. Не создавать fake wrapper binary; не удалять существующие Java/SDK, не публиковать код автоматически.

2026-12-27: bootstrap выполнен владельцем, официальный wrapper JAR и gradlew подтверждены, toolchain availability check exit 0. Запуск агента с `GRADLE_USER_HOME="$PWD/.gradle/user-home"` остановлен ограничениями сети при скачивании distribution, до конфигурации Gradle. Для следующего шага пользователь запускает targeted build с тем же GRADLE_USER_HOME в обычном терминале, чтобы агент мог впоследствии использовать полученный cache без сети.
