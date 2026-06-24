# Echo Chat Implementation Roadmap

Tai lieu nay la checklist trien khai de ban tick `done` dan trong qua trinh lam do an.

Quy uoc:

- `[ ]` chua lam
- `[x]` da xong

## Phase 0 - Chot scope va setup workspace

### 0.1 Chot pham vi

- [ ] Chot kien truc 6 service + 1 internal library
- [ ] Chot notification cho web dung FCM
- [ ] Chot storage stack: PostgreSQL + MongoDB + Redis + RabbitMQ + MinIO
- [ ] Chot user model toi gian: `username`, `password`, `avatar_url`
- [ ] Chot `user.id` dung `UUID` thong nhat toan he thong

### 0.2 Chuan bi tai lieu

- [ ] Doc file [distributed-system-design.md](/Users/huylaiphu3/Documents/SOURCE%20CODE/BE-CHATAPP/docs/distributed-system-design.md)
- [ ] Doc file [database-design.md](/Users/huylaiphu3/Documents/SOURCE%20CODE/BE-CHATAPP/docs/database-design.md)
- [ ] Doc file [project-structure-design.md](/Users/huylaiphu3/Documents/SOURCE%20CODE/BE-CHATAPP/docs/project-structure-design.md)

### 0.3 Chuan bi workspace

- [ ] Tao root README cho project
- [ ] Tao folder `infra/`
- [ ] Tao folder cho cac service
- [ ] Kiem tra `echo-chat-common` build duoc

---

## Phase 1 - Hoan thien `echo-chat-common`

Muc tieu:

- internal library san sang de cac service dung chung

### 1.1 API response va exception

- [ ] Kiem tra lai `ApiResponse`
- [ ] Kiem tra lai `ApiError`
- [ ] Kiem tra lai `PageResponse`
- [ ] Kiem tra lai `BaseException`
- [ ] Kiem tra lai `ErrorCode`
- [ ] Hoan thien `GlobalExceptionHandler`

### 1.2 Common objects

- [ ] Tao common constants
- [ ] Tao common enums neu can
- [ ] Tao common request id / trace id utility neu can
- [ ] Tao base event DTO cho RabbitMQ

### 1.3 Event DTO

- [ ] Tao `MessageCreatedEvent`
- [ ] Tao `MessageReadEvent`
- [ ] Tao `NotificationCreatedEvent`
- [ ] Tao common metadata cho event

### 1.4 Publish/consume readiness

- [ ] Chot version Java va Spring Boot
- [ ] Dam bao cac service co the import `echo-chat-common`

Done Phase 1 khi:

- [ ] `echo-chat-common` build OK
- [ ] Co the dung chung response/error/event DTO

---

## Phase 2 - Tao ha tang local

Muc tieu:

- chay duoc full stack local bang Docker

### 2.1 Docker Compose

- [ ] Tao `infra/docker-compose.yml`
- [ ] Them `postgres`
- [ ] Them `mongodb`
- [ ] Them `redis`
- [ ] Them `rabbitmq`
- [ ] Them `minio`

### 2.2 Config khoi tao

- [ ] Tao network chung cho containers
- [ ] Tao volume cho postgres
- [ ] Tao volume cho mongo
- [ ] Tao volume cho minio
- [ ] Tao account mac dinh cho RabbitMQ
- [ ] Tao bucket mac dinh cho MinIO neu can

### 2.3 Kiem tra local infra

- [ ] Chay `docker-compose up`
- [ ] Kiem tra postgres connect duoc
- [ ] Kiem tra mongodb connect duoc
- [ ] Kiem tra redis connect duoc
- [ ] Kiem tra rabbitmq management UI
- [ ] Kiem tra minio console

Done Phase 2 khi:

- [ ] Toan bo infra local chay duoc

---

## Phase 3 - Tao `echo-chat-auth-service`

Muc tieu:

- dang ky, dang nhap, refresh token, me endpoint

### 3.1 Scaffold project

- [ ] Tao project `echo-chat-auth-service`
- [ ] Add dependency `echo-chat-common`
- [ ] Add dependency `spring-boot-starter-web`
- [ ] Add dependency `spring-boot-starter-security`
- [ ] Add dependency `spring-boot-starter-data-jpa`
- [ ] Add dependency `postgresql`
- [ ] Add dependency validation

### 3.2 Config

- [ ] Tao `application.yml`
- [ ] Config datasource PostgreSQL
- [ ] Config JWT secret / expiration
- [ ] Config CORS cho frontend

