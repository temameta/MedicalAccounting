# Домашняя аптечка

REST‑сервис для учёта лекарств в домашней аптечке. Сервис разделяет **справочник лекарств** и
**позиции аптечки**: лекарство описывается один раз, а в аптечку можно добавить одну или несколько
его позиций с остатком.

## Возможности

- Добавление лекарств в справочник.
- Добавление позиций лекарств в аптечку (одно и то же лекарство может встречаться несколько раз).
- Удаление позиций из аптечки.
- Удаление лекарств из справочника (с защитой от случайного удаления используемого лекарства).
- Уменьшение остатка в правильной единице: мл, г, пакетики, таблетки, капсулы, штуки.
- Поиск по названию лекарства или по активному компоненту (без учёта регистра, включая кириллицу).
- Просмотр текущих лекарств в наличии.
- Фильтрация, сортировка и постраничный просмотр списков.
- OpenAPI / Swagger UI.
- Ошибки в формате RFC 7807 (`application/problem+json`).

## Стек

- Java 21
- Maven (multi-module, Maven Wrapper в репозитории)
- Spring Boot 4.2.0
- Spring MVC, Spring Data JPA, Bean Validation
- PostgreSQL
- Flyway
- springdoc-openapi 3.2.1
- Lombok
- MapStruct 1.6.3
- SLF4J / Logback
- JUnit 6, MockMvc, Testcontainers 2.x
- React 19, TypeScript, Vite
- TanStack Query, Sonner, Lucide React

## Модули

| Модуль | Назначение |
| --- | --- |
| `medical-accounting-api` | Контракт REST API: интерфейсы `MedicationApi` и `InventoryApi`, DTO, enum’ы. Не содержит реализации и не зависит от приложения. |
| `medical-accounting-web` | React-фронтенд: поиск, фильтры, сортировка, добавление лекарства, карточка и действия с остатком. Собирается в jar со статикой в `META-INF/resources`. |
| `medical-accounting-app` | Реализация: контроллеры, сервисы, JPA-сущности, репозитории, Flyway-миграции, конфигурация и тесты. |

Клиентская сторона может зависеть только от `medical-accounting-api`, чтобы использовать те же DTO и
описание endpoint’ов без привязки к серверной реализации.

Фронтенд собирается Maven-плагином `frontend-maven-plugin` (Node.js скачивается автоматически) и
попадает в итоговый jar приложения. В браузере доступен по адресу `http://localhost:8080/`.

### Возможности интерфейса

- Два блока на главной: слева поиск, добавление, фильтры и сортировка; справа — список лекарств.
- Мгновенный поиск по названию и активным компонентам.
- Фильтры по форме, упаковке, действующему веществу и наличию.
- Сортировка по названию и остатку в обе стороны, а также по форме, упаковке, дозировке и
  действующему веществу.
- Модальное окно добавления лекарства с выбором формы, упаковки и начального остатка.
- Карточка лекарства с полной информацией и действиями «Использовать», «Закончилось», «Удалить».
- Подтверждение удаления; закончившиеся лекарства остаются в списке, тускнеют и получают бейдж
  «Закончилось».

## Модель данных

### Справочник лекарства

| Поле | Описание |
| --- | --- |
| `name` | Название лекарства |
| `activeIngredients` | Список активных компонентов |
| `dosage` | Дозировка в свободной форме, например `500 мг` или `15 мг/5 мл` |
| `form` | Лекарственная форма |
| `packaging` | Упаковка |
| `stockUnit` | Единица остатка, вычисляется сервером из `form` + `packaging` |

Форма и упаковка задаются раздельно, поэтому порошок в баночке и порошок в пакетиках — это разные,
однозначно определённые комбинации.

### Позиция аптечки

| Поле | Описание |
| --- | --- |
| `medication` | Ссылка на лекарство из справочника |
| `quantity` | Остаток в единице `medication.stockUnit` |

Единица остатка никогда не передаётся клиентом: сервер выводит её из формы и упаковки.

### Формы лекарств

`TABLET`, `CAPSULE`, `POWDER`, `LIQUID`, `SYRUP`, `SUSPENSION`, `SOLUTION`, `DROPS`, `SPRAY`,
`OINTMENT`, `CREAM`, `GEL`, `SUPPOSITORY`.

