# Система учёта заявок сотрудников


### Структура проекта

```
src/main/java/com/example/test_task/
    TestTaskApplication.java          -- точка входа Spring Boot

    model/
        Employee.java                 -- сущность "Сотрудник"
        Request.java                  -- сущность "Заявка"
        RequestStatus.java            -- enum статусов + валидация переходов

    repository/
        EmployeeRepository.java       -- доступ к данным сотрудников
        RequestRepository.java        -- запросы к заявкам с фильтрами

    service/
        EmployeeService.java          -- бизнес-логика сотрудников
        RequestService.java           -- бизнес-логика заявок
        ReportService.java            -- формирование отчётов
        TestDataGenerationService.java -- генерация тестовых данных

    controller/
        EmployeeController.java       -- REST API сотрудников
        RequestController.java        -- REST API заявок
        ReportController.java         -- REST API отчётов
        PerformanceController.java    -- бенчмарк и оптимизация

    dto/
        EmployeeDto.java              -- DTO ответа сотрудника
        CreateEmployeeDto.java        -- DTO запроса на создание сотрудника
        RequestDto.java               -- DTO ответа заявки
        CreateRequestDto.java         -- DTO запроса на создание заявки
        UpdateStatusDto.java          -- DTO смены статуса
        UpdatePerformerDto.java       -- DTO смены исполнителя
        PageResponse.java             -- обёртка для пагинации
        ReportDto.java                -- DTO отчёта

    exception/
        EntityNotFoundException.java          -- сущность не найдена
        InvalidStatusTransitionException.java -- запрещённый переход статуса
        GlobalExceptionHandler.java          -- обработка ошибок

src/main/resources/
    application.properties            -- конфигурация приложения

    db/migration/
        V1__create_employees_table.sql -- схема таблицы employees
        V2__create_requests_table.sql  -- схема таблицы requests + индексы
```

### Технологии

- Java 21
- Spring Boot 4.1.0 (Spring MVC, Spring Data JPA, Flyway)
- PostgreSQL 14
- Hibernate / JPA
- HikariCP (connection pool)

---

## Инструкция по запуску

### Предварительные требования

- Java 21+
- Docker (для PostgreSQL)
- Maven (или использовать встроенный `mvnw`)

### Шаги запуска

```bash
# 1. Клонировать репозиторий
git clone https://github.com/Alex51210/test-project.git
cd test-project

# 2. Поднять PostgreSQL
docker-compose up -d

# 3. Запустить приложение
./mvnw spring-boot:run
```

Приложение будет доступно на `http://localhost:8080`.

### Генерация тестовых данных

```bash
# Создать 1000 сотрудников и 1 000 000 заявок
curl -X POST "http://localhost:8080/api/test-data/generate?employees=1000&requests=1000000"
```

---

## Описание бизнес-процесса

### Жизненный цикл заявки

Заявка создаётся сотрудником (автором) и назначается исполнителю. Заявка проходит три этапа:

1. **Новая (NEW)** — заявка создана, ожидает начала работы.
2. **В работе (IN_PROGRESS)** — исполнитель приступил к выполнению.
3. **Выполнена (COMPLETED)** — работа завершена.

### Участники процесса

- **Автор** — сотрудник, создавший заявку.
- **Исполнитель** — сотрудник, ответственный за выполнение.
- Автор и исполнитель могут быть разными людьми или одним и тем же.

### Действия над заявкой

| Действие | Описание |
|----------|----------|
| Создание | Автор указывает описание, исполнителя, срок выполнения |
| Смена статуса | Исполнитель переводит заявку на следующий этап |
| Смена исполнителя | Переназначение ответственного |
| Фильтрация | Поиск заявок по статусу, исполнителю, подразделению, просроченным |

### Просроченные заявки

Заявка считается просроченной, если:
- срок выполнения (`deadline`) истёк (меньше текущей даты)
- заявка НЕ в статусе «Выполнена»

---

## Описание бизнес-правил

### Правила переходов между статусами

Реализовано в `RequestStatus.canTransitionTo()` через Map допустимых переходов:

```
NEW          → IN_PROGRESS  (разрешено)
IN_PROGRESS  → COMPLETED    (разрешено)
COMPLETED    → *            (запрещено — терминальный статус)
```

