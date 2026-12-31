# App 房间管理对接改动

涉及拉黑的权限、响应字段和退房事件见[个人拉黑与房间黑名单](blacklist.md)。

## 创建和详情

- `POST /app/room/create` 增加可选字符串 `announcement`，最多 300 个字符。成功仍只取 `data.roomNo`。
- `POST /app/room/detail/{roomNo}` 无请求体。详情增加可空的 `announcement`、`coverKey`、`backgroundKey`。展示继续使用 `coverUrl`、`backgroundUrl`。待审封面键及 `coverReviewStatus` 仅实际提交人可见，拒绝后不返回封面键。详见[图片审核展示](image-review.md)。

## 房内管理

以下接口均为 POST，带登录凭证、设备头和 `X-Room-Session-Id`。仅限本房已确认在房的房主和管理员。每个 JSON 请求体都要传当前房间的七位字符串 `roomNo`。写入成功 `code=0`，`data=null`。

### 全量修改资料

`POST /app/room/info/update`

```json
{
  "roomNo":"0123456",
  "roomName":"Night Talk",
  "coverKey":"room-cover/20261214/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.jpg",
  "introduction":"晚间聊天",
  "announcement":"欢迎加入"
}
```

每次提交 `roomNo` 和名称，名称须为 4 至 30 个字符。首次设置封面或换图先上传 `scene=ROOM_COVER`，将返回的 `objectKey` 传给 `coverKey`。不换图时省略 `coverKey` 或传 `null` 保留当前提交，不传空串。简介最多 200 个字符，公告最多 300 个字符。**简介或公告传空白、null 或缺省都会清空原值**。背景继续使用独立接口。

多人编辑时，以最后一次成功保存的完整资料为准。编辑期间若收到基础资料变更通知，可提示用户核对最新内容，保留未提交的草稿。

### 独立修改麦位设置

| 路径 | 请求体示例 | 可选值 |
| --- | --- | --- |
| `/app/room/seat/count/update` | `{"roomNo":"0123456","seatCount":12}` | 数字 2、6、12、24 |
| `/app/room/seat/mode/update` | `{"roomNo":"0123456","seatMode":"QUEUE"}` | FREE 自由上麦、QUEUE 排麦 |
| `/app/room/queue/mode/update` | `{"roomNo":"0123456","queueMode":"AUTO"}` | AUTO 自动、MANUAL 手动 |

每次仅修改一项，自由上麦时也可以设置排麦方式。`seatCount` 必须使用 JSON 整数，如 `12`。字符串 `"12"` 或小数 `12.0` 返回 `40000`。

### 踢出房间

`POST /app/room/kick`，请求体 `{"roomNo":"0123456","userId":"37261949"}`。房主可以踢出其他在线成员，管理员仅可踢出普通成员和游客。踢出保留管理员身份，按当日被踢次数暂时禁止进入本房。冷却时间、错误码 `40323` 和 `ROOM_KICKED` 通知见[踢出房间](room-members.md#踢出房间)。

### 房间黑名单

| 路径 | 请求体示例 |
| --- | --- |
| `/app/room/blacklist/add` | `{"roomNo":"0123456","userId":"37261949"}` |
| `/app/room/blacklist/remove` | `{"roomNo":"0123456","userId":"37261949"}` |
| `/app/room/blacklist/list` | `{"roomNo":"0123456","size":20}` |

房主和管理员可以拉黑已确认在房的普通成员或游客。不能拉黑自己或房主。只有房主能拉黑管理员，同时撤销其管理权限。拉黑后立即移出本房，保留关注关系。房主和管理员都可以解除拉黑，解除后需重新申请进房，不恢复管理员身份。

列表按拉黑顺序倒序。首页不传 `cursor`，后续传上一页 `nextCursor`，为空时结束。每页默认 20 条，最多 50 条。用户已注销或资料缺失时仍返回用户号，昵称和头像可为空。成功响应的 `data` 示例如下。

```json
{"items":[{"userId":"37261949","nickname":"Luna","avatarUrl":null}],"nextCursor":null}
```

- `40315` 表示已被本房拉黑，停止重试进房、续签或输入密码。如果对应当前会话，立即退出 RTC 并清理本房状态。已失效的会话也可能返回 `40311` 或 `40312`，应清理原会话。
- `40316` 表示该操作仅限正式账号，`40314` 表示无操作权限，`40306` 表示目标不在房或不可用，`40313` 表示房间与会话不匹配。

## 房间变更推送

### 更新房间展示

```json
{"eventType":"ROOM_INFO_CHANGED","roomNo":"0123456","version":16,"data":{"changedFields":["roomName","announcement"],"roomName":"Night Talk","announcement":null}}
```

所有已确认在房的用户（含操作人）接收变更。按当前 `roomNo` 过滤，与成员事件共用顶层数字 `version`，忽略旧版本和重复版本。版本连续时，按 `data.changedFields` 读取 `data` 下的同名字段，直接更新页面，无需逐次查详情。上例修改了名称并清空公告，简介保持不变。

- 显式 `null` 表示清空，图片为空使用占位图。未列出的字段保持原值。忽略不认识的字段。列出的已知字段缺少对应值时，重新请求详情。
- 基础资料可能包含 `roomName`、`introduction`、`announcement`、`coverUrl`。
- 封面只推送当前可展示的 `coverUrl`，审核改变展示结果时也会通知。提交人收到封面变化时重新读取详情，使用本人可见的地址和状态。
- 其他字段有 `backgroundKey`、`backgroundUrl`、`countryCode`、`seatCount`、`seatMode`、`queueMode`、`accessType`。设置或取消密码会更新 `accessType`，仅改密码不推送。

### 恢复房间状态

```json
{"eventType":"ROOM_SYNC_REQUIRED","roomNo":"0123456"}
```

WS 服务恢复订阅后可能发送此帧，没有 `version`。收到本房此帧、普通事件版本跳跃或长连接重连时，先请求 `GET /app/room/current`。返回为空、已切房或原房返回 `40315` 时，只清理原会话。仍在本房时，使用最新会话刷新 `POST /app/room/detail/{roomNo}` 和 `POST /app/room/members` 首页，管理员页已打开时同步刷新 `POST /app/room/admins`。丢弃旧会话的迟到响应。

### 被拉黑退房

```json
{"eventType":"ROOM_BLACKLISTED","roomNo":"0123456","data":{"sessionId":"sid"}}
```

此帧单独发给被拉黑者，没有 `version`。仅当 `roomNo` 和 `data.sessionId` 都匹配时，退出 RTC、关闭房间和浮窗，清理本次房间会话及名单，保留登录和 WS 连接。其他成员收到 `ROOM_MEMBER_LEFT`。被拉黑者原为管理员时，还会广播 `ROOM_ADMIN_REMOVED`。
