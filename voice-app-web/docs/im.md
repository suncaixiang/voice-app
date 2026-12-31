# 客户端私信对接

涉及拉黑的权限、响应字段和退房事件见[个人拉黑与房间黑名单](blacklist.md)。

本文给 App 对接。登录头和凭证见 [token-auth.md](token-auth.md)。在线状态见 [ws-presence-client.md](../../../voice-websocket/docs/ws-presence-client.md)。

APP 测试：`https://api-test.aerynlabs.com/app`  
APP 本机：`http://127.0.0.1:8080/app`

下文路径已含 `/app`，不要再加一层。成功时 `code` 为 `0`，响应带 `requestId`。时间 UTC+3。

三个 IM 接口都要登录。`credential` 和 `chat-permission` 仅限正式账号。`profiles` 允许游客调用，也可以查到游客资料。详见[游客权限对接](guest-permissions.md)。请求带 `Authorization: Bearer {accessToken}`，以及 `token-auth.md` 里的设备头。

## 谁做什么

| 事情 | 走哪 |
|---|---|
| 登录声网、发文本/图片、会话列表、未读、最后一句、进入已有私聊 | Flutter Agora Chat SDK |
| 拿 Chat Token、判断能不能私聊、补昵称头像在线 | 本服务三个 HTTP 接口 |

本服务**不**建会话、**不**收发普通私信、**不**提供会话列表。普通私信和图片均由 SDK 发送。只有用户主动[举报单条消息](report.md)时，才将该条原文或举报原图提交到业务端。

Chat Token 只给 SDK 登录。不要放进业务 `Authorization`。

## 什么时候调用

```mermaid
flowchart TD
  login[业务登录成功] --> type{accountType}
  type -->|GUEST| skip[退出旧 Chat 登录并跳过 IM 续期]
  type -->|REGULAR| cred["GET /app/im/credential"]
  cred --> sdk["SDK 用 appId、imUserId、token 登录"]
  tap[正式账号点私聊] --> perm["GET /app/im/chat-permission?targetUserId="]
  perm -->|非 0| err[按错误码提示，不要建会话]
  perm -->|code 0| profiles["GET /app/im/profiles?userIds="]
  profiles --> open["SDK getConversation 对方 imUserId"]
  open --> chat[本地已有则进入，没有则 SDK 新建]
  list[会话列表] --> sdkList[SDK 取会话、未读、最后一句]
  sdkList --> profiles
```

1. 业务登录成功后检查 `account.accountType`。游客退出旧 Chat 登录并停止 IM 续期，保留业务登录和 RTC。仅正式账号调 `GET /app/im/credential`，用返回的 `appId`、`imUserId`、`token` 初始化并登录 SDK。
2. Token 将过期（看 `expireAt`）或 SDK 报 Token 失效时，再打同一接口，覆盖本地 Chat Token 后重新登录 SDK。
3. 从资料页点私聊：先 `GET /app/im/chat-permission?targetUserId=`（对方 **8 位号**）。不要先调 SDK 建会话。
4. `code` 为 `0` 后再 `GET /app/im/profiles?userIds=`，用返回的对方 `imUserId` 调 SDK `getConversation`。本地已有该 1v1 则进入，没有则 SDK 新建同一键。
5. 会话列表、未读、最后一句以 SDK 为准。展示昵称、头像、在线时调 `GET /app/im/profiles`。
6. 业务 Access Token 失效（退出、顶号、注销、401）后：丢掉 Chat Token，断开 SDK，不要用旧 Token 重连。重新业务登录后再走第 1 步。

## 会话键

声网单聊没有独立 conversationId。SDK 里 `ChatConversation.conversationId` **就是对方 `imUserId`**，例如 `u59765974`。

- 不要用 8 位展示号当 SDK 会话键。
- 不要用业务账号内部主键当会话键。
- `imUserId` 规则是 `u` + 8 位用户号，例如 `u59765974`。自己的 `imUserId` 来自 `credential`，对方的来自 `profiles`。会话列表拿到 `imUserId` 时可去掉前缀 `u` 得到 8 位号。