Запрещённые переходы:
- **NEW → COMPLETED** — нельзя пропускать этап «В работе»
- **COMPLETED → IN_PROGRESS** — нельзя вернуть завершённую заявку
- **COMPLETED → NEW** — нельзя вернуть завершённую заявку

Попытка запрещённого перехода возвращает HTTP 400 Bad Request:
```json
{"error": "Transition from NEW to COMPLETED is not allowed"}
```

### Правила генерации номера

Номер заявки формируется автоматически: `REQ-{NNNNNNN}` (7 цифр с ведущими нулями). Номер уникален и неизменяем.

### Правила фильтрации

- Фильтры комбинируются через AND.
- Параметр `overdue=true` добавляет условие: `deadline < CURRENT_DATE AND status <> 'COMPLETED'`.
- Все фильтры опциональны — без параметров возвращаются все заявки.

---

## Оптимизация базы данных и результаты замеров

### Тестовые данные

- 1 000 сотрудников
- 1 000 000 заявок
- Распределение статусов: ~20% NEW, ~30% IN_PROGRESS, ~50% COMPLETED

### Запрос для анализа

Запрос выводит все просроченные заявки конкретного исполнителя в статусе «В работе», отсортированные по сроку выполнения:

```sql
SELECT COUNT(*) FROM requests
WHERE performer_id = ? AND status = 'IN_PROGRESS' AND deadline < CURRENT_DATE;

SELECT id FROM requests
WHERE performer_id = ? AND status = 'IN_PROGRESS' AND deadline < CURRENT_DATE
ORDER BY deadline ASC LIMIT 100;
```

### До оптимизации

Без составного индекса PostgreSQL выполняет **Seq Scan** — полный перебор всех 1 000 000 строк. Используются только отдельные индексы по `performer_id`, `status`, `deadline`, но комбинируются они хешем или merge join, что дороже.

### Оптимизация

Создан составной B-tree индекс:

```sql
CREATE INDEX idx_requests_performer_status_deadline
ON requests (performer_id, status, deadline);
```

**Почему ускоряет:**
- Индекс покрывает все три условия WHERE и ORDER BY — PostgreSQL использует **Index Scan** вместо Seq Scan.
- Строки в индексе уже отсортированы по `deadline` — дополнительная сортировка не требуется.
- Результат: один поиск по индексу вместо полного перебора таблицы.

### Результаты замеров

| Метрика | Без индекса | С индексом | Ускорение |
|---------|------------|-----------|-----------|
| COUNT запрос | ~11.15 мс | ~1.13 мс | **9.83x** |
| Сортированный запрос (LIMIT 100) | ~3.92 мс | ~1.11 мс | **3.55x** |

### Дополнительные методы оптимизации

1. **Partial index** — индекс только для `status = 'IN_PROGRESS'` уменьшает размер индекса и ускоряет вставку:
   ```sql
   CREATE INDEX idx_requests_in_progress_deadline
   ON requests (performer_id, deadline)
   WHERE status = 'IN_PROGRESS';
   ```

2. **Partitioning** — разбиение таблицы по `deadline` (по годам или кварталам) для таблиц размером >10M строк. Уменьшает объём данных, сканируемых при запросе.

3. **Covering index** — добавление frequently accessed колонок в индекс для index-only scan:
   ```sql
   CREATE INDEX idx_requests_covering
   ON requests (performer_id, status, deadline) INCLUDE (description, number);
   ```

4. **Connection pool** — HikariCP с `maximum-pool-size=20` для обработки параллельных запросов.

5. **Batch inserts** — `hibernate.jdbc.batch_size=500` + `hibernate.order_inserts=true` для ускорения массовой вставки тестовых данных.

---

## Дополнительное задание: планируемые изменения

### 1. Согласование заявки руководителем

**Текущая модель:** заявка создаётся → сразу переходит в «В работе».

**Требуемые изменения:**

- Добавить промежуточный статус `PENDING_APPROVAL` между `NEW` и `IN_PROGRESS`.
- Новая цепочка: `NEW → PENDING_APPROVAL → IN_PROGRESS → COMPLETED`.
- В таблице `requests` добавить колонку `approved_by` (FK → employees) и `approved_at` (TIMESTAMP).
- Добавить сущность `Approval` или хранить решение руководителя прямо в заявке.
- Реализовать эндпоинт `PATCH /api/requests/{id}/approve` и `PATCH /api/requests/{id}/reject`.
- Правило: заявка может перейти в `IN_PROGRESS` только после согласования руководителем.