### 3.3 Database

- [ ] Tao entity `UserEntity`
- [ ] Tao entity `RefreshTokenEntity`
- [ ] Tao repository `UserRepository`
- [ ] Tao repository `RefreshTokenRepository`
- [ ] Tao migration cho `users`
- [ ] Tao migration cho `refresh_tokens`

### 3.4 Business logic

- [ ] Tao `PasswordService`
- [ ] Tao `JwtService`
- [ ] Tao `AuthService`
- [ ] Tao `UserService`

### 3.5 API

- [ ] Tao `POST /auth/register`
- [ ] Tao `POST /auth/login`
- [ ] Tao `POST /auth/refresh`
- [ ] Tao `POST /auth/logout`
- [ ] Tao `GET /users/me`

### 3.6 Test

- [ ] Test register success
- [ ] Test login success
- [ ] Test login fail
- [ ] Test refresh token
- [ ] Test me endpoint

Done Phase 3 khi:

- [ ] Dang ky duoc user
- [ ] Dang nhap lay duoc JWT
- [ ] Goi `/users/me` thanh cong

---

## Phase 4 - Tao `echo-chat-gateway`

Muc tieu:

- gateway verify JWT va route request

### 4.1 Scaffold project

- [ ] Tao project `echo-chat-gateway`
- [ ] Add dependency `echo-chat-common`
- [ ] Add dependency `spring-cloud-gateway`
- [ ] Add dependency `spring-boot-starter-security`
- [ ] Add dependency `redis` neu dung rate limit

### 4.2 Config route

- [ ] Route `/api/auth/**` -> auth service
- [ ] Route `/api/chat/**` -> chat service
- [ ] Route `/api/messages/**` -> message service
- [ ] Route `/api/media/**` -> media service
- [ ] Route `/api/notifications/**` -> notification service
- [ ] Route `/ws/chat` -> chat service

### 4.3 Security

- [ ] Tao JWT authentication filter
- [ ] Verify token
- [ ] Gan `X-User-Id`
- [ ] Gan `X-Request-Id`

### 4.4 Rate limit

- [ ] Them rate limit cho auth endpoints
- [ ] Them rate limit cho message APIs neu can

### 4.5 Test

- [ ] Request khong token bi chan
- [ ] Request co token hop le duoc route
- [ ] WebSocket handshake qua gateway thanh cong

Done Phase 4 khi:

- [ ] Gateway route duoc auth va cac route co ban

---

## Phase 5 - Tao `echo-chat-service`

Muc tieu:

- conversation, group, presence, realtime chat

### 5.1 Scaffold project

- [ ] Tao project `echo-chat-service`
- [ ] Add dependency `echo-chat-common`
- [ ] Add dependency web
- [ ] Add dependency websocket
- [ ] Add dependency jpa
- [ ] Add dependency redis
- [ ] Add dependency rabbitmq
- [ ] Add dependency postgresql

### 5.2 PostgreSQL schema

- [ ] Tao entity `ConversationEntity`
- [ ] Tao entity `DirectConversationEntity`
- [ ] Tao entity `GroupEntity`
- [ ] Tao entity `GroupMemberEntity`
- [ ] Tao entity `ConversationParticipantEntity`
- [ ] Tao repository cho cac entity tren
- [ ] Tao migration `conversations`
- [ ] Tao migration `direct_conversations`
- [ ] Tao migration `groups`
- [ ] Tao migration `group_members`
- [ ] Tao migration `conversation_participants`

### 5.3 Direct conversation

- [ ] Tao service tao conversation 1-1
- [ ] Dam bao khong tao trung direct conversation
- [ ] Tao API `POST /conversations/direct`
- [ ] Tao API `GET /conversations`

### 5.4 Group

- [ ] Tao service create group
- [ ] Tao service add member
- [ ] Tao service remove member
- [ ] Tao service get group detail
- [ ] Tao service get group members
- [ ] Tao API `POST /groups`
- [ ] Tao API `POST /groups/{id}/members`
- [ ] Tao API `DELETE /groups/{id}/members/{userId}`
- [ ] Tao API `GET /groups/{id}`
- [ ] Tao API `GET /groups/{id}/members`

### 5.5 Presence va Redis

- [ ] Config Redis
- [ ] Tao `PresenceService`
- [ ] Tao key `presence:user:{userId}`
- [ ] Tao key `conn:user:{userId}`
- [ ] Tao key `server:{serverId}:sessions`
- [ ] Tao key `lastseen:user:{userId}`
- [ ] Tao heartbeat / timeout
- [ ] Tao API `GET /presence/users/{userId}`

