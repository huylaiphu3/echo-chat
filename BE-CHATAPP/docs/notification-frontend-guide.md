# Notification Frontend Guide

Hướng dẫn FE tích hợp luồng notification (chuông + list thông báo) với backend.

Backend hỗ trợ 2 kênh:
- **REST API** — load list, unread count, mark-as-read (dùng khi F5 / vừa vào app)
- **WebSocket** — nhận noti realtime khi user đang online

Không dùng FCM ở giai đoạn này. Dùng native Browser Notification API (miễn phí, không cần setup) để hiện popup hệ thống khi tab ẩn.

---

## 1. REST API

Base URL: `http://<api-gateway-host>:<port>`
API Gateway đã route sẵn `/notifications/**` → notification-service (port 8085).

Tất cả endpoint đều cần header `Authorization: Bearer <accessToken>`. Gateway sẽ tự inject `X-User-Id` xuống service.

### 1.1 `GET /notifications/my/noti`

Lấy list notification của user hiện tại (sort theo `createdAt` DESC).

**Query params:**
| Param | Type | Default | Mô tả |
|---|---|---|---|
| `page` | int | 0 | Trang, 0-based |
| `size` | int | 20 | Số item / trang |

**Response:**
```json
{
  "code": "SUCCESS",
  "data": [
    {
      "id": "c5e1a7f0-...",
      "userId": "0b2a1c43-...",
      "type": "NEW_MESSAGE",
      "title": "Tin nhắn mới",
      "content": "Chào bạn",
      "referenceType": "CONVERSATION",
      "referenceId": "f42d...",
      "isRead": false,
      "createdAt": "2026-04-24T10:15:00",
      "readAt": null
    }
  ]
}
```

### 1.2 `GET /notifications/unread-count`

Số noti chưa đọc — dùng cho badge đỏ cạnh chuông.

**Response:**
```json
{ "code": "SUCCESS", "data": 7 }
```

### 1.3 `PUT /notifications/read/{id}`

Mark 1 noti là đã đọc.

**Response:** entity đầy đủ sau khi update.

### 1.4 `PUT /notifications/read-all`

Mark tất cả noti của user là đã đọc.

**Response:** list noti đã update.

---

## 2. WebSocket — nhận noti realtime

Backend dùng **STOMP over WebSocket**. Endpoint: `/ws` (route qua api-gateway tới chat-service).

### 2.1 Connect

```bash
npm i @stomp/stompjs sockjs-client
```

```js
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

const client = new Client({
  webSocketFactory: () => new SockJS('http://localhost:8080/ws'),
  connectHeaders: {
    Authorization: `Bearer ${accessToken}`
  },
  reconnectDelay: 5000,
  heartbeatIncoming: 10000,
  heartbeatOutgoing: 10000,
  onConnect: () => {
    subscribeNotifications();
  },
  onStompError: (frame) => {
    console.error('STOMP error:', frame.headers.message, frame.body);
  }
});

client.activate();
```

### 2.2 Subscribe

Destination: `/user/queue/notifications`

Backend push qua `convertAndSendToUser(userId, "/queue/notifications", event)`, nên FE subscribe vào prefix `/user/queue/notifications` — STOMP tự route theo user dựa vào session auth.

```js
function subscribeNotifications() {
  client.subscribe('/user/queue/notifications', (message) => {
    const noti = JSON.parse(message.body);
    onNotificationReceived(noti);
  });
}
```

### 2.3 Payload

Format giống REST (`NotificationCreatedEvent`):

```json
{
  "notificationId": "c5e1a7f0-...",
  "userId": "0b2a1c43-...",
  "type": "NEW_MESSAGE",
  "title": "Tin nhắn mới",
  "content": "Chào bạn",
  "referenceType": "CONVERSATION",
  "referenceId": "f42d...",
  "isRead": false,
  "createdAt": "2026-04-24T10:15:00"
}
```

---

## 3. Integration pattern đề xuất

Gom toàn bộ logic vào 1 store (Vuex / Pinia / Redux). Ví dụ Pinia:

```js
import { defineStore } from 'pinia';
import axios from 'axios';

export const useNotificationStore = defineStore('notification', {
  state: () => ({
    items: [],
    unreadCount: 0,
    page: 0,
    pageSize: 20,
    hasMore: true
  }),

  actions: {
    // Gọi khi app mount / user login
    async init() {
      const [countRes, listRes] = await Promise.all([
        axios.get('/notifications/unread-count'),
        axios.get('/notifications/my/noti', { params: { page: 0, size: this.pageSize } })
      ]);
      this.unreadCount = countRes.data.data;
      this.items = listRes.data.data;
      this.page = 0;
      this.hasMore = listRes.data.data.length === this.pageSize;
    },

    // Load thêm khi scroll xuống dưới list
    async loadMore() {
      if (!this.hasMore) return;
      const nextPage = this.page + 1;
      const res = await axios.get('/notifications/my/noti', {
        params: { page: nextPage, size: this.pageSize }
      });
      const data = res.data.data;
      this.items.push(...data);
      this.page = nextPage;
      this.hasMore = data.length === this.pageSize;
    },

    // Gọi từ WS handler
    onReceived(noti) {
      // Event DTO dùng field 'notificationId' — đồng bộ sang 'id' cho thống nhất với REST
      const item = {
        id: noti.notificationId,
        userId: noti.userId,
        type: noti.type,
        title: noti.title,
        content: noti.content,
        referenceType: noti.referenceType,
        referenceId: noti.referenceId,
        isRead: noti.isRead,
        createdAt: noti.createdAt,
        readAt: null
      };
      this.items.unshift(item);
      if (!item.isRead) this.unreadCount += 1;
    },

    async markAsRead(id) {
      await axios.put(`/notifications/read/${id}`);
      const n = this.items.find(i => i.id === id);
      if (n && !n.isRead) {
        n.isRead = true;
        n.readAt = new Date().toISOString();
        this.unreadCount = Math.max(0, this.unreadCount - 1);
      }
    },

    async markAllAsRead() {
      await axios.put('/notifications/read-all');
      this.items.forEach(n => { n.isRead = true; });
      this.unreadCount = 0;
    }
  }
});
```

### Setup lifecycle

```js
// main.js / App.vue onMounted
import { useNotificationStore } from '@/stores/notification';

const notiStore = useNotificationStore();
await notiStore.init();
connectWebSocket();

function connectWebSocket() {
  const client = new Client({ /* ... như mục 2.1 ... */ });
  client.onConnect = () => {
    client.subscribe('/user/queue/notifications', (msg) => {
      const data = JSON.parse(msg.body);
      notiStore.onReceived(data);

      if (document.hidden) {
        flashTitle();
        showBrowserNotification(data);
      } else {
        playSound();
      }
    });
  };
  client.activate();
}
```

---

## 4. Badge flashing khi tab ẩn

Khi user mở tab khác (Youtube, Gmail...) → tab chat nhấp nháy để attract attention.

```js
let flashInterval = null;
const originalTitle = document.title;

function flashTitle() {
  if (flashInterval) return; // đã đang nháy
  const notiStore = useNotificationStore();
  let flag = true;
  flashInterval = setInterval(() => {
    document.title = flag
      ? `(${notiStore.unreadCount}) Tin nhắn mới`
      : originalTitle;
    flag = !flag;
  }, 1000);
}

function stopFlashing() {
  if (flashInterval) {
    clearInterval(flashInterval);
    flashInterval = null;
    document.title = originalTitle;
  }
}

document.addEventListener('visibilitychange', () => {
  if (!document.hidden) stopFlashing();
});
```

---

## 5. Browser Notification (popup hệ thống)

Chạy ngay cả khi tab ẩn (tab phải còn mở — đóng tab thì không có, lúc đó mới cần FCM). Setup 5 phút, không cần server.

### 5.1 Xin permission

```js
async function requestNotificationPermission() {
  if (!('Notification' in window)) return false;
  if (Notification.permission === 'granted') return true;
  if (Notification.permission === 'denied') return false;
  const perm = await Notification.requestPermission();
  return perm === 'granted';
}
```

Gọi hàm này sau khi user login, hoặc khi click 1 button "Bật thông báo".

### 5.2 Hiện popup

```js
function showBrowserNotification(noti) {
  if (Notification.permission !== 'granted') return;

  const n = new Notification(noti.title || 'Thông báo', {
    body: noti.content,
    icon: '/logo.png',
    tag: noti.referenceId,
    data: { referenceId: noti.referenceId, referenceType: noti.referenceType }
  });

  n.onclick = () => {
    window.focus();
    if (noti.referenceType === 'CONVERSATION') {
      window.location.href = `/chat/${noti.referenceId}`;
    }
    n.close();
  };
}
```

---

## 6. UI component gợi ý (Vue 3 + Tailwind)

