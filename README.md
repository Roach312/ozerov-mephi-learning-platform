# Учебная платформа (Spring Boot + JPA + PostgreSQL)

Веб-приложение учебной платформы: курсы, модули, уроки, запись студентов, домашние задания, тесты, отзывы и аналитика. ORM — Hibernate/JPA со связями **LAZY**, REST API и интеграционные тесты на Testcontainers.

## Стек

| Компонент | Версия / технология |
|-----------|---------------------|
| Java | 17+ |
| Spring Boot | 4.2 |
| Persistence | Spring Data JPA + Hibernate |
| БД | PostgreSQL 17 |
| Сборка | Maven Wrapper (`./mvnw`) |
| API-документация | springdoc OpenAPI (Swagger UI) |
| Безопасность | Spring Security, JWT (HMAC-SHA256), BCrypt |
| Почта | Spring Mail (SMTP), по умолчанию выключена |
| Тесты | `@SpringBootTest` + Testcontainers |

## Быстрый старт

### 1. PostgreSQL

```bash
docker compose up -d
```

Параметры по умолчанию (см. `docker-compose.yml` и `application.yml`):

| Переменная | Значение по умолчанию |
|------------|------------------------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/learning_platform` |
| `DB_USERNAME` | `learning` |
| `DB_PASSWORD` | `learning` |
| `DDL_AUTO` | `update` (схема создаётся/обновляется из сущностей) |
| `DEMO_DATA_ENABLED` | `true` (демо-данные при старте) |
| `JWT_SECRET` | длинный секрет подписи токена (не короче 32 байт) |
| `JWT_EXPIRATION_HOURS` | `12` |
| `MAIL_ENABLED` | `false` — письма пишутся в лог, SMTP не вызывается |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | SMTP, если почта включена |
| `MAIL_FROM` | адрес отправителя |
| `BOOTSTRAP_ADMIN_EMAIL` / `BOOTSTRAP_ADMIN_PASSWORD` | администратор, если такого email ещё нет |

### 2. Запуск приложения

```bash
./mvnw spring-boot:run
```

- API: http://localhost:8080  
- Swagger UI: http://localhost:8080/swagger-ui.html  
- OpenAPI JSON: http://localhost:8080/v3/api-docs  

При первом запуске Hibernate создаст таблицы, а `DemoDataLoader` заполнит демо-курс «Основы Hibernate» (преподаватель, студенты, модули, задания, тест).

Пароль всех демо-пользователей: `password`.

| Роль | Email |
|------|--------|
| Преподаватель | `ivan.petrov@mephi.ru`, `maria.smirnova@mephi.ru` |
| Студент | `alice@student.mephi.ru`, `boris@student.mephi.ru`, `vera@student.mephi.ru` |
| Администратор | `admin@mephi.ru` |

Если база уже была создана до появления поля `password_hash`, пересоздайте том: `docker compose down -v`.

### 3. Тесты

```bash
./mvnw test
```

Тесты поднимают PostgreSQL в Docker через Testcontainers — отдельный локальный инстанс БД для тестов не нужен.

---

## Архитектура

```
ru.mephi.ozerov.learningplatform
├── entity/          # JPA-сущности (17 @Entity)
├── repository/      # Spring Data JPA
├── service/         # бизнес-логика (@Transactional)
├── security/        # JWT-фильтр и проверки ролей
├── mail/            # письма после фиксации транзакции
├── dto/             # запросы/ответы REST
├── web/             # @RestController + GlobalExceptionHandler
├── event/           # доменные события → уведомления и письма
├── exception/       # NotFound / Conflict / BusinessRule / 401 / 403
├── demo/            # демо-данные и начальный администратор
└── config/          # OpenAPI, JWT, почта
```

Многослойная схема: **Controller → Service → Repository → PostgreSQL**.  
`spring.jpa.open-in-view=false` — сессия Hibernate закрывается вместе с транзакцией сервиса; ленивые коллекции вне транзакции дают `LazyInitializationException` (это ожидаемо и покрыто тестами).

---

## Модель данных (17 сущностей)

| Сущность | Назначение | Ключевые связи |
|----------|------------|----------------|
| `User` | Студент / преподаватель / админ | 1‑M → Course, Enrollment, Submission, QuizSubmission, CourseReview, Notification |
| `Profile` | Био, аватар | **1‑1** → User (LAZY) |
| `Category` | Категория курсов | 1‑M → Course |
| `Course` | Курс | M‑1 Category, Teacher; 1‑M Module, Enrollment, Review; **M‑M** Tag |
| `Tag` | Метки курса | **M‑M** Course (`course_tags`) |
| `Enrollment` | Запись на курс | M‑1 User, Course |
| `CourseReview` | Отзыв | M‑1 Course, User |
| `CourseModule` | Модуль | M‑1 Course; 1‑M Lesson; 1‑1 Quiz |
| `Lesson` | Урок | M‑1 Module; 1‑M Assignment |
| `Assignment` | ДЗ | M‑1 Lesson; 1‑M Submission |
| `Submission` | Решение | M‑1 Assignment, User |
| `Quiz` | Тест модуля | 1‑1 Module; 1‑M Question, QuizSubmission |
| `Question` | Вопрос | M‑1 Quiz; 1‑M AnswerOption |
| `AnswerOption` | Вариант ответа | M‑1 Question |
| `QuizSubmission` | Результат теста | M‑1 Quiz, User; 1‑M QuizAnswer |
| `QuizAnswer` | Выбранный ответ | M‑1 QuizSubmission, Question, AnswerOption |
| `Notification` | Уведомление | M‑1 User |

Все коллекции и `@ManyToOne` / `@OneToOne` настроены на **`FetchType.LAZY`**.

### Типы связей (по ТЗ)

- **1‑1:** User ↔ Profile; Module ↔ Quiz  
- **1‑M:** Course → Modules → Lessons → Assignments; Quiz → Questions → AnswerOptions  
- **M‑M:** Course ↔ Tag (`@ManyToMany` + `course_tags`); User ↔ Course через сущность `Enrollment`

### Каскады

- Удаление **курса** → каскадно модули/уроки/задания/тесты; запрещено, если есть записи студентов / решения / отзывы.  
- Удаление **пользователя** → cascade REMOVE на его enrollments, submissions, quiz results, reviews, notifications.  
- Преподавателя с курсами удалить нельзя.

---

## Основные бизнес-сценарии

| Сценарий | Сервис / API |
|----------|--------------|
| Создать курс (с модулями/уроками) | `POST /api/courses` |
| Добавить модуль / урок | `POST /api/courses/{id}/modules`, `POST /api/modules/{id}/lessons` |
| Записать / отписать студента | `POST|DELETE /api/courses/{id}/enroll?user={userId}` |
| Создать задание и сдать работу | `POST /api/lessons/{id}/assignments`, `POST /api/assignments/{id}/submit` |
| Оценить работу | `PUT /api/submissions/{id}/grade` |
| Создать тест и пройти | `POST /api/modules/{id}/quiz`, `POST /api/quizzes/{id}/take` |
| Отзыв о курсе | `POST /api/courses/{id}/reviews` |
| Успеваемость / рейтинг | `GET /api/users/{id}/performance`, `GET /api/courses/{id}/leaderboard` |

Один студент — одно решение на задание и один отзыв на курс (уникальность + проверки в сервисе).

---

## REST API (кратко)

Полный интерактивный список — в **Swagger UI**. Группы:

| Префикс | Назначение |
|---------|------------|
| `/api/auth` | Регистрация студента, вход, текущий пользователь |
| `/api/users` | CRUD пользователей (создание — только админ), профиль, работы, успеваемость |
| `/api/courses` | CRUD курсов, модули, enroll, students, reviews, leaderboard |
| `/api/modules`, `/api/lessons` | Контент и задания |
| `/api/assignments`, `/api/submissions` | Сдача и оценка ДЗ |
| `/api/quizzes` | Тесты, вопросы, прохождение, статистика |
| `/api/categories`, `/api/tags` | Каталог |
| `/api/enrollments`, `/api/reviews`, `/api/notifications` | Статусы, отзывы, уведомления |

Коды ошибок: `401` (нет токена или он неверен), `403` (роль или владелец не подходят), `404`, `409`, `400` — через `GlobalExceptionHandler` в формате `application/problem+json`.

Почти все методы требуют заголовок `Authorization: Bearer <token>`. Исключения: `POST /api/auth/login`, `POST /api/auth/register`, Swagger.

### Пример: вход и запись на курс

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"alice@student.mephi.ru","password":"password"}' | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')

# id пользователя Алисы смотрите в ответе логина; курс «Основы Hibernate» обычно id=1
curl -s -X POST 'http://localhost:8080/api/courses/1/enroll?user=3' \
  -H "Authorization: Bearer $TOKEN"
```

