# Local Search Engine (Локальный поисковый движок)

Локальный поисковый движок на **Java + Spring Boot**.  
Приложение индексирует заданные сайты, строит поисковый индекс в **MySQL** с учётом морфологии **русского и английского** языков и предоставляет **REST API + веб-интерфейс** для управления индексацией и поиска.

---

## Основные возможности

- Параллельная индексация нескольких сайтов
- Краулинг страниц с контролем дубликатов
- Лемматизация RU/EN
- Хранение страниц, лемм и индекса в MySQL
- Поиск с ранжированием результатов и пагинацией
- Генерация сниппетов с подсветкой совпадений (`<b>...</b>`)
- REST API и UI (Dashboard / Management / Search)

---

## Веб-интерфейс состоит из одной страницы:

- **Dashboard** — статистика и статусы сайтов
- **Management** — управление индексацией
- **Search** — тестирование поисковых запросов

Frontend взаимодействует с приложением исключительно через REST API.

**Dashboard (статистика и статусы сайтов):**  
![Dashboard](docs/screenshots/dashboard.jpg)

**Management (управление индексацией и индексация одной страницы):**  
![Management](docs/screenshots/management.jpg)

**Search (поиск по всем сайтам или по выбранному):**  
![Search](docs/screenshots/search.jpg)

---

## Как работает индексация и поиск 

Проект реализует конвейер: **crawling → indexing → search**.

### Stage 1 — Crawling (сбор страниц)
- `IndexingService` запускает индексацию всех сайтов из конфигурации параллельно.
- Для каждого сайта создаётся независимая задача `SiteTask`.
- Внутри `SiteTask` работает `PageCrawler` (ForkJoinPool), который:
    - собирает ссылки только в рамках текущего домена (same-origin);
    - фильтрует лишнее (медиа/архивы и т.п.);
    - учитывает задержку запросов (throttling);
    - отправляет результат в `PagesQueue` как `PagePayload(siteId, path, code, html)`.

**Идея Stage 1:** producer–consumer
- Producer: `PageCrawler` скачал/распарсил и положил в очередь `PagesQueue`
- Consumer: `PageWriter/PageStorage` берет страницы из очереди и батчами пишет в MySQL

### Stage 2 — Indexing (леммы + search_index)
- После завершения Stage 1 для сайта запускается `PageIndexer`.
- `PageIndexer` читает страницы микробатчами и строит индекс:
    - извлекает леммы из HTML (`LemmaExtractor`);
    - сохраняет/обновляет `lemmas` (частоты) и `search_index` батчами.

### Stage 3 — Search (поиск)
- `SearchService`:
    - лемматизирует запрос;
    - выбирает scope (все сайты или один сайт; обычно только со статусом `INDEXED`);
    - отбрасывает слишком частые леммы (уменьшение шума);
    - ищет пересечение страниц по леммам;
    - считает релевантность и сортирует результаты;
    - формирует `title`, `snippet`, `relevance`, `uri`.


## API (кратко)

Префикс: `/api`

- **GET** `/api/statistics` — статистика по сайтам
- **GET** `/api/startIndexing` — запустить индексацию всех сайтов
- **GET** `/api/stopIndexing` — остановить индексацию
- **POST** `/api/indexPage?url=...` — переиндексировать одну страницу
- **GET** `/api/search?query=...&siteEntity=...&offset=0&limit=20` — поиск

---

## Конфигурация (application.yml)

```yaml
server:
  port: 8080

spring:
  datasource:
    username: root
    password: 1111
    url: jdbc:mysql://localhost:3306/search_engine?useSSL=false&requireSSL=false&allowPublicKeyRetrieval=true

  jpa:
    show-sql: true
    hibernate:
      ddl-auto: update
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQL8Dialect
        jdbc:
          batch_size: 50
        order_inserts: true
        order_updates: true

indexing:
  user-agent: "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:121.0) Gecko/20100101 Firefox/121.0"
  timeouts-ms: 50000
  max-pages: 1000
  min-delay-ms: 300
  max-delay-ms: 700
  parallelism: 4

  crawler-parallelism: 3
  queue-capacity: 1000
  batch-size: 50
  writer-max-wait-ms: 300
  max-depth: 50

indexing-settings:
  sites:
    - url: https://www.svetlovka.ru/
      name: Svetlovka
    - url: https://dombulgakova.ru/
      name: DomBulgakonva
    - url: https://www.playback.ru
      name: PlayBack
```

## Запуск проекта локально (Docker Compose + Spring Boot)

В проекте уже присутствует файл `docker-compose.yml` в корне репозитория.
Он используется для запуска базы данных MySQL.

## Запуск проекта локально (пошагово)

| Шаг | Где выполнять | Действие | Команда / результат |
|----:|---------------|----------|---------------------|
| 1 | Операционная система | Установить Docker Desktop | https://www.docker.com/products/docker-desktop |
| 2 | Docker Desktop | Запустить Docker Engine | Статус: **Running** |
| 3 | Терминал / PowerShell | Открыть корень проекта | `cd <path-to-project>` |
| 4 | Терминал / PowerShell | Запустить MySQL через Docker Compose | `docker compose up -d` |
| 5 | Терминал / PowerShell | Проверить контейнер | `docker ps` → `search_engine_mysql` |
| 6 | Файл `application.yml` | Настроить подключение к БД | `localhost:3307`, user `islam` |
| 7 | Терминал / PowerShell / IDE | Запустить Spring Boot приложение | `mvn spring-boot:run` |
| 8 | Браузер | Открыть веб-интерфейс | `http://localhost:8081` |


### Типичный сценарий (коротко)

```text
1. Запустил Docker Desktop
2. Открыл терминал
3. cd проект
4. docker compose up -d
5. mvn spring-boot:run
