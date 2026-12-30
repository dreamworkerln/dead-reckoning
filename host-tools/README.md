# Linux SIM · P0-C

Из корня репозитория запустите синтетическую поездку на JVM.

```sh
./gradlew :host-tools:installDist
host-tools/build/install/host-tools/bin/host-tools sim run --scenario host-tools/examples/ideal.json --route host-tools/examples/route.json --rate max
```

[Идеальная поездка](examples/ideal.json) по [маршруту](examples/route.json) даёт 1100 м за 220 с. Замените ideal.json на [faults.json](examples/faults.json) для проверки неполного пути. По умолчанию скорость воспроизведения 1, доступны положительный множитель и max. Стандартный вывод содержит один итоговый JSON. Код 0 означает завершение сценария. Полноту пути показывают quality.complete, время сравнения cutoffNs, расстояние по эталонному профилю после последнего принятого измерения показывает tailM. При неизвестной ошибке errorM равен null.

Для управления процессом запустите тот же исполняемый файл с аргументом `api`. Передавайте по объекту UTF-8 на строку через stdin, читайте stdout параллельно. Пути считаются от рабочего каталога процесса.

```jsonl
{"v":1,"type":"request","id":1,"command":"hello","args":{}}
{"v":1,"type":"request","id":2,"command":"sim.load","args":{"path":"host-tools/examples/ideal.json"}}
{"v":1,"type":"request","id":3,"command":"route.select","args":{"path":"host-tools/examples/route.json"}}
{"v":1,"type":"request","id":4,"command":"sim.start","args":{"rate":"max"}}
```

Дождитесь события sim.finished, затем отправьте status, sim.stop и shutdown с новыми id. EOF во время поездки останавливает её. Для повторной отправки после таймаута используйте исходный id и тело команды. eventSeq относится к соединению. События могут предшествовать ответу. При переполнении очереди процесс завершает соединение с ошибкой. Лимиты доступны в hello. Для DR-1D нужен локальный Route JSON v1 с сегментами. Геометрия и предупреждения проверяются при загрузке, навигация использует объявленные длины.

[JSONL RPC](../docs/architecture/contracts/P0_EXECUTION.md) · [Сценарий](../docs/architecture/systems/trip-simulator.md) · [Маршрут](../docs/architecture/contracts/ROUTE_FORMAT.md)

## Покрытие наблюдениями и повторный запуск

`firstObservedNs` и `cutoffNs` задают время первого и последнего принятых наблюдений в профиле. Оба значения равны null до первого принятого измерения. Задержка доставки сама по себе не сдвигает начало покрытия. Если первое измерение относится к моменту позже нуля или внутри пути есть подтверждённый разрыв, `quality.complete=false` и `errorM=null`. Эталонная дистанция за неизвестный интервал не добавляется к `physicalM`. Оставшаяся после cutoff дистанция указывается отдельно в `tailM`.

Каждый sim.start запускает собственные часы. Внутри паузы sim.step и sim.setRate сохраняют паузу. При переполнении вывода API останавливает сессию и завершает процесс с кодом 1. Доставку финального события в заблокированный канал гарантировать невозможно. Ошибка открытия локального файла возвращает IO_ERROR и сохраняет текущий выбор.
