# 我的房间 · App 前端对接

打开「我的房间」时调用 **`POST /app/room/mine`**，获取登录用户作为房主的房间详情和建房资格。用户即使正在别人的房间，查询结果也只与本人名下的房间有关。查询不会进房、切房或退出当前房间。

## 1. 请求

路径已包含 `/app`。**无请求体，无查询参数**，无需传 `userId`、`roomNo` 或 `X-Room-Session-Id`。正式账号和游客均须登录。

```http
POST /app/room/mine HTTP/1.1
Authorization: Bearer {accessToken}
X-Device-Id: {deviceId}
X-App-Version: 1.0.0
X-Platform: IOS
Accept-Language: en
```

以上为必填请求头示例。`X-Platform` 按实际设备填 `IOS` 或 `ANDROID`。

## 2. 页面判断

请求成功时 `code = 0`。先判断 `data.room` 是否有值，再用布尔值 `data.canCreate` 决定是否展示创建入口。

| 场景 | `data.room` | `data.canCreate` | 前端处理 |
|---|---|---|---|
| 名下有有效房间，含运营代建 | 房间详情对象 | `false` | 展示房间。点击进入时用 `data.room.roomNo` 调用现有 `POST /app/room/join` |
| 从未建房，且账号满足建房条件 | `null` | `true` | 展示「创建房间」入口，提交时调用现有 `POST /app/room/create` |
| 原房间已解散，名下无有效房间 | `null` | `false` | 隐藏创建入口，不可再次自建 |

**`room = null` 且 `canCreate = false` 也可能是账号条件不满足。** 游客、资料未完成或缺少国家的账号也会得到这一组合。此时按当前账号状态引导转正或完善资料，避免直接提示「房间已解散」。

申请解散待审或被拒绝时，房间仍有效。正式解散后，若运营又为该用户代建了房间，接口返回新的有效房间。

## 3. 成功响应示例

### 有有效房间

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "canCreate": false,
    "room": {
      "roomNo": "0123456",
      "ownerUserId": "37261948",
      "roomName": "Night Talk",
      "coverUrl": "https://cdn.example.com/room/cover.jpg",
      "coverKey": "room/cover.jpg",
      "backgroundKey": "admin/night.jpg",
      "announcement": "Welcome",
      "backgroundUrl": "https://cdn.example.com/admin/night.jpg",
      "introduction": "Late night chat",
      "countryCode": "SA",
      "accessType": "PASSWORD",
      "seatCount": 12,
      "seatMode": "QUEUE",
      "queueMode": "AUTO",
      "dissolveReviewStatus": "PENDING",
      "dissolveExpireTime": "2026-12-27T10:00:00",
      "coverReviewStatus": "PASSED"
    }
  },
  "requestId": "req-1"
}
```

### 从未建房，可以创建

```json
{
  "code": 0,
  "message": "ok",
  "data": { "canCreate": true, "room": null },
  "requestId": "req-2"
}
```

### 房间已解散，不可再次创建

```json
{
  "code": 0,
  "message": "ok",
  "data": { "canCreate": false, "room": null },
  "requestId": "req-3"
}
```

## 4. 房间详情字段

`data.room` 可复用现有房间详情模型，无需再请求详情接口。

| 字段 | 类型 | 说明 |
|---|---|---|
| `roomNo` | string | 7 位房间号，保留前导零 |
| `ownerUserId` | string | 房主的 8 位用户号 |
| `roomName` | string | 房间名称 |
| `coverUrl`、`backgroundUrl` | string 或 null | 可展示的封面、背景地址，空时使用客户端默认图 |
| `coverKey`、`backgroundKey` | string 或 null | 可见的图片对象键，编辑时按原值回传 |
| `announcement`、`introduction` | string 或 null | 房间公告、简介 |
| `countryCode` | string | 国家二位代码 |
| `accessType` | string | `OPEN` 公开，`PASSWORD` 密码房。接口不返回密码 |
| `seatCount` | integer | 麦位数 |
| `seatMode` | string | `FREE` 自由上麦，`QUEUE` 排麦 |
| `queueMode` | string | `AUTO` 自动批准，`MANUAL` 手动批准 |
| `dissolveReviewStatus` | string 或 null | `PENDING` 待审，`REJECTED` 已拒绝，未申请时为空 |
| `dissolveExpireTime` | string 或 null | 仅待审时有值，表示自动解散时间，按 UTC+3 解析 |
| `coverReviewStatus` | string，可缺省 | 仅封面提交人可见。`PENDING` 待审，`PASSED` 已通过，`REJECTED` 已拒绝 |

## 5. 异常与刷新

- 请求失败或 `code` 非零时，不据此展示创建入口或提示已解散。缺少设备头或格式错误时返回 `40000`。登录异常沿用 App 统一处理，`40103` 刷新凭证后最多重试一次。
- 建房成功、收到正式解散通知或账号转正后，重新查询本接口刷新页面。
- 查询结果不预留建房资格。若后续创建接口返回 `40903`，说明已有建房记录，重新查询本接口，不要重复提交创建。
