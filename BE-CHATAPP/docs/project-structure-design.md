# Echo Chat Project Structure Design

## 1. Muc tieu

Tai lieu nay mo ta cau truc project de trien khai he thong Echo Chat theo huong:

- De code
- De maintain
- De demo do an
- Co the scale ngang va tach service ro rang

`echo-chat-common` duoc xem la `internal library` dung chung cho toan bo he thong.

## 2. Tong quan workspace

De xuat workspace:

```text
BE-CHATAPP/
├── docs/
│   ├── distributed-system-design.md
│   ├── database-design.md
│   └── project-structure-design.md
├── echo-chat-common/
├── echo-chat-gateway/
├── echo-chat-auth-service/
├── echo-chat-service/
├── echo-chat-message-service/
├── echo-chat-media-service/
├── echo-chat-notification-service/
├── infra/
│   ├── docker-compose.yml
│   ├── nginx/
│   └── init/
└── README.md
```

## 3. `echo-chat-common` la gi

`echo-chat-common` la internal library, khong phai 1 business service.

Muc dich:

- Dung chung model response
- Dung chung exception
- Dung chung error code
- Dung chung DTO/event base
- Dung chung utility va config base

No nen chua:

- `ApiResponse`
- `ApiError`
- `PageResponse`
- `BaseException`
- `ErrorCode`
- `GlobalExceptionHandler`
- common constants
- common event DTO

Khong nen chua:

- business logic cua auth
- business logic cua chat
- repository/entity cua tung service

## 4. Cac service nen co

He thong de xuat co 6 service chinh:

1. `echo-chat-gateway`
2. `echo-chat-auth-service`
3. `echo-chat-service`
4. `echo-chat-message-service`
5. `echo-chat-media-service`
6. `echo-chat-notification-service`

Va 1 internal library:

7. `echo-chat-common`

## 5. Vai tro tung service

### 5.1 `echo-chat-gateway`

Vai tro:

- Entry point cho client
- Verify JWT
- Route request den cac service
- Rate limiting
- Forward WebSocket request

Cong nghe:

- Spring Cloud Gateway
- Spring Security
- Redis optional

Khong can DB rieng.

### 5.2 `echo-chat-auth-service`

Vai tro:

- Dang ky
- Dang nhap
- Dang xuat
- Refresh token
- Quan ly profile co ban

DB:

- PostgreSQL

Cong nghe:

- Spring Boot
- Spring Security
- JWT
- Spring Data JPA

### 5.3 `echo-chat-service`

Vai tro:

- WebSocket realtime chat
- Quan ly conversation direct
- Quan ly group
- Quan ly presence va connection mapping
- Push realtime message
- Publish event message vao RabbitMQ

DB:

- PostgreSQL
- Redis

Cong nghe:

- Spring Boot
- Spring WebSocket
- Spring Data JPA
- Spring Data Redis
- RabbitMQ

Ghi chu:

- Service nay gom:
  - chat realtime
  - group logic
  - presence

### 5.4 `echo-chat-message-service`

Vai tro:

- Consume event tu RabbitMQ
- Luu message vinh vien
- Query lich su chat
- Read receipt
- Inbox state

DB:

- MongoDB

Cong nghe:

- Spring Boot
- Spring Data MongoDB
- RabbitMQ

### 5.5 `echo-chat-media-service`

Vai tro:

- Tao presigned upload URL
- Luu metadata file
- Quan ly file media
- Tich hop MinIO

DB:

- PostgreSQL
- MinIO

Cong nghe:

- Spring Boot
- Spring Data JPA
- MinIO SDK

### 5.6 `echo-chat-notification-service`

Vai tro:

- Tao notification record cho web
- Luu FCM token cua browser
- Gui browser push notification qua FCM
- Retry va log notification

DB:

- PostgreSQL

Cong nghe:

- Spring Boot
- Spring Data JPA
- RabbitMQ
- Firebase Admin SDK

## 6. Ket noi giua cac phan

