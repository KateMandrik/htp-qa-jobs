# PVT QA Vacancy Finder

Сканер вакансий QA / AQA / автотестировщик на сайтах резидентов ПВТ (`park.by`).
Совпадения пишутся в `found_vacancies.csv`. Новые вакансии уходят в Telegram-канал.

## Что делает приложение

1. Обходит каталог резидентов `park.by`.
2. Находит сайт компании и страницу вакансий.
3. Сверяет **название вакансии** с фильтрами из `search-filters.txt`.
4. Сравнивает результат с предыдущим CSV и помечает новые записи.
5. Если есть новые вакансии, публикует в Telegram весь текущий список. Новые и AQA/автоматизация помечаются 🔥.

## Требования

- JDK 17+
- Maven 3.9+
- Переменные окружения для Telegram (секреты не хранятся в git):

```powershell
$env:TELEGRAM_BOT_TOKEN = "<token>"
$env:TELEGRAM_CHAT_ID = "@htp_qa_jobs"
```

Бот должен быть администратором канала.

## Сборка и запуск

```powershell
mvn clean package
java -jar target\qa-vacancy-finder-1.0.0.jar --once
```

`--once` — один прогон. Без флага и при `scheduler.enabled=true` процесс крутится по интервалу из `application.properties`.

Локальный скрипт: `run-scheduled.cmd`.

## Фильтры поиска

Правила матчинга лежат отдельно от Java-кода:

- в JAR: `src/main/resources/search-filters.txt`
- рядом с запуском: положите свой `search-filters.txt` в рабочую директорию
- либо укажите путь: `FILTERS_FILE` или `search.filters.file`

Формат файла:

```text
[job.title.patterns]
(?iu)\bqa\s+engineer\b

[stack.keywords]
Java
Selenium
```

После правки фильтров перезапустите приложение. Пересборка не нужна, если файл читается с диска.

Секции:

| Секция | Назначение |
| --- | --- |
| `job.title.patterns` | Regex названия вакансии |
| `stack.keywords` | Стек для высокого приоритета |
| `career.link.hints` | Как искать ссылку на карьеру |
| `standard.career.paths` | Запасные пути `/careers`, `/jobs`, … |
| `vacancy.url.hints` | Признаки URL вакансии |
| `excluded.path.segments` | Страницы, которые не считаются вакансиями |
| `priority.labels` | Подписи приоритета |
| `automation.markers` | Маркеры AQA для огонька в Telegram |
| `allowed.career.hosts` | Внешние ATS/джоб-борды: Greenhouse, hh.ru, rabota.by |

## Конфигурация

`src/main/resources/application.properties`:

| Ключ | Смысл |
| --- | --- |
| `park.max.catalog.pages` | `0` — весь каталог |
| `telegram.enabled` | Включить уведомления |
| `telegram.chat.id` | Канал, если нет `TELEGRAM_CHAT_ID` |
| `search.filters.file` | Внешний файл фильтров |

Токен бота задаётся только через `TELEGRAM_BOT_TOKEN`.

## CI

Workflow `.github/workflows/weekday-scan.yml` запускается по будням в 11:00 Europe/Minsk.

Нужны GitHub Secrets:

- `TELEGRAM_BOT_TOKEN` — только значение токена
- `TELEGRAM_CHAT_ID` — например `@htp_qa_jobs`

Если Telegram не доставил новые вакансии, job завершается с ошибкой и CSV не обновляется, чтобы вакансии остались NEW для следующего прогона.

## Тесты

```powershell
mvn test
```

Тесты не ходят в сеть. Кейсы лежат в `src/test/resources/fixtures/`, тестовые фильтры — в `src/test/resources/filters/`. Контракт продовым фильтрам задаёт `production-title-cases.csv`.

## Безопасность

- Секреты читаются из окружения / GitHub Secrets.
- Токен Telegram вычищается из логов (`SecretRedactor`).
- HTTP использует обычную проверку TLS-сертификатов.
- В канал уходит полный список только когда появилась хотя бы одна новая вакансия. Новые и автоматизация выделяются 🔥.

Если токен когда-либо попал в git, логи или чат — отзовите его у BotFather и выпустите новый.

## Отказоустойчивость

- Ошибка одной компании не останавливает весь обход.
- HTTP-запросы повторяются.
- Падение Telegram не помечает вакансии как уже известные.
- Планировщик ловит ошибку прогона и ждёт следующий интервал.
