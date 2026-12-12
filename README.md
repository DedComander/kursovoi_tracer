# Персональный финансовый трекер

Учебный проект на Spring Boot: учёт личных доходов и расходов, счета, бюджеты,
уведомления о превышении лимитов и административная панель.

## Стек

- Java 17, Spring Boot 4.1.1
- Spring MVC, Thymeleaf, Spring Data JPA, Spring Security
- Jakarta Bean Validation, Spring Mail
- H2 (профиль разработки), PostgreSQL + Flyway (профиль postgres)
- Bootstrap 5.3.3 локально, без CDN

## Запуск

```bash
mvn spring-boot:run
```

Приложение открывается по адресу <http://localhost:8099>.

По умолчанию активен профиль `h2`: база создаётся в памяти, демо-данные
загружаются из `src/main/resources/data-h2.sql`.

Демо-учётные записи:

| Роль | E-mail | Пароль |
|---|---|---|
| Пользователь | `demo@mail.ru` | `demo123` |
| Администратор | `admin@mail.ru` | `admin123` |

## Профили

- `h2` — `create-drop`, данные из `data-h2.sql`, веб-консоль `/h2-console`.
- `postgres` — схема создаётся миграциями Flyway, Hibernate работает в режиме
  `validate`.

Для PostgreSQL задайте параметры подключения в
`src/main/resources/application-postgres.properties` или через переменные
окружения.

## Почта

При `app.mail.enabled=false` письмо о превышении лимита печатается в лог.
Для реальной отправки включите флаг и добавьте SMTP-настройки в
`src/main/resources/application-local.properties`. Этот файл исключён из Git:
пароли не должны попадать в репозиторий.

## Структура

```text
src/main/java/com/financetracker/
├─ config/        SecurityConfig
├─ controller/    контроллеры страниц и админки
├─ dto/           формы и представления
├─ event/         событие превышения лимита
├─ exception/     BusinessException
├─ model/         сущности и перечисления
├─ repository/    интерфейсы Spring Data
└─ service/       бизнес-логика

src/main/resources/
├─ templates/     Thymeleaf-шаблоны
├─ static/        CSS, Bootstrap, изображения
├─ db/migration/  миграции Flyway
└─ data-h2.sql    демо-данные для H2
```

Документация и диаграммы находятся в каталоге `docs/`.