```text
Frontend Web
    |
    v
echo-chat-gateway
    |
    +--> echo-chat-auth-service
    +--> echo-chat-service
    +--> echo-chat-message-service
    +--> echo-chat-media-service
    +--> echo-chat-notification-service

echo-chat-service ---> RabbitMQ ---> echo-chat-message-service
echo-chat-service ---> RabbitMQ ---> echo-chat-notification-service

echo-chat-service ---> Redis
echo-chat-auth-service ---> PostgreSQL
echo-chat-service ---> PostgreSQL
echo-chat-message-service ---> MongoDB
echo-chat-media-service ---> PostgreSQL + MinIO
echo-chat-notification-service ---> PostgreSQL
```

## 7. Cau truc tung project con

Moi service nen co cau truc gan giong nhau:

```text
echo-chat-xxx-service/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── dev/echochatxxx/
│   │   │       ├── config/
│   │   │       ├── controller/
│   │   │       ├── service/
│   │   │       ├── repository/
│   │   │       ├── entity/          # voi PostgreSQL
│   │   │       ├── document/        # voi MongoDB
│   │   │       ├── dto/
│   │   │       ├── mapper/
│   │   │       ├── messaging/       # RabbitMQ producer/consumer
│   │   │       └── security/
│   │   └── resources/
│   │       ├── application.yml
│   │       └── db/migration/
│   └── test/
├── pom.xml
└── README.md
```

## 8. Goi y package cho tung service

### `echo-chat-auth-service`

```text
dev.echochatauth
├── config
├── controller
├── dto
├── entity
├── repository
├── security
└── service
```

### `echo-chat-service`

```text
dev.echochatservice
├── config
├── controller
├── dto
├── entity
├── repository
├── service
├── websocket
├── presence
├── group
├── conversation
└── messaging
```

### `echo-chat-message-service`

```text
dev.echochatstorage
├── config
├── controller
├── document
├── dto
├── repository
├── service
└── messaging
```

### `echo-chat-media-service`

```text
dev.echochatmedia
├── config
├── controller
├── dto
├── entity
├── repository
├── service
└── storage
```

### `echo-chat-notification-service`

```text
dev.echochatnotification
├── config
├── controller
├── dto
├── entity
├── repository
├── service
├── messaging
└── fcm
```

## 9. DB ownership theo service

### `echo-chat-auth-service`

- `users`
- `refresh_tokens`

### `echo-chat-service`

- `conversations`
- `direct_conversations`
- `groups`
- `group_members`
- `conversation_participants`
- Redis presence/session keys

### `echo-chat-message-service`

- MongoDB:
  - `messages`
  - `message_receipts`
  - `conversation_user_state`

### `echo-chat-media-service`

- `media_objects`
- `message_attachments`

### `echo-chat-notification-service`

- `notifications`
- `user_devices`
- `notification_outbox`

## 10. Infra folder nen co gi

```text
infra/
├── docker-compose.yml
├── nginx/
│   └── default.conf
├── postgres/
│   └── init.sql
├── mongo/
├── redis/
├── rabbitmq/
└── minio/
```

Muc dich:

- Chay local environment nhanh
- Demo duoc toan bo stack
- De deployment local/staging

## 11. Thu tu tao project

Nen tao theo thu tu:

1. `echo-chat-common`
2. `echo-chat-auth-service`
3. `echo-chat-gateway`
4. `echo-chat-service`
5. `echo-chat-message-service`
6. `echo-chat-media-service`
7. `echo-chat-notification-service`
8. `infra/docker-compose.yml`

## 12. Neu muon don gian hon nua

Neu ban thay 6 service van nhieu, co the gom lai:

- `echo-chat-auth-service`
- `echo-chat-gateway`
- `echo-chat-service`
- `echo-chat-message-service`

Trong do:

- `echo-chat-service` se gom them media va notification

Nhung voi muc hien tai, 6 service + 1 internal lib la dep cho do an.

## 13. Ket luan

Cau truc project nen chot nhu sau:

- `echo-chat-common` la internal library dung chung
- `echo-chat-gateway` la entry point
- `echo-chat-auth-service` lo auth
- `echo-chat-service` lo realtime chat, group, presence
- `echo-chat-message-service` lo message history
- `echo-chat-media-service` lo file media
- `echo-chat-notification-service` lo thong bao web qua FCM

Day la cau truc du de:

- trinh bay kien truc
- de code theo tung service
- scale ngang co ban
- de demo do an
