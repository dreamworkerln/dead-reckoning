# Route import probe — compact result

Дата: 2026-12-27. Target: master HEAD `cea668f3025755a045967dbe5176aa358ac0820f`, dirty documentation + самостоятельная новая Python recipe (точные файлы ниже, не зависит от production code). Автор/исполнитель: Codex; среда Linux/Python 3.10.12. Scope: один предоставленный текст и локальные синтетические проверки, без сети, OBD, Android или реальной навигации. Recipe: [README](../experiments/route_import_probe/README.md).

Восстанавливаемый snapshot: `parse_route.py` SHA-256 `8020f26fa95a49969048520a64bd78485b18dd11121a3c804190863bbf4a9452`, `sample.txt` `f0a49aac1affc906d33116da3bb1e4c1f9261647cfce09017dc8cc56af65bc66`, `test script` `4c600b91ab3add2bdbb04ab5f445dfba3a4d275d5b6c3c45801b194fe`.

Фактические команды `python3 parse_route.py sample.txt` и `python3 -B -m unittest discover -s <recipe> -v` с путями выше, дополнительно `--validate` с отредактированным JSON. Временный внешний run `/tmp/dr-route-probe-EXAMPLE`, файлы parsed.json, edited.json, revalidated.json, tests.log. Постоянное хранилище журналов для проекта не согласовано, полный run временный; recipe и приведённый compact result воспроизводимы независимо от его удаления. Не установлен обязательный validation gate.

| Observation | Result |
| --- | --- |
| Parsed legs | 15 |
| Header distance | 47000 m (округлённое отображение) |
| Sum of legs | 46821 m |
| Difference | -179 m |
| Recognized actions | 14/15; один участок 8900 m без действия |
| Roundabout / exit | 2 / 2 |
| Metadata | 52 min, start 00:45, arrival 01:36 |
| Last name | Неслитую границу `Витькова улицадеревня Пичужино` нельзя надёжно определить по этому тексту |
| Unit tests | 7/7 PASS, exit 0 |
| Edited scenario | Гипотетически заменить action участка 13 на прямо и distance 8900→9000 м, `--validate` пересчитал сумму 46921 м; это тест редактирования, не подтверждение маршрута |

Distances (m): 16, 168, 261, 380, 1010, 420, 47, 4800, 52, 9600, 18100, 11, 8900, 3000, 56. Предполагаем, что действие относится к началу соответствующего участка, но это необходимо сверить; тогда смещения являются позициями вдоль всего маршрута. Разница с 47 км совместима с округлением, но не исключает пропусков. Название улицы — необязательная подпись, не источник идентификатора дороги. Исходная реклама отброшена по известному footer; неизвестные варианты формата не проверены. Parser test PASS не является приёмкой импорта/маршрута и не доказывает правильность команды/географии. Ручной ввод, редактирование и проверка результата запрошены пользователем; scope P0/P1 и окончательная семантика ещё не приняты.

## Follow-up — header clarification, parser revision 2 (2026-12-27)

Владелец подтвердил: `52 минПрибытие в 01:3647 км` — summary всего маршрута; `Железнодорожный переезд` — один из произвольного числа предупреждений в заголовке; стартовый адрес и время предшествуют первому манёвру. Типы предупреждений могут быть любыми, не фиксировать словарь. Подтверждена трактовка действия как начала участка; этим дополнением не переписывается первый результат.

