# Echo Chat Database Design

## 1. Muc tieu

Tai lieu nay mo ta thiet ke database cho he thong chat phan tan muc do do an:

- Khong qua phuc tap
- De implement
- De maintain
- Van co kha nang scale co ban

He thong su dung nhieu storage:

- `PostgreSQL`: auth, conversation, group, media metadata, notification
- `MongoDB`: message history, receipt, inbox state
- `Redis`: presence, connection mapping, cache
- `MinIO`: file binary

## 2. Tong quan phan bo du lieu

| Storage | Muc dich |
|---|---|
| PostgreSQL | Du lieu quan he, can rang buoc va transaction |
| MongoDB | Message ghi nhieu, lich su chat, inbox state |
| Redis | Presence realtime, session mapping, cache |
| MinIO | Avatar, image, file, audio |

## 3. ERD cho PostgreSQL

```mermaid
erDiagram
    USERS {
        uuid id PK
        varchar username UK
        varchar password_hash
        varchar avatar_url
        varchar status
        timestamp created_at
        timestamp updated_at
    }

    REFRESH_TOKENS {
        uuid id PK
        uuid user_id FK
        varchar token_hash
        timestamp expires_at
        timestamp revoked_at
        timestamp created_at
    }

    CONVERSATIONS {
        uuid id PK
        varchar type
        varchar title
        varchar avatar_url
        uuid owner_id
        uuid created_by FK
        varchar status
        timestamp created_at
        timestamp updated_at
        timestamp last_message_at
    }

    DIRECT_CONVERSATIONS {
        uuid user1_id FK
        uuid user2_id FK
        uuid conversation_id FK
        timestamp created_at
    }

    GROUPS {
        uuid id PK
        uuid conversation_id FK
        varchar name
        varchar avatar_url
        uuid owner_id FK
        timestamp created_at
        timestamp updated_at
        varchar status
    }

    GROUP_MEMBERS {
        uuid group_id FK
        uuid user_id FK
        varchar role
        timestamp joined_at
        timestamp left_at
        varchar status
    }

    CONVERSATION_PARTICIPANTS {
        uuid conversation_id FK
        uuid user_id FK
        timestamp joined_at
        uuid last_read_message_id
        timestamp last_read_at
        uuid last_delivered_message_id
        boolean muted
        boolean pinned
        boolean archived
        varchar status
    }

    MEDIA_OBJECTS {
        uuid id PK
        uuid uploader_id FK
        varchar bucket_name
        varchar object_key UK
        varchar original_filename
        varchar mime_type
        bigint size_bytes
        varchar status
        timestamp created_at
    }

    MESSAGE_ATTACHMENTS {
        uuid message_id
        uuid media_id FK
        int sort_order
    }

    NOTIFICATIONS {
        uuid id PK
        uuid user_id FK
        timestamp created_at
        boolean is_read
        timestamp read_at
        varchar type
        varchar title
        varchar content
        varchar reference_type
        uuid reference_id
    }

    USER_DEVICES {
        uuid id PK
        uuid user_id FK
        varchar platform
        text fcm_token UK
        varchar user_agent
        varchar status
        timestamp created_at
        timestamp updated_at
    }

    NOTIFICATION_OUTBOX {
        uuid id PK
        uuid user_id FK
        varchar type
        uuid reference_id
        jsonb payload_json
        varchar status
        int retry_count
        timestamp scheduled_at
        timestamp sent_at
        timestamp created_at
    }

    USERS ||--o{ REFRESH_TOKENS : owns
    USERS ||--o{ CONVERSATIONS : creates
    USERS ||--o{ GROUPS : owns
    USERS ||--o{ GROUP_MEMBERS : joins
    USERS ||--o{ CONVERSATION_PARTICIPANTS : joins
    USERS ||--o{ MEDIA_OBJECTS : uploads
    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ USER_DEVICES : registers
    USERS ||--o{ NOTIFICATION_OUTBOX : receives
    CONVERSATIONS ||--|| DIRECT_CONVERSATIONS : maps
    CONVERSATIONS ||--|| GROUPS : maps
    GROUPS ||--o{ GROUP_MEMBERS : contains
    CONVERSATIONS ||--o{ CONVERSATION_PARTICIPANTS : contains
    MEDIA_OBJECTS ||--o{ MESSAGE_ATTACHMENTS : attaches
}
```

## 4. PostgreSQL schema chi tiet

### 4.1 `users`

Muc dich:

- tai khoan nguoi dung
- auth don gian bang username/password

```sql
CREATE TABLE users (
    id UUID PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    avatar_url VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

Gia tri `status`:

- `ACTIVE`
- `BLOCKED`
- `DELETED`

### 4.2 `refresh_tokens`

Muc dich:

- quan ly refresh token cho login session

```sql
CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    token_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_refresh_tokens_user_id
    ON refresh_tokens(user_id);
