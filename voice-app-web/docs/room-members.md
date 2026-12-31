# 房间成员与管理员

登录头和凭证见 [token-auth.md](token-auth.md)。成员名单游标约定见 [cursor-page.md](cursor-page.md)。房间资料见 [room.md](room.md)。

APP 测试：`https://api-test.aerynlabs.com/app`  
APP 本机：`http://127.0.0.1:8080/app`

下文路径已含 `/app`。成功时 `code` 为 `0`，响应带 `requestId`。时间 UTC+3。下列接口都要登录。请求带 `Authorization: Bearer {accessToken}`，以及 `token-auth.md` 里的设备头。

`roomNo` 为 7 位字符串，`userId` 为 8 位字符串，均保留前导零。`rtcUid` 是本次 RTC 连接使用的数字。登录凭证、房间 `sessionId`、WebSocket 的 `connectionId` 和 `rtcToken` 用途不同，不能互换。客户端只使用进房或续签返回的 RTC 参数。

## 接口

| 方法 | 路径 | 作用 |
|---|---|---|
| POST | `/app/room/password/set` | 房主、管理员设置或替换密码 |
| POST | `/app/room/password/remove` | 房主、管理员取消密码 |
| POST | `/app/room/background/set` | 房主、管理员[更换房间背景图](room.md#更换房间背景图) |
| POST | `/app/room/join` | 申请进房或续签听众凭证 |
| POST | `/app/room/join/confirm` | 声网连上后确认，计入在线 |
| POST | `/app/room/leave` | 离开。重复离开无副作用 |
| GET | `/app/room/current` | 本登录会话已确认的房间。没有则为空 |
| POST | `/app/room/members` | 在线成员名单。游标分页 |
| POST | `/app/room/kick` | 房主、管理员踢出当前房间的在线成员 |
| POST | `/app/room/admins` | 全部管理员，含离线 |
| POST | `/app/room/admin/add` | 房主添加管理员 |
| POST | `/app/room/admin/remove` | 房主取消管理员 |
| POST | `/app/room/dissolve` | 已确认在本房的正式账号房主[申请解散房间](room-dissolve.md) |

## 房间密码

房间卡片的 `accessType` 为 `OPEN` 时公开，为 `PASSWORD` 时显示锁图标。点击卡片可先用房间号申请进房，服务端按当前身份决定是否要求密码。房主与管理员免密，普通成员和游客需要输入。密码按 **4 位数字字符串** 传递，保留前导零。输入框遮挡密码，避免在日志、埋点、URL 和本地缓存中保存密码。

### 设置、修改与取消

仅已确认在本房的正常正式账号房主、管理员可操作。携带 App 登录头、`X-Room-Session-Id` 和 `Content-Type: application/json`。房间由当前会话确定，两个请求均可附加 `roomNo` 核对房间。成功时 `code=0`、`data=null`。

| 操作 | POST 路径 | JSON 请求体 | 成功后 |
|---|---|---|---|
| 设置或修改 | `/app/room/password/set` | `{"password":"0012"}` | 显示「修改密码」「取消密码」 |
| 取消 | `/app/room/password/remove` | `{}` | 显示「设置密码」 |

修改时直接输入新密码。任何角色都无法查看原密码。改密不影响已累计的错误次数和锁定剩余时间。已确认在房的成员可继续使用和续签，退出后再次进入按最新规则校验。

### 进房与重试

1. 首次进入或切房调用 `POST /app/room/join`，请求体 `{"roomNo":"4829173"}`，不带房间会话头。收到 `40320` 时弹出密码框。
2. 用户输入后再次调用同一接口，传 `{"roomNo":"4829173","password":"0012"}`。**每次新输入生成新的 `X-Request-Id`**，同一次网络重试复用该编号。切房校验失败时保留原房间。
3. 验密成功后按原流程连接 RTC 和确认进房。确认期限内即使房主改密也无需重输。若原先免密的申请在确认时返回 `40320`，说明已失去免密资格，离开本次 RTC，丢弃旧会话，使用新请求编号重新申请。已确认会话续签仍携带 `X-Room-Session-Id`。
4. 最近 60 分钟内同一账号在同一房间累计输错 3 次，从第三次起锁定 60 分钟。跨设备共用次数。未输入不计错，锁定前输对清零，锁定期间正确密码也无法进入。锁定时间以服务端返回值为准。

以下错误均为 HTTP 403。按业务码处理，保留 App 登录态。

```json
{"code":40320,"message":"请输入房间密码","data":null,"requestId":"example-1"}
```

```json
{"code":40321,"message":"房间密码错误，请重新输入","data":{"remainingAttempts":2},"requestId":"example-2"}
```

```json
{"code":40322,"message":"密码错误次数过多，请稍后再试","data":{"retryAfterSeconds":3600},"requestId":"example-3"}
```

首次锁定提示「密码错误次数过多，请 1 小时后再试」。再次尝试时根据 `retryAfterSeconds` 显示剩余时间，避免每次都重新倒计时一小时。

## 进房

房间会话统一放在单个 HTTP 请求头 `X-Room-Session-Id`，值非空且最多 64 个字符。Flutter 应在创建请求时固定本次会话编号，重试时保留原值，避免延迟发出的旧退房请求带上新会话。申请进房的 `X-Request-Id` 可选，传入时非空且最多 128 个字符。

1. 申请进房或切房时调用 `POST /app/room/join`，请求体为 `{"roomNo":"4829173"}`，密码房按上节传 `password`，不要带房间会话头。建议每次主动进房生成新的 `X-Request-Id`，同一次网络重试复用这个编号。服务端去重 5 分钟，已被替换的申请在此期间重试会返回 40000。未传请求编号时，同房待确认申请复用，已确认后再次申请会创建新会话。
2. 用返回的数字 `rtcUid` 以听众身份连接 `rtcChannel`，默认频道名为 `r` 加 7 位房间号。连接成功后立即调用 `POST /app/room/join/confirm`，默认确认窗口从申请进房开始计算，共 30 秒。请求体只有 `roomNo`，把进房返回的 `sessionId` 放入房间会话头。连接失败时使用相同的头调用 leave 取消。
3. `GET /app/room/current` 只需要登录，返回本登录会话已确认的房间，没有则为空。恢复浮窗时沿用当前会话。最小化仍需 WebSocket ping，90 秒无有效心跳会清理。
4. RTC 凭证有效 300 秒，续签时向同房 `POST /app/room/join` 携带已确认的房间会话头。过期或跨房时拒绝续签。
5. `POST /app/room/leave` 的请求体只有 `roomNo`，房间会话头必填。过期会话退出无副作用。确认和退出均不再从请求体读取 `sessionId`。
6. `/members`、`/admins`、`/admin/add`、`/admin/remove` 均要求已确认的房间会话头，服务端从会话确定房间。旧客户端若传 `roomNo`，必须匹配当前房间。后两项仅允许正常正式账号的房主操作。
7. `POST /app/room/dissolve` 仅限已确认在本房的房主。必须携带房间会话头及请求体 `{"roomNo":"4829173"}`。提交申请后保持在房。收到当前房间的 `ROOM_DISSOLVED` 或恢复时确认已不在房，再清理该房间会话。

以下为申请进房成功时的 `data`。`join/confirm` 和 `current` 不签发 RTC 凭证，不要用它们的空字段覆盖已保存的 RTC 参数。`current` 的 `data` 为空表示当前登录没有已确认的房间。恢复时需要新凭证，可使用返回的房间号和会话头向同房续签。

```json
{
  "roomNo": "4829173",
  "sessionId": "…",
  "roomRole": "MEMBER",
  "confirmed": false,
  "onlineCount": 3,
  "version": 12,
  "rtcUid": 123456,
  "rtcAppId": "…",
  "rtcChannel": "r4829173",
  "rtcToken": "…",
  "rtcTtl": 300
}
```

游客进房及续签只使用 RTC 听众身份，可收听，不能上麦或发言。游客不登录 Chat SDK。详见[游客权限对接](guest-permissions.md)。其他未完成资料或已封禁返回 `403`。房间不存在或已解散返回 `40400`。

## 成员名单

`POST /app/room/members`。请求体含 `cursor`、`size`。首页不传 `cursor`。`size` 缺省 20，最大 50。返回 `items`、`nextCursor`、`version`。房主、管理员优先，同组按进房时间。

```json
{ "cursor": null, "size": 20 }
```

```json
{
  "items": [
    {
      "userId": "37261948",
      "nickname": "Nora",
      "avatarUrl": "https://cdn.example/avatar/a.jpg",
      "roomRole": "OWNER",
      "online": true,
      "joinedAt": "2026-12-15T12:00:00"
    }
  ],
  "nextCursor": null,
  "version": 12
}
```

`avatarUrl` 为空时用客户端默认头像。`joinedAt` 是 UTC+3。`roomRole` 取 `OWNER`、`ADMIN`、`MEMBER` 或 `GUEST`。

成员列表游标只绑定成员和角色变更，资料或麦位更新不会导致翻页失效。响应中的 `version` 仍用于 WS 事件排序，游标请原样传回。收到 `40905` 时丢弃已合并的旧页，从不带游标的第一页重新拉取。切房后丢弃旧房间未完成的列表响应。文中的时长与管理员人数为服务端默认值，RTC 续签以接口返回的有效期为准。

## 踢出房间

`POST /app/room/kick`。携带登录和设备头、操作人的 `X-Room-Session-Id` 和 JSON 请求体。传当前房间号及目标用户号，保留前导零。

```json
{"roomNo":"0123456","userId":"37261949"}
```

房主可以踢出自己以外的所有已确认在线成员，包括管理员。管理员只可踢出普通成员和游客，不能踢自己、其他管理员或房主。是否在麦上不影响权限。踢出保留管理员身份和关注关系，不写入黑名单。

成功返回 `code=0`、`data=null`。成员列表按 `ROOM_MEMBER_LEFT` 更新。目标未确认、已离开、会话已替换或心跳过期时返回 `40306`，刷新名单。重复踢同一会话只计一次。

按同一房间和用户号累计，换设备或重新登录仍然生效，其他房间不受影响。

| UTC+3 当日被踢次数 | 本房禁入时间 |
|---|---|
| 1 | 最多 3 分钟 |
| 2 | 最多 30 分钟 |
| 3 | 最多 3 小时 |
| 4 及以上 | 至次日 00:00 |

每天 UTC+3 00:00 清零次数并解除剩余踢出限制，所有档位均不得跨天。例如 23:30 第三次被踢，次日 00:00 即可重新申请，之后再次被踢按第 1 次计算。被踢的管理员也要等待冷却结束。

申请或确认进房遇到冷却时返回 HTTP 403，按以下响应的剩余秒数提示，停止自动重试。切房申请被拒时保留当前房间。旧会话续签可返回 `40311` 或 `40312`，不得再使用原 RTC 凭证。

```json
{"code":40323,"message":"你已被踢出该房间，请稍后再试","data":{"retryAfterSeconds":125},"requestId":"example-4"}
```

被踢用户单独收到 `ROOM_KICKED`。仅在房间号与原会话号均匹配时立即退出 RTC、清理房间和浮窗，保留登录和 WS。通知丢失或重连时通过 `GET /app/room/current` 校准。详见[长连接协议](../../../voice-websocket/docs/ws-presence-client.md#被踢出房间)。

## 管理员

`POST /app/room/admins` 无需请求体。返回 `items`、`nextCursor` 和 `version`，一次给出全部管理员。`online` 只表示是否仍在本房，离房不取消管理员身份。离线时 `joinedAt` 可空。

```json
{
  "items": [
    {
      "userId": "37261949",
      "nickname": "Dana",
      "avatarUrl": null,
      "roomRole": "ADMIN",
      "online": false,
      "joinedAt": null
    }
  ],
  "nextCursor": null,
  "version": 15
}
```

`POST /app/room/admin/add` 和 `POST /app/room/admin/remove` 的请求体均为 `{"userId":"37261949"}`。只允许已确认在本房的正式账号房主操作，不能给自己设置或取消管理员。房主不占名额。管理员名额按运营配置执行，默认 10 名。达到上限时新增返回 `40904`，以服务端结果为准。下调上限后保留既有管理员，仍可查看或移除。新增时目标须在房且为正常正式账号，撤销时目标可离线。重复添加已任命者或撤销未任命者均成功。成功时 `data` 为 `null`，可重查名单，无需等待通知。

## 长连接

房间广播使用顶层 `eventType`。`ROOM_MEMBER_JOINED`、`ROOM_MEMBER_LEFT`、`ROOM_ADMIN_ADDED`、`ROOM_ADMIN_REMOVED` 按 `roomNo` 过滤、按数字 `version` 去重。离开事件没有 `data.roomRole`。重连、版本跳跃或收到 `ROOM_SYNC_REQUIRED` 时重新核对当前房间、详情及名单。

收到当前房间的 `ROOM_DISSOLVED` 后立即退出 RTC，清除会话及本地名单。该事件的 `data.onlineCount` 为 0，`data.userId` 为空字符串，不含 `roomRole`。完整报文和恢复顺序见[长连接协议](../../../voice-websocket/docs/ws-presence-client.md)。

## 错误码

| code | HTTP | 何时 |
|---|---|---|
| 40000 | 400 | 参数不正确。包括坏游标、无效请求头或已失效的进房重试编号 |
| 40301 | 403 | 账号被封禁，停止重试并清理原登录状态 |
| 40306 | 403 | 踢出目标已不在房或会话失效，或任命目标不符合条件。刷新名单 |
| 40311 | 403 | 当前登录未确认进房 |
| 40312 | 403 | 房间会话已失效，重新查询当前房间 |
| 40313 | 403 | 请求房间号与会话不符，检查是否已切房 |
| 40314 | 403 | 账号、房间准入或角色不允许 |
| 40316 | 403 | 游客执行仅限正式账号的操作，保留登录和在房状态 |
| 40320 | 403 | 提示输入房间密码 |
| 40321 | 403 | 清空输入框，提示重新输入及 `data.remainingAttempts` 剩余次数 |
| 40322 | 403 | 关闭输入框，按 `data.retryAfterSeconds` 提示剩余秒数 |
| 40323 | 403 | 被踢后暂时禁止进入本房，按 `data.retryAfterSeconds` 提示剩余秒数 |
| 40904 | 409 | 管理员已满 |
| 40400 | 404 | 房间不存在或已解散 |
| 40901 | 409 | 操作繁忙。管理员缓存未就绪、声网未配置也可表现为繁忙 |
| 40905 | 409 | 名单变化，重新获取第一页 |
| 50303 | 503 | 依赖服务暂不可用，稍后重试 |
| 50304 | 503 | 房间状态服务暂不可用，保留原进房请求编号重试 |

房间黑名单拒绝进房时返回 `40315`。拉黑退房和房间资料变更通知见[房间管理](room-management.md)。
