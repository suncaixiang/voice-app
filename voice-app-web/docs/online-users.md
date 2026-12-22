# 全站在线用户列表

`POST /app/user/online` 返回全站有有效 WebSocket 连接的用户，包含未进房用户。查看人只需[登录](token-auth.md)，无需进房或携带 `X-Room-Session-Id`。房间内查看成员继续使用 [`POST /app/room/members`](room-members.md#成员名单)。

## 请求

请求体使用[游标分页](cursor-page.md)。请求体必传，首页可传 `{}`，`size` 缺省 20，最大 50。无需传查看人、房间号或筛选条件。

```json
{
  "cursor": null,
  "size": 20
}
```

## 响应示例

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "items": [
      {
        "userId": "01234567",
        "nickname": "Nora",
        "avatarUrl": "https://cdn.example/avatar/a.jpg",
        "gender": "FEMALE",
        "age": 24,
        "countryCode": "SA",
        "countryFlagUrl": "https://cdn.example/admin/sa.png",
        "followable": true
      },
      {
        "userId": "23456789",
        "nickname": "GuestSara",
        "avatarUrl": null,
        "gender": null,
        "age": null,
        "countryCode": null,
        "countryFlagUrl": null,
        "followable": false
      }
    ],
    "nextCursor": null
  },
  "requestId": "example"
}
```

| 字段 | 展示约定 |
|---|---|
| `userId`、`nickname` | 8 位字符串用户号及昵称。保留前导零，按用户号打开主页。 |
| `avatarUrl` | 使用已生效的公开头像，空时展示客户端默认头像。 |
| `gender`、`age` | 性别取 `MALE`、`FEMALE` 或 `UNDISCLOSED`。年龄按 UTC+3 当天计算周岁。资料缺失时对应字段为空，隐藏对应标记。 |
| `countryCode`、`countryFlagUrl` | 用户资料的国家二位代码及国旗地址。国家停用或缺图时隐藏国旗。 |
| `followable` | 布尔值。`true` 显示关注按钮，`false` 隐藏。 |

本列表不返回 `roomNo`、`relationStatus` 或 `online`。直接使用 `followable`，无需逐人请求关注关系。目标是游客时始终为 `false`。目标为正式账号、双方状态正常且我尚未关注对方时，`followable` 为 `true`，包括对方单向关注我的情况。已关注、已互关或任一方资料未完成时为 `false`。

游客点击关注时[引导使用正式账号](guest-permissions.md)。正式账号点击关注时调用 [`POST /app/user/follow`](relation.md#关注取关和移除粉丝)，传入该用户的 `userId`。成功后将对应卡片的 `followable` 更新为 `false`。关注人数、好友人数上限仍由关注接口校验。

## 刷新和翻页

- 按最近上线顺序从新到旧。一个账号只显示一次，排除自己、已封禁和已注销账号。含在线游客和资料未完成的账号。列表项均为请求时在线，无需另查 `online`。
- 心跳续期和同账号连接重叠不改变顺序。断线后重新上线的用户从首页刷新时出现。列表不订阅全站上下线事件。
- 下一页将 `nextCursor` 原样放入 `cursor`。大量连接过期或账号不可展示时，单页可能不足 `size`，甚至为空。只在 `nextCursor` 为空时结束。下拉刷新时清空旧游标，重新拉取首页。
- `40000` 表示游标或请求错误。HTTP 401 按登录流程处理。`50301` 表示在线服务暂不可用。保留已加载的内容，稍后重试。