```

### 4.3 `conversations`

Muc dich:

- gom ca direct chat va group chat vao 1 abstraction

```sql
CREATE TABLE conversations (
    id UUID PRIMARY KEY,
    type VARCHAR(20) NOT NULL,
    title VARCHAR(255),
    avatar_url VARCHAR(500),
    owner_id UUID,
    created_by UUID NOT NULL REFERENCES users(id),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_message_at TIMESTAMP
);

CREATE INDEX idx_conversations_last_message_at
    ON conversations(last_message_at DESC);
```

Gia tri `type`:

- `DIRECT`
- `GROUP`

### 4.4 `direct_conversations`

Muc dich:

- tranh tao trung conversation 1-1

```sql
CREATE TABLE direct_conversations (
    user1_id UUID NOT NULL REFERENCES users(id),
    user2_id UUID NOT NULL REFERENCES users(id),
    conversation_id UUID NOT NULL UNIQUE REFERENCES conversations(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user1_id, user2_id)
);
```

Quy uoc:

- luon sap xep `user1_id` va `user2_id` theo thu tu tang dan cua UUID string

### 4.5 `groups`

Muc dich:

- metadata cua nhom chat

```sql
CREATE TABLE groups (
    id UUID PRIMARY KEY,
    conversation_id UUID NOT NULL UNIQUE REFERENCES conversations(id),
    name VARCHAR(255) NOT NULL,
    avatar_url VARCHAR(500),
    owner_id UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);
```

### 4.6 `group_members`

Muc dich:

- luu thanh vien va vai tro trong group

```sql
CREATE TABLE group_members (
    group_id UUID NOT NULL REFERENCES groups(id),
    user_id UUID NOT NULL REFERENCES users(id),
    role VARCHAR(20) NOT NULL DEFAULT 'MEMBER',
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    left_at TIMESTAMP,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    PRIMARY KEY (group_id, user_id)
);

CREATE INDEX idx_group_members_user_id
    ON group_members(user_id);
```

Gia tri `role`:

- `OWNER`
- `ADMIN`
- `MEMBER`

### 4.7 `conversation_participants`

Muc dich:

- participant chung cho direct va group
- luu mute, pin, archive, read status

```sql
CREATE TABLE conversation_participants (
    conversation_id UUID NOT NULL REFERENCES conversations(id),
    user_id UUID NOT NULL REFERENCES users(id),
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_read_message_id UUID,
    last_read_at TIMESTAMP,
    last_delivered_message_id UUID,
    muted BOOLEAN NOT NULL DEFAULT FALSE,
    pinned BOOLEAN NOT NULL DEFAULT FALSE,
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    PRIMARY KEY (conversation_id, user_id)
);

CREATE INDEX idx_conversation_participants_user_id
    ON conversation_participants(user_id);
