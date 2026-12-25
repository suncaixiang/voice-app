# 图片审核展示对接（App 和运营后台）

**页面直接展示本次业务查询返回的地址。** 同一张图片在不同账号下可能返回不同地址。切换账号、退出登录时清除本人预览，勿将待审地址写入跨账号共用的用户或房间缓存。地址为空时显示本地占位图。

## 1. 展示规则

| 生效状态 | 头像、个人背景、房间封面的提交人 | 其他用户 |
| --- | --- | --- |
| `PENDING` | 最新原图 | 上一张仍通过的图片，没有则显示默认图 |
| `PASSED` | 最新原图 | 最新原图 |
| `REJECTED` | 默认图 | 默认图 |

机审通过或拒绝立即生效，机审尚未返回或不可用时为 `PENDING`。人工改判后以人工结论为准。审核状态缺省表示无需展示审核标签。头像默认图按当前性别选择，个人背景和房间封面各用对应的默认图。

例如已公开 A，连续提交 B、C。C 待审期间提交人看 C，其他人仍看 A。B 的结果不替换 C。如果 A 此时被撤回，其他人看默认图。C 被拒绝后所有人看默认图。

## 2. 个人头像、背景图

`POST /app/auth/login` 读取 `data.account`。`GET /app/auth/account` 和 `GET /app/user/account/{userId}` 读取 `data`。查看自己时增加以下可选字段，查看他人时不返回。

| 字段 | 用法 |
| --- | --- |
| `avatarKey`、`backgroundKey` | 本人可编辑的对象键，默认图和拒绝图没有键 |
| `avatarReviewStatus`、`backgroundReviewStatus` | 分别表示头像和背景当前生效的状态，彼此独立 |

例如本人头像被拒绝、个人背景仍在审核。以下仅展示相关字段。

```json
{
  "avatarUrl": "https://cdn.example/admin/default-avatar.png",
  "avatarReviewStatus": "REJECTED",
  "backgroundUrl": "https://cdn.example/background/new.jpg",
  "backgroundKey": "background/new.jpg",
  "backgroundReviewStatus": "PENDING"
}
```

- 头像和背景分别使用 `avatarUrl`、`backgroundUrl`。聊天资料、动态、评论、关注、粉丝、好友、在线名单和房间成员等继续使用原有头像地址字段。
- `POST /app/auth/profile`、`POST /app/auth/profile/update` 中，换图传上传返回的 `objectKey`，不改图时省略该键或传 `null`。空字符串表示主动清图并取消相关申请。
- 保存成功后重新获取本人资料。头像和个人背景没有新增审核推送。重新进入页面时以查询结果为准。

## 3. 动态

`GET /app/moments/profile/{userId}` 和 `GET /app/moments/{id}` 按**整条动态的 `status`** 决定展示。保留 `images` 数量和顺序，直接渲染 `images[].url`，不要依据单张状态自行替换地址。

| 整帖状态 | 展示与刷新 |
| --- | --- |
| `PENDING` | 仅作者在本人主页和详情可见全部原图，显示上传中。即使某张已拒绝，也等整帖结束再替换。其他用户看不到整帖 |
| `COMPLETED` | 通过位为原图，拒绝位为默认图。有正文且所有图片均被拒绝时仍展示正文和默认图 |
| `FAILED` | 纯图片全部拒绝，移除整帖。本人主页也不返回，详情返回 `40400` |

广场、关注和好友列表只返回已完成动态。发布成功刷新本人主页。沿用 `moment_publish_result` 事件，收到 `COMPLETED` 刷新动态，收到 `FAILED` 移除。离线重连后刷新当前列表。

## 4. 房间封面

- `POST /app/room/detail/{roomNo}` 增加可选 `coverReviewStatus`，仅本次封面的 App 提交人可见。管理员换图时，该管理员是提交人，房主及其他管理员只看到公开图。
- 管理员甲提交 B 后，管理员乙又提交 C。C 待审期间仅乙可预览 C，甲再次查询时看到上一张已通过的封面或默认图。按房间分别刷新预览，同一管理员在其他房间的待审封面不受影响。
- `coverUrl` 是展示地址。`coverKey` 在通过后返回当前对象键，待审时只给提交人，拒绝或没有封面时为空。不要从 URL 反推对象键。
- `POST /app/room/list`、`POST /app/room/online`、`POST /app/room/following` 的 `coverUrl` 使用同一展示规则。房间背景图库不变。
- `POST /app/room/create` 仍须传 `coverKey`。`POST /app/room/info/update` 只改文字时省略 `coverKey` 或传 `null` 保留当前封面，首次设置必须提供，空字符串无效。`roomName` 仍必填，`introduction`、`announcement` 缺省、传空或 `null` 会清空原值。换图传新上传的 `objectKey`。

仅修改文字的示例，保留封面并清空公告。

```json
{
  "roomNo": "0123456",
  "roomName": "Night Talk",
  "introduction": "Welcome",
  "announcement": ""
}
```

保存后重新获取详情。`ROOM_INFO_CHANGED` 只携带公开展示值，公开封面有变化时继续使用该事件。提交人处于预览状态时，收到封面变化后重新查询详情，避免公开值覆盖本人预览。若公开图没有变化，重新进入详情时读取最新结论。

## 5. 运营后台

`GET /admin/config/media-reviews/list` 仍以 `url` 预览审核原图，新增三列。

| 字段 | 取值 |
| --- | --- |
| `machineStatus` | `PENDING` 待机审、`PASS` 通过、`REJECT` 拒绝、`UNAVAILABLE` 机审不可用 |
| `humanStatus` | 待复审列表为 `PENDING`，人工定案后该条移出列表 |
| `effectiveStatus` | `PENDING`、`PASSED`、`REJECTED`，表示单张资源当前的生效结论 |

人工待审与图片已通过可以同时存在。动态是否对外展示还要看整帖状态。`POST /admin/config/media-reviews/decide` 请求保持不变。普通房间管理列表展示公开封面。
