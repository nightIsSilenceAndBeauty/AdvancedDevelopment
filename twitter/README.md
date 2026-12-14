# Twitter backend

Бэкенд для пользователей, подписок, сообщений и реакций. Он состоит из двух сервисов, у каждого своя база PostgreSQL.

## Как устроен проект

- `users-service` управляет аккаунтами, профилями, ролями и подписками.
- `messages-service` хранит сообщения и реакции, отдаёт общую ленту и ленту подписок.
- `users_db` принадлежит Users Service, `messages_db` - Messages Service. Сервисы не читают базы друг друга.
- Для ленты Messages Service запрашивает список подписок у Users Service по внутреннему API. Лента формируется при запросе, без кэша.

## Настройки подключения

Логин и пароль обеих баз задаются в локальном файле `.env`. Compose читает его автоматически при запуске. Файл `.env` добавлен в `.gitignore`, поэтому локальные учётные данные не попадают в репозиторий. Шаблон для другой машины находится в `.env.example`; перед запуском его нужно скопировать в `.env` и задать свои значения.

В текущем `.env` лежат только локальные учебные учётные данные. Перед размещением сервиса на внешнем сервере их нужно заменить на секреты для этого окружения.

## Структура кода

Код обоих сервисов разделён на слои.

- `controller` принимает запросы и передаёт их сервисному слою.
- `dto` содержит структуры запросов и правила проверки входных данных.
- `service` выполняет сценарии приложения и проверяет роли и права.
- `repository` содержит Spring Data JPA-интерфейсы. Для сложных выборок используются JPQL-запросы.
- `entity` описывает таблицы и поля базы данных.
- `security` проверяет JWT. В Messages Service папка `client` содержит вызовы внутреннего API Users.

## Запуск

Из папки `twitter` запустите сервисы:

```bash
docker compose up --build
```

При первом запуске Docker Compose создаёт ключи JWT и сохраняет их в томах Docker. При следующих запусках используется та же пара ключей.

Users Service доступен на `http://localhost:8081`, Messages Service - на `http://localhost:8082`. Базы доступны только сервисам внутри сети Docker Compose и наружу не публикуются.

## Использование API

Создайте аккаунт в Users Service:

```http
POST /api/v1/auth/register
Content-Type: application/json

{
  "first_name": "Анна",
  "last_name": "Иванова",
  "email": "anna@example.com",
  "phone_number": "+70000000001",
  "password": "secret123"
}
```

Регистрация назначает роль `user`. Чтобы войти и получить JWT, отправьте `POST /api/v1/auth/login` с email и паролем. В защищённых запросах передавайте токен:

```http
Authorization: Bearer <JWT>
```

Первый администратор назначается вручную в `users_db`. Откройте консоль PostgreSQL:

```bash
docker compose exec users-db psql -U postgres -d users_db
```

Добавьте роль нужному аккаунту:

```sql
INSERT INTO user_role(user_id, role_id)
SELECT u.id, r.id
FROM users u
JOIN roles r ON r.name = 'administrator'
WHERE lower(u.email) = lower('admin@example.com')
ON CONFLICT DO NOTHING;
```

Администратор выдаёт другим аккаунтам роли `producer` и `subscriber` через `POST /api/v1/users/{id}/roles`, например с телом `{"role":"producer"}`.

## Вход через GitHub

Зарегистрируйте GitHub OAuth App и укажите callback URL
`http://localhost:8081/login/oauth2/code/github`. Установите
`GITHUB_OAUTH_ENABLED=true`, `GITHUB_CLIENT_ID` и `GITHUB_CLIENT_SECRET` в
`.env`. Для другого адреса обновите `GITHUB_REDIRECT_URI` и callback в GitHub.

Для первой привязки получите JWT через вход по паролю. Откройте
`http://localhost:8081/api/v1/users/1` в браузере и выполните в консоли
этой вкладки, подставив JWT:

```javascript
const response = await fetch('/api/v1/auth/github/link', {
  method: 'POST',
  headers: { Authorization: 'Bearer <JWT>' },
});
if (!response.ok) throw new Error(await response.text());
location.assign((await response.json()).authorization_url);
```