### Упаковки

`JAR` (баночка), `SACHET` (пакетик), `BOTTLE` (флакон), `BLISTER` (блистер), `TUBE` (туба),
`AMPOULE` (ампула), `VIAL` (флакон для инъекций), `DROPPER_BOTTLE` (флакон‑капельница),
`SPRAY_BOTTLE` (флакон со спрей‑насадкой), `PACKAGE` (упаковка).

Допустимые комбинации проверяются. Например, `POWDER + SACHET` и `POWDER + JAR` допустимы,
а `POWDER + BLISTER` — нет.

### Единицы остатка

| Форма + упаковка | Единица |
| --- | --- |
| `POWDER + SACHET` | `SACHET` — количество пакетиков |
| `POWDER + JAR/BOTTLE` | `GRAM` — граммы |
| `LIQUID`, `SYRUP`, `SUSPENSION`, `SOLUTION`, `DROPS`, `SPRAY` | `MILLILITER` — миллилитры |
| `OINTMENT`, `CREAM`, `GEL` | `GRAM` — граммы |
| `TABLET` | `TABLET` — количество таблеток |
| `CAPSULE` | `CAPSULE` — количество капсул |
| `SUPPOSITORY` | `PIECE` — штуки |

Для дискретных единиц (`TABLET`, `CAPSULE`, `SACHET`, `PIECE`) количество должно быть целым.
Для миллилитров и граммов допускается до трёх знаков после запятой.

## Запуск

### 1. PostgreSQL

```bash
docker compose up -d
```

Будут созданы база `medical_accounting`, пользователь `medical` и пароль `medical`.
Порт по умолчанию — `5432`, его можно изменить переменной `POSTGRES_PORT`.

### 2. Приложение

Для разработки сначала установите модули в локальный Maven-репозиторий, затем запустите приложение:

```bash
./mvnw install -DskipTests
./mvnw -pl medical-accounting-app spring-boot:run
```

Windows:

```powershell
.\mvnw.cmd install -DskipTests
.\mvnw.cmd -pl medical-accounting-app spring-boot:run
```

Либо соберите и запустите готовый jar:

```bash
./mvnw clean package -DskipTests
java -jar medical-accounting-app/target/medical-accounting-app-0.0.1-SNAPSHOT.jar
```

Приложение стартует на `http://localhost:8080`: там же открывается React-интерфейс. Flyway
автоматически применяет миграции. Swagger UI доступен по адресу `http://localhost:8080/swagger-ui.html`.

При первом `package`/`install` Maven скачает Node.js и соберёт фронтенд.

### Разработка фронтенда

Для запуска Vite dev-сервера с горячей перезагрузкой:

```bash
cd medical-accounting-web
npm install
npm run dev
```

Интерфейс откроется на `http://localhost:5173`. Запросы `/api` и `/actuator` проксируются на
`http://localhost:8080`, поэтому backend должен быть запущен. Для другого адреса API можно задать
`VITE_API_BASE_URL`.

Если backend запускается из IntelliJ и `http://localhost:8080/` отдаёт `404`, соберите фронтенд
командой `npm run build` в `medical-accounting-web` или выполните `mvn package`: приложение умеет
раздавать статику из `medical-accounting-web/dist` и из classpath.

## Деплой на Ubuntu-сервер

На сервере один раз:

```bash
sudo bash deploy/server-bootstrap.sh
```

Скрипт устанавливает Docker, Compose, git, curl, ufw и dnsmasq, добавляет пользователя в
группу `docker`, создаёт `/opt/medical-accounting` и настраивает `aptechka.loc`.

Затем:

```bash
cd /opt/medical-accounting
cp .env.example .env
# задать свой пароль PostgreSQL
chmod 600 .env
./deploy/update.sh
```

`update.sh` делает backup БД, забирает изменения из Git, собирает образ на сервере, перезапускает
контейнеры и ждёт `/actuator/health`.

Обновление приложения:

```bash
cd /opt/medical-accounting
./deploy/update.sh
```

Резервные копии лежат в `backups/`, хранятся 14 дней. Откат приложения на предыдущий образ:

