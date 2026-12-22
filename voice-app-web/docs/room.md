# 语音房

登录头和凭证见 [token-auth.md](token-auth.md)。列表游标约定见 [cursor-page.md](cursor-page.md)。

APP 测试：`https://api-test.aerynlabs.com/app`  
APP 本机：`http://127.0.0.1:8080/app`

下文路径已含 `/app`。成功时 `code` 为 `0`，响应带 `requestId`。时间 UTC+3。下列接口都要登录。请求带 `Authorization: Bearer {accessToken}`，以及 `token-auth.md` 里的设备头。

`roomNo` 统一按 7 位字符串传递，保留前导零。房主和管理员可[设置、修改或取消密码](room-members.md#房间密码)。背景只从图库选，不能自己上传。进房、成员和管理员见 [room-members.md](room-members.md)。

## 接口

建房、关注房间和取消关注仅限正式账号。游客可浏览、进房和收听，操作受限时按[游客权限对接](guest-permissions.md)引导。

| 方法 | 路径 | 登录 | 作用 |
|---|---|---|---|
| POST | `/app/room/create` | 要 | 创建房间。一人一间，解散后也不能再创建 |
| POST | `/app/room/detail/{roomNo}` | 要 | 按房间号查询公开资料，无需进房 |
| POST | `/app/room/list` | 要 | 首页和发现页共用的房间列表，可按国家筛选 |
| POST | `/app/room/online` | 要 | 随机展示至少一人在线的房间 |
| POST | `/app/room/backgrounds` | 要 | 启用中的背景图 |
| POST | `/app/room/background/set` | 要 | 房主、管理员更换当前房间背景图 |
| POST | `/app/room/dissolve` | 要 | 仅已确认在本房的房主可解散 |
| POST | `/app/room/follow` | 要 | 关注房间。已关注仍成功 |
| POST | `/app/room/unfollow` | 要 | 取消关注。没关注过也成功 |
| POST | `/app/room/following` | 要 | 我关注的未解散房间 |
| POST | `/app/room/followers` | 要 | 某间未解散房间的关注人 |
| POST | `/app/media/images/upload?scene=ROOM_COVER` | 要 | 上传房间封面，拿到 `objectKey` 再创建 |

本页的更换背景图和解散房间需要 `X-Room-Session-Id`。创建、列表、查询图库、关注和取关等接口按登录身份处理，房间关注人名单与在线成员名单用途不同。

## 创建

`POST /app/room/create`

资料未完成返回 `40310`。已经创建过房间（含已解散）返回 `40903`。默认公开，国家沿用房主资料。新房的麦位数和模式取自运营配置，建房请求无需传入。`POST /app/auth/profile/update` 改国家后同步该用户所有房间。

```json
{
  "roomName": "Night Talk",
  "coverKey": "room-cover/20261214/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.jpg",
  "backgroundKey": "admin/20261215/bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb.jpg",
  "introduction": "late night",
  "announcement": "Welcome"
}
```

`roomName`、`coverKey` 必填。房间名 4 到 30 个字符。`backgroundKey`、`introduction`、`announcement` 可空。简介最多 200 个字符，公告最多 300 个字符。屏蔽词会换成 `**`。

封面先走上传接口 `scene=ROOM_COVER`。机审通过即可展示原图，人工结论优先。未通过时 `coverUrl` 返回后台默认封面，未配置时为空，客户端使用本地占位图。审核导致当前封面展示变化时，房内会收到 `ROOM_INFO_CHANGED`。背景从图库接口选 `objectKey`。未选时 `backgroundUrl` 为空。

创建成功仅返回房间号，读取 `data.roomNo`，保留前导零。封面、背景等展示字段以查询结果为准。

```json
{"roomNo":"0123456"}
```

## 房间详情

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
  "announcement": "Welcome",
  "coverKey": "room-cover/20261214/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.jpg",
  "backgroundKey": "admin/night.jpg",
  "coverUrl": null,
  "backgroundUrl": "https://cdn.example/admin/night.jpg",
  "introduction": "late night",
  "countryCode": "SA",
  "accessType": "PASSWORD",
  "seatCount": 12,
  "seatMode": "QUEUE",
  "queueMode": "AUTO"
}
```

- `accessType` 为 `OPEN` 或 `PASSWORD`。密码房仅在进房时校验密码，详情不返回密码。
- 房主和管理员可获取编辑用的原始 `coverKey`，其他人仅在审核通过时获取。未选背景时 `backgroundKey` 为空。详见[房间管理](room-management.md)。
- 封面未过审时使用默认封面。封面或背景地址为空时使用客户端占位图。
- `seatCount` 为麦位数，`seatMode` 为 `FREE` 或 `QUEUE`，`queueMode` 为 `AUTO` 或 `MANUAL`。
- 房间号格式错误返回 `40000`，房间不存在或已解散返回 `40400`。

## 背景图库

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

## 更换房间背景图

`POST /app/room/background/set`

仅已确认在房的房主（`OWNER`）和管理员（`ADMIN`）显示换图入口。除登录头外，携带 `X-Room-Session-Id: {sessionId}` 和 `Content-Type: application/json`。

```json
{
  "backgroundKey": "admin/20261215/bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb.jpg"
}
```

- `backgroundKey` 必填，最多 128 个字符。使用[背景图库](#背景图库)返回的 `objectKey`，不要传 `imageUrl`。
- 房间由当前会话确定。可附带 7 位字符串 `roomNo` 核对房间，保留前导零。
- 成功时 `code=0`、`data=null`，可直接用所选图片的 `imageUrl` 更新当前页面。重复选择同一张图仍成功。刷新房间列表时以 `backgroundUrl` 为准。

| 业务码 | 客户端处理 |
|---|---|
| `40000` | 检查会话头和背景键。图片已停用或不存在时，刷新图库后重新选择。 |
| `40311`、`40312`、`40313` | 尚未确认进房、会话失效或房间不匹配。确认当前房间和会话后再操作。 |
| `40314` | 无管理权限，隐藏换图入口。 |
| `40400` | 房间不存在或已解散，退出房间页面。 |

## 列表

首页和发现页共用 `POST /app/room/list`。需要登录，无需进房或传 `X-Room-Session-Id`。按创建顺序从新到旧返回未解散的房间，保留空房。两页分别维护 `nextCursor`，首次加载和刷新时不带游标。`size` 缺省 20，最大 50。`nextCursor` 为空表示没有下一页。

**国家筛选**仅适用于 `POST /app/room/list`。两个页面首次进入都不选国家。`countryCode` 省略、为 `null` 或空白时查询全部，不从登录账号取默认值。主动选择时传 `GET /app/countries` 的 `data[].alpha2`，按房间所属国家筛选。两位英文字母忽略大小写和首尾空白，格式错误返回 `40000`。

```json
{ "countryCode": "SA", "cursor": null, "size": 20 }
```

翻页时继续传同一 `countryCode` 和上页的 `nextCursor`。切换或清除国家后丢弃旧游标，从首屏重新查询。筛选后仍按创建顺序从新到旧，保留空房。没有匹配房间时显示空列表。

| 卡片字段 | 展示约定 |
|---|---|
| `roomNo`、`roomName` | 7 位字符串房间号和房间名称。点击卡片时用原始 `roomNo` 申请进房，保留前导零。 |
| `coverUrl` | 公开封面地址。待审或拒绝时使用运营默认图，地址为空时展示本地占位图。 |
| `onlineCount` | 已确认在房的人数。未确认的申请不计入，心跳超时后随成员清理更新。空房为 `0`。 |
| `onlineAvatarUrls` | 按进房顺序取前 9 位成员的公开头像地址。缺图、账号不可展示或心跳已过期时跳过，无图返回 `[]`。客户端同时展示最多 3 张，按有效地址数量决定是否轮播。 |
| `countryCode`、`countryFlagUrl` | 房间所属国家的两位代码和国旗图片公开地址。直接使用 `countryFlagUrl` 展示国旗，无需再请求国家列表。国家停用、未匹配或缺图时地址为 `null`，隐藏国旗，保留国家代码。 |
| `backgroundUrl`、`accessType` | 背景图和准入方式。`OPEN` 为公开，`PASSWORD` 展示锁图标。 |

列表返回请求当时的快照，直接使用卡片字段，不需要逐房调用成员名单接口。收到 `50304` 时保留已加载内容，稍后重试。

**头像轮播**适用于首页、发现页、在线房间和关注列表。轮播无需额外传参。`onlineCount` 始终展示接口返回的在房总人数。

| `onlineAvatarUrls` 长度 | 客户端展示 |
|---|---|
| 0 | 隐藏头像区域。 |
| 1～3 | 按实际数量静态展示，不重复填充。 |
| 4～9 | 保持 3 个可见位置，建议每 3 秒向左移动 1 位，循环播放。 |

例如返回 `[A, B, C, D]` 时，依次显示 `ABC → BCD → CDA → DAB → ABC`。只在本地移动展示位置，不随轮播请求接口。卡片离屏或 App 进入后台时暂停。列表刷新后按 `roomNo` 更新对应卡片，头像变化或卡片复用到其他房间时从第一张开始。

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

## 随机在线房间

`POST /app/room/online` 需要登录，无需进房或传 `X-Room-Session-Id`。请求体可传 `{}`，`size` 缺省 20，最大 50。

```json
{ "size": 20, "cursor": null }
```

只返回未解散且至少有一名成员已确认进房、心跳有效的房间。房主或游客单独在房也会展示。申请未确认、已退出和心跳过期的成员不计入人数。

- `data.items` 复用[房间卡片](#列表)。`onlineCount` 至少为 1，`onlineAvatarUrls` 可以为空。无人在线时返回空数组及 `nextCursor: null`。
- 首次加载和下拉刷新不传 `cursor`，重新随机并替换旧列表。按房间抽取，人数多的房间不会获得额外位置。不同轮次可能再次看到同一房间。
- 加载更多时只传回本接口的 `nextCursor`，同一轮按房间号去重。在线状态会变化，新上线的房间可能在下次刷新时才出现。即使本页不足 `size` 条，也以 `nextCursor` 为空作为结束标志。

## 解散

`POST /app/room/dissolve`。房主须已确认进入本房，并携带 `X-Room-Session-Id`。请求体的 `roomNo` 必须与会话一致。未进房、会话失效、房间不匹配或权限不足分别返回 `40311`、`40312`、`40313`、`40314`。成功后 `data` 为 `null`。之后再创建返回 `40903`，除非后台代建。

仅向已确认在本房的正式账号房主展示解散入口。请求成功后立即退出该房 RTC、关闭浮窗并清理本房名单。其他成员收到 `ROOM_DISSOLVED` 也执行相同清理，重复清理应安全。延迟到达的响应或事件不能关闭之后进入的其他房间。

```json
{ "roomNo": "4829173" }
```

## 关注

`POST /app/room/follow`。已关注仍成功。允许关注自己的房间。成功后 `data` 为 `null`。资料未完成返回 `40310`。已封禁返回 `40301`。房间不存在或已解散返回 `40400`。

```json
{ "roomNo": "4829173" }
```

`POST /app/room/unfollow`。没关注过也成功。房间不存在或已解散仍成功。成功后 `data` 为 `null`。

```json
{ "roomNo": "4829173" }
```

## 我关注的房间

`POST /app/room/following`。请求体只有 `cursor` 和 `size`。首页不传 `cursor`。`size` 缺省 20，最大 50。只含未解散的房间。按关注时间倒序。卡片字段和头像轮播规则与房间列表相同。

```json
{ "cursor": null, "size": 20 }
```

```json
{
  "items": [
    {
      "roomNo": "4829173",
      "roomName": "Night Talk",
      "coverUrl": null,
      "backgroundUrl": "https://cdn.example/admin/20261215/bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb.jpg",
      "countryCode": "SA",
      "countryFlagUrl": "https://cdn.example/admin/20261217/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.png",
      "accessType": "OPEN",
      "onlineCount": 0,
      "onlineAvatarUrls": []
    }
  ],
  "nextCursor": null
}
```

## 房间关注人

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

## 错误码

| code | HTTP | 何时 |
|---|---|---|
| 40000 | 400 | 参数不正确。分页游标不正确也是这个码 |
| 40301 | 403 | 自己已封禁，不能新关注房间 |
| 40310 | 403 | 自己资料未完成，去完善资料 |
| 40316 | 403 | 游客执行仅限正式账号的操作，引导使用正式账号 |
| 40400 | 404 | 房间不存在或已解散。取关时房间不存在仍成功 |
| 40903 | 409 | 已经创建过房间（含已解散），不能再创建 |
| 50304 | 503 | 房间服务暂不可用。列表保留现有数据和游标，稍后重试 |
