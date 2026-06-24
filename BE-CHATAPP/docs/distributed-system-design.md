# Echo Chat Distributed System Design

## 1. Muc tieu

Tai lieu nay thiet ke he thong chat phan tan cho do an theo huong:

- De code va de demo
- Co the scale ngang va dat sau load balancer
- Khong qua phuc tap nhu production doanh nghiep
- Van co day du auth, realtime chat, group, luu message, media, notification

Pham vi user don gian:

- username
- password
- avatar_url

Khong can:

- verify email
- so dien thoai
- ngay sinh

## 2. Kien truc tong the

He thong duoc tach thanh 6 service:

1. `api-gateway`
2. `auth-service`
3. `chat-service`
4. `message-service`
5. `media-service`
6. `notification-service`

Ha tang dung chung:

- `Load Balancer`: Nginx hoac cloud LB
- `PostgreSQL`: du lieu quan he
- `MongoDB`: lich su tin nhan
- `Redis`: presence, session, cache
- `RabbitMQ`: event/message queue
- `MinIO`: luu file media

## 3. So do logic

```text
Client Web
        |
        v
   Load Balancer
        |
        v
    API Gateway
   /    |    \
  v     v     v
Auth  Chat  Media
         |
         v
   RabbitMQ Events
     /         \
    v           v
Message    Notification

Redis: presence + session mapping
PostgreSQL: auth, conversation, group, media, notification
MongoDB: messages
MinIO: files
```

## 4. Vai tro tung service

### 4.1 `api-gateway`

Nhiem vu:

- Diem vao duy nhat cho client
- Verify JWT
- Route request den service dung
- Rate limit co ban
- Gan `X-User-Id`, `X-Request-Id`
- Forward WebSocket handshake den `chat-service`

Scale:

- Co the chay nhieu instance sau Load Balancer

Cong nghe:

- Spring Cloud Gateway
- Spring Security
- Redis optional cho rate limit

Khong can DB rieng.

### 4.2 `auth-service`

Nhiem vu:

- Dang ky
- Dang nhap
- Dang xuat
- Refresh token
- Quan ly profile co ban cua user

Cong nghe:

- Spring Boot
- Spring Security
- JWT
- PostgreSQL

DB:

- PostgreSQL

Scale:

- Stateless
- Co the scale ngang sau LB

### 4.3 `chat-service`

Nhiem vu:

- Quan ly WebSocket session
- Realtime 1-1 va group chat
- Quan ly presence va mapping ket noi trong Redis
- Quan ly conversation metadata va group metadata
- Nhận message tu client
- Publish event vao RabbitMQ
- Push realtime cho user dang online

Cong nghe:

- Spring Boot
- Spring WebSocket
- Spring Data JPA
- Spring Data Redis
- RabbitMQ
- PostgreSQL
- Redis

Scale:

- Chay nhieu instance sau LB
- Mỗi user ket noi WS vao bat ky node nao
- Redis luu `userId -> serverId/sessionId`
- RabbitMQ giup cac node dong bo event

### 4.4 `message-service`

Nhiem vu:

- Consume `message.created`
- Luu message vinh vien
- Query lich su chat
- Luu read receipt
- Build inbox state co ban

Cong nghe:

- Spring Boot
- Spring Data MongoDB
- RabbitMQ
- MongoDB

Scale:

- Consumer co the scale theo queue
- API doc lich su co the scale ngang

### 4.5 `media-service`

Nhiem vu:

- Tao presigned upload URL
- Hoan tat upload
- Luu metadata file
- Download file qua URL

Cong nghe:

- Spring Boot
- PostgreSQL
- MinIO

Scale:

- Scale ngang duoc
- File luu trong MinIO nen app stateless

### 4.6 `notification-service`

Nhiem vu:

- Tao notification trong he thong cho user
- Quan ly FCM token cua trinh duyet web
- Consume event tin nhan moi
- Kiem tra nguoi nhan offline
- Gui web notification
- Gui browser push notification qua FCM neu user da cho phep notification

Cong nghe:

- Spring Boot
- PostgreSQL
- RabbitMQ
- Firebase Cloud Messaging (FCM)

Scale:

- Scale ngang theo queue consumer

## 5. Cach scale va load balancing

### 5.1 HTTP API

