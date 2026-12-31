# App 本次改动

## 动态点赞名单与第三方账号解绑

- 登录后调用 `POST /app/moments/likes` 查看[点赞用户列表](moment.md#点赞用户列表)。游客也可查看。
- 解绑成功后重新查询全部平台。最后一个已绑定平台的 `canUnbind=false`，提交解绑返回 `40909`。重复提交已解除的平台仍成功，详见[解绑复测示例](frontend-account-identity.md#3-解绑三方账号)。

## 敏感词全量同步与账号注销

- 登录或恢复登录后调用 `POST /app/sensitive-words/list`。WS 收到 `sensitive_words_changed` 或重连成功后重新拉取，成功用整个数组替换本地词库。详见[敏感词对接](sensitive-words.md)。
- `POST /app/auth/cancel` 参数保持不变。成功后清理当前账号的凭证、IM、RTC、房间及关系数据。房主注销会直接解散房间，其他成员沿用 `ROOM_DISSOLVED`。详见[注销账号](token-auth.md#注销账号)。

## 公共请求头与反馈

所有 App 业务请求均可选传 `X-Device-Model`（手机机型，最多 128 个字符）和 `X-OS-Version`（操作系统版本，最多 32 个字符）。两项独立选填，缺失或空白不影响请求，超长返回 `40000`。提交反馈时只记录已上报的值。详见[公共请求头](token-auth.md)和[反馈对接](feedback.md)。反馈提交表单与响应保持不变。

## 举报

见[举报接入文档](report.md)。登录后查询原因、使用 `REPORT` 上传免审证据并提交举报。请同步接入系统回执的保存、去重和确认。

## 上传大小和并发

`POST /app/media/images/upload` 和 `POST /app/media/images/upload-anonymous` 每次提交一个 `file`。头像、背景图、动态图片、房间封面、反馈附件与举报证据均支持最大 **50 MiB（52,428,800 字节）**，整份 multipart 请求最多 52 MiB。反馈与举报场景支持 MP4、MOV，入口和返回字段保持不变。

- 文件超过限制时提示压缩或重新选择，服务端参数错误码为 `40000`。
- 上传繁忙时返回 `40901`，保留待上传文件，稍后再试。响应没有返回对象键时不要提交该附件。

## 写接口响应变更

以下 POST 接口请求参数不变。按 `code = 0` 判断成功，不用空数据覆盖本地资料。

| 接口 | 成功时的 `data` | 需要刷新时调用 |
|---|---|---|
| `/app/moments` | 空 | `GET /app/moments/profile/{userId}` |
| `/app/moments/{id}/comments/create` | 空 | `GET /app/moments/{id}/comments` |
| `/app/red-dot/read` | 空 | `GET /app/red-dot/list` |
| `/app/auth/profile`、`/app/auth/profile/update` | 空 | `GET /app/auth/account` |
| `/app/room/create` | `{"roomNo":"0123456"}` | 保存七位字符串房间号，用于进房 |

发布动态成功后无需解析 ID 或审核状态。收到审核通知时，用通知中的 `momentId` 匹配列表项的 `id`。

**2026-12-18 问题反馈** 见[上传附件与提交反馈](feedback.md)。`LOGIN_REGISTRATION` 支持免登录反馈，用 `/app/media/images/upload-anonymous?scene=LOGIN_FEEDBACK` 上传，用 `/app/feedback/submit-anonymous` 提交，两次请求的 `Authorization` 均可选。携带有效凭证时记录当前账号。其他类型需要登录，沿用 `/app/media/images/upload?scene=FEEDBACK` 上传，用 `/app/feedback/submit` 提交。提交时通过 `objectKeys` 传图片和视频，合计最多 3 个。WhatsApp 选填，只允许数字。

**2026-12-17** 先看[四个列表接口联调清单](frontend-2026-12-17.md)。本次新增随机在线房间和全站在线用户。首页和发现页增加可选的国家筛选，默认查询全部。三个房间列表的卡片均增加国旗、在线人数及最多 9 张轮播头像。

下文汇总游标分页、移除粉丝和房间接口。登录头和凭证见 [token-auth.md](token-auth.md)。完整字段也可对照 [relation.md](relation.md)、[room.md](room.md)、[online-users.md](online-users.md)、[moment.md](moment.md)。

APP 测试：`https://api-test.aerynlabs.com/app`  
APP 本机：`http://127.0.0.1:8080/app`

下文路径已含 `/app`。成功时 `code` 为 `0`，响应带 `requestId`。时间 UTC+3。除标明可选登录外，请求带 `Authorization: Bearer {accessToken}`，以及 `token-auth.md` 里的设备头。

运营后台仍是页码分页，不要把游标约定套到 `/admin`。

**2026-12-16** 的进退房、成员名单和管理员见[三端联调清单](frontend-2026-12-16.md)与[房间会话约定](room-members.md)。房间号 `roomNo` 是 7 位字符串，保留前导零。

普通业务帧使用 `type`。房间广播使用大写 `eventType`，按 `roomNo` 和数字 `version` 去重。关注和红点通知按字符串 `eventId` 去重。完整示例见[长连接协议](../../../voice-websocket/docs/ws-presence-client.md)。

**全站在线用户**新增 [`POST /app/user/online`](online-users.md)，只需登录。未进房的用户也展示。按最近上线顺序倒序。前端只在 `followable` 为 `true` 时显示关注按钮，关注成功后隐藏。该列表不返回 `roomNo` 或 `relationStatus`。

## 1. 游标分页

App 分页列表使用游标，不传 `page`，响应里也没有 `total`、`page`、`size`。房间管理员名单一次返回全部。

| 字段 | 位置 | 说明 |
|---|---|---|
| `cursor` | 请求 | 上一页带回的 `nextCursor`。首页不传或传 `null` |
| `size` | 请求 | 本页条数。缺省 `20`，最大 `50` |
| `items` | 响应 | 本页数据 |
| `nextCursor` | 响应 | 下一页游标。空或 `null` 表示没有下一页 |

`cursor` 是服务端生成的不透明字符串，不要解析、拼接或改写。把上一页的 `nextCursor` 原样带回即可。坏游标返回 `40000`。不要用页码去换下一页。

首页 POST：

```json
{ "cursor": null, "size": 20 }
```

GET 把同样字段放在 query：`?size=20`，下一页再加 `cursor=`。

以下接口使用游标分页。

| 模块 | 方法 | 路径 | 登录 | 请求 |
|---|---|---|---|---|
| 用户 | POST | `/app/user/online` | 要 | body 包含 `cursor`、`size`，见[全站在线用户](online-users.md) |
| 关注 | GET | `/app/user/following` | 要 | `cursor`、`size` 和可选的 [关键词 `keyword`](relation.md#名单) |
| 关注 | GET | `/app/user/follower` | 要 | `cursor`、`size` 和可选的 [关键词 `keyword`](relation.md#名单) |
| 关注 | GET | `/app/user/friend` | 要 | `cursor`、`size` 和可选的 [关键词 `keyword`](relation.md#名单) |
| 房间 | POST | `/app/room/list` | 要 | `cursor`、`size`、可选 `countryCode`。空表示全部，切换国家后清空游标，见[国家筛选](frontend-2026-12-17.md#首页和发现页的国家筛选) |
| 房间 | POST | `/app/room/online` | 要 | body 包含 `cursor`、`size`，见[随机在线房间](room.md#随机在线房间) |
| 房间 | POST | `/app/room/following` | 要 | body：`cursor`、`size` |
| 房间 | POST | `/app/room/followers` | 要 | body：`roomNo`、`cursor`、`size` |
| 房间 | POST | `/app/room/members` | 已确认在房 | 头 `X-Room-Session-Id`，body 为 `cursor`、`size`。收到 `40905` 后丢弃旧页，重新拉取首页 |
| 动态 | GET | `/app/moments/square` | 可选 | query：`cursor`、`size` |
| 动态 | GET | `/app/moments/following` | 要 | query：`cursor`、`size` |
| 动态 | POST | `/app/moments/friends` | 要 | 互关好友动态，JSON 请求体传 `cursor`、`size` |
| 动态 | GET | `/app/moments/profile/{userId}` | 要 | query：`cursor`、`size` |
| 动态 | POST | `/app/moments/likes` | 要 | 点赞用户列表，JSON 请求体传 `momentId`、`cursor`、`size` |
| 动态 | GET | `/app/moments/{id}/comments` | 可选 | query：`cursor`、`size` |

关注名单每页另有 `redDot`。动态列表字段见 [moment.md](moment.md)。关注名单字段见第 2 节。房间列表字段见第 3 节。

国家、Banner、背景图库、红点不是分页接口，一次返回全量。私信会话列表走声网 SDK，不走本服务。

## 2. 移除粉丝

新增 `POST /app/user/remove-follower`。删掉对方指向自己的关注边。对方不是粉丝也成功。不通知对方，不推长连接。

请求体与关注、取关相同：

```json
{ "userId": "37261948" }
```

成功时 `data` 为 `null`。数量和红点在这次请求里写完。需要新数字时再拉自己的资料。取关成功后自己减关注数；移除粉丝成功后自己减粉丝数。若操作前是好友，双方好友数也减。

自己被封禁或资料未完成时仍可调用。对方已注销时也可以删掉这条边。不能移除自己，返回 `40305`。

关注、取关、移除粉丝对照：

| 方法 | 路径 | 作用 |
|---|---|---|
| POST | `/app/user/follow` | 关注。已关注仍成功 |
| POST | `/app/user/unfollow` | 取关。没关注过也成功 |
| POST | `/app/user/remove-follower` | 移除粉丝。对方不是粉丝也成功 |

三个名单通过查询参数 `keyword` 按用户号或昵称模糊搜索，未传或空白时返回原名单。首页及更换关键词时不传 `cursor`，翻页时保持 `keyword` 不变。成功不会自动已读。看完首屏再 `POST /app/red-dot/read`，`readVersion` 填本页 `redDot.latestVersion`。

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

新关注会推长连接。取关、移除粉丝不推。

| code | HTTP | 何时 |
|---|---|---|
| 40000 | 400 | 参数不正确。已读版本超过最新、分页游标不正确也是这个码 |
| 40103 | 401 | Token 无效，按登录文档刷新 |
| 40301 | 403 | 自己已封禁，不能发起关注 |
| 40305 | 403 | 不能关注自己。移除粉丝时也不能对自己操作 |
| 40306 | 403 | 对方已封禁或资料未完成 |
| 40307 | 403 | 自己关注人数已满 |
| 40308 | 403 | 自己好友人数已满，这次关注会变成好友 |
| 40309 | 403 | 对方好友人数已满 |
| 40310 | 403 | 自己资料未完成，去完善资料 |
| 40400 | 404 | 对方不存在或已注销。取关、移除粉丝时对方已注销仍成功 |
| 40901 | 409 | 操作繁忙，稍后重试同一请求 |
| 50301 | 503 | 在线状态暂不可用 |

## 3. 房间

房主和管理员可[设置、修改或取消密码](room-members.md#房间密码)。背景只从图库选，不能自己上传。进房与成员见 [room-members.md](room-members.md)。

| 方法 | 路径 | 登录 | 作用 |
|---|---|---|---|
| POST | `/app/room/create` | 要 | 创建房间。一人一间，解散后也不能再创建 |
| POST | `/app/room/track` | 要 | [个人主页 Track](room.md#个人主页-track)，传 `userId`，有 `roomNo` 时按原流程进房，`data` 为空不跳转 |
| POST | `/app/room/detail/{roomNo}` | 要 | 按房间号查询公开资料，无需进房 |
| POST | `/app/room/list` | 要 | 首页和发现页共用的房间列表，可按国家筛选 |
| POST | `/app/room/online` | 要 | 随机展示至少一人在线的房间 |
| POST | `/app/room/backgrounds` | 要 | 启用中的背景图 |
| POST | `/app/room/background/set` | 要 | 房主、管理员[更换当前房间背景图](room.md#更换房间背景图) |
| POST | `/app/room/dissolve` | 要 | 已确认在本房的房主可[申请解散](room-dissolve.md) |
| POST | `/app/room/follow` | 要 | 关注房间。已关注仍成功 |
| POST | `/app/room/unfollow` | 要 | 取消关注。没关注过也成功 |
| POST | `/app/room/following` | 要 | 我关注的未解散房间 |
| POST | `/app/room/followers` | 要 | 某间未解散房间的关注人 |
| POST | `/app/room/password/set` | 要 | 房主、管理员设置或替换密码 |
| POST | `/app/room/password/remove` | 要 | 房主、管理员取消密码 |
| POST | `/app/room/join` | 要 | 申请进房或续签听众凭证 |
| POST | `/app/room/join/confirm` | 要 | 确认进房 |
| POST | `/app/room/leave` | 要 | 离开房间 |
| GET | `/app/room/current` | 要 | 当前已确认的房间 |
| POST | `/app/room/members` | 要 | 在线成员。游标分页 |
| POST | `/app/room/admins` | 要 | 管理员名单 |
| POST | `/app/room/admin/add` | 要 | 添加管理员 |
| POST | `/app/room/admin/remove` | 要 | 取消管理员 |
| POST | `/app/media/images/upload?scene=ROOM_COVER` | 要 | 上传房间封面，拿到 `objectKey` 再创建 |

房间确认、退出、续签、申请解散、修改密码、更换背景图、成员和管理员接口使用 `X-Room-Session-Id` 请求头。新进房和切房不要携带旧会话。成员和管理员操作由会话确定房间，管理员名单无需请求体，增删只传 `userId`。详见[房间会话约定](room-members.md)。

同一次进房重试复用 `X-Request-Id`。RTC 连通后再确认，确认前不计在线。恢复时先请求 `GET /app/room/current`。收到当前房间的 `ROOM_DISSOLVED` 或确认当前已不在房时，退出 RTC 并清理对应会话和名单。

### 创建

`POST /app/room/create`

资料未完成返回 `40310`。已经创建过房间（含已解散）返回 `40903`。默认公开，国家沿用房主资料。新房的麦位数和模式取自运营配置，建房请求无需传入。`POST /app/auth/profile/update` 改国家后同步该用户所有房间。

```json
{
  "roomName": "Night Talk",
  "coverKey": "room-cover/20261214/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.jpg",
  "backgroundKey": "admin/20261215/bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb.jpg",
  "introduction": "late night"
}
```

`roomName`、`coverKey` 必填。房间名 4 到 30 个字符。`backgroundKey`、`introduction` 可空。简介最多 200 个字符。屏蔽词会换成 `**`。

封面先走上传接口 `scene=ROOM_COVER`。机审通过即可展示原图，人工结论优先。待审时仅提交人看新图，其他人看旧图或默认图。拒绝后统一显示默认图。公开封面变化沿用 `ROOM_INFO_CHANGED`，详见[图片审核展示](image-review.md)。背景从图库接口选 `objectKey`。未选时 `backgroundUrl` 为空。

创建成功仅返回房间号，读取 `data.roomNo`，保留前导零。封面、背景等展示字段以查询结果为准。

```json
{"roomNo":"0123456"}
```

### 房间详情

`POST /app/room/detail/{roomNo}` 需要登录，无需进房或携带 `X-Room-Session-Id`。无请求体。将建房返回的 `data.roomNo` 放入路径，保留七位数字和前导零。

```http
POST /app/room/detail/0123456
```

成功时的 `data` 示例

```json
{
  "roomNo": "0123456",
  "ownerUserId": "37261948",
  "roomName": "Night Talk",
  "coverUrl": null,
  "backgroundUrl": "https://cdn.example/admin/night.jpg",
  "introduction": "late night",
  "countryCode": "SA",
  "accessType": "PASSWORD",
  "seatCount": 12,
  "seatMode": "QUEUE",
  "queueMode": "AUTO",
  "dissolveReviewStatus": "PENDING",
  "dissolveExpireTime": "2026-12-27T10:00:00"
}
```

- `dissolveReviewStatus` 仅房主可见，未申请时为空，待审为 `PENDING`，被拒绝为 `REJECTED`。仅待审时有 `dissolveExpireTime`，按 UTC+3 解析。详见[解散申请](room-dissolve.md)。
- `accessType` 为 `OPEN` 或 `PASSWORD`。密码房仅在进房时校验密码，详情不返回密码。
- 封面未过审时使用默认封面。封面或背景地址为空时使用客户端占位图。
- `seatCount` 为麦位数，`seatMode` 为 `FREE` 或 `QUEUE`，`queueMode` 为 `AUTO` 或 `MANUAL`。
- 房间号格式错误返回 `40000`，房间不存在或已解散返回 `40400`。

### 背景图库

`POST /app/room/backgrounds`。无请求体。只返回启用中的图，按排序从小到大。

```json
[
  {
    "name": "Night",
    "objectKey": "admin/20261215/bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb.jpg",
    "imageUrl": "https://cdn.example/admin/20261215/bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb.jpg"
  }
]
```

### 更换房间背景图

已确认在房的房主和管理员可调用 `POST /app/room/background/set`。携带 `X-Room-Session-Id`，将图库的 `objectKey` 作为 `backgroundKey` 提交。

```json
{"backgroundKey":"admin/20261215/bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb.jpg"}
```

成功时 `code=0`、`data=null`，直接用所选图片的 `imageUrl` 更新当前页面。参数和异常处理见[更换房间背景图](room.md#更换房间背景图)。

### 列表

首页和发现页共用 `POST /app/room/list`。需要登录，无需进房或传 `X-Room-Session-Id`。按创建顺序从新到旧返回未解散的房间，保留空房。两页分别维护 `nextCursor`，首次加载和刷新时不带游标。`size` 缺省 20，最大 50。`nextCursor` 为空表示没有下一页。

**国家筛选**仅适用于 `POST /app/room/list`。两个页面首次进入都不选国家。`countryCode` 省略、为 `null` 或空白时查询全部，不从登录账号取默认值。主动选择时传 `GET /app/countries` 的 `data[].alpha2`，按房间所属国家筛选。两位英文字母忽略大小写和首尾空白，格式错误返回 `40000`。

```json
{ "countryCode": "SA", "cursor": null, "size": 20 }
```

翻页时继续传同一 `countryCode` 和上页的 `nextCursor`。切换或清除国家后丢弃旧游标，从首屏重新查询。筛选后仍按创建顺序从新到旧，保留空房。没有匹配房间时显示空列表。

| 卡片字段 | 展示约定 |
|---|---|
| `roomNo`、`roomName` | 7 位字符串房间号和房间名称。点击卡片时用原始 `roomNo` 申请进房，保留前导零。 |
| `coverUrl` | 按查看人返回的封面地址，地址为空时展示本地占位图。 |
| `onlineCount` | 已确认在房的人数。未确认的申请不计入，心跳超时后随成员清理更新。空房为 `0`。 |
| `onlineAvatarUrls` | 按进房顺序取前 9 位成员的公开头像地址。缺图、账号不可展示或心跳已过期时跳过，无图返回 `[]`。客户端同时展示最多 3 张，按有效地址数量决定是否轮播。 |
| `countryCode`、`countryFlagUrl` | 房间所属国家的两位代码和国旗图片公开地址。直接使用 `countryFlagUrl` 展示国旗，无需再请求国家列表。国家停用、未匹配或缺图时地址为 `null`，隐藏国旗，保留国家代码。 |
| `backgroundUrl`、`accessType` | 背景图和准入方式。`OPEN` 为公开，`PASSWORD` 展示锁图标。 |

列表返回请求当时的快照，直接使用卡片字段，不需要逐房调用成员名单接口。收到 `50304` 时保留已加载内容，稍后重试。

三个房间列表共用卡片字段。`onlineAvatarUrls` 最多返回 9 张，前端同时展示最多 3 张，超过 3 张时在本地循环轮播。无需为每次切换重新请求列表。人数使用 `onlineCount`。详见[房间列表展示约定](room.md#列表)。

```json
{ "cursor": null, "size": 20 }
```

```json
{
  "items": [
    {
      "roomNo": "4829173",
      "roomName": "Night Talk",
      "coverUrl": "https://cdn.example/room-cover/20261214/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.jpg",
      "backgroundUrl": "https://cdn.example/admin/20261215/bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb.jpg",
      "countryCode": "SA",
      "countryFlagUrl": "https://cdn.example/admin/20261217/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.png",
      "accessType": "OPEN",
      "onlineCount": 12,
      "onlineAvatarUrls": [
        "https://cdn.example/avatar/20261214/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.jpg",
        "https://cdn.example/avatar/20261215/bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb.jpg",
        "https://cdn.example/admin/20261215/cccccccccccccccccccccccccccccccc.jpg",
        "https://cdn.example/avatar/20261216/dddddddddddddddddddddddddddddddd.jpg"
      ]
    }
  ],
  "nextCursor": null
}
```

### 随机在线房间

[`POST /app/room/online`](room.md#随机在线房间) 复用上述卡片。仅展示至少有一名已确认且心跳有效成员的未解散房间。`onlineCount` 至少为 1，头像数组可为空。首屏和刷新重新随机，加载更多时传本接口的 `nextCursor`。只根据 `nextCursor` 是否为空判断结束。

### 解散

`POST /app/room/dissolve` 只提交申请，成功后保留 RTC、浮窗和房间会话。房主通过房间详情查看申请状态。仅在审核通过、满 48 小时仍未处理或运营直接解散后，成员才收到 `ROOM_DISSOLVED` 并清理对应房间。请求头、字段和错误码见[房间解散申请对接](room-dissolve.md)。

### 关注房间

`POST /app/room/follow`。已关注仍成功。允许关注自己的房间。成功后 `data` 为 `null`。资料未完成返回 `40310`。已封禁返回 `40301`。房间不存在或已解散返回 `40400`。

```json
{ "roomNo": "4829173" }
```

`POST /app/room/unfollow`。没关注过也成功。房间不存在或已解散仍成功。成功后 `data` 为 `null`。

```json
{ "roomNo": "4829173" }
```

### 我关注的房间

`POST /app/room/following`。请求体只有 `cursor` 和 `size`。首页不传 `cursor`。`size` 缺省 20，最大 50。只含未解散的房间。按关注时间倒序。卡片字段和头像轮播规则与房间列表相同。

```json
{ "cursor": null, "size": 20 }
```

### 房间关注人

`POST /app/room/followers`。请求体含 `roomNo`、`cursor`、`size`。`roomNo` 必填。首页不传 `cursor`。`size` 缺省 20，最大 50。登录即可查。房间不存在或已解散返回 `40400`。只含未注销账号，按关注时间倒序。不返回 `online`、`relationStatus`。

```json
{ "roomNo": "4829173", "cursor": null, "size": 20 }
```

```json
{
  "items": [
    {
      "userId": "37261948",
      "nickname": "Nora",
      "avatarUrl": "https://cdn.example/avatar/a.jpg",
      "followedAt": "2026-12-14T12:00:00"
    }
  ],
  "nextCursor": null
}
```

### 错误码

| code | HTTP | 何时 |
|---|---|---|
| 40000 | 400 | 参数不正确。分页游标不正确也是这个码 |
| 40301 | 403 | 自己已封禁，不能新关注房间 |
| 40310 | 403 | 自己资料未完成，去完善资料 |
| 40400 | 404 | 房间不存在或已解散。取关时房间不存在仍成功 |
| 40900 | 409 | 已有待审解散申请，刷新房间详情 |
| 40903 | 409 | 已经创建过房间（含已解散），不能再创建 |
| 50304 | 503 | 房间服务暂不可用。列表保留现有数据和游标，稍后重试 |