После подтверждения callback вернёт JSON с локальным профилем и JWT. Для следующих входов откройте
`http://localhost:8081/oauth2/authorization/github`.

Новые локальные аккаунты по-прежнему создаются через регистрацию.
GitHub может быть привязан к одному локальному аккаунту.

## Users Service

| Метод и путь | Кто может вызвать | Условия |
|---|---|---|
| `POST /api/v1/auth/register` | Любой | Имя, фамилия, email и пароль; пароль от 8 символов. Аккаунту назначается `user`. |
| `POST /api/v1/auth/login` | Любой | Нужны правильные email и пароль. В ответе приходит JWT. |
| `GET /api/v1/users/me` | Любой вошедший пользователь | Нужен действительный JWT. |
| `PATCH /api/v1/users/me` | Любой вошедший пользователь | Меняет только собственное имя, фамилию или телефон. |
| `GET /api/v1/users/{id}` | Любой | Публичный профиль без email и телефона. |
| `GET /api/v1/users?role=producer` | Роль `user` | Возвращает список аккаунтов, при `role` - отфильтрованный список. |
| `PUT /api/v1/users/me/subscriptions/{producerId}` | Роль `subscriber` | Целевой аккаунт должен иметь `producer`; подписаться на себя нельзя. Повторная подписка не создаёт дубль. |
| `DELETE /api/v1/users/me/subscriptions/{producerId}` | Роль `subscriber` | Удаляет свою подписку. |
| `GET /api/v1/users/me/subscriptions` | Роль `subscriber` | Возвращает ID авторов, на которых подписан текущий пользователь. |
| `GET /api/v1/users/{id}/subscribers` | Роль `producer` | Можно посмотреть подписчиков только своего аккаунта. |
| `GET /api/v1/roles` | Роль `administrator` | Возвращает список ролей. |
| `POST /api/v1/users/{id}/roles` | Роль `administrator` | Тело: `{"role":"producer"}` или другая существующая роль. |
| `DELETE /api/v1/users/{id}/roles/{role}` | Роль `administrator` | Удаляет дополнительную роль; базовую `user` удалить нельзя. |
| `DELETE /api/v1/users/{id}` | Роль `administrator` | Удаляет аккаунт. |
| `GET /api/v1/internal/users/{userId}/subscriptions` | Только другой сервис | Вместо пользовательского JWT нужен заголовок `X-Service-Token`. Messages Service использует этот маршрут для сборки ленты. |

## Messages Service

| Метод и путь | Кто может вызвать | Условия |
|---|---|---|
| `POST /api/v1/messages` | Роль `producer` | Текст не пустой, максимум 5000 символов. Автор берётся из JWT. |
| `GET /api/v1/messages` | Любой | Общая лента; `?author_id=ID` фильтрует сообщения автора. |
| `GET /api/v1/messages/{id}` | Любой | Возвращает сообщение и счётчики реакций. |
| `GET /api/v1/feed?limit=20&cursor=...` | Роль `subscriber` | Показывает сообщения авторов из подписок текущего пользователя. `limit` от 1 до 100; следующая страница запрашивается с `next_cursor` из предыдущего ответа. |
| `PATCH /api/v1/messages/{id}` | Автор сообщения | Нужен JWT; менять можно только своё сообщение. |
| `DELETE /api/v1/messages/{id}` | Автор сообщения или `administrator` | Удаляет сообщение. |
| `PUT /api/v1/messages/{id}/reaction` | Любой вошедший пользователь | Нужен JWT; тип: `like`, `dislike`, `heart`, `laugh`, `wow` или `sad`. Повторный запрос меняет свою реакцию. |
| `DELETE /api/v1/messages/{id}/reaction` | Любой вошедший пользователь | Удаляет собственную реакцию. |
| `GET /api/v1/messages/{id}/reactions` | Любой | Возвращает количество реакций каждого типа. |

Реакции привязаны к ID пользователя из токена. В `messages_db` хранятся ID автора и пользователя. Связь между сервисами проходит через API.

Пароли хранятся в виде хэшей BCrypt. Users подписывает JWT закрытым ключом, Messages проверяет JWT открытым ключом. Внутренние запросы к Users защищены отдельным `X-Service-Token`.