### 5.6 WebSocket

- [ ] Tao `WebSocketConfig`
- [ ] Tao auth cho WebSocket connect
- [ ] Tao `ChatSessionManager`
- [ ] Tao event `typing`
- [ ] Tao event `send_message`
- [ ] Tao event `ack`
- [ ] Tao local push den nguoi nhan dang online

### 5.7 RabbitMQ integration

- [ ] Config producer
- [ ] Publish `message.created`
- [ ] Publish `message.read`
- [ ] Publish `notification.created` neu can

### 5.8 Test

- [ ] Test tao direct conversation
- [ ] Test tao group
- [ ] Test add/remove member
- [ ] Test online/offline presence
- [ ] Test 2 user chat realtime

Done Phase 5 khi:

- [ ] 2 user co the chat realtime
- [ ] group duoc tao va push tin nhan duoc

---

## Phase 6 - Tao `echo-chat-message-service`

Muc tieu:

- luu message, query lich su, read receipt, inbox state

### 6.1 Scaffold project

- [ ] Tao project `echo-chat-message-service`
- [ ] Add dependency `echo-chat-common`
- [ ] Add dependency web
- [ ] Add dependency mongodb
- [ ] Add dependency rabbitmq

### 6.2 MongoDB document

- [ ] Tao `MessageDocument`
- [ ] Tao `MessageReceiptDocument`
- [ ] Tao `ConversationUserStateDocument`
- [ ] Tao repository cho 3 document
- [ ] Tao index cho messages
- [ ] Tao index cho receipts
- [ ] Tao index cho inbox state

### 6.3 Message persistence

- [ ] Consume `message.created`
- [ ] Luu message vao MongoDB
- [ ] Gan `sequenceNo`
- [ ] Xu ly attachment metadata reference

### 6.4 Read receipt

- [ ] Consume `message.read` hoac tao API read
- [ ] Update `message_receipts`
- [ ] Update `conversation_user_state`

### 6.5 Query API

- [ ] Tao API `GET /messages/conversations/{conversationId}`
- [ ] Tao API `GET /messages/{messageId}`
- [ ] Tao API `POST /messages/{messageId}/read`
- [ ] Tao API `GET /inbox`

### 6.6 Test

- [ ] Test luu message thanh cong
- [ ] Test query lich su theo conversation
- [ ] Test read receipt
- [ ] Test inbox list

Done Phase 6 khi:

- [ ] Tin nhan duoc luu va doc lai duoc

---

## Phase 7 - Tao `echo-chat-media-service`

Muc tieu:

- upload file len MinIO va luu metadata

### 7.1 Scaffold project

- [ ] Tao project `echo-chat-media-service`
- [ ] Add dependency `echo-chat-common`
- [ ] Add dependency web
- [ ] Add dependency jpa
- [ ] Add dependency postgresql
- [ ] Add dependency MinIO SDK

### 7.2 Database

- [ ] Tao entity `MediaObjectEntity`
- [ ] Tao entity `MessageAttachmentEntity`
- [ ] Tao repository cho media
- [ ] Tao migration `media_objects`
- [ ] Tao migration `message_attachments`

### 7.3 MinIO integration

- [ ] Config MinIO client
- [ ] Tao API `POST /media/presign-upload`
- [ ] Tao API `POST /media/complete`
- [ ] Tao API `GET /media/{id}`
- [ ] Tao API `DELETE /media/{id}`

### 7.4 Test

- [ ] Test generate upload URL
- [ ] Test complete upload
- [ ] Test query metadata

Done Phase 7 khi:

- [ ] Upload va gui file qua message duoc

---

## Phase 8 - Tao `echo-chat-notification-service`

Muc tieu:

- thong bao cho web + browser push qua FCM

### 8.1 Scaffold project

- [ ] Tao project `echo-chat-notification-service`
- [ ] Add dependency `echo-chat-common`
- [ ] Add dependency web
- [ ] Add dependency jpa
- [ ] Add dependency postgresql
- [ ] Add dependency rabbitmq
- [ ] Add dependency Firebase Admin SDK

### 8.2 Database

- [ ] Tao entity `NotificationEntity`
- [ ] Tao entity `UserDeviceEntity`
- [ ] Tao entity `NotificationOutboxEntity`
- [ ] Tao repository cho cac entity tren
- [ ] Tao migration `notifications`
- [ ] Tao migration `user_devices`
- [ ] Tao migration `notification_outbox`

