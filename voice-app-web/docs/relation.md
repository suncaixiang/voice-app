# 关注、好友、红点

登录头和凭证见 [token-auth.md](token-auth.md)。名单游标约定见 [cursor-page.md](cursor-page.md)。长连接心跳见 [ws-presence-client.md](../../../voice-websocket/docs/ws-presence-client.md)。运营后台的关注上限、好友上限见 [admin-frontend.md](../../../voice-admin/docs/admin-frontend.md) 第 5.2 节。

APP 测试：`https://api-test.aerynlabs.com/app`  
APP 本机：`http://127.0.0.1:8080/app`

下文路径已含 `/app`。成功时 `code` 为 `0`，响应带 `requestId`。时间 UTC+3。请求带 `Authorization: Bearer {accessToken}`，并带 `token-auth.md` 里的设备头。

互相关注即好友。名单只有本人能看。关注、取关和移除粉丝仅限正式账号。游客点击时按[游客权限对接](guest-permissions.md)引导。

## 关系

`relationStatus` 是登录者看对方的关系。

| 值 | 含义 |
|---|---|
| `0` | 无 |
| `1` | 已关注 |
| `2` | 被关注 |
| `3` | 好友，互相关注 |

自己资料里的账号对象不带这个字段。看别人时，即使 `userId` 是自己，也按别人资料返回。

## 接口

| 方法 | 路径 | 登录 | 作用 |
|---|---|---|---|
| GET | `/app/auth/account` | 要 | 自己的资料，含数量、上限、三类红点 |
| GET | `/app/user/account/{userId}` | 要 | 别人的资料，含三个数量和关系 |
| GET | `/app/user/relation?userId=` | 要 | 只查关系 |
| GET | `/app/user/following` | 要 | 我的关注 |
| GET | `/app/user/follower` | 要 | 我的粉丝 |
| GET | `/app/user/friend` | 要 | 我的好友 |
| POST | `/app/user/follow` | 要 | 关注。已关注仍成功 |
| POST | `/app/user/unfollow` | 要 | 取关。没关注过也成功 |
| POST | `/app/user/remove-follower` | 要 | 移除粉丝。对方不是粉丝也成功 |
| GET | `/app/red-dot/list` | 要 | 三类红点 |
| POST | `/app/red-dot/read` | 要 | 已读一类红点 |

## 自己的资料

`GET /app/auth/account`。账号字段与登录返回的字段一致。完善或修改资料成功后仅返回成功标识，需要刷新时再查询当前账号。

三个数量可点，进入对应名单。角标用 `redDots` 里同 `type` 的 `hasRedDot` 和 `unreadCount`。`FOLLOWING` 是关注，`FOLLOWER` 是粉丝，`FRIEND` 是好友。`latestVersion`、`readVersion` 是字符串。

```json
{
  "userId": "37261948",
  "nickname": "Nora",
  "online": true,
  "statistics": {
    "followingCount": 12,
    "followerCount": 34,
    "friendCount": 5,
    "followingLimit": 1000,
    "friendLimit": 500
  },
  "redDots": [
    {
      "type": "FOLLOWING",
      "hasRedDot": false,
      "latestVersion": "0",
      "readVersion": "0",
      "unreadCount": 0
    },
    {
      "type": "FOLLOWER",
      "hasRedDot": true,
      "latestVersion": "3",
      "readVersion": "1",
      "unreadCount": 2
    },
    {
      "type": "FRIEND",
      "hasRedDot": false,
      "latestVersion": "1",
      "readVersion": "1",
      "unreadCount": 0
    }
  ]
}
```

登录、重连、回前台再拉一次 `GET /app/red-dot/list`。返回上面 `redDots` 数组。人离线时收不到长连接，重连后以这次列表为准。

## 别人的资料

