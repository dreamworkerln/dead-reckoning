# References

Ссылки из первоначального обсуждения концепции (не новые исследования и не утверждённые нормативы). Перед выбором SDK, адаптера и форматов проверить актуальность/версию источников.

| Source | Organization / date | Applicability |
| --- | --- | --- |
| [Interfacing with Vehicle Networks: Best Practices](https://www.scantool.net/scantool/downloads/195/18060_IVN_Slides.pdf) | Microchip, 2014 | Service 01 PID 0D, квантование скорости |
| [Specification of Diagnostic Event Manager](https://www.autosar.org/fileadmin/standards/R21-11/CP/AUTOSAR_SWS_DiagnosticEventManager.pdf) | AUTOSAR R21-11 | Смысл диагностических дистанций PID 21/31, не trip odometer |
| [Sensor types](https://source.android.com/docs/core/interaction/sensors/sensor-types) | AOSP | Gyro/rotation vector/game rotation vector, drift |
| [SensorEvent](https://developer.android.com/reference/android/hardware/SensorEvent) | Android SDK API reference | Координаты и монотонные timestamps IMU |
| [Location](https://developer.android.com/reference/android/location/Location) | Android SDK API reference | GNSS position, speed, bearing accuracy и elapsed realtime |
| [Hidden Markov Map Matching Through Noise and Sparseness](https://www.microsoft.com/en-us/research/publication/hidden-markov-map-matching-noise-sparseness/) | P. Newson, J. Krumm, 2009 | HMM как альтернативный подход к map matching, не доказательство нашего DR алгоритма |
| [OpenStreetMap copyright](https://www.openstreetmap.org/copyright) | OSM contributors | Лицензия/атрибуция; конкретный режим распространения требует отдельной проверки |

Связанные проектные решения — [ADR](../adr/README.md), нормативные предложения — [SYSTEM_MAP](../architecture/SYSTEM_MAP.md).

## Torque trip distance

- [Torque Wiki — PluginDocumentation](https://wiki.torque-bhp.com/view/PluginDocumentation): `0xFF120B` GPS Trip distance, `0xFF120C` vehicle distance saved with profile; оба перечислены среди Torque internal PIDs, в отличие от стандартного `0x0D` speed.
- [Torque forum — Trip distance](https://torque-bhp.com/community/main-forum/trip-distance/): администратор/разработчик Torque в январе 2012 описал расчёт trip information по GPS или OBD в зависимости от доступности/точности, указал `FF120B` и сохраняемый в профиле `FF120C`, км.
- [Torque Wiki — Dials](https://wiki.torque-bhp.com/view/Dials): Trip Distance от старта приложения/сброса.

Пользователь подтвердил, что скриншоты от Torque. По подписи и поведению счётчик 1956,59 км соответствует внутреннему профильному счётчику FF120C; это документированное сопоставление, а не измеренный raw PID или проверка реализации установленной версии Torque. Не доказывает доступность прямого одометра конкретного ECU.

## Android location and sensors

Проверены при обсуждении расширенной записи 2026-12-27; конкретная доступность на телефоне и выбранном SDK требует preflight.

- [Android motion sensors](https://developer.android.com/develop/sensors-and-location/sensors/sensors_motion), [position sensors](https://developer.android.com/develop/sensors-and-location/sensors/sensors_position), [environment sensors](https://developer.android.com/develop/sensors-and-location/sensors/sensors_environment) — raw/uncalibrated IMU, Game Rotation Vector без магнитометра, барометр.
- [LocationManager](https://developer.android.com/reference/android/location/LocationManager), [Location](https://developer.android.com/reference/android/location/Location), [Google Fused Location Provider](https://developers.google.com/location-context/fused-location-provider) — источники, время, точности и непрозрачная комбинация источников.
- [GnssStatus](https://developer.android.com/reference/android/location/GnssStatus), [Raw GNSS Measurements](https://developer.android.com/develop/sensors-and-location/sensors/gnss) — диагностика спутников и доступность полей.
- [Google Location Accuracy](https://support.google.com/android/answer/15157297?hl=en), [Geolocation API](https://developers.google.com/maps/documentation/geolocation/overview/) — системная геолокация по сети и Wi-Fi; отдельный REST API не требуется в P0.


## OsmAnd offline maps

Desk research 2026-12-27 по запросу владельца; не результат сборки/загрузки карты или испытания.

- [Региональные готовые карты](https://download.osmand.net/list.php?d=1) — официальный список архивов `.obf.zip` с датами, размерами и составом; [описание OBF](https://osmand.net/docs/technical/osmand-file-formats/osmand-obf/) — контейнер секций карты, маршрутизации, POI, адресов и транспорта. Можно заранее скачать пакет региона; после загрузки интернет для локального чтения не нужен.
- [Android SDK / API](https://osmand.net/docs/technical/osmand-api-sdk/) — два пути: AIDL/intents управляют отдельно установленным OsmAnd (не встраивают его UI в наше приложение); Full Library SDK позволяет использовать карту внутри приложения, включая Simple map sample, но интерфейсы внутренних библиотек нестабильны. Для собственного экрана проверить SDK: [Add a map](https://osmand.net/docs/technical/osmand-api-sdk/add_mapview/) (OsmandApplication, MapViewWithLayers, OsmandMapTileView, OpenGL lifecycle), [Points on map](https://osmand.net/docs/technical/osmand-api-sdk/points_on_map_activity/), [samples](https://github.com/osmandapp/osmand-api-demo). Документация Full Library указывает ориентир 70–150 МБ и необходимость прямого согласия OsmAnd для использования его серверных API; не предполагать автоматического разрешения встроенной загрузки карт. Для первой пробы — ручной локальный импорт регионального OBF.
- Linux: [OsmAndMapCreator / offline rendering build](https://tile.osmand.net/docs/technical/build-osmand/how-to-compile-mapcreator-and-tools/) описывает нативный рендеринг офлайн; [OsmAnd-tools](https://github.com/osmandapp/OsmAnd-tools), [NativeSwingRendering](https://github.com/osmandapp/OsmAnd-tools/blob/master/java-tools/OsmAndMapCreator/src/main/java/net/osmand/swing/NativeSwingRendering.java), [build.gradle](https://github.com/osmandapp/OsmAnd-tools/blob/master/java-tools/OsmAndMapCreator/build.gradle) показывают JVM/Swing и Linux native/JNI интеграцию; [OsmAnd-core](https://github.com/osmandapp/OsmAnd-core) — многоплатформенное ядро C++. Gradle MapCreator содержит задачу downloadCoreJni для OsmAndCore_JavaSample1.jar из amd64-linux-clang и ссылки на JNI/ResourcesBundle .so. Документация сборки отдельно описывает цель amd64-linux-clang для legacy native renderer. Desktop SDK нельзя считать готовой стабильной зависимостью; проверка native rendering без сети отдельно.
- [MapCreator](https://osmand.net/docs/technical/map-creation/create-offline-maps-yourself/) может создавать OBF из OSM PBF/XML, если готовый регион недоступен/не подходит. Для PoC предпочтителен готовый маленький регион.
- [Лицензия OsmAnd](https://github.com/osmandapp/OsmAnd/blob/master/LICENSE), [core](https://github.com/osmandapp/OsmAnd-core/blob/master/LICENSE), [Build with OsmAnd](https://osmand.net/docs/build-it/) — источники используют разные формулировки GPL и условий публикации; отдельно проверить выбранный commit/компоненты, artwork, право распространения и условия скачивания карт. Проект уже GPLv3, но это не автоматическое разрешение на все компоненты/ресурсы.
- Резервный кандидат для обеих платформ, если OBF SDK окажется слишком тяжёлым: [Mapsforge](https://github.com/mapsforge/mapsforge) (Java/Android/Desktop, собственные offline .map), [MapLibre Compose](https://maplibre.org/maplibre-compose/offline/) (Android и Desktop JVM offline packs). Это другие форматы, не прямое чтение OBF.

Предлагаемая проба после выбора toolchain и разрешения реализации: один небольшой OBF пакет, один маршрут с геометрией/привязкой waypoints, Android и Linux независимо открывают его без сети, масштабируют/перемещают карту, отображают полилинию и все манёвры, выбирают маркер для «Я тут». Сравнить потребление диска/памяти, время загрузки, native dependencies, лицензии и сложность сборки. Linux — отдельный desktop экран, общий Kotlin core/route contract, кандидат JVM/Swing либо отдельный Qt-клиент host-tools JSONL, решение пока не принято. Не включать OsmAnd в navigation-core. Этот исходный узкий план уточнён согласованной [программой второго PoC](../architecture/systems/route-planning.md#отдельный-прототип-офлайн-карты): готовый offline роутинг обязателен для оценки кандидатов, map matching пока не требуется; если маршрут не содержит координат, не изображать вымышленные повороты. По результату выбрать стек; никакой пакет ещё не скачан, библиотека не собрана, карта на Linux/Android не проверена.


## Offline cartography and routing candidates

Desk research и обсуждение 2026-12-27, не результаты сборок или испытаний. Согласованный набор второго PoC:

- OsmAnd: [offline routing](https://osmand.net/docs/user/navigation/routing/osmand-routing/), [routing.xml](https://www.osmand.net/docs/technical/build-osmand/routing/); OBF, готовый автомобильный роутер, Java/C++ движки. См. также [OsmAnd offline maps](#osmand-offline-maps). Проверить доступ к графу, удобство SDK на Android/JNI на Linux.
- [Organic Maps](https://github.com/organicmaps/organicmaps): готовая офлайн-навигация, C++ и desktop Qt; MWM, исходный код Apache 2.0, отдельные условия данных/серверов. Проверить возможность выделения роутера, рендерера и graph queries.
- [libosmscout](https://github.com/Framstag/libosmscout): C++ библиотека чтения собственной подготовленной базы OSM, рендеринга, поиска и маршрутизации, Linux и Android NDK. [Описание API](https://libosmscout.sourceforge.net/); проверить подготовку/получение данных, интерфейс Kotlin/JNI и графовые запросы.
- Остальные варианты обсуждались как резерв, не входят в согласованный сравнительный набор: Mapsforge/MapLibre требуют отдельного роутера; [Valhalla](https://github.com/valhalla/valhalla) — C++ routing/graph tiles/map matching, Android embedding требует подтверждения; [GraphHopper](https://github.com/graphhopper/graphhopper) — Java, актуальные версии не обещают официальную поддержку мобильного offline routing; [BRouter](https://github.com/abrensch/brouter) — Java, автомобильные ограничения требуют проверки, экспериментальный автомобильный профиль не выбран.

Источники по NDK/JNI: [Android NDK](https://developer.android.com/ndk/guides), [JNI guidance](https://developer.android.com/ndk/guides/jni-tips). Kotlin остаётся существующей базой проекта; использование готового native движка — кандидат, не принятое изменение зависимостей.

Каноническая проверка и границы второго PoC: [route-planning](../architecture/systems/route-planning.md#отдельный-прототип-офлайн-карты).