- Dat `api-gateway` sau `Load Balancer`
- LB round-robin den nhieu instance `api-gateway`
- Gateway route toi nhieu instance backend

### 5.2 WebSocket

WebSocket duoc can nhac rieng:

- Client ket noi qua LB den `chat-service`
- Sau khi ket noi, session ton tai tren 1 node cu the
- Redis luu mapping user dang o node nao
- Khi node A nhan message cho user dang noi o node B, node A publish event, node B consume va push message den local session

### 5.3 Presence

- Presence khong luu trong RAM duy nhat cua 1 node
- Redis la source trung tam
- Neu 1 node chet, key session se het han theo TTL

### 5.4 Message processing

- Chat-service khong luu message lau dai
- Chat-service publish event `message.created` vao RabbitMQ
- Message-service consume va persist vao MongoDB
- Notification-service consume cung event neu can

## 6. Luong nghiep vu chinh

### 6.1 Dang nhap

1. Client goi `POST /auth/login`
2. `auth-service` kiem tra username/password
3. Tra `access_token` va `refresh_token`
4. Client dung access token cho HTTP va WS

### 6.2 Ket noi WebSocket

1. Client ket noi `/ws/chat`
2. Gateway verify token va route vao `chat-service`
3. `chat-service` doc user id tu token
4. Tao session local
5. Luu `presence` va `connection mapping` vao Redis

### 6.3 Gui tin nhan

1. User A gui message qua WS
2. `chat-service` validate conversation va membership
3. Publish `message.created`
4. `message-service` luu MongoDB
5. Neu user B online, node dang giu session cua B push realtime
6. Neu user B offline hoac khong dang mo dung conversation, `notification-service` tao notification record
7. Neu browser cua user B da dang ky FCM token, `notification-service` gui browser push qua FCM

### 6.4 Upload media

1. Client xin `presigned upload URL`
2. Upload file len MinIO
3. Goi `complete upload`
4. `media-service` luu metadata
5. Tin nhan chi can reference `media_id`

### 6.5 Web notification

1. User A gui message cho user B
2. `chat-service` publish `message.created`
3. `notification-service` consume event
4. Kiem tra user B co dang online hay co dang mo dung conversation khong
5. Neu can thong bao:
   - tao 1 dong trong bang `notifications`
   - neu co `user_devices` voi `platform = WEB`, gui browser push qua FCM
6. Frontend web co the:
   - goi API lay danh sach notification
   - hoac nhan notification realtime qua WebSocket

## 7. Topic / Queue de xuat

Neu dung RabbitMQ:

- Exchange: `chat.events`

Routing key:

- `message.created`
- `message.read`
- `message.delivered`
- `notification.created`
- `notification.push`

Queue:

- `storage.message.created`
- `chat.message.dispatch`
- `notification.message.created`

Ban do an co the bat dau don gian chi voi:

- `message.created`
- `message.read`

## 8. Thiet ke DB

He thong dung nhieu storage:

- PostgreSQL cho du lieu quan he
- MongoDB cho message
- Redis cho presence
- MinIO cho file

## 9. PostgreSQL schema

### 9.1 Bang `users`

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

Muc dich:

- Quan ly tai khoan dang nhap
- User don gian cho do an

### 9.2 Bang `refresh_tokens`

```sql
CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    token_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

Index:

```sql
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);
```

### 9.3 Bang `conversations`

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
```

Loai:

- `DIRECT`
- `GROUP`

### 9.4 Bang `direct_conversations`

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

- Luon luu `user1_id` va `user2_id` theo thu tu tang dan cua UUID string

### 9.5 Bang `groups`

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

### 9.6 Bang `group_members`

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
```

Role:

- `OWNER`
- `ADMIN`
- `MEMBER`

### 9.7 Bang `conversation_participants`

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
```

Index:

```sql
CREATE INDEX idx_conversation_participants_user_id
    ON conversation_participants(user_id);
```

### 9.8 Bang `media_objects`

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

### 9.9 Bang `message_attachments`

```sql
CREATE TABLE message_attachments (
    message_id UUID NOT NULL,
    media_id UUID NOT NULL REFERENCES media_objects(id),
    sort_order INT NOT NULL DEFAULT 0,
    PRIMARY KEY (message_id, media_id)
);
```

