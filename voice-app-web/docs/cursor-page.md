# App 游标分页

本文给前端对接。登录头和凭证见 [token-auth.md](token-auth.md)。

APP 测试：`https://api-test.aerynlabs.com/app`  
APP 本机：`http://127.0.0.1:8080/app`

下文路径已含 `/app`。成功时 `code` 为 `0`，响应带 `requestId`。时间 UTC+3。

运营后台仍是页码分页，不要把本文套到 `/admin`。

## 约定

App 分页列表统一使用游标，不传 `page`，响应里也没有 `total`、`page`、`size`。

| 字段 | 位置 | 说明 |
|---|---|---|
| `cursor` | 请求 | 上一页带回的 `nextCursor`。首页不传或传 `null` |
| `size` | 请求 | 本页条数。缺省 `20`，最大 `50` |
| `items` | 响应 | 本页数据 |
| `nextCursor` | 响应 | 下一页游标。空或 `null` 表示没有下一页 |

`cursor` 是服务端生成的不透明字符串，不要解析、拼接或改写。把上一页的 `nextCursor` 原样带回即可。

首页：

```json
{ "cursor": null, "size": 20 }
```

GET 接口把同样字段放在 query：`?size=20`，下一页再加 `cursor=`。

坏游标返回 `40000`。不要用页码去换下一页。

[随机在线房间和全站在线用户](frontend-2026-12-17.md)分别维护游标。在线状态变化时，即使 `items` 数量不足 `size` 或为空，只要 `nextCursor` 非空就可以继续翻页。随机在线房间刷新时丢弃旧游标，重新随机。

房间成员列表另有数字 `version`。翻页时原样传回 `nextCursor`，无需单独传版本。收到 `40905` 表示进退房或身份变化已使游标失效。丢弃该房间的旧页和游标，从首页重新加载，不能把新旧两版合并。

## 接口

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
| 房间 | POST | `/app/room/members` | 已确认在房 | 头 `X-Room-Session-Id`，body 为 `cursor`、`size` |
| 动态 | GET | `/app/moments/square` | 可选 | query：`cursor`、`size` |
| 动态 | GET | `/app/moments/following` | 要 | query：`cursor`、`size` |
| 动态 | POST | `/app/moments/friends` | 要 | 互关好友动态，JSON 请求体传 `cursor`、`size` |
| 动态 | GET | `/app/moments/profile/{userId}` | 要 | query：`cursor`、`size` |
| 动态 | POST | `/app/moments/likes` | 要 | [点赞用户列表](moment.md#点赞用户列表)，JSON 请求体传 `momentId`、`cursor`、`size` |
| 动态 | GET | `/app/moments/{id}/comments` | 可选 | query：`cursor`、`size` |

字段明细：

- [全站在线用户](online-users.md)
- 关注名单：[relation.md](relation.md)
- 房间列表：[room.md](room.md)
- 房间成员：[room-members.md](room-members.md)
- 动态列表：[moment.md](moment.md)

国家、Banner、背景图库、红点、房间管理员名单一次返回全量。私信会话列表走声网 SDK。
