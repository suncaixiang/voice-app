# 个人拉黑与房间黑名单 · App 对接

所有路径已含 `/app`。个人黑名单三个接口均需要登录，正式账号和游客都能操作，也都可以成为拉黑对象。沿用现有登录凭证和设备请求头。用户号必须是八位字符串，保留前导零。游客转正后沿用原名单。

## 1. 拉黑、解除和我的名单

| 接口 | JSON 请求体 | 成功时的 data |
|---|---|---|
| `POST /app/user/blacklist/add` | `{"userId":"01234567"}` | `null` |
| `POST /app/user/blacklist/remove` | `{"userId":"01234567"}` | `null` |
| `POST /app/user/blacklist/list` | `{"size":20,"cursor":null}` | 本人主动拉黑的用户，最新在前 |

重复拉黑、重复解除均成功。不能拉黑自己。只能解除本人的方向。没有拉黑通知。列表首页可传 `{}`，默认 20 条，最多 50 条。下一页传上页 `nextCursor`，为空结束。头像为空时用默认头像。

```json
{
  "items": [{"userId":"01234567","nickname":"Luna","avatarUrl":null}],
  "nextCursor": null
}
```

## 2. 按钮和恢复关系

进入房间用户资料卡、个人资料或历史会话需要展示拉黑按钮时，调用 `GET /app/user/relation?userId=01234567`。成功时的 `data` 示例如下。

```json
{"relationStatus":0,"blockedByMe":false,"interactionRestricted":true}
```

| blockedByMe | interactionRestricted | 按钮和权限 |
|---|---|---|
| false | false | 显示拉黑。按账号资格和原关系判断关注、聊天等权限 |
| true | true | 显示解除拉黑。禁止直接互动 |
| false | true | 仍可主动拉黑。禁止直接互动 |

`relationStatus` 保留原编码。0 无关系，1 我关注对方，2 对方关注我，3 好友。双方任一方向拉黑时统一为 0。不能只看 0 就展示关注按钮。房间管理、举报与个人互动使用独立权限。

- 操作成功后重新查关系。刷新个人黑名单、当前账号数量和已打开的相关列表，清掉旧页缓存。当前正在浏览受限主页时返回上一页。另一端在页面重新显示或操作被拒绝后刷新权限。
- 首次拉黑释放关注及好友名额。双方都解除后恢复原方向和列表位置，允许数量超过上限。客户端展示实际值，避免自动执行关注或取关。新增关注仍按原上限校验。
- 例如双方原为好友，互拉后 A 先解除。A 看到 `false/true`，双方仍不能私信。B 也解除后恢复好友。已撤销的管理员身份不会恢复。

## 3. 现有接口变动

个人拉黑后，操作人和被拉黑人此前的评论、回复和点赞都照常展示。客户端保留评论内容、回复关系、点赞名单、已赞状态和两项计数，不需要逐条查询评论人或点赞人的拉黑关系。

| 接口 | 页面处理 |
|---|---|
| `GET /app/user/account/{userId}` | 现在必须登录。游客可访问。受限返回 `40400`，不展示缓存中的资料、在线状态或房间 |
| `GET /app/moments/profile/{userId}` | 受限返回 `40400`。公共动态仍能从广场查看 |
| `GET /app/user/following`、`/app/user/follower`、`/app/user/friend` | 分页和关键词搜索均隐藏受限对象。数量只计有效关系 |
| `POST /app/user/online` | 全站在线列表双向隐藏 |
| `POST /app/user/follow`、`/app/user/unfollow`、`/app/user/remove-follower` | 受限时不能改变原关系 |
| `GET /app/moments/square`、`/app/moments/{id}`、`/app/moments/profile/{userId}`、`/app/moments/following`、`POST /app/moments/friends` | 每条新增 `interactionRestricted`。受限时仍展示公共内容和已有点赞状态，`followable=false`，禁止新增点赞、发表评论和进入对方主页。关注、好友流只含有效关系 |
| `POST /app/moments/likes` | 点赞名单保留双方的历史点赞，仍按原规则排除已取消的点赞及已注销、缺失的账号 |
| `GET /app/moments/{id}/comments` | 评论项不返回 `interactionRestricted`。正常展示历史评论和回复，提交回复时由服务端校验互动权限 |
| `POST /app/moments/{id}/like`、`/app/moments/{id}/comments/create` | 不允许受限新增互动。仍能取消自己的历史点赞、按原权限删除评论或举报 |
| `GET /app/im/profiles` | 保留历史会话昵称、头像及 IM 用户号。新增 `interactionRestricted`，为真时禁用输入、发送及重发 |
| `GET /app/im/chat-permission` | 进入会话和发送前刷新权限。受限时禁止发新私信，保留最近会话和历史消息 |