```bash
./deploy/rollback.sh
```

Откат не откатывает миграции БД; при необходимости восстановите дамп из `backups/`.

Для `aptechka.loc` роутер должен отдавать этот адрес на `192.168.1.77` (через локальную DNS-запись
или DNS-сервер `192.168.1.77`). IP сервера лучше зарезервировать в DHCP роутера.

### Настройки через переменные окружения

| Переменная | По умолчанию |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/medical_accounting` |
| `DB_USERNAME` | `medical` |
| `DB_PASSWORD` | `medical` |
| `DB_POOL_SIZE` | `10` |
| `SERVER_PORT` | `8080` |
| `APP_LOG_LEVEL` | `INFO` (для операций чтения — `DEBUG`) |

Для фронтенда можно задать `VITE_API_BASE_URL` (по умолчанию `/api/v1`). В dev-режиме Vite
проксирует запросы на `http://localhost:8080`, поэтому обычно переменная не нужна.

### Swagger UI и health

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health: `http://localhost:8080/actuator/health`

## REST API

Базовый путь: `/api/v1`. Java-контракт (интерфейсы и DTO) находится в модуле
`medical-accounting-api`; приложение реализует эти интерфейсы в `medical-accounting-app`.

### Справочник лекарств

| Метод | Путь | Назначение |
| --- | --- | --- |
| `POST` | `/medications` | Добавить лекарство в справочник |
| `GET` | `/medications` | Список/поиск лекарств |
| `GET` | `/medications/{id}` | Получить лекарство |
| `PUT` | `/medications/{id}` | Изменить лекарство |
| `DELETE` | `/medications/{id}?cascade=false` | Удалить лекарство |

`DELETE` без `cascade=true` вернёт `409 Conflict`, если лекарство используется в аптечке.
С `cascade=true` сначала удаляются его позиции из аптечки.

### Аптечка

| Метод | Путь | Назначение |
| --- | --- | --- |
| `POST` | `/inventory` | Добавить позицию в аптечку |
| `GET` | `/inventory` | Список/поиск позиций аптечки |
| `GET` | `/inventory/{id}` | Получить позицию |
| `POST` | `/inventory/{id}/decrement` | Уменьшить остаток |
| `DELETE` | `/inventory/{id}` | Удалить позицию |

Начальное количество при добавлении позиции должно быть больше нуля. Уменьшить остаток можно
ровно до нуля; позиция с нулевым остатком остаётся в аптечке, пока её не удалят.

## Примеры

### Добавить порошок в пакетиках

```bash
curl -X POST http://localhost:8080/api/v1/medications \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Смекта",
    "activeIngredients": ["Смектит диоктаэдрический"],
    "dosage": "3 г",
    "form": "POWDER",
    "packaging": "SACHET"
  }'
```

Ответ `201 Created`:

```json
{
  "id": "8f32c7e4-5b1f-4c53-a9a3-5f6c7d8e9f00",
  "name": "Смекта",
  "activeIngredients": ["Смектит диоктаэдрический"],
  "dosage": "3 г",
  "form": "POWDER",
  "formDisplayName": "порошок",
  "packaging": "SACHET",
  "packagingDisplayName": "пакетик",
  "stockUnit": "SACHET",
  "stockUnitDisplayName": "пакетик",
  "createdAt": "2026-12-05T10:00:00Z",
  "updatedAt": "2026-12-05T10:00:00Z"
}
```

### Добавить порошок в баночке и сироп

```bash
curl -X POST http://localhost:8080/api/v1/medications \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Аскорбиновая кислота",
    "activeIngredients": ["Аскорбиновая кислота"],
    "dosage": "100 г",
    "form": "POWDER",
    "packaging": "JAR"
  }'

curl -X POST http://localhost:8080/api/v1/medications \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Амброксол",
    "activeIngredients": ["Амброксол"],
    "dosage": "15 мг/5 мл",
    "form": "SYRUP",
    "packaging": "BOTTLE"
  }'
```

Для первой записи единица будет `GRAM`, для второй — `MILLILITER`.

### Добавить позицию в аптечку