---

## Ленивая загрузка

В проекте специально отключён Open Session In View (`open-in-view: false`).

1. **Проблема:** `course.getModules()` вне `@Transactional` → `LazyInitializationException`.  
2. **Решения в коде:**
   - загрузка внутри транзакции сервиса;
   - `@EntityGraph` / `JOIN FETCH` в репозиториях;
   - DTO, собранные в сервисе (контроллер не трогает прокси).

Покрыто тестом `LazyLoadingIntegrationTest` (исключение вне сессии + корректная работа после fetch).

---

## Интеграционные тесты

| Класс | Что проверяет |
|-------|----------------|
| `SchemaIntegrationTest` | Создание схемы, FK, join-таблицы |
| `UserLifecycleIntegrationTest` | CRUD пользователей и профиля |
| `CourseRepositoryIntegrationTest` | Каскад persist/delete, теги |
| `CourseServiceIntegrationTest` | Создание структуры курса, обновление, удаление |
| `EnrollmentServiceIntegrationTest` | Запись / отписка, дубликаты |
| `AssignmentWorkflowIntegrationTest` | Задание → сдача → оценка |
| `QuizWorkflowIntegrationTest` | Тест → ответы → балл |
| `ReviewAndAnalyticsIntegrationTest` | Отзывы, рейтинг, успеваемость |
| `LazyLoadingIntegrationTest` | LazyInitializationException и способы обхода |
| `SecurityIntegrationTest` | JWT, 401/403, роли студента и преподавателя |
| `EmailNotificationIntegrationTest` | Письма о новом задании и об оценке |
| `SmtpEmailSenderTest` | Реальная доставка на SMTP (GreenMail) и устойчивость к сбою почты |