会话列表页 SDK 只给你 `imUserId`。调 `profiles` 需要 8 位号。客户端应在第一次从资料页进私聊时，把 `userId` ↔ `imUserId` 缓存在本地，列表展示时用缓存换 8 位号再调 `profiles`。

## 接口

| 方法 | 路径 | 作用 |
|---|---|---|
| GET | `/app/im/credential` | 当前登录账号的 App ID、username、User Token |
| GET | `/app/im/chat-permission?targetUserId=` | 能不能和这个人私聊。资料不走这里 |
| GET | `/app/im/profiles?userIds=` | 批量聊天资料：8 位号、imUserId、昵称、头像、在线 |

未登录 `40102` / `40103`。已注销 `40100`。已封禁 `40301`。声网暂时不可用 `50302`。

### Chat 凭证

`GET /app/im/credential`

只签当前登录的正式账号。游客请求返回 `40316`，不重试。未在声网注册时服务端会先注册再签发。续期打同一接口。响应带 `Cache-Control: no-store`，不要缓存到磁盘。

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "appId": "声网 App ID",
    "imUserId": "u59765974",
    "token": "Chat User Token",
    "expireAt": 1767484800000
  }
}
```

`expireAt` 是毫秒时间戳，默认约 24 小时。SDK 登录用户标识用 `imUserId`（username），不是 8 位号。

### 私聊权限

`GET /app/im/chat-permission?targetUserId=18392047`

`targetUserId` 是对方 **8 位展示号**。双方都必须是 `REGULAR` 且状态为 `NORMAL`。允许时服务端会保证双方已有声网账号。返回里**没有**昵称、头像、`imUserId`，那些走 `profiles`。

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "allowed": true
  }
}
```

不允许不会返回 `allowed: false`，直接走错误码。此时不要调 SDK 建会话。

| code | HTTP | 含义 | 前端 |
|---|---|---|---|
| 40000 | 400 | 缺参数、不是 8 位号、或和自己聊 | 提示参数错误 |
| 40400 | 404 | 对方不存在或已注销 | 当用户不存在 |
| 40301 | 403 | 自己已封禁 | 停在封禁页 |
| 40310 | 403 | 自己资料未完成 | 去完善资料 |
| 40316 | 403 | 自己是游客 | 引导使用正式账号，不重试 |
| 40306 | 403 | 对方是游客、已封禁或资料未完成 | 提示对方不可用 |
| 50302 | 503 | 即时通讯暂时不可用 | 提示稍后再试，不要建会话 |

### 聊天资料

`GET /app/im/profiles?userIds=37261948,18392047`

`userIds` 是 8 位展示号，最多 50 个，可逗号分隔或重复参数。注销账号不出现在结果里。没有等级字段。`online` 来自本系统在线状态，不是声网。`avatarUrl` 为空时用客户端默认头像。

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    {
      "userId": "37261948",
      "imUserId": "u59765974",
      "nickname": "Nora",
      "avatarUrl": "https://cdn.example/a.png",
      "online": true
    }
  ]
}
```

这个接口**不会**给对方注册声网账号。要从资料页开聊，必须先过 `chat-permission`。

## 登录与多设备

业务侧一账号一设备：新登录会顶掉旧会话。顶号、主动退出后，本机必须断开 Chat SDK 并丢掉 Chat Token。

声网 `disconnect` **不能作废**已经签发的 User Token（最长约 24 小时）。如果旧设备仍拿着 Chat Token 去连 SDK，有可能连上。所以业务 401 / 退出后，客户端必须主动丢掉 IM Token 并停连，不能只靠服务端踢人。

## 不要做

- 不要先调 SDK 创建会话再打权限接口。
- 不要把 Chat Token 当业务 Access Token。
- 普通聊天不要转发到 `/app`。举报时仅提交被选中的消息。
- 不要自己拼 `imUserId`。规则是 `u` + 8 位用户号，仍以接口返回为准。
- 不要对接 `POST /app/im/conversations`，没有这个接口。