Note:

- `message_id` o day la id cua message trong MongoDB
- Khong dat foreign key qua MongoDB

### 9.10 Bang `notifications`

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
```

Bang nay dung de:

- hien chuong thong bao tren web
- luu lich su thong bao trong he thong
- danh dau da doc / chua doc

### 9.11 Bang `user_devices`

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
```

Bang nay dung de:

- luu FCM token cua browser
- gui browser push notification qua Firebase Cloud Messaging

### 9.12 Bang `notification_outbox`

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
```

## 10. MongoDB schema

Collection: `messages`

```json
{
  "_id": "uuid",
  "conversationId": "uuid",
  "senderId": "uuid",
  "messageType": "TEXT",
  "content": {
    "text": "hello"
  },
  "attachments": [
    {
      "mediaId": "uuid",
      "type": "IMAGE"
    }
  ],
  "replyToMessageId": "uuid",
  "sequenceNo": 1,
  "createdAt": "2026-03-14T10:00:00Z",
  "editedAt": null,
  "deletedAt": null,
  "status": "ACTIVE"
}
```

Index de xuat:

- `{ conversationId: 1, sequenceNo: 1 }`
- `{ conversationId: 1, createdAt: -1 }`
- `{ senderId: 1, createdAt: -1 }`

Collection: `message_receipts`

```json
{
  "_id": "uuid",
  "messageId": "uuid",
  "userId": "uuid",
  "conversationId": "uuid",
  "status": "READ",
  "deliveredAt": "2026-03-14T10:00:05Z",
  "readAt": "2026-03-14T10:01:10Z"
}
```

Collection: `conversation_user_state`

```json
{
  "_id": "userId:conversationId",
  "userId": "uuid",
  "conversationId": "uuid",
  "lastMessageId": "uuid",
  "lastMessagePreview": "hello",
  "lastMessageAt": "2026-03-14T10:00:00Z",
  "lastReadSequenceNo": 10,
  "unreadCount": 2,
  "pinned": false,
  "archived": false,
  "updatedAt": "2026-03-14T10:00:00Z"
}
```

## 11. Redis key design

```text
presence:user:{userId} -> ONLINE | OFFLINE
conn:user:{userId} -> serverId:sessionId
server:{serverId}:sessions -> set(userId:sessionId)
lastseen:user:{userId} -> epoch millis
```

TTL de xuat:

- heartbeat moi 20 giay
- expire sau 60 giay

## 12. DB mapping theo service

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
  - presence/session mapping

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
  - binary file

### `notification-service`

- PostgreSQL:
  - `notifications`
  - `user_devices`
  - `notification_outbox`

## 13. Thiet ke nay co gi don gian hon doanh nghiep

Da luoc bot:

- Khong verify email
- Khong co so dien thoai
- Khong co social login
- Khong co block/report/moderation
- Khong co distributed tracing phuc tap
- Khong co Cassandra
- Khong co outbox pattern day du
- Khong co sharding message

Nhung van co:

- JWT auth
- Load balancer
- Scale ngang cho gateway va chat-service
- Redis presence trung tam
- Queue de tach realtime va luu tru
- Media object storage
- Notification async

## 14. Thu tu code de xuat

1. `auth-service`
2. `api-gateway`
3. `chat-service`
4. `message-service`
5. `media-service`
6. `notification-service`

Thu tu bang DB nen code:

1. `users`
2. `refresh_tokens`
3. `conversations`
4. `direct_conversations`
5. `groups`
6. `group_members`
7. `conversation_participants`
8. `messages`
9. `message_receipts`
10. `conversation_user_state`
11. `media_objects`
12. `message_attachments`
13. `notifications`
14. `user_devices`
15. `notification_outbox`

## 15. Huong demo do an

Kich ban demo de nhat:

1. Dang ky 2 user
2. Dang nhap 2 user
3. Ket noi WebSocket o 2 tab
4. Gui tin nhan 1-1 realtime
5. Tao group va gui group message
6. Upload anh va gui kem message
7. Tat ket noi cua 1 user va tao web notification offline
8. Neu trinh duyet da dang ky FCM token, gui browser push qua Firebase

Tai lieu nay co the duoc dung lam blueprint de tao:

- ERD
- Class diagram
- API list
- Docker Compose local environment
