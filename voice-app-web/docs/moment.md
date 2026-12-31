# 客户端动态对接

涉及拉黑的权限、响应字段和退房事件见[个人拉黑与房间黑名单](blacklist.md)。

登录头和凭证见 [token-auth.md](token-auth.md)。游标约定见 [cursor-page.md](cursor-page.md)。关注按钮规则见 [relation.md](relation.md)。

APP 测试：`https://api-test.aerynlabs.com/app`  
APP 本机：`http://127.0.0.1:8080/app`

下文路径已含 `/app`。成功时 `code` 为 `0`，响应带 `requestId`。时间 UTC+3。

游客可浏览动态、点赞用户列表和评论。发布、点赞、取消点赞、评论和回复只允许正式账号。游客点击时按[游客权限对接](guest-permissions.md)引导，接口返回 `40316` 时不重试。

除广场和评论列表外都要登录。请求带 `Authorization: Bearer {accessToken}`，以及 `token-auth.md` 里的设备头。广场和评论列表可不带 Token；带了仍会校验，用来填 `liked` 和 `followable`。

## 接口

| 方法 | 路径 | 登录 | 作用 |
|---|---|---|---|
| POST | `/app/moments` | 要 | 发布动态 |
| GET | `/app/moments/square` | 可选 | 广场。只含审核完成、作者未注销的帖 |
| GET | `/app/moments/following` | 要 | 我关注的人发布的动态，含互关好友 |
| POST | `/app/moments/friends` | 要 | 仅互关好友发布的动态 |
| GET | `/app/moments/profile/{userId}` | 要 | 已发布动态，仅本人可见上传中 |
| GET | `/app/moments/{id}` | 要 | 已发布动态或本人上传中的详情 |
| POST | `/app/moments/{id}/delete` | 要 | 作者软删自己的动态 |
| POST | `/app/moments/{id}/like` | 要 | 点赞。已赞仍成功 |
| POST | `/app/moments/{id}/unlike` | 要 | 取消本人点赞。未赞也成功 |
| POST | `/app/moments/likes` | 要 | [查看动态的点赞用户](#点赞用户列表)，允许游客查看 |
| POST | `/app/moments/{id}/comments/create` | 要 | 发表评论或回复 |
| GET | `/app/moments/{id}/comments` | 可选 | 未删除评论 |
| POST | `/app/moments/comments/{commentId}/delete` | 要 | 评论本人或楼主软删 |

列表都是游标分页。GET 使用查询参数，POST 使用 JSON 请求体。首页不传 `cursor`。`size` 缺省 20，最大 50。`nextCursor` 为空表示没有下一页。不要再传 `page`。

## 关注动态和好友动态

两个列表均需登录，服务端从登录凭证确定当前用户，无需传用户号。只展示已完成审核的动态（`COMPLETED`），排除已注销或账号不存在的作者，按最新发布在前排序。

| 页面 | 首页请求 | 作者范围 |
|---|---|---|
| 关注 | `GET /app/moments/following?size=20` | 我关注的人，包括互关好友 |
| 好友 | `POST /app/moments/friends`，请求体 `{"size":20}` 或 `{}` | 我和对方互相关注 |

返回的 `data.items` 与广场字段一致。两个页面分别保存 `data.nextCursor`，刷新时清空各自的游标。好友下一页请求使用 `Content-Type: application/json`。

```json
{"cursor":"上一页返回的 nextCursor","size":20}
```

如果对方取消关注我，而我仍关注对方，刷新后关注页仍显示其动态，好友页不再显示。

## 发布状态与失败弹窗

`POST /app/moments` 成功时 `code = 0`，`data` 为空。刷新本人主页读取动态 ID 和审核状态。纯文字直接发布，有图片待审时显示「上传中」。通知中的 `momentId` 对应列表项的 `id`。

| 状态 | 条件 | App 处理 |
|---|---|---|
| `PENDING` | 还有图片待审核 | 本人主页和详情显示全部原图及「上传中」，暂不开放点赞评论。其他人、广场、关注和好友列表不可见 |
| `COMPLETED` | 全部审完且有正文或至少一张图通过 | 取消上传中，刷新详情。拒绝的图逐张显示默认图，正文保留 |
| `FAILED` | 无正文且所有图片均被拒绝 | 移除动态，可选弹窗。主页、广场、关注和好友列表均不返回，详情返回 `40400` |

### WebSocket 发布结果

服务端仅向作者发送以下事件。成功时 `data.status` 为 `COMPLETED`。人工改判导致帖级状态变化时也会推送。

```json
{
  "type": "moment_publish_result",
  "eventId": "81004",
  "data": {"momentId": 1001, "status": "FAILED"}
}
```

在线时按字符串 `eventId` 去重。收到 `FAILED` 后移除动态，可选弹窗「上传失败，图片未通过审核，请更换图片后重新发布」。如果通知先于发布响应到达，以最终结果为准。

离线期间错过通知时，再次进入个人主页或恢复连接后刷新当前主页，以列表为准，无需补弹窗。

## 列表

`GET /app/moments/square?size=20`

```json
{
  "items": [
    {
      "id": 12,
      "userId": "37261948",
      "nickname": "Nora",
      "avatarUrl": "https://cdn.example/avatar/....jpg",
      "online": true,
      "followable": true,
      "content": "hello",
      "images": [
        {
          "sort": 0,
          "url": "https://cdn.example/moment/....jpg",
          "status": "PASSED"
        }
      ],
      "likeCount": 3,
      "commentCount": 1,
      "liked": false,
      "status": "COMPLETED",
      "created": "2026-12-15T18:00:00"
    }
  ],
  "nextCursor": null
}
```

关注动态、好友动态、主页动态字段相同。整帖 `PENDING` 时仅作者可见全部原图，单图先被拒绝也暂不替换。整帖完成后 `PASSED` 返回原图，`REJECTED` 返回默认动态图。详见[图片审核展示](image-review.md)。默认图未配置时由客户端占位。图片数量与顺序保持一致。人工改判优先，重新读取详情可获取最新图片。

`followable` 为 `true` 时展示关注按钮。作者是游客时始终为 `false`。未登录或游客浏览正常正式账号的动态时仍可能显示按钮，点击后引导使用正式账号。正式账号点击时用作者的 8 位号调 `POST /app/user/follow`。自己的帖、已关注、已互关或任一方状态异常时不展示。关注成功后把该作者相关动态的 `followable` 改成 `false`。

`avatarUrl` 为空时用客户端默认头像。在线状态读失败时整页 `50301`，页面上的人保持未知，不要改成离线。

[个人拉黑](blacklist.md)后，双方此前的评论、回复和点赞在可见动态中照常展示。保留评论列表、点赞名单以及 `liked`、`likeCount`、`commentCount` 的原值。双方不能新增直接互动，仍可取消本人的点赞或按原权限删除评论。

## 点赞用户列表

`POST /app/moments/likes` 使用 JSON 请求体。传入动态的 `id` 作为 `momentId`，按最近点赞在前的顺序返回。无需传查看人用户号。

```json
{"momentId":12,"size":20}
```

成功时 `data` 示例如下。

```json
{
  "items": [
    {
      "userId": "01234567",
      "nickname": "Nora",
      "avatarUrl": "https://cdn.example/avatar/nora.jpg",
      "likedAt": "2026-12-31T10:00:00"
    }
  ],
  "nextCursor": null
}
```

- `momentId` 必填且为正整数。下一页保留同一 `momentId`，将 `nextCursor` 原样传入 `cursor`。刷新或切换动态时清空游标。
- `userId` 为 8 位字符串，保留前导零。`avatarUrl` 为空时使用客户端默认头像。`likedAt` 为点赞时间（UTC+3）。
- 取消点赞的记录、已注销或不存在的用户不显示。没有可展示的用户时 `items` 为空数组。点赞数可能高于可见人数。
- 动态不存在、未发布、已删除或作者已注销、缺失时返回 `40400`。动态编号无效或游标格式错误时返回 `40000`。

## 评论

`POST /app/moments/{id}/comments/create` 成功时 `code = 0`，`data` 为空。需要显示新评论时刷新评论列表。

`GET /app/moments/{id}/comments?size=20`

已删除的动态返回 `40400`。列表只含未删除评论，评论项不返回 `interactionRestricted`。展示时无需判断拉黑关系。提交回复时若返回 `40317`，提示互动受限，保留已有评论和回复。

```json
{
  "items": [
    {
      "id": 30,
      "userId": "37261948",
      "nickname": "Nora",
      "avatarUrl": "https://cdn.example/avatar/....jpg",
      "content": "hi",
      "parentId": null,
      "replyToUserId": null,
      "created": "2026-12-15T18:01:00"
    }
  ],
  "nextCursor": null
}
```

`parentId` 为空是一级评论。有值则是挂在该一级评论下的回复。回复其他回复时，仍挂在同一条一级评论下。

动态列表和详情的 `commentCount` 是该动态所有未删除的一级评论和回复总数，与评论分页无关。例如，1 条一级评论、1 条直接回复和 1 条对回复的回复共计 3 条。单独删除一条回复后剩 2 条，再删除一级评论会一并删除剩余回复，总数变为 0。客户端和运营后台删评均按实际删除条数扣减。
