# App 游客转正对接

游客已有业务登录。用户希望保留当前用户号时，复用 Google、Apple 或 Facebook 的 SDK 授权步骤，授权成功后调用一次 **`POST /app/auth/upgrade`**。用户取消授权，或授权期间已切换 Voice 账号时，丢弃本次授权结果。

## 发起转正

沿用 [App 公共请求头](token-auth.md)，携带当前游客的 `Authorization: Bearer {accessToken}` 和 `Content-Type: application/json`。下面两个字段均必填。

```json
{
  "method": "GOOGLE",
  "identityToken": "本次平台授权凭证"
}
```

| method | identityToken |
|---|---|
| `GOOGLE` | Google ID Token |
| `APPLE` | Apple 返回的 identityToken 字符串 |
| `FACEBOOK` | Facebook Access Token 或 Limited Login 的 Authentication Token（JWT） |

- 用户号、登录编号、房间号由服务端确定。无需传 `X-Room-Session-Id`。
- 无需弹窗确认退房，也不用单独调用退房、退出登录、普通登录或绑定接口。重复点击只发一次请求。
- 提交期间暂停新的进房、确认进房与切房操作。普通登录 `/app/auth/login` 可能切换用户号，仅在用户明确选择另一个账号登录时使用。

## 收到成功响应

```json
{
  "code": 0,
  "message": "ok",
  "data": null,
  "requestId": "req-1"
}
```

1. 保留原 `userId`、Access Token、Refresh Token 和全局 WebSocket。转正不换发凭证，正常到期刷新规则不变。
2. 服务端已经清除本次登录的房间会话，包括待确认申请。客户端退出本地 RTC 频道，关闭房间页面或浮窗，清除房间会话和 RTC 凭证，停止房间心跳、续签和自动重连。丢弃旧申请的迟到结果。若已收到本人的 `ROOM_MEMBER_LEFT` 并完成清理，无需重复执行。不要等待离房事件才处理成功响应。
3. 调用 `GET /app/auth/account` 更新本地账号。此时 `accountType=REGULAR`、`status=INCOMPLETE`，`loginMethod` 为刚才授权的平台。原昵称与图片保留。查询失败只重试查询。
4. 沿用 `POST /app/auth/profile` 完善资料，年龄和注册名额规则与正式注册一致。完成后刷新账号，按正常正式账号流程初始化 IM。需要再进房时重新申请，不恢复旧房间会话。

## 失败和重试

| 业务码 | 前端处理 |
|---|---|
| `40000` | 检查平台、授权凭证和公共请求头 |
| `40101` | 平台授权失败，重新授权，保留业务登录 |
| `40103` | 按既有流程刷新业务凭证，确认仍为原游客后重试一次 |
| `40100`、`40102`、`40105`、`40301` | 沿用登录失效或封禁处理 |
| `40302`、`40303` | 本次设备或 IP 注册名额已满 |
| `40900` | 当前账号状态已变化，重新查询账号 |
| `40901` | 操作繁忙，稍后重试 |
| `40908` | 此平台账号已被占用，提示换一个账号授权。禁止自动切换或合并账号 |
| `50304` | 服务端未能确认退房成功，转正停止。核对当前房间后重试 |

授权失败、预检发现平台已占用或名额已满时，服务端不会主动退房。若在退房后才发生并发抢占或写入失败，账号仍为游客，原房间不会自动恢复。

网络超时或结果不明确时，先用 `GET /app/auth/account` 确认身份。若已转正，按成功流程继续。若仍是游客且之前在房间，用 `GET /app/room/current` 核对已确认的房间，返回空时清理本地房间。不要仅凭超时反复提交转正。
