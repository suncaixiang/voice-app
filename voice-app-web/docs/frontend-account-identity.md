# App 前端对接改动 · 三方账号绑定与解绑

在 **Account → Link Account** 展示 Google、Facebook、Apple。仅正式账号（`accountType=REGULAR`）显示该区域。游客隐藏入口，不请求绑定列表。如需保留游客用户号，请走[游客转正](guest-upgrade.md)。

一个 Voice 账号可以同时绑定三个平台，每个平台最多绑定一个账号，至少保留一种登录方式。**三方账号已绑定其他 Voice 用户时，不能再绑定，也不会切换或合并账号。**

## 1. 进入页面查询绑定状态

`POST /app/auth/identity/list`

三个接口均沿用 App 公共请求头，携带 `Authorization: Bearer {accessToken}` 和 `Content-Type: application/json`。路径已包含 `/app`。查询时发送空 JSON 对象。

```json
{}
```

返回示例中，Google 和 Apple 已绑定，Facebook 可以绑定。

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    { "method": "GOOGLE", "bound": true, "canUnbind": true },
    { "method": "FACEBOOK", "bound": false, "canUnbind": false },
    { "method": "APPLE", "bound": true, "canUnbind": true }
  ],
  "requestId": "req-1"
}
```

按接口返回顺序展示三行。先判断 `bound`，已绑定时再判断 `canUnbind`。

| bound | canUnbind | 页面展示 | 点击行为 |
|---|---|---|---|
| `false` | `false` | Not Linked | 发起对应平台授权 |
| `true` | `true` | Unlink | 弹出解绑确认框 |
| `true` | `false` | Linked | 仅剩一个登录方式，隐藏解绑按钮 |

`account.loginMethod` 仅表示首次注册方式。当前绑定状态以列表为准，查询失败时不要将三个平台显示为未绑定。

## 2. 绑定三方账号

`POST /app/auth/identity/bind`

用户点击 **Not Linked** 后，调用对应平台 SDK。授权成功后提交以下两个必填字段。用户取消授权时不发请求。

```json
{
  "method": "FACEBOOK",
  "identityToken": "本次 Facebook 授权凭证"
}
```

| 平台 | method | identityToken |
|---|---|---|
| Google | `GOOGLE` | Google ID Token |
| Facebook | `FACEBOOK` | Facebook Access Token 或 Limited Login 返回的 Authentication Token（JWT） |
| Apple | `APPLE` | Apple 授权返回的 identityToken 字符串 |

复用三方登录的授权取凭证步骤，授权完成后只调用绑定接口。**不要调用 `/app/auth/login` 完成绑定**，该接口可能切换账号或注册新账号。无需传用户号、平台用户号或邮箱。授权期间如已切换 Voice 账号，丢弃本次授权结果。

## 3. 解绑三方账号

`POST /app/auth/identity/unbind`

仅在 `canUnbind=true` 时允许操作。建议确认文案为“解绑后，你将无法再通过 Google 登录当前账号。确认解绑吗？”平台名称按所选项替换。确认后只传 `method`，无需重新授权。

```json
{
  "method": "GOOGLE"
}
```

可以解绑首次注册或本次登录使用的平台。按第 1 节的示例，解绑 Google 后只剩 Apple，重新查询时 Apple 的 `bound=true`、`canUnbind=false`。

复测时使用同一 Voice 账号。此时再次提交 `{"method":"GOOGLE"}` 属于重复请求，返回 `code=0`。提交 `{"method":"APPLE"}` 会返回 HTTP 409 和 `code=40909`。再次查询应仍只有 Apple 的 `bound=true`。

## 4. 操作结果处理

绑定和解绑成功均返回以下结构。

```json
{
  "code": 0,
  "message": "ok",
  "data": null,
  "requestId": "req-2"
}
```

- 提交期间禁用重复点击。成功后保留当前登录和凭证，重新调用 `list` 刷新全部按钮。刷新失败只重试查询。
- 重复绑定本人已绑定的同一三方账号、重复解绑已解除的平台，均按成功处理。
- 后续可用任一仍绑定的平台登录同一 Voice 账号。已解绑的三方账号可以重新绑定。若直接用未绑定的三方账号登录，可能注册新账号。

按响应体中的 `code` 处理以下情况，其他通用错误沿用 App 现有逻辑。

| HTTP | code | 前端处理 |
|---|---|---|
| 400 | `40000` | 检查平台编码、请求体和必填凭证 |
| 401 | `40101` | 三方授权无效，提示重新授权。保留当前 Voice 登录，不刷新 Voice 凭证 |
| 403 | `40316` | 游客不可管理三方账号，隐藏入口 |
| 409 | `40907` | 当前平台已绑定另一个三方账号。刷新列表，提示先解绑原账号 |
| 409 | `40908` | 该三方账号已绑定其他用户。提示更换三方账号，保持当前登录，不自动解绑 |
| 409 | `40909` | 至少保留一种登录方式。提示用户先绑定其他平台，并刷新列表 |
