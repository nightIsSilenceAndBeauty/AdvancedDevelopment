# ЛР4. Архитектура сервисов пользователей и сообщений

## 1. Цель и решение

На основе выбранного в ЛР3 подхода спроектировать сервисы, доменные сущности, базы данных и основные SQL-запросы.

Выбран вариант 1 из ЛР3: Service Messages собирает страницу ленты при каждом запросе. Кэш, отдельный Feed Service и материализованная лента в этой версии не используются.

## 2. Архитектура

Система состоит из двух сервисов и двух независимых баз данных.

| Сервис | Ответственность | База |
|---|---|---|
| Service Users | регистрация и вход, профили, роли, подписки | users_db |
| Service Messages | публикация и чтение сообщений, общая лента и лента подписок, реакции | messages_db |

Клиент вызывает нужный сервис напрямую. Messages обращается к Users по внутреннему API за списком авторов, на которых подписан пользователь. Сервисы не читают базы друг друга. Между базами нет внешних ключей: внешние идентификаторы хранятся как BIGINT и проверяются через API.

```mermaid
flowchart LR
    C[Клиент] --> U[Service Users]
    C --> M[Service Messages]
    U --> UDB[(users_db)]
    M --> MDB[(messages_db)]
    M -->|Внутренний запрос подписок| U
```

## 3. Доменные сущности

### Service Users

- **User**: `id`, имя, фамилия, email, телефон, хэш пароля, время создания.
- **Role**: справочник ролей `user`, `producer`, `subscriber`, `administrator`.
- **UserRole**: назначение ролей пользователю; связь многие-ко-многим. При регистрации выдаётся `user`, дополнительные роли может назначать администратор.
- **Subscription**: направленная связь `subscriber_id -> producer_id`. Повторная связь запрещена составным ключом; самоподписка запрещена проверкой.

### Service Messages

- **Message**: `id`, `author_id`, текст, время создания и изменения. `author_id` ссылается на пользователя в другой базе логически, без FK.
- **Reaction**: реакция пользователя на сообщение. Один пользователь может оставить не более одной реакции на сообщение и может сменить её тип.

## 4. Схема users_db

```sql
CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone_number VARCHAR(16) UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE roles (
    id SMALLINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(32) NOT NULL UNIQUE
);

CREATE TABLE user_role (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id SMALLINT NOT NULL REFERENCES roles(id) ON DELETE RESTRICT,
    granted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE subscriptions (
    subscriber_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    producer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (subscriber_id, producer_id),
    CHECK (subscriber_id <> producer_id)
);

CREATE INDEX idx_user_role_role ON user_role(role_id);
CREATE INDEX idx_subscriptions_producer ON subscriptions(producer_id);
```

## 5. Схема messages_db

```sql
CREATE TABLE messages (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    author_id BIGINT NOT NULL,
    text TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_messages_author_created_id
    ON messages(author_id, created_at DESC, id DESC);

CREATE INDEX idx_messages_created_id
    ON messages(created_at DESC, id DESC);

CREATE TABLE reactions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    message_id BIGINT NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (message_id, user_id)
);

CREATE INDEX idx_reactions_user ON reactions(user_id);
```

`user_id` в reactions также принадлежит Users и не имеет межсервисного FK. Перед записью сервис проверяет пользователя через Users либо доверяет валидному токену согласно принятой схеме авторизации.

## 6. Основные сценарии и SQL

### Регистрация пользователя

Users в одной транзакции создаёт пользователя и выдаёт базовую роль `user`.

```sql
BEGIN;
WITH new_user AS (
    INSERT INTO users (first_name, last_name, email, phone_number, password_hash)
    VALUES (:first_name, :last_name, :email, :phone_number, :password_hash)
    RETURNING id
)
INSERT INTO user_role (user_id, role_id)
SELECT id, (SELECT id FROM roles WHERE name = 'user')
FROM new_user;
COMMIT;
```

### Назначение роли

```sql
INSERT INTO user_role (user_id, role_id)
VALUES (:user_id, :role_id)
ON CONFLICT (user_id, role_id) DO NOTHING;
```

### Подписка и отписка