```vue
<template>
  <div class="relative">
    <button @click="toggleOpen" class="relative">
      <BellIcon class="w-6 h-6" />
      <span
        v-if="store.unreadCount > 0"
        class="absolute -top-1 -right-1 bg-red-500 text-white text-xs rounded-full px-1.5"
      >
        {{ store.unreadCount > 99 ? '99+' : store.unreadCount }}
      </span>
    </button>

    <div v-if="open" class="absolute right-0 mt-2 w-96 bg-white shadow-lg rounded-lg border">
      <div class="flex justify-between p-3 border-b">
        <h3 class="font-semibold">Thông báo</h3>
        <button
          v-if="store.unreadCount > 0"
          @click="store.markAllAsRead"
          class="text-sm text-blue-600"
        >
          Đánh dấu đã đọc
        </button>
      </div>
      <div class="max-h-96 overflow-y-auto" @scroll="onScroll">
        <div
          v-for="n in store.items"
          :key="n.id"
          :class="['p-3 hover:bg-gray-50 cursor-pointer', !n.isRead && 'bg-blue-50']"
          @click="onClick(n)"
        >
          <div class="font-medium">{{ n.title }}</div>
          <div class="text-sm text-gray-600 truncate">{{ n.content }}</div>
          <div class="text-xs text-gray-400 mt-1">{{ formatTime(n.createdAt) }}</div>
        </div>
        <div v-if="store.items.length === 0" class="p-8 text-center text-gray-400">
          Chưa có thông báo
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { useNotificationStore } from '@/stores/notification';

const store = useNotificationStore();
const router = useRouter();
const open = ref(false);

function toggleOpen() {
  open.value = !open.value;
}

async function onClick(n) {
  if (!n.isRead) await store.markAsRead(n.id);
  if (n.referenceType === 'CONVERSATION') {
    router.push(`/chat/${n.referenceId}`);
    open.value = false;
  }
}

function onScroll(e) {
  const el = e.target;
  if (el.scrollTop + el.clientHeight >= el.scrollHeight - 50) {
    store.loadMore();
  }
}

function formatTime(iso) {
  const d = new Date(iso);
  return d.toLocaleString('vi-VN');
}
</script>
```

---

## 7. Checklist FE

- [ ] Thêm lib `@stomp/stompjs` + `sockjs-client`
- [ ] Tạo store notification (init, onReceived, markAsRead, markAllAsRead, loadMore)
- [ ] Gọi `store.init()` khi app mount / user login
- [ ] Connect WebSocket → subscribe `/user/queue/notifications`
- [ ] Handle event WS → push vào store + flash title + browser notification nếu tab ẩn
- [ ] UI chuông + badge + dropdown list
- [ ] Pagination bằng scroll
- [ ] Click noti → navigate tới conversation + markAsRead
- [ ] (Optional) Request `Notification.permission` sau login
- [ ] Handle WS disconnect / reconnect (lib `@stomp/stompjs` có sẵn `reconnectDelay`)

---

## 8. Troubleshooting

| Triệu chứng | Nguyên nhân | Fix |
|---|---|---|
| Không nhận WS event | Chưa attach `Authorization` vào `connectHeaders` | Thêm header Bearer token |
| WS connect rồi disconnect ngay | Token hết hạn / không valid | Check `onStompError`, refresh token |
| Nhận được noti của user khác | Destination sai prefix | Phải là `/user/queue/notifications`, không phải `/queue/notifications` |
| Badge không update sau markRead | Store chưa decrement `unreadCount` | Verify action `markAsRead` có check `!isRead` trước khi trừ |
| Duplicate noti | App subscribe nhiều lần do component re-mount | Tách connect WS ra khỏi component, đặt ở app-level |
| `Notification.permission` luôn denied | User đã từ chối ở browser | Phải vào site settings browser để reset |

---

## 9. Roadmap — để dành cho sau

- **FCM browser push**: khi user đóng tab cũng nhận được noti → cần register FCM token, setup Service Worker. Xem [todo-implementation-plan.md Phase 8](todo-implementation-plan.md).
- **Noti group by conversation**: gom nhiều noti cùng conversation thành 1 dòng ("Huy đã gửi 5 tin nhắn").
- **Noti types khác**: `MENTION`, `REACTION`, `FRIEND_REQUEST`, `GROUP_INVITE`...
- **Mute / Preference**: user tắt noti từ 1 conversation cụ thể.