```

### 4.8 `media_objects`

Muc dich:

- metadata cho file trong MinIO

```sql
CREATE TABLE media_objects (
    id UUID PRIMARY KEY,
    uploader_id UUID NOT NULL REFERENCES users(id),
    bucket_name VARCHAR(100) NOT NULL,
    object_key VARCHAR(500) NOT NULL UNIQUE,
    original_filename VARCHAR(255),
    mime_type VARCHAR(100),
    size_bytes BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'READY',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

### 4.9 `message_attachments`

Muc dich:

- map message voi media object

```sql
CREATE TABLE message_attachments (
    message_id UUID NOT NULL,
    media_id UUID NOT NULL REFERENCES media_objects(id),
    sort_order INT NOT NULL DEFAULT 0,
    PRIMARY KEY (message_id, media_id)
);
```

Note:

- `message_id` la id document trong MongoDB
- khong dat foreign key cheo qua MongoDB

### 4.10 `notifications`

Muc dich:

- luu thong bao trong he thong cho web
- phuc vu chuong thong bao, danh sach thong bao, unread badge

```sql
CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    type VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content VARCHAR(500),
    reference_type VARCHAR(50),
    reference_id UUID,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMP
);

CREATE INDEX idx_notifications_user_id
    ON notifications(user_id, is_read, created_at DESC);
```

Gia tri `type` vi du:

- `NEW_MESSAGE`
- `MENTION`
- `GROUP_INVITE`

### 4.11 `user_devices`

Muc dich:

- luu FCM token cua browser web
- dung de gui browser push notification qua Firebase Cloud Messaging

```sql
CREATE TABLE user_devices (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    platform VARCHAR(20) NOT NULL DEFAULT 'WEB',
    fcm_token TEXT NOT NULL UNIQUE,
    user_agent VARCHAR(255),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_user_devices_user_id
    ON user_devices(user_id);
```

Note:

- bang nay can neu ban muon browser push qua FCM
- neu chi can chuong thong bao trong web app thi bang `notifications` la du

### 4.12 `notification_outbox`

Muc dich:

- luu trang thai xu ly notification bat dong bo
- phuc vu retry va debug

```sql
CREATE TABLE notification_outbox (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    type VARCHAR(50) NOT NULL,
    reference_id UUID,
    payload_json JSONB NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    scheduled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_notification_outbox_status
    ON notification_outbox(status, scheduled_at);
```

## 5. MongoDB design

### 5.1 Collection `messages`

Muc dich:

- luu message chinh
- toi uu cho query lich su theo conversation

Document mau:

```json
{
  "_id": "uuid",
  "conversationId": "uuid",
  "senderId": "uuid",
  "messageType": "TEXT",
  "content": {
    "text": "xin chao"
  },
  "attachments": [
    {
      "mediaId": "uuid",
      "type": "IMAGE"
    }
  ],
  "replyToMessageId": null,
  "sequenceNo": 101,
  "createdAt": "2026-03-14T10:00:00Z",
  "editedAt": null,
  "deletedAt": null,
  "status": "ACTIVE"
}
```

Index de xuat:

```javascript
db.messages.createIndex({ conversationId: 1, sequenceNo: 1 }, { unique: true })
db.messages.createIndex({ conversationId: 1, createdAt: -1 })
db.messages.createIndex({ senderId: 1, createdAt: -1 })
```

### 5.2 Collection `message_receipts`

Muc dich:

- track delivered/read cho tung user

Document mau:

```json
{
  "_id": "uuid",
  "messageId": "uuid",
  "userId": "uuid",
  "conversationId": "uuid",
  "status": "READ",
  "deliveredAt": "2026-03-14T10:00:05Z",
  "readAt": "2026-03-14T10:01:00Z"
}
```

Index de xuat:

```javascript
db.message_receipts.createIndex({ messageId: 1, userId: 1 }, { unique: true })
db.message_receipts.createIndex({ conversationId: 1, userId: 1, readAt: -1 })
```

### 5.3 Collection `conversation_user_state`

Muc dich:

- de build inbox nhanh
- de luu unread count va trang thai cua tung user trong tung conversation

Document mau:

```json
{
  "_id": "user-uuid:conversation-uuid",
  "userId": "uuid",
  "conversationId": "conversation-uuid",
  "lastMessageId": "message-uuid",
  "lastMessagePreview": "xin chao",
  "lastMessageAt": "2026-03-14T10:00:00Z",
  "lastReadSequenceNo": 99,
  "unreadCount": 2,
  "pinned": false,
  "archived": false,
  "updatedAt": "2026-03-14T10:00:00Z"
}
```

Index de xuat:

```javascript
db.conversation_user_state.createIndex({ userId: 1, archived: 1, pinned: -1, lastMessageAt: -1 })
```

## 6. Redis design

Redis dung cho du lieu tam thoi va realtime.

### 6.1 Presence

```text
presence:user:{userId} -> ONLINE | OFFLINE
lastseen:user:{userId} -> epoch_millis
```

### 6.2 Connection mapping

```text
conn:user:{userId} -> serverId:sessionId
server:{serverId}:sessions -> set(userId:sessionId)
```

TTL de xuat:

- heartbeat: 20s
- session expire: 60s

## 7. Mapping DB theo service

### `auth-service`

- PostgreSQL:
  - `users`
  - `refresh_tokens`

### `chat-service`

- PostgreSQL:
  - `conversations`
  - `direct_conversations`
  - `groups`
  - `group_members`
  - `conversation_participants`
- Redis:
  - `presence:*`
  - `conn:*`
  - `server:*`
  - `lastseen:*`

### `message-service`

- MongoDB:
  - `messages`
  - `message_receipts`
  - `conversation_user_state`

### `media-service`

- PostgreSQL:
  - `media_objects`
  - `message_attachments`
- MinIO:
  - object file

### `notification-service`

- PostgreSQL:
  - `notifications`
  - `user_devices`
  - `notification_outbox`

## 8. Trinh tu tao bang / collection

PostgreSQL:

1. `users`
2. `refresh_tokens`
3. `conversations`
4. `direct_conversations`
5. `groups`
6. `group_members`
7. `conversation_participants`
8. `media_objects`
9. `message_attachments`
10. `notifications`
11. `user_devices`
12. `notification_outbox`

MongoDB:

1. `messages`
2. `message_receipts`
3. `conversation_user_state`

## 9. Ghi chu cho do an

Day la ban thiet ke can bang:

- Don gian hon production that
- Nhung van co du phan auth, group, realtime, luu tru, media, notification
- De trinh bay trong bao cao va de mo rong khi code

Neu can don gian them nua, co the:

- bo `user_devices` neu chua can browser push qua FCM
- bo `notification_outbox`
- bo `message_receipts`
- bo `message_attachments` va embed attachment trong MongoDB

Nhung ban hien tai la muc vua dep de lam do an.