个人主页点击 [Track](room.md#个人主页-track) 时，用对方的 `userId` 调用 `POST /app/room/track` 查询目标房间。资料接口无需预取房间号。

`GET /app/user/account/{userId}`。只展示三个数量，不进名单。游客可访问，双方任一方向拉黑返回 `40400`。

```json
{
  "userId": "37261948",
  "accountType": "REGULAR",
  "status": "NORMAL",
  "nickname": "Nora",
  "online": true,
  "statistics": {
    "followingCount": 12,
    "followerCount": 34,
    "friendCount": 5
  },
  "relationStatus": 0
}
```

别人资料里的 `statistics` 只有三个数量。对方 `accountType` 为 `GUEST` 时隐藏关注和私聊按钮。对方为正常正式账号且 `relationStatus` 为 `0` 或 `2` 时可以展示关注按钮。也可以用 `GET /app/user/relation?userId=`，`data` 返回 `relationStatus`、`blockedByMe` 和 `interactionRestricted`，详见[个人黑名单](blacklist.md)。对方封禁、注销、资料未完成，或自己资料未完成、已封禁，都不出关注按钮。

## 动态

动态列表已改为游标分页，字段和评论接口见 [moment.md](moment.md)，约定见 [cursor-page.md](cursor-page.md)。

广场、关注动态、好友动态、主页动态、详情，每条动态有 `followable`。动态上不带 `relationStatus`。

`followable` 为 `true` 时展示关注按钮。作者是游客时始终为 `false`。未登录或游客浏览正常正式账号的动态时仍可能显示按钮，点击后引导使用正式账号。正式账号点击时用作者的 8 位号调 `POST /app/user/follow`。自己的帖、已关注、已互关或任一方状态异常时不展示。

关注成功后，把该作者相关动态的 `followable` 改成 `false`。

## 名单

我的关注、粉丝、好友三个 GET 接口共用以下查询参数。只搜索当前登录用户对应的名单，互关好友同时属于关注和粉丝。

| 参数 | 说明 |
|---|---|
| `keyword` | 可选字符串。用户号或昵称包含该关键词即可匹配。省略、空串或纯空白返回未筛选的名单 |
| `cursor` | 上一页的 `nextCursor`，首页不传 |
| `size` | 每页条数，默认 20，最大 50 |

```http
GET /app/user/following?keyword=1234&size=20
GET /app/user/follower?keyword=Tom&size=20
GET /app/user/friend?keyword=1234&size=20
```

搜索只传一个 `keyword`，不传 `userId` 或 `nickname`。服务端去掉首尾空白，纯数字也匹配昵称，保留前导零。`%` 和 `_` 按普通字符匹配，客户端按 URL 查询参数编码。

修改或清空关键词时，清空旧列表和游标，重新请求首页。翻页时保持关键词不变，`nextCursor` 为空表示没有下一页。排序保持不变，`redDot` 仍对应整类名单。

```json
{
  "items": [
    {
      "userId": "37261948",
      "nickname": "Nora",
      "avatarUrl": "https://cdn.example.com/avatar/....jpg",
      "online": true,
      "relationStatus": 1,
      "relationCreatedAt": "2026-12-10T14:00:00"
    }
  ],
  "nextCursor": null,
  "redDot": {
    "type": "FOLLOWING",
    "hasRedDot": true,
    "latestVersion": "3",
    "readVersion": "1",
    "unreadCount": 2
  }
}
```

`avatarUrl` 为空时用客户端默认头像。在线状态读失败时整页 `50301`，页面上的人保持未知，不要改成离线。

名单成功不会自动已读。看完首屏再已读，`readVersion` 填本页 `redDot.latestVersion`。

## 关注、取关和移除粉丝

```json
{ "userId": "37261948" }
```

成功时 `data` 为 `null`。数量和红点在这次请求里写完。需要新数字时再拉自己的资料，或等长连接。取关和移除粉丝都不推长连接。取关成功后自己减关注数；移除粉丝成功后自己减粉丝数。若操作前是好友，双方好友数也减。

关注双方都必须是正常账号。已关注再点，成功且不重复加数量、不加红点。取关、移除粉丝在自己被封禁或资料未完成时仍可调用；对方已注销时也可以删掉这条边。都不给对方发通知。不能移除自己。

## 红点已读

`POST /app/red-dot/read`

```json
{ "type": "FOLLOWER", "readVersion": "3" }
```

`readVersion` 用字符串。超过最新版本返回 `40000`。小于当前已读版本时仍成功，已读版本保持原来较大的值。成功时 `code = 0`，`data` 为空。需要最新版本或未读数时调用 `GET /app/red-dot/list`。

`hasRedDot` 为 `latestVersion` 大于 `readVersion`。未读数是两者的差。

## 长连接

业务帧不算心跳，不能代替 `ping`。忽略不认识的字段和以后的新 `type`。人离线时不推，数据在服务端保留，重连后拉红点列表和资料。

新关注会推给双方。取关、移除粉丝不推。

关注和红点帧的顶层 `eventId` 是十进制字符串。重发时编号不变，按当前账号和 `eventId` 去重，避免重复提醒。一次关注可能产生多条不同帧，不要按 `userId` 合并。重连后仍需拉取 `GET /app/red-dot/list`。房间广播另按 `roomNo` 和 `version` 处理。

关注人收到 `red_dot_changed`（`FOLLOWING`；成为好友时再带一条 `FRIEND`）和 `user_relation_changed`。被关注人收到 `red_dot_changed`（`FOLLOWER`；成为好友时再带一条 `FRIEND`）、`user_relation_changed` 和 `user_followed`。

`userId` 是对方 8 位号。`relationStatus` 是接收者视角：关注人看到 `1` 或 `3`，被关注人看到 `2` 或 `3`。

```json
{
  "type": "red_dot_changed",
  "eventId": "81001",
  "redDots": [
    {
      "type": "FOLLOWER",
      "hasRedDot": true,
      "latestVersion": "3",
      "readVersion": "1",
      "unreadCount": 2
    }
  ]
}
```

```json
{
  "type": "user_relation_changed",
  "eventId": "81002",
  "userId": "37261948",
  "relationStatus": 1
}
```

```json
{
  "type": "user_followed",
  "eventId": "81003",
  "userId": "37261948",
  "relationStatus": 2
}
```

收到 `red_dot_changed` 只改角标。收到关系帧后，更新这个 `userId` 的关系，并把该作者动态的 `followable` 改成 `false`。

## 错误码

| code | HTTP | 何时 |
|---|---|---|
| 40000 | 400 | 参数不正确。已读版本超过最新也是这个码 |
| 40103 | 401 | Token 无效，按登录文档刷新 |
| 40301 | 403 | 自己已封禁，不能发起关注 |
| 40305 | 403 | 不能关注自己。移除粉丝时也不能对自己操作 |
| 40316 | 403 | 自己是游客，引导使用正式账号 |
| 40306 | 403 | 关注目标是游客、已封禁或资料未完成 |
| 40307 | 403 | 自己关注人数已满 |
| 40308 | 403 | 自己好友人数已满，这次关注会变成好友 |
| 40309 | 403 | 对方好友人数已满 |
| 40310 | 403 | 自己资料未完成，去完善资料 |
| 40400 | 404 | 对方不存在或已注销。取关、移除粉丝时对方已注销仍成功 |
| 40901 | 409 | 操作繁忙，稍后重试同一请求 |
| 50301 | 503 | 在线状态暂不可用 |