```bash
curl -X POST http://localhost:8080/api/v1/inventory \
  -H "Content-Type: application/json" \
  -d '{
    "medicationId": "8f32c7e4-5b1f-4c53-a9a3-5f6c7d8e9f00",
    "quantity": 10
  }'
```

Ответ:

```json
{
  "id": "b6a4d3e2-1c0f-4a9b-8d7e-6f5a4b3c2d1e",
  "medication": {
    "id": "8f32c7e4-5b1f-4c53-a9a3-5f6c7d8e9f00",
    "name": "Смекта",
    "activeIngredients": ["Смектит диоктаэдрический"],
    "dosage": "3 г",
    "form": "POWDER",
    "formDisplayName": "порошок",
    "packaging": "SACHET",
    "packagingDisplayName": "пакетик",
    "stockUnit": "SACHET",
    "stockUnitDisplayName": "пакетик",
    "createdAt": "2026-12-05T10:00:00Z",
    "updatedAt": "2026-12-05T10:00:00Z"
  },
  "quantity": 10,
  "unit": "SACHET",
  "unitDisplayName": "пакетик",
  "createdAt": "2026-12-05T10:01:00Z",
  "updatedAt": "2026-12-05T10:01:00Z"
}
```

### Уменьшить остаток

Для порошка в пакетиках списываются пакетики:

```bash
curl -X POST http://localhost:8080/api/v1/inventory/b6a4d3e2-1c0f-4a9b-8d7e-6f5a4b3c2d1e/decrement \
  -H "Content-Type: application/json" \
  -d '{"amount": 3}'
```

Для сиропа списываются миллилитры:

```bash
curl -X POST "http://localhost:8080/api/v1/inventory/<inventory-id>/decrement" \
  -H "Content-Type: application/json" \
  -d '{"amount": 20.5}'
```

Для порошка в баночке списываются граммы:

```bash
curl -X POST "http://localhost:8080/api/v1/inventory/<inventory-id>/decrement" \
  -H "Content-Type: application/json" \
  -d '{"amount": 12.5}'
```

Если запрошено больше, чем есть, вернётся `409 Conflict`. Если для дискретной единицы передано
дробное количество, вернётся `400 Bad Request`.

### Поиск, фильтрация, сортировка

Поиск по названию или активному компоненту:

```bash
curl --get http://localhost:8080/api/v1/inventory \
  --data-urlencode "search=парацетамол"
```

Только по активному компоненту:

```bash
curl --get http://localhost:8080/api/v1/inventory \
  --data-urlencode "activeIngredient=ибупрофен"
```

Только лекарства в наличии, сначала с наибольшим остатком:

```bash
curl --get http://localhost:8080/api/v1/inventory \
  -d "inStock=true" \
  -d "sort=quantity,desc"
```

Только таблетки, по названию:

```bash
curl --get http://localhost:8080/api/v1/inventory \
  -d "form=TABLET" \
  -d "sort=name,asc"
```

Постранично:

```bash
curl --get http://localhost:8080/api/v1/inventory \
  -d "page=0" \
  -d "size=10"
```

Параметры списка аптечки:

| Параметр | Описание |
| --- | --- |
| `search` | Поиск по названию лекарства **или** активному компоненту |
| `name` | Поиск только по названию |
| `activeIngredient` | Поиск только по активному компоненту |
| `form` | Фильтр по лекарственной форме |
| `packaging` | Фильтр по упаковке |
| `inStock` | `true` — остаток > 0, `false` — остаток = 0 |
| `minQuantity` / `maxQuantity` | Диапазон остатка |
| `page` | Номер страницы, начиная с 0 (по умолчанию 0) |
| `size` | Размер страницы, 1–100 (по умолчанию 20) |
| `sort` | `поле,asc` или `поле,desc`; можно передать несколько раз |

Без `inStock` возвращаются все позиции, включая позиции с нулевым остатком. Для просмотра только
лекарств в наличии используйте `inStock=true`.

Доступные поля сортировки для аптечки: `id`, `name`, `dosage`, `form`, `packaging`, `unit`,
`quantity`, `createdAt`, `updatedAt`.