---

## Конфигурация без хардкода

Все чувствительные параметры — только в `src/main/resources/application.yml` или через переменные окружения (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `MAIL_PASSWORD`, `DDL_AUTO`, `DEMO_DATA_ENABLED`). В Java-коде паролей и URL нет. Пароли пользователей хранятся как BCrypt-хеш и не возвращаются в JSON.

---

## Дополнительные задания

### REST API

Реализован полный JSON API поверх сервисного слоя: курсы, модули, уроки, запись, задания, тесты, отзывы, каталог. Описание каждого метода — в Swagger UI (`/swagger-ui.html`), кнопка Authorize принимает JWT.

### Аутентификация и авторизация

Spring Security без сессий. Клиент получает JWT через `POST /api/auth/login` или регистрируется как студент через `POST /api/auth/register`. Пароль проверяется BCrypt. Фильтр читает `Authorization: Bearer` и заново загружает пользователя из базы, поэтому смена роли применяется сразу, не дожидаясь истечения токена.

| Кто | Что может |
|-----|-----------|
| Гость | Войти, зарегистрироваться, открыть Swagger |
| Студент | Смотреть курсы и материалы, записываться только собой, сдавать свои работы, проходить свои тесты, оставлять свой отзыв, видеть свою успеваемость. Правильные ответы теста скрыты |
| Преподаватель | Создавать курсы только от своего имени, вести модули, уроки, задания и тесты своих курсов, смотреть решения и ставить оценки, видеть успеваемость и статистику. Чужой курс изменить нельзя |
| Администратор | Пользователи и роли, удаление категорий и тегов, любые курсы, смена преподавателя курса |

Внутренние уведомления (лента `GET /api/users/{id}/notifications`) по-прежнему создаются на запись, новое задание, сдачу и оценку.

### Почта

После фиксации транзакции студентам уходит письмо:

- всем с активной записью на курс — когда преподаватель создал задание;
- автору решения — когда работа оценена.

Включение: `MAIL_ENABLED=true` и параметры SMTP (`MAIL_HOST`, `MAIL_PORT`, при необходимости `MAIL_USERNAME` / `MAIL_PASSWORD`). Пока почта выключена, текст письма пишется в лог и учебная операция не зависит от SMTP. Ошибка доставки тоже не откатывает оценку или задание: письмо уходит уже после commit. Для локального SMTP без регистрации подойдёт [Mailpit](https://github.com/axllent/mailpit) или любой сервер на порту 1025.

### Аналитика

- `GET /api/users/{id}/performance` — успеваемость студента по всем его курсам (задания и тесты).
- `GET /api/courses/{id}/leaderboard` — рейтинг студентов курса.
- `GET /api/quizzes/{id}/statistics` — средний балл, доля сдавших и сложность вопросов. Студенту эта статистика и чужие результаты теста недоступны.

---

## Структура репозитория

```
├── docker-compose.yml      # PostgreSQL
├── pom.xml
├── mvnw / mvnw.cmd
├── README.md
└── src/
    ├── main/java/...       # приложение
    ├── main/resources/application.yml
    └── test/java/...       # интеграционные тесты + support/
```
