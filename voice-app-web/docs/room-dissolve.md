# 房间解散申请 · App 与运营后台对接

**房主提交成功后继续留在房间。** 申请不可撤回。运营审核通过或提交满 48 小时仍未处理时，房间正式解散。运营拒绝后房间继续使用，房主可以重新申请。运营也可从房间列表直接解散。房主注销账号时，系统立即解散房间，无需等待 48 小时。

房间号一律传 7 位字符串，保留前导零。时间均为 UTC+3，返回的时间字符串不含时区后缀。各端沿用原有登录和请求头约定。下文的路径包含服务前缀。

## App

### 房主申请解散

仅向已确认进房的正式账号房主展示入口。确认前说明申请不可撤回、审核期限和超时后果。

```http
POST /app/room/dissolve
X-Room-Session-Id: {当前房间会话编号}
Content-Type: application/json

{"roomNo":"4829173"}
```

成功时 `code=0`、`data=null`。提示申请已提交，保留 RTC、浮窗、成员列表和房间会话。重新查询详情更新按钮状态。提交期间禁用按钮，网络超时后先刷新详情确认是否提交成功。

| 业务码 | 客户端处理 |
| --- | --- |
| `40900` | 已有待审申请，刷新详情 |
| `40311` / `40312` | 未进房或会话失效，恢复当前房间 |
| `40313` / `40314` | 房间不匹配或无操作权限，按当前房间及角色刷新操作入口 |
| `40400` | 房间不存在或已解散，清理该房间页面 |

### 通过房间详情显示状态

打开设置和申请成功后调用 `POST /app/room/detail/{roomNo}`，无请求体。仅房主可看到最近一次申请，后台备注和审核人不对 App 展示。以下为待审时 `data` 中新增的字段。

```json
{
  "dissolveReviewStatus": "PENDING",
  "dissolveExpireTime": "2026-12-27T10:00:00"
}
```

| `dissolveReviewStatus` | `dissolveExpireTime` | 页面处理 |
| --- | --- | --- |
| 空或缺省 | 空 | 房主尚未申请，可提交。其他用户不显示入口 |
| `PENDING` | 自动解散的截止时间 | 显示审核中和到期时间，禁用重复申请，无撤回按钮 |
| `REJECTED` | 空 | 显示申请已拒绝，允许重新申请 |

待审期间进房和房间内操作照常。拒绝后不推送解散事件，再次打开设置时刷新详情。倒计时结束可刷新详情，客户端不根据本地时间强制退房。正式解散后查询详情返回 `40400`。

### 全体成员退出时机

房主和其他成员收到当前房间的以下 WebSocket 事件时，退出 RTC、关闭浮窗、清理该房会话与成员名单。保留账号登录和 WebSocket 连接。忽略其他房间及重复的事件。

```json
{
  "eventType": "ROOM_DISSOLVED",
  "roomNo": "4829173",
  "version": 16,
  "data": {"userId":"","onlineCount":0}
}
```

断线重连沿用 `GET /app/room/current` 恢复流程，确认已离开原房间时清理旧状态。不能因迟到的旧事件关闭新房间。

## 运营后台

新菜单为「房间管理 / 解散申请」，路由 `/room/dissolve`，组件 `room/dissolve/index`。查询、审核、直接解散分别鉴权。

### 申请列表

`POST /admin/room/dissolve/list`，权限 `room:dissolve:list`。请求体可传 `{}`。建议页面默认选择待审核，按到期时间从早到晚处理。

```json
{"page":1,"size":20,"roomNo":"4829173","reviewStatus":"PENDING"}
```

`roomNo`、`reviewStatus` 选填，空表示不限。页码默认 1，每页默认 20 条。返回的 `data` 示例如下。

```json
{
  "page": 1,
  "size": 20,
  "total": 1,
  "items": [
    {
      "id": "31",
      "roomNo": "4829173",
      "roomName": "Night Talk",
      "applicantUserId": "37261948",
      "reviewStatus": "PENDING",
      "reviewStatusName": "待审核",
      "created": "2026-12-25T10:00:00",
      "expireTime": "2026-12-27T10:00:00",
      "reviewerId": null,
      "reviewRemark": null,
      "reviewedAt": null
    }
  ]
}
```

| 状态 | 含义 | 房间变化 |
| --- | --- | --- |
| `PENDING` | 待审核 | 正常使用 |
| `APPROVED` | 审核通过 | 已解散 |
| `REJECTED` | 审核拒绝 | 本次未解散 |
| `AUTO_APPROVED` | 到期自动通过，审核人为空 | 已解散 |
| `ADMIN_DISSOLVED` | 后台直接解散时结束了待审申请 | 已解散 |
| `OWNER_CANCELLED` | 房主注销，系统结束待审申请，无审核人 | 已解散 |

`reviewRemark` 统一展示人工审核备注、自动通过说明、房主注销说明或后台直接解散说明。申请编号 `id` 按字符串原样保存、回传。房主重提后会产生新编号。

### 通过或拒绝

`POST /admin/room/dissolve/review`，权限 `room:dissolve:review`。仅对未到期的 `PENDING` 记录展示操作。通过和拒绝共用此接口。

```json
{"id":"31","reviewStatus":"APPROVED","reviewRemark":"已核实"}
```

`id` 和 `reviewStatus` 必填。通过传 `APPROVED`，拒绝传 `REJECTED`。可选的 `reviewRemark` 最多 500 字符。审核人从后台登录账号获取。

成功时 `code=0`、`data=null`，刷新申请列表，通过后同步刷新房间列表。已处理或已到期返回 `40900`，刷新列表。找不到申请返回 `40400`。到期后即使列表仍显示待审核，也不能延后拒绝。

### 直接解散与代建

- `POST /admin/room/{roomNo}/dissolve` 沿用 `room:dissolve` 权限，无请求体。可直接解散正常房间，有待审申请时同步结束。没有待审申请时不新增申请记录。
- App 账号有过建房记录后再次创建返回 `40903`。运营可用现有 `POST /admin/room/create` 为已解散且没有其他正常房间的用户代建，权限为 `room:create`。待审核中的房间仍算正常房间。