Перед подпиской Users проверяет, что целевой пользователь существует и имеет роль `producer`. Самоподписку запрещает CHECK; повторная подписка не создаёт дубликат.

```sql
INSERT INTO subscriptions (subscriber_id, producer_id)
VALUES (:subscriber_id, :producer_id)
ON CONFLICT (subscriber_id, producer_id) DO NOTHING;

DELETE FROM subscriptions
WHERE subscriber_id = :subscriber_id
  AND producer_id = :producer_id;
```

Получить авторов для ленты:

```sql
SELECT producer_id
FROM subscriptions
WHERE subscriber_id = :subscriber_id
ORDER BY producer_id;
```

### Публикация сообщения

Messages получает автора из токена и проверяет наличие роли `producer` по данным токена.

```sql
INSERT INTO messages (author_id, text)
VALUES (:author_id, :text)
RETURNING id, author_id, text, created_at, updated_at;
```

### Получение общей ленты

```sql
SELECT id, author_id, text, created_at, updated_at
FROM messages
ORDER BY created_at DESC, id DESC
LIMIT :limit OFFSET :offset;
```

### Получение ленты подписок

Сначала Messages получает список `producer_ids` от Users, затем запрашивает сообщения для текущей страницы. Для стабильного порядка добавляется `id` после времени создания.

```sql
SELECT id, author_id, text, created_at, updated_at
FROM messages
WHERE author_id = ANY(:producer_ids)
ORDER BY created_at DESC, id DESC
LIMIT :limit OFFSET :offset;
```

Если `producer_ids` пуст, Messages сразу возвращает пустой список и не выполняет запрос к messages_db. Если Users недоступен, Messages возвращает `503`, а не пустую ленту.

### Редактирование и удаление сообщения

Автор может менять или удалять только своё сообщение; администратор может удалить любое. Проверка прав выполняется по токену и `author_id`.

```sql
UPDATE messages
SET text = :text,
    updated_at = now()
WHERE id = :message_id
  AND author_id = :author_id
RETURNING id, author_id, text, created_at, updated_at;

DELETE FROM messages
WHERE id = :message_id
  AND (author_id = :author_id OR :is_administrator = TRUE);
```

### Реакция

```sql
INSERT INTO reactions (message_id, user_id, type)
VALUES (:message_id, :user_id, :type)
ON CONFLICT (message_id, user_id)
DO UPDATE SET type = EXCLUDED.type, created_at = now();

DELETE FROM reactions
WHERE message_id = :message_id AND user_id = :user_id;
```

### Счётчики реакций

```sql
SELECT type, COUNT(*) AS reaction_count
FROM reactions
WHERE message_id = :message_id
GROUP BY type
ORDER BY type;
```

## 7. Межсервисное взаимодействие

Для запроса ленты:

1. Клиент отправляет `GET /api/v1/messages/feed` в Messages с Bearer-токеном.
2. Messages проверяет токен и получает `subscriber_id`.
3. Messages вызывает внутренний endpoint Users для списка подписок.
4. Users читает `subscriptions` и возвращает `producer_ids`.
5. Messages получает сообщения этих авторов из своей базы, сортирует и возвращает страницу.

Внутренний контракт:

```http
GET /internal/users/{userId}/subscriptions
X-Service-Token: <service-token>
```

Ответ:

```json
{ "producer_ids": [2, 3] }
```

Вызов защищён сервисным токеном; пользовательский токен не передаётся как межсервисный секрет.

## 8. Решения и компромиссы

- Подписки находятся в Users, потому что это отношения пользователей; Messages получает их через API. Это сохраняет границу владения данными.
- Лента собирается при чтении в соответствии с ЛР3. Записи в кэш и предварительная рассылка сообщений не нужны; новые сообщения и изменения подписок видны при следующем запросе.
- Отдельный Feed Service пока не вводится: для текущего этапа он добавил бы ещё одну базу и межсервисные операции без подтверждённой необходимости.
- Индексы ускоряют поиск подписок автора и сообщений автора. Для дальнейших страниц и больших объёмов данных можно перейти с OFFSET на cursor-пагинацию.
- Межсервисные идентификаторы не имеют FK: это ожидаемое следствие отдельных баз данных.
