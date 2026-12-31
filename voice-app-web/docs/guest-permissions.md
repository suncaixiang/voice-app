# App 游客权限对接

涉及拉黑的权限、响应字段和退房事件见[个人拉黑与房间黑名单](blacklist.md)。

登录前按[游客登录入口](token-auth.md#游客登录入口)查询设备记录。由前端决定是否展示游客登录，服务端登录流程不拦截。

## 登录后判断账号类型

登录成功读取 `data.account.accountType`，恢复登录后可从 `GET /app/auth/account` 读取 `data.accountType`。切换账号时一并更新本地身份。

- `GUEST` 是已登录的游客。保留业务 Token、WebSocket 和房间心跳。游客的 `status` 也可以是 `NORMAL`。
- `REGULAR` 是正式账号。沿用资料完成状态、封禁状态和房间角色校验。
- 未登录时继续使用原有公开接口和登录引导。

## 点击受限功能

游客点击发动态、评论、点赞、关注、私聊或上麦时，引导使用 Google、Apple 或 Facebook [转正并保留当前用户号](guest-upgrade.md)。发布入口在选图和上传前判断。服务端在转正时自动退房，客户端无需弹窗确认退房。

| 功能 | 游客处理 |
|---|---|
| 首页、在线用户、用户主页、动态列表、详情、[点赞用户列表](moment.md#点赞用户列表)、评论列表 | 正常浏览 |
| [第三方账号绑定与解绑](token-auth.md#第三方账号绑定与解绑) | 隐藏绑定入口，游客不查询绑定状态 |
| 发布动态、点赞、取消点赞、评论及回复 | 点击时引导，不发起写请求 |
| 关注用户、取关、移除粉丝 | 点击时引导。其他人也不能关注游客 |
| 建房、关注房间、取消关注房间 | 点击时引导 |
| 进房、收听、续签、退出 | 按原流程操作，密码房仍需通过密码校验。RTC 只用听众身份，不申请上麦、不发布音频 |
| [踢出房间](room-members.md#踢出房间) | 隐藏操作入口。游客可被房主或管理员踢出，收到匹配本次会话的 `ROOM_KICKED` 后退出 RTC，保留登录 |
| 私信 | 不登录 Agora Chat SDK，不签发或续期 Chat Token，不打开私聊 |
| 聊天资料 | `GET /app/im/profiles` 仍按传入的用户号查询，可返回游客资料 |

送礼、金币充值、开通 VIP 和房间游戏也只对正式账号开放。当前服务端没有这些接口，若客户端有入口，游客点击时使用同一引导。

### 关注和私聊目标

- 动态和在线用户列表按 `followable` 显示关注按钮。目标是游客时为 `false`。游客查看正常正式账号时仍可能为 `true`，点击后引导游客转正。
- 在 `GET /app/user/account/{userId}` 返回的主页中，目标 `accountType=GUEST` 时隐藏关注和私聊按钮。不要只用 `relationStatus` 判断。
- 正式账号发起私聊，先请求 `GET /app/im/chat-permission`，成功后才通过 SDK 开聊。`profiles` 返回的 `imUserId` 只用于资料匹配，不能用来判断是否能私聊。
- 切换到游客时，退出之前的 Chat SDK 登录，取消 IM 续期并清掉旧 Chat Token。RTC 收听独立处理。

## 正式账号专用接口

下列接口收到游客请求时返回 HTTP 403 和业务码 `40316`。请求字段与正式账号的成功响应保持原样。

| 方法 | 接口 |
|---|---|
| POST | `/app/auth/identity/list`、`/app/auth/identity/bind`、`/app/auth/identity/unbind` |
| POST | `/app/moments` |
| POST | `/app/moments/{id}/like`、`/app/moments/{id}/unlike` |
| POST | `/app/moments/{id}/comments/create` |
| POST | `/app/user/follow`、`/app/user/unfollow`、`/app/user/remove-follower` |
| POST | `/app/room/create`、`/app/room/follow`、`/app/room/unfollow` |
| POST | `/app/room/kick`（同时要求本房已确认的房主或管理员会话） |
| GET | `/app/im/credential`、`/app/im/chat-permission` |

## 错误处理

| 业务码 | 处理方式 |
|---|---|
| `40316` | 当前是游客，展示正式账号引导。不要刷新业务 Token、退出业务登录或自动重试。已进房的游客操作禁止游客使用的房间功能时也按此处理 |
| `40306` | 关注或私聊的目标不可用。停止操作，不引导当前用户更换账号 |
| `40310` | 当前正式账号资料未完成，按原流程完善资料 |
| `40314` | 房间准入或角色权限不足，沿用房间提示 |
| `40323` | 本房踢出冷却，按 `data.retryAfterSeconds` 提示剩余秒数。转正保留用户号，冷却继续生效 |

图片上传 `POST /app/media/images/upload` 继续沿用原有流程。私聊和房间的完整流程见 [IM 对接](im.md) 和 [房间会话](room-members.md)。