Для справочника (`GET /api/v1/medications`) доступны `search`, `name`, `activeIngredient`,
`form`, `packaging`, а также пагинация и сортировка по `id`, `name`, `dosage`, `form`,
`packaging`, `unit`, `createdAt`, `updatedAt`.

Сортировка по умолчанию — по названию без учёта регистра. При равенстве названий добавляется
сортировка по `id`, чтобы порядок был стабильным.

### Удаление

```bash
# Удалить позицию из аптечки
curl -X DELETE "http://localhost:8080/api/v1/inventory/<inventory-id>"

# Удалить лекарство из справочника, если оно не используется
curl -X DELETE "http://localhost:8080/api/v1/medications/<medication-id>"

# Удалить лекарство вместе со всеми его позициями в аптечке
curl -X DELETE "http://localhost:8080/api/v1/medications/<medication-id>?cascade=true"
```

## Ошибки

Ошибки возвращаются в формате RFC 7807. Пример ошибки валидации:

```json
{
  "title": "Ошибка валидации",
  "status": 400,
  "detail": "Некоторые поля запроса заполнены некорректно",
  "errors": {
    "name": "Название обязательно",
    "activeIngredients": "Нужен хотя бы один активный компонент"
  }
}
```

Основные коды:

| Код | Когда |
| --- | --- |
| `400` | Некорректный JSON, валидация, несовместимые форма и упаковка, дробное количество для дискретной единицы, неверная сортировка |
| `404` | Лекарство или позиция аптечки не найдены |
| `409` | Недостаточно лекарства для списания, попытка удалить используемое лекарство без `cascade=true`, изменение формы/упаковки при наличии остатка, конфликт конкурентного изменения |
| `500` | Непредвиденная ошибка |

## Тесты

```bash
./mvnw test
```

Интеграционные тесты используют Testcontainers и поднимают PostgreSQL 17 в Docker, поэтому для их
запуска нужен работающий Docker. Тесты проверяют:

- вывод единицы измерения из формы и упаковки;
- отклонение несовместимых комбинаций;
- полный жизненный цикл позиции аптечки;
- списание пакетиков, миллилитров и граммов;
- поиск по названию и активному компоненту;
- фильтрацию, сортировку и пагинацию;
- защиту используемого лекарства от удаления и изменения единицы;
- OpenAPI и health endpoints.

Проверка типов и production-сборка фронтенда:

```bash
cd medical-accounting-web
npm ci
npm run build
```

`./mvnw clean package` собирает фронтенд и вкладывает его в jar приложения. Для быстрой проверки
только backend-тестов фронтенд не требуется.

## Логирование действий

`MedicationService` и `InventoryService` пишут структурированные сообщения через SLF4J/Logback
(логгер создаётся Lombok-аннотацией `@Slf4j`). Ключ `action=` позволяет легко фильтровать события.

Успешные изменяющие операции логируются на уровне `INFO`:

| Событие | Ключ |
| --- | --- |
| Создание лекарства | `action=medication_created` |
| Изменение лекарства | `action=medication_updated` |
| Удаление лекарства | `action=medication_deleted` |
| Добавление позиции в аптечку | `action=inventory_item_added` |
| Списание остатка | `action=inventory_item_decremented` |
| Удаление позиции из аптечки | `action=inventory_item_deleted` |

Отклонённые операции логируются на уровне `WARN`: `medication_update_rejected`,
`medication_delete_rejected`, `inventory_decrement_rejected`. Чтение и поиск — на уровне `DEBUG`
(`medication_get`, `medication_search`, `inventory_item_get`, `inventory_search`).

Пример:

```text
2026-12-06T16:10:08.349+03:00  INFO ... InventoryService : action=inventory_item_decremented itemId=... medicationId=... amount=3 remaining=7 unit=SACHET
```

Чтобы видеть также операции чтения, включите DEBUG для пакета приложения:

```yaml
logging:
  level:
    com.househelp.medicalaccounting: DEBUG
```

## Lombok и MapStruct

- **Lombok** используется для однотипного кода: `@Getter`, `@Builder`, `@NoArgsConstructor`,
  `@RequiredArgsConstructor` и `@Slf4j`. Билдеры применяются для создания JPA-сущностей
  `Medication` и `InventoryItem`, конструкторы сервисов и контроллеров генерируются Lombok.