**Схема БД (изменения):**
```sql
ALTER TABLE requests ADD COLUMN approved_by BIGINT REFERENCES employees(id);
ALTER TABLE requests ADD COLUMN approved_at TIMESTAMP;
ALTER TABLE requests ADD COLUMN rejection_reason TEXT;
```

### 2. Несколько исполнителей у заявки

**Текущая модель:** один author, один performer (M:1).

**Требуемые изменения:**

- Создать промежуточную таблицу `request_performers`:
  ```sql
  CREATE TABLE request_performers (
      request_id  BIGINT NOT NULL REFERENCES requests(id),
      employee_id BIGINT NOT NULL REFERENCES employees(id),
      assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
      PRIMARY KEY (request_id, employee_id)
  );
  ```
- Убрать `performer_id` из таблицы `requests`.
- Добавить FK индексы на `request_performers`.
- Изменить все запросы фильтрации: вместо `r.performer.id = ?` использовать JOIN через `request_performers`.
- Отчёт «выполненные по исполнителям» агрегировать через JOIN с `request_performers`.

### 3. История изменения статусов

**Текущая модель:** текущий статус хранится в колонке `status` таблицы `requests`.

**Требуемые изменения:**

- Создать таблицу `request_status_history`:
  ```sql
  CREATE TABLE request_status_history (
      id          BIGSERIAL PRIMARY KEY,
      request_id  BIGINT NOT NULL REFERENCES requests(id),
      old_status  VARCHAR(20),
      new_status  VARCHAR(20) NOT NULL,
      changed_by  BIGINT NOT NULL REFERENCES employees(id),
      changed_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
      comment     TEXT
  );
  CREATE INDEX idx_status_history_request ON request_status_history(request_id, changed_at);
  ```
- При каждом переходе статуса записывать строку в `request_status_history`.
- Добавить эндпоинт `GET /api/requests/{id}/history` — история изменений заявки.
- Текущий статус в `requests` оставить для быстрого доступа ( denormalization для производительности ).

### 4. Сроки выполнения зависят от типа заявки

**Текущая модель:** `deadline` задаётся вручную при создании заявки.

**Требуемые изменения:**

- Добавить справочник `request_types`:
  ```sql
  CREATE TABLE request_types (
      id              BIGSERIAL PRIMARY KEY,
      name            VARCHAR(100) NOT NULL UNIQUE,
      default_days    INT NOT NULL,  -- количество дней на выполнение
      description     TEXT
  );
  ```
- В таблицу `requests` добавить колонку `type_id` (FK → request_types).
- При создании заявки, если `deadline` не указан — вычислять как `CURRENT_DATE + type.default_days`.
- Если `deadline` указан вручную — проверять, что он не превышает `CURRENT_DATE + type.default_days * 2` (с запасом).
- Добавить CRUD для справочника типов заявок.

### 5. Разграничение прав доступа

**Роли:**

| Роль | Права |
|------|-------|
| **Сотрудник** | Создавать заявки (только как автор), просматривать свои заявки, менять статус своих заявок |
| **Руководитель** | Всё что сотрудник + согласовывать заявки своего подразделения, назначать исполнителей, просматривать заявки подразделения |
| **Администратор** | Полный доступ: CRUD сотрудников, все заявки, отчёты, генерация данных, управление типами заявок |

**Технические изменения:**

- Добавить таблицу `users` (или связать с `employees`):
  ```sql
  CREATE TABLE user_roles (
      user_id    BIGINT NOT NULL REFERENCES employees(id),
      role       VARCHAR(20) NOT NULL,  -- EMPLOYEE, MANAGER, ADMIN
      PRIMARY KEY (user_id, role)
  );
  ```
- Добавить Spring Security с JWT-аутентификацией.
- Реализовать аннотацию `@PreAuthorize` или кастомные фильтры для проверки ролей.
- Фильтрация заявок: сотрудник видит только свои, руководитель — своё подразделение, администратор — всё.
- Эндпоинты согласования доступны только руководителю и администратору.
- CRUD сотрудников и генерация данных доступны только администратору.

**Пример реализации (Spring Security):**
```java
@PreAuthorize("hasRole('ADMIN') or (hasRole('MANAGER') and @security.isInMyDepartment(#id))")
@GetMapping("/api/requests")
public PageResponse<RequestDto> findAll(...) { ... }
```
