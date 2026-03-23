# Архитектура CitySafe (C4 + UML)

Диаграммы соответствуют нотации **C4** (уровни Context / Container / Component) по идее [статьи на Хабре про C4 и инструменты](https://habr.com/ru/articles/778726/) и применению уровней абстракции к системе [статья про бизнес-применение C4](https://habr.com/ru/articles/949962/).

## Состав репозитория

| Файл | Назначение |
|------|------------|
| [c4-context.puml](c4-context.puml) | Система CitySafe в окружении (внешние источники и API). |
| [c4-container.puml](c4-container.puml) | Контейнеры: collector, RabbitMQ, processor, PostgreSQL, Grafana, SQLite. |
| [c4-component-collector.puml](c4-component-collector.puml) | Компоненты внутри **incident_collector**. |
| [c4-component-processor.puml](c4-component-processor.puml) | Компоненты внутри **incident_processor**. |
| [uml-lollipop-system.puml](uml-lollipop-system.puml) | UML component: **ball-and-socket** (provided `-( )`, required `..>`) между сервисами и контрактами. |

## Факты из кода (кратко)

- **AMQP:** exchange `citysafe.raw.incidents`, routing key `incidents.raw`, очередь `incident_processor.raw.incidents` (см. `incident_processor/.../application.yml`, `incident_collector/.../rabbit/config.py`).
- **PostgreSQL:** БД `incident_db`, пользователь `incident`, порт с хоста `6464` (`docker-compose.yml`, `application.yml`).
- **SQLite:** путь в контейнере collector `/app/data/incident_collector.sqlite3`, том `./data`.
- **incident_processor** в `docker-compose.yml` не описан — обычно запускается локально и ходит на `localhost:5672` и `localhost:6464`.

## Как отрисовать

### Вариант 1: PlantUML онлайн

1. Откройте [PlantUML Web Server](https://www.plantuml.com/plantuml/) или редактор с поддержкой `!include` по HTTPS.
2. Вставьте содержимое `.puml` (C4-файлы подтягивают [C4-PlantUML](https://github.com/plantuml-stdlib/C4-PlantUML) с GitHub — при блокировке GitHub смените сеть/VPN или используйте локальный jar, см. ниже).

### Вариант 2: VS Code / Cursor

Расширение **PlantUML** (jebbs.plantuml): в настройках укажите путь к `plantuml.jar` и при необходимости локальные `!include` для C4.

### Вариант 3: CLI

```bash
# при установленном PlantUML и Graphviz
plantuml -tpng docs/architecture/*.puml
```

### Экспорт в draw.io

1. Сгенерируйте **SVG** из PlantUML.
2. В draw.io: **File → Import** и выберите SVG (часто удобнее править подписи вручную).

Если нужен «родной» `.drawio`: можно импортировать SVG как группу фигур или перерисовать по PNG-эскизу — автоматической 1:1 конвертации PlantUML→drawio XML без сторонних утилит обычно нет.

## Почему PlantUML, а не только draw.io

- Текст в Git: диффы, ревью, воспроизводимость.
- C4 через [C4-PlantUML](https://github.com/plantuml-stdlib/C4-PlantUML) совпадает с подходом из обзора на Хабре (там же упоминаются Draw.io и Structurizr как альтернативы).

При желании ту же модель можно перенести в **Structurizr DSL** ([structurizr.com/dsl](https://structurizr.com/dsl)) — структура уровней будет совпадать с этими `.puml`.