- **MapStruct** используется вместо ручных мапперов. `MedicationMapper` и `InventoryMapper` —
  Spring-бины; их реализации `*MapperImpl` генерируются при компиляции. Настроены
  `componentModel = SPRING`, constructor injection и `unmappedTargetPolicy = ERROR`, поэтому
  забытое поле в DTO не пройдёт сборку.
- Annotation processors настроены в `pom.xml`; порядок — Lombok, Lombok-MapStruct binding,
  MapStruct processor.

## Решения по реализации

- **Единица остатка выводится из формы и упаковки.** Это исключает ситуацию, когда для жидкости
  случайно указали «штуки», а для порошка в пакетиках — граммы.
- **Позиция аптечки хранит только количество.** Единица берётся из лекарства, поэтому остаток
  невозможно рассинхронизировать с формой.
- **Форму и упаковку нельзя изменить, пока у лекарства есть позиции в аптечке.** Иначе изменился бы
  смысл уже сохранённого остатка. Нужно сначала удалить позиции.
- **Удаление лекарства из справочника защищено.** По умолчанию возвращается `409`; явный
  `cascade=true` удаляет и позиции.
- **Поиск работает по нормализованным колонкам.** Регистронезависимый поиск по кириллице не зависит
  от языковых настроек PostgreSQL.
- **Конкурентное списание.** Позиция блокируется `SELECT ... FOR UPDATE`, дополнительно включена
  оптимистическая блокировка (`@Version`).
- **Пагинация и сортировка используют белый список полей.** Нельзя сортировать по произвольному
  свойству сущности; ошибка возвращается как `400` с перечнем доступных полей.
- **Маппинг выполняется MapStruct.** Ручные преобразования сущностей в DTO удалены; при изменении
  DTO сборка укажет на незаполненное поле.

## Структура проекта

```text
pom.xml                                  # родительский агрегатор и общие настройки
medical-accounting-api/                  # контракт REST API
└── src/main/java/com/househelp/medicalaccounting/api
    ├── common/PageResponse.java
    ├── medication
    │   ├── MedicationApi.java
    │   ├── MedicationForm.java
    │   ├── Packaging.java
    │   ├── StockUnit.java
    │   └── dto
    └── inventory
        ├── InventoryApi.java
        └── dto

medical-accounting-web/                  # React-фронтенд
├── src
│   ├── App.tsx                          # главная страница, поиск, фильтры, сортировка
│   ├── api.ts                           # клиент REST API
│   ├── catalog.ts                       # формы, упаковки, единицы измерения
│   └── components                       # модальные окна, карточка, список
├── package.json
└── vite.config.ts

medical-accounting-app/                  # реализация сервиса
├── src/main/java/com/househelp/medicalaccounting
│   ├── common
│   │   ├── api      # PageableFactory, PageResponseFactory
│   │   ├── error    # исключения и единый обработчик ошибок
│   │   ├── measure  # нормализация количеств
│   │   └── text     # нормализация поисковых строк
│   ├── inventory
│   │   ├── api      # контроллер, реализующий InventoryApi
│   │   ├── domain   # InventoryItem, репозиторий
│   │   └── service  # бизнес-логика, спецификации, MapStruct-маппер, логирование
│   ├── medication
│   │   ├── api      # контроллер, реализующий MedicationApi
│   │   ├── domain   # Medication, StockUnitResolver, репозиторий
│   │   └── service  # бизнес-логика, спецификации, MapStruct-маппер, логирование
│   └── config       # OpenAPI
├── src/main/resources
│   ├── application.yaml
│   └── db/migration # Flyway-миграции
└── src/test         # интеграционные тесты и тесты правил
```

## Ограничения и возможные расширения

- Сервис не содержит аутентификации/авторизации. Для публичного развёртывания добавьте
  Spring Security.
- Не отслеживаются сроки годности и партии. При необходимости их можно добавить в `InventoryItem`.
- Логирование действий идёт в SLF4J/Logback; отдельной таблицы аудита в БД нет.
- Нет стартовых данных: справочник и аптечка заполняются через интерфейс или API.