Recipe snapshot: прежние неизменённые `parse_route.py`, `sample.txt`, `test_parse_route.py` с указанными выше SHA-256 плюс `parse_route_v2.py` `afa2f6b36e55ed0b8a75a92d7d6caf0776976716fbd635fe7395642c6c54c844` и `test_parse_route_v2.py` `75c560783218c8453d7aa2fc92f2943d1a7f832b0e04f1c1c54d48f8bb0ce1b7`. Выполнено `python3 parse_route_v2.py sample.txt` и `python3 -B -m unittest discover -s <recipe> -v` на том же HEAD, Python 3.10.12; внешний временный run `/tmp/dr-route-header-generic-EXAMPLE/` (parsed.json, tests.log). **12/12 tests PASS**, 15 участков, сумма 46821 м неизменна. Новые поля: произвольный `route_warnings_raw`, `departure_street`, статус границы `candidate/ambiguous/unclassified`. На примере предупреждение отделено от начальной улицы; synthetic tests покрывают несколько произвольных предупреждений, отсутствие предупреждений, несколько маркеров адреса и нераспознанный контекст. Не удаётся гарантированно разделить любые склеенные элементы или определить координату опасности; raw context сохраняется. Профиль ID provisional, формат v1 / parser revision 2 — разные понятия; никаких claims о версиях настоящего навигатора. Не product acceptance.

## Follow-up — destination footer, parser revision 3 (2026-12-27)

Владелец уточнил: `налево3 км` не имеет адреса, `налево56 м, Витькова улица` — последний участок, затем `деревня Пичужино01:36` — отдельный пункт назначения и время прибытия. Добавлены `parse_route_v3.py` SHA-256 `f5ba986d465e0cdfa091b2c6dbbf75b65e4887dd3d6b943a8024018435664e0c` и `test_parse_route_v3.py` SHA-256 `9191343b88d679732e4b8b0a54a18ee6484e33cdbd15c2799dd22a4f6d3ae69c`; rev1/rev2 и их fixtures не менялись. Те же HEAD и Python 3.10.12; `python3 parse_route_v3.py sample.txt`, `python3 -B -m unittest discover -s <recipe> -v`. Временный run `/tmp/dr-route-destination-EXAMPLE` (parsed.json, tests.log). **16/16 tests PASS**. Результат: участок 14 (налево, 3000 м, street=null); 15 (налево, 56 м, Витькова улица); отдельный destination `деревня Пичужино`, destination arrival `01:36`, соответствует header arrival. Длина маршрута 46821 м и число участков 15 не изменились. Протестированы последний участок без адреса, неизвестная граница пункта назначения (raw tail + warning), несовпадение двух времён. Граница эвристическая, не универсальная; все результаты требуют пользовательской проверки. Это не production acceptance.

## Follow-up — three structured sources (2026-12-27)

Локальные файлы владельца в [recipe directory](../experiments/route_import_probe/README.md), HEAD `cea668f3025755a045967dbe5176aa358ac0820f`, проанализированы Python stdlib (HTMLParser, json, геометрические проверки). Сетевой запрос из среды агента не выполнен: curl exit 7; файлы скачал владелец. Yandex HTML (`yandex_route_001.html`, SHA-256 `ebc6a409cf5972869839a5d9a93c5350ca7cc5f5e857140ad1cf9bd487ca6d71`) содержит `state-view` и три альтернативы; выбранная — 87835,744 м, 30 сегментов, сумма совпадает с заявленной, 1871 точка. Сопоставление направлений на границах подтверждает действие в начале участка на исследованном примере. OsmAnd `GeoJSON` — Feature/LineString, пустые properties, 1428 точек; длина полилинии около 87006,59 м, логические манёвры отсутствуют. HTML OSM (`osm_route_001.html`, SHA-256 `13e78c58a89dadd2d79b8dc0af86b2d46741bcbe6be830a893659b42c6a93fbc`) — оболочка, нет маршрута. Ответ `OSRM`, SHA-256 `f3367c54aa936a709c346196ec97d0763cfe4bf87988d88568c444d0a47732c4`, code Ok, 23956,9 м, 1399,4 с, 6 положительных шагов и нулевой arrive, 410 точек, 101 запись intersections. Геометрия шагов после удаления соседних повторов точно совпадает с обзорной полилинией; bearings и тип развилки присутствуют. HTML содержит служебные поля, сохранён локально, не включать в Git. Проверено только три конкретных источника, не устойчивость форматов или качество навигации. Нет реализации импортёров и production acceptance. Решение владельца: [единая модель](../../../docs/adr/ADR-005-unified-route-format.md), [проект формата JSON v1](../../../docs/architecture/contracts/ROUTE_FORMAT.md).
