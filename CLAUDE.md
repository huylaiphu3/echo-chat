# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project: Echo Chat

Ứng dụng chat realtime fullstack:
- `BE-CHATAPP/` — Spring Boot 4 microservices (Java 17)
- `FE-CHATAPP/` — Angular 19 standalone components
- `docker-compose.yml` — chạy toàn bộ stack 1 lệnh

---

## Chạy toàn bộ dự án (Docker)

```bash
cd "/Users/huylaiphu3/Documents/SOURCE CODE/chat"
docker-compose up --build
```

| URL | Dịch vụ |
|-----|---------|
| http://localhost:4200 | Frontend Angular |
| http://localhost:8080 | API Gateway |
| http://localhost:15672 | RabbitMQ Management (guest/guest) |

Lần đầu build ~5-10 phút. Lần sau nhanh hơn nhờ Docker layer cache.

---

## Chạy local (dev mode)

### Hạ tầng cần khởi động trước

| Thành phần | Port | Credentials |
|------------|------|-------------|
| PostgreSQL | 5433 | postgres / huyduong123, DB: echo-chat |
| MongoDB | 27017 | admin / 123456, DB: chatapp |
| Redis | 6379 | không auth |
| RabbitMQ | 5672 | guest / guest |

### Frontend

```bash
cd FE-CHATAPP
npm install
npm start            # dev server → http://localhost:4200
npm run build
npm test
```

### Backend — mỗi service chạy riêng

```bash
cd BE-CHATAPP/auth-service && ./mvnw spring-boot:run   # port 8081
cd BE-CHATAPP/chat-service && ./mvnw spring-boot:run   # port 8082
cd BE-CHATAPP/message-service && ./mvnw spring-boot:run # port 8083
cd BE-CHATAPP/notification-service && ./mvnw spring-boot:run # port 8085
cd BE-CHATAPP/api-gateway && ./mvnw spring-boot:run    # port 8080

# Build toàn bộ (từ thư mục BE-CHATAPP)
./mvnw clean install -DskipTests
```

---

## Architecture

### Backend Microservices

Mọi request từ FE đều qua **API Gateway (8080)** — xác thực JWT, forward request, gắn `X-User-Id` header.

| Service | Port | Database | Vai trò |
|---------|------|----------|---------|
| api-gateway | 8080 | Redis | JWT filter, routing, rate limit |
| auth-service | 8081 | PostgreSQL | Register, login, refresh token, user profile |
| chat-service | 8082 | PostgreSQL + Redis | Conversations, groups, WebSocket/STOMP, presence |
| message-service | 8083 | MongoDB | Lưu message, history, read receipts |
| notification-service | 8085 | PostgreSQL | Thông báo in-app |
| echo-chat-common | — | — | Shared library: ApiResponse, exceptions, event DTOs |

**Media Service (port 8084) — CHƯA TẠO**

### Message Flow (Send Message → Realtime)

```
Client POST /chat/send/message
  → Gateway → chat-service
      → publish MessageCreatedEvent to RabbitMQ (exchange: chat.events)
          ├── message-service: save to MongoDB
          ├── notification-service: create notification record
          └── chat-service MessageCreatedLisener:
                DIRECT  → push WS to recipient AND sender
                GROUP   → push WS to ALL members
              Payload: { type:"NEW_MESSAGE", conversationId, messageId,
                         senderId, content, messageType, time, senderName?, senderAvatar? }
```

### WebSocket Events (server → client)

Endpoint: `ws://localhost:8080/ws` (STOMP, JWT trong header `Authorization` lúc CONNECT)
Client subscribe: `/user/{userId}/queue/notifications`

| `type` | Khi nào | FE xử lý |
|--------|---------|-----------|
| `NEW_MESSAGE` | Tin nhắn mới | Thêm trực tiếp vào messages array, cập nhật conversation preview |
| `MESSAGE_READ` | Ai đó đọc tin | Gọi loadMessages() để refresh seenBy |
| `NEW_CONVERSATION` | Conversation mới | Reload conversation list |

### Frontend Structure

```
src/app/
├── core/services/
│   ├── login.service.ts       — JWT token, login, refresh
│   ├── user.service.ts        — GET /auth/users/me
│   ├── chat.service.ts        — tất cả chat API calls
│   └── websocket.service.ts   — STOMP client (@stomp/stompjs)
├── guards/
│   └── auth.guard.ts          — bảo vệ route /chat
├── interceptors/
│   └── auth.interceptor.ts    — auto-attach JWT, auto-refresh on 401
└── pages/chat/chat.component.ts — component chính, handle WS events
```

