# P0-C · локальная проверка

Рабочая ветка dev_trip_simulator, база dev f2552f0. До реализации выполнены Consistency Gate, tasks check, reviews check, docs check. Приняты C5 и AC-01–07.

- AC-01–03. SimulationTest и FaultTest сравнивают аналитический профиль, окна отказов, фактические доставки, отсечение и команды ядра. Сценарии для запуска лежат в [examples](../../../host-tools/examples).
- AC-04–06. ApiTest, ChannelTest и MainTest проверяют CLI, JSONL, атомарность, повторы, паузу, границы и отказы потоков. [Запуск](../../../host-tools/README.md).
- AC-07. Результат Full фиксируется по SHA после выполнения.
