# ReservationApp

REST API для управления бронированиями помещений. Реализует CRUD-операции, валидацию данных на уровне DTO и бизнес-логики, а также проверку пересечений временных интервалов.

## Стек технологий

* **Java 21** (использование `record` для DTO)
* **Spring Boot 3.x** (Spring Web, Spring Data JPA, Validation)
* **PostgreSQL** (основная БД)
* **JUnit 5, Mockito, Testcontainers** (покрытие тестами)
* **SLF4J / Logback** (логирование)
* **Maven**

## Архитектурные решения

1. **Разделение слоев и DTO**: Сущности базы данных (`ReservationEntity`) никогда не возвращаются в контроллер. Используются записи (`record`) для входящих запросов и ответов, что гарантирует инкапсуляцию и защиту от излишней сериализации.
2. **Оптимизация проверки конфликтов**: Проверка пересечения интервалов бронирования реализована через кастомный JPQL-запрос в `ReservationRepository`, а не через выгрузку всех записей в память (`findAll()`). Это предотвращает `OutOfMemoryError` и обеспечивает эффективную проверку на стороне СУБД.
3. **Управление состоянием (State Machine)**: Переходы статусов строго контролируются. Невозможно изменить или отменить бронирование, если оно уже имеет статус `APPROVED` или `CANCELLED`.
4. **Глобальная обработка ошибок**: Реализован `@ControllerAdvice`, который перехватывает `EntityNotFoundException`, `IllegalArgumentException` и ошибки валидации, возвращая клиенту стандартизированный `ErrorResponseDto` с корректными HTTP-статусами (400, 404, 500).

## API Endpoints

| Метод | Путь | Описание |
| :--- | :--- | :--- |
| `POST` | `/reservation` | Создать новое бронирование (статус `PENDING`). Требует валидации дат. |
| `GET` | `/reservation/{id}` | Получить информацию о бронировании по ID. |
| `GET` | `/reservation` | Получить список всех бронирований. |
| `PUT` | `/reservation/{id}` | Обновить данные бронирования. Разрешено только для статуса `PENDING`. |
| `POST` | `/reservation/{id}/approve` | Подтвердить бронирование. Выполняет проверку на пересечение интервалов. |
| `DELETE` | `/reservation/{id}/cancel` | Отменить бронирование. Запрещено для статусов `APPROVED` и `CANCELLED`. |

## Требования для запуска

* JDK 21
* Docker (для запуска PostgreSQL и Testcontainers)
* Maven 3.8+

## Запуск проекта

1. Клонируйте репозиторий:
   ```bash
   git clone <your-repo-url>
   cd reservation-service
2. Настройте подключение к базе данных в src/main/resources/application.properties:
   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/reservation_db
   spring.datasource.username=postgres
   spring.datasource.password=postgres
   spring.jpa.hibernate.ddl-auto=update
   spring.jpa.show-sql=true
3. Соберите и запустите приложение:
   ```bash
   mvn clean spring-boot:run

