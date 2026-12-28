# P0-A — partial software checkpoint

2026-12-27, master base HEAD `cea668f3025755a045967dbe5176aa358ac0820f`, dirty local design and infrastructure changes; no commit/push. Not release validation.

- Network availability: curl HEAD to services.gradle.org/distributions/gradle-8.13-bin.zip and repo.maven.apache.org Kotlin plugin POM both failed with curl error 7 (could not connect). No distribution obtained. No wrapper jar or generated launcher available.
- Read-only platform check: javac 17.0.21.1; SDK API 36 rev 2, build tools 35.0.0, platform tools 37.0.3 present.
- `bash -n tools/bootstrap-gradle.sh tools/ci.sh`: exit 0.
- `python3 -m unittest discover -s tools/tests`: 4 tests, exit 0.
- `./tools/ci.sh full --plan`: output canonical command list, no execution.
- `./tools/ci.sh full`: structural docs/tasks/reviews checks and four Python tests exit 0, toolchain preflight exit 2 (wrapper not bootstrapped), remaining Gradle tasks not run. Earlier structural run caught acceptance criteria section title; corrected and reran.
- Gradle build, JVM tests, APK, linters, boundary/coverage fixtures: NOT_RUN; implementation partial. Server Full and hardware NOT_RUN. No actual product behavior claimed.

## Wrapper bootstrap follow-up

Владелец сообщил BUILD SUCCESSFUL для задачи wrapper в временном пустом проекте. Независимо проверено наличие gradlew и SHA-256 gradle/wrapper/gradle-wrapper.jar: 81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f (совпадает с опубликованным). `python3 tools/check_toolchain.py` при заданных JAVA_HOME/ANDROID_HOME exit 0. `GRADLE_USER_HOME="$PWD/.gradle/user-home" ./gradlew --version` exit 1, java.net.SocketException: Операция не позволена на скачивании gradle-8.13-bin.zip; конфигурация проекта, компиляция и тесты не начались.


## Configuration failure 2026-12-28

Владелец выполнил targeted build из обычной среды: FAIL после 2m36s, отсутствующий класс com.android.build.gradle.BaseExtension. Gradle cache около 803 MB. Попытка агента повторить offline --stacktrace с тем же GRADLE_USER_HOME остановилась раньше конфигурации: FileLockContentionHandler / Could not determine a usable wildcard IP / java.net.SocketException (Socket creation failed, операция не позволена). Это отдельное ограничение песочницы, исходная ошибка владельца не воспроизведена. Адресная проверка JAR: AGP 8.13.2 содержит BaseExtension.class, Kotlin plugin 2.3.21-gradle813 содержит ссылки на него; ktlint 14.2.0 и Kover 0.9.4 JAR по прямому поиску bytecode-имени ссылки не содержат. Root объявлял KGP apply false, но AGP только в app. Внесена минимальная кандидатная поправка: AGP alias apply false в корневом plugins block, ровно одна версия/общий parent classpath без применения AGP к JVM-модулям. Причина вероятна, требует повторного запуска в обычной среде. Структурные checks docs/tasks PASS; Gradle acceptance остаётся открытой.

### 2026-12-28 · P0-A · Kover и контрольные суммы

Во временной копии hostOnly :navigation-core:koverXmlReport на функции direction(speed: Int), возвращающей 1 при speed > 0 и 0 иначе, JUnit с аргументом 1 дал LINE 1/2, BRANCH 1/2, coverage() отклонил по LINE. Добавление проверки 0 дало 2/2 и 2/2, tools/quality.py exit 0. Исходники примера изолированы от production.

Прежний LOCAL_FULL PASS относится к прогретому кешу. Чистая копия выявила пропуски AAPT2 Linux, затем через proxy окружения с пустым Gradle home после загрузки wrapper обнаружились пропуски Guava parent, JUnit BOM и coroutines BOM. Временная генерация --write-verification-metadata sha256 по задачам Gradle (136 задач, exit 0) расширила список с 588 до 749 артефактов после добавления AAPT2. Старые суммы сохранены, 161 новая сверена с байтами свежего кеша и SHA1 пути кеша. Это локальная сверка, независимое подтверждение происхождения открыто. SHA256 XML a7590195fde8670998e67f91cfc67b60ea8bc902cf0e742c2b759f03b7051f6f. Повтор строгого Full отложен владельцем, чистая сборка INCONCLUSIVE. SERVER_FULL NOT_RUN.