### 8.3 API

- [ ] Tao API register FCM token
- [ ] Tao API unregister FCM token
- [ ] Tao API get notifications
- [ ] Tao API mark notification read

### 8.4 RabbitMQ consumer

- [ ] Consume `message.created`
- [ ] Tao notification record khi can
- [ ] Kiem tra user online/offline neu can
- [ ] Tao outbox record

### 8.5 FCM integration

- [ ] Config Firebase Admin credentials
- [ ] Tao `FcmService`
- [ ] Gui browser push qua FCM
- [ ] Xu ly token invalid
- [ ] Retry co ban neu gui fail

### 8.6 Test

- [ ] Test luu FCM token
- [ ] Test tao notification
- [ ] Test lay danh sach notification
- [ ] Test gui FCM thanh cong

Done Phase 8 khi:

- [ ] User nhan duoc thong bao trong web
- [ ] Browser push qua FCM hoat dong

---

## Phase 9 - Tich hop end-to-end

Muc tieu:

- tat ca service noi voi nhau chay duoc

### 9.1 Tich hop auth + gateway

- [ ] Login qua gateway
- [ ] Goi API qua gateway voi JWT

### 9.2 Tich hop chat + storage

- [ ] Gui message realtime
- [ ] Message duoc persist
- [ ] Reload van thay message

### 9.3 Tich hop chat + media

- [ ] Upload file
- [ ] Gui message kem attachment

### 9.4 Tich hop chat + notification

- [ ] User offline thi tao notification
- [ ] User co FCM token thi nhan browser push

### 9.5 Tich hop full flow

- [ ] Register user A
- [ ] Register user B
- [ ] Login user A
- [ ] Login user B
- [ ] Tao direct conversation
- [ ] Gui text message
- [ ] Gui image/file message
- [ ] Tao group
- [ ] Gui group message
- [ ] Danh dau da doc
- [ ] Test badge notification

Done Phase 9 khi:

- [ ] Full flow demo chay duoc tu dau toi cuoi

---

## Phase 10 - Hardening va polish

Muc tieu:

- de demo on dinh, code de trinh bay

### 10.1 Logging

- [ ] Them request id
- [ ] Them log cho auth
- [ ] Them log cho websocket connect/disconnect
- [ ] Them log cho RabbitMQ producer/consumer

### 10.2 Validation

- [ ] Validate username
- [ ] Validate password
- [ ] Validate create group request
- [ ] Validate message payload
- [ ] Validate media upload request

### 10.3 Error handling

- [ ] Su dung `echo-chat-common` cho error response
- [ ] Mapping error code ro rang
- [ ] Xu ly token het han
- [ ] Xu ly token invalid

### 10.4 Security

- [ ] BCrypt password
- [ ] JWT expiration hop ly
- [ ] CORS policy
- [ ] Basic rate limiting

### 10.5 Demo readiness

- [ ] Chuan bi sample data
- [ ] Chuan bi script run local
- [ ] Chuan bi file mo ta kien truc
- [ ] Chuan bi kich ban demo

Done Phase 10 khi:

- [ ] He thong san sang demo va bao cao

---

## Demo checklist cuoi cung

- [ ] Toan bo services chay local
- [ ] Gateway route OK
- [ ] Auth OK
- [ ] Chat realtime OK
- [ ] Group OK
- [ ] Message history OK
- [ ] Media upload OK
- [ ] Notification in-app OK
- [ ] Notification browser push FCM OK

---

## Uu tien thuc hien

Neu bi thieu thoi gian, uu tien theo thu tu:

1. `echo-chat-common`
2. `echo-chat-auth-service`
3. `echo-chat-gateway`
4. `echo-chat-service`
5. `echo-chat-message-service`
6. `echo-chat-media-service`
7. `echo-chat-notification-service`
8. polish

## Muc toi thieu de co ban demo duoc

Neu can cat scope de kip deadline, can xong cac phan toi thieu sau:

- [ ] Dang ky / dang nhap
- [ ] JWT + gateway
- [ ] Chat realtime 1-1
- [ ] Tao group
- [ ] Luu message MongoDB
- [ ] Upload 1 file co ban
- [ ] Notification record trong web

Neu con thoi gian thi them:

- [ ] Browser push FCM
- [ ] Read receipt
- [ ] Inbox state