Routes: `""` → Home, `"login"` → Login, `"register"` → Register, `"chat"` → Chat (có authGuard)

---

## Trạng thái: ĐÃ LÀM ✅ / CHƯA LÀM ❌

### ✅ Đã hoàn thành

**Backend:**
- Auth: register, login, JWT, refresh token, logout, user profile
- Chat: tạo direct conversation, tạo group, add/remove member, đổi tên group, đổi avatar group
- Message: gửi tin (RabbitMQ), load history, mark as read, read receipts (seenBy)
- Realtime: WebSocket/STOMP push full payload (NEW_MESSAGE, MESSAGE_READ, NEW_CONVERSATION)
- DIRECT chat: push về cả người gửi và người nhận
- GROUP chat: push về tất cả member
- Notification: lưu thông báo, đọc thông báo, unread count
- API Gateway: JWT filter, routing, rate limit, CORS, service URLs dùng `@Value` (Docker-ready)
- WebSocketConfig: URL không còn hardcode localhost

**Frontend:**
- UserService: lấy userId thật từ `/auth/users/me`
- WebSocketService: kết nối STOMP, subscribe `/user/{userId}/queue/notifications`
- AuthGuard: redirect `/login` nếu chưa đăng nhập
- ChatService: đầy đủ API (sendMessage, getMessages, readAllMessages, createGroup, addMembers, removeMember)
- chat.component.ts: xóa toàn bộ mock data, gọi API thật, xử lý WS events thêm message trực tiếp không qua HTTP
- Conversation list: tự động bubble lên đầu khi có tin mới

**Infrastructure:**
- `BE-CHATAPP/Dockerfile` — multi-service build với `--build-arg SERVICE_NAME`
- `FE-CHATAPP/Dockerfile` + `nginx.conf` — build Angular + serve bằng nginx
- `docker-compose.yml` — full stack: infra + 5 BE services + FE
- Healthchecks cho Postgres, MongoDB, Redis, RabbitMQ
- Env var override cho tất cả service URLs (tương thích Docker container names)

---

### ❌ Chưa làm

| Hạng mục | Độ ưu tiên | Ghi chú |
|----------|-----------|---------|
| **Media Service** (BE) | Cao | Toàn bộ service chưa tạo. Port 8084, MinIO SDK, presign upload URL, lưu metadata PostgreSQL |
| **File attachment trong message** | Cao | FE có UI nút đính kèm nhưng chưa gọi API. Cần Media Service trước |
| **FCM browser push** | Trung bình | Infrastructure có (notification-service) nhưng chưa config Firebase credentials |
| **Typing indicator** | Trung bình | Cần thêm WS event ở BE (chat-service) và handler ở FE |
| **Promote/demote group member** | Thấp | FE có UI, BE chưa có endpoint. Hiện chỉ thay đổi local state |
| **Message edit / delete** | Thấp | Chưa có BE endpoint lẫn FE UI |
| **Notifications tab** | Thấp | FE có tab nhưng chưa gọi `GET /notifications/my/noti` |
| **Profile page** | Thấp | FE có tab Profile nhưng chưa implement |
| **Online/presence indicator** | Thấp | Redis tracking có (`/redis/ping`), chưa push real-time tới FE |
| **Message pagination** | Thấp | Hiện load tất cả messages 1 lần |
| **Docker Compose cho local dev** | Thấp | Hiện docker-compose build từ source (chậm). Có thể tách infra-only compose |

---

## Lưu ý kỹ thuật quan trọng

- `GET /chat/get-messages/{conversationId}` trả về **double-wrapped** response: `response.data.data` mới là mảng messages (chat-service wrap lại response của message-service)
- `spring.jpa.hibernate.ddl-auto=create` ở auth-service và notification-service → Docker override thành `update` để không mất data khi restart
- `RoutesComponent.java` dùng `@Value` với fallback localhost → không cần sửa khi dev local, Docker tự override qua env vars
- FE `sendMessage()` không add message vào array thủ công — WS echo từ BE sẽ push lại và `handleNewMessage()` sẽ thêm vào (tránh duplicate)