动态匿名浏览、动态和聊天资料受限时，`online` 为空或缺省。隐藏状态标记，不显示为离线。私信黑名单由服务端维护，客户端不要操作声网名单，也不要从声网名单推断个人按钮。游客仍沿用原关注、私聊、评论、点赞和上麦限制。

## 4. 房间入口

只要房主主动拉黑当前用户，或本房黑名单含当前用户，就禁止进入。当前用户单方面拉黑房主可以进入。两项限制独立，解除一项后另一项继续生效。双方仍可在第三方房间共同交流、查看成员资料卡、举报。管理权限仍按房间角色判断。

| 接口 | 行为 |
|---|---|
| `POST /app/room/list`、`/app/room/online`、`/app/room/following` | 隐藏无权访问的房间。卡片省略受限用户的在线头像，人数保持真实。房间关注记录保留 |
| `POST /app/room/detail/{roomNo}`、`/app/room/followers` | 无权访问返回 `40400`。可访问房间的关注者名单隐藏受限用户 |
| `POST /app/room/track` | 与被跟随人任一方向拉黑，或无法访问选中房间时，成功返回 `data=null`。不跳转，不尝试其他房号 |
| `POST /app/room/join`、`/app/room/join/confirm`、`GET /app/room/current` 及原会话续签 | 分享、历史房号等所有入口统一校验。被拒绝后停止本次进房及密码重试。清理失效会话 |
| `POST /app/room/blacklist/list` | 每项仅含 `userId`、`nickname`、`avatarUrl`，页面只展示三项与解除按钮。房主的个人名单不出现在这里 |

房间黑名单添加、解除请求沿用原协议。房主和管理员可以拉黑已确认在房的普通成员和游客。仅房主可拉黑管理员。管理员不能拉黑房主或其他管理员。房主或任意现任管理员能解除房间黑名单。房主个人拉黑或房间拉黑管理员都会撤销管理员权限。被移出的用户解除后需自行重新进房。

## 5. 强制退房 WS

新增个人频道事件，无版本号。按通用退房处理，不提示个人拉黑原因。

```json
{"eventType":"ROOM_FORCED_LEAVE","roomNo":"0123456","data":{"sessionId":"sid"}}
```

仅当 `roomNo` 和 `data.sessionId` 同时匹配本地会话时，停止采集与播放、退出 RTC、关闭房间及浮窗，清除本次会话和在房名单。若正在等待确认，取消该次确认。保留登录和 WS 连接。已切房或同房重新加入时忽略旧帧。原房间黑名单仍用 `ROOM_BLACKLISTED`。其他成员收到原有离房或角色变动事件。重连优先用 `GET /app/room/current` 校准。

## 6. 错误处理

| 业务码 | 处理 |
|---|---|
| `40000` | 目标用户号格式错误或操作自己 |
| `40100` | 未登录，沿用原登录处理 |
| `40317` | 当前互动受限。停止本次操作并刷新权限，保留历史内容 |
| `40400` | 账号或房间不可访问，退出对应页面 |
| `40314` | 无权限。进房或会话校验时停止本次请求。普通管理操作被拒绝只刷新角色权限 |
| `40315` | 本房黑名单限制。停止进入或续签，清理对应会话 |
| `40316` | 正式账号专属操作，沿用原游客引导 |
