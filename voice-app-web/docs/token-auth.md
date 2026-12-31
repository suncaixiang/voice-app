# 客户端登录接口

基础地址是 `/app`。下面的路径已经包含这一层，不要再加一次。

在公共网络层统一设置以下请求头，登录、刷新和免登录业务接口同样需要设备信息。健康检查和文档路径除外。

| 头 | 必填 | 说明 |
|---|---|---|
| X-Device-Id | 是 | 设备号，1 到 128 个字符 |
| X-App-Version | 是 | 版本，例如 `1.0.0` |
| X-Platform | 是 | `IOS` 或 `ANDROID` |
| X-Device-Model | 否 | 手机机型，最多 128 个字符，例如 `iPhone 15 Pro`、`SM-S928B` |
| X-OS-Version | 否 | 操作系统版本，最多 32 个字符，例如 `18.2.1`、`15` |
| Accept-Language | 是 | 语言，例如 `ar`、`en` |
| Authorization | 登录、刷新和游客入口查询不带 | `Bearer {accessToken}` |

机型和系统版本可分别上报。省略或仅含空白时按未上报处理，有值时去除首尾空白后校验长度。缺少必填头或值不合法返回 HTTP 400，业务码 `40000`。

不要把凭证放进 URL。Refresh Token 只放在刷新接口的请求体里。

## 什么时候调用

```mermaid
flowchart TD
  start[打开 App] --> tokens{本地凭证}
  tokens -->|没有| login["POST /app/auth/login"]
  tokens -->|Access Token 未过期| account["GET /app/auth/account"]
  tokens -->|只有 Refresh Token 还有效| refresh["POST /app/auth/refresh"]
  tokens -->|两个都过期| login
  account -->|成功| route{普通用户且 status 为 INCOMPLETE}
  account -->|40103| refresh
  account -->|40102 或 40105| clear[清掉本地凭证] --> login
  account -->|40301| banned[停在封禁页]
  refresh -->|成功，覆盖保存两张新凭证| account
  refresh -->|40104 或 40105 或 40106| clear
  refresh -->|40906| newer[丢弃迟到结果，使用或等待最新凭证]
  refresh -->|42900 或 50300| wait[保持原凭证，稍后重试]
  login -->|成功| route
  route -->|是| profile[资料未完成]
  route -->|否| home[进入首页]
```

业务接口返回 `40103` 时，刷新一次，再用新的 Access Token 重试刚才的请求。只自动重试一次。登录和刷新接口本身不要再自动刷新。

## 游客登录入口

登录页调用 `POST /app/auth/guest/check`。沿用公共请求头，设备号取自 `X-Device-Id`，与登录接口保持一致。不带 `Authorization`，请求体传 `{}`。

```json
{
  "code": 0,
  "message": "ok",
  "data": { "hasThirdPartyLogin": true },
  "requestId": "req-1"
}
```

| data.hasThirdPartyLogin | 登录页处理 |
|---|---|
| `true` | 隐藏游客登录入口，保留 Facebook、Apple、Google 登录 |
| `false` | 展示游客登录入口，点击后按原流程调用 `POST /app/auth/login`，传 `{"method":"GUEST"}` |

只有前端控制入口。服务端允许直接游客登录，不要求先查询。查询失败时可重试，不能把失败当成 `false`。已有有效会话按原流程恢复。

- 同一设备上任一账号通过 Facebook、Apple、Google 登录成功，或游客通过这些平台转正成功，都会留下记录。单纯游客登录、刷新凭证或绑定平台不计入。退出、解绑或注销后记录仍保留。
- 记录从功能上线后开始，按设备号区分。每次进入登录页重新查询，避免沿用转正前的结果。接口只返回是否有记录，不返回平台、账号或登录时间。

## 登录或注册

`POST /app/auth/login`

不带 `Authorization`。没有可登录的账号时，注册也在这里完成。

```json
{
  "method": "GOOGLE",
  "identityToken": "平台身份令牌"
}
```

`method` 只能是 `FACEBOOK`、`GOOGLE`、`APPLE`、`GUEST`。游客不传 `identityToken`。

成功时同时返回两张凭证和当前账号：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "tokenType": "Bearer",
    "accessToken": "访问凭证",
    "refreshToken": "刷新凭证",
    "expiresIn": 1800,
    "refreshExpiresIn": 2592000,
    "expireAt": 1767484800000,
    "account": {
      "userId": "37261948",
      "accountType": "REGULAR",
      "status": "INCOMPLETE",
      "loginMethod": "GOOGLE",
      "nickname": "Nora",
      "introduction": null,
      "avatarUrl": "https://cdn.example.com/avatar/20261207/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.jpg",
      "backgroundUrl": null,
      "gender": null,
      "birthDate": null,
      "countryCode": null
    },
    "suggestedCountryCode": "SA"
  }
}
```

`expiresIn` 是 Access Token 剩余秒数，固定约 30 分钟，不会因为继续使用而延长。`refreshExpiresIn` 是这次登录还剩多少秒，最长 30 天。`expireAt` 是这次登录到期的 Unix 毫秒。

新注册时会带上平台提供的昵称。昵称里完整的屏蔽词会换成 `**`，夹在更长单词里的不算。平台没提供，或换成之后不在 4 到 30 个字符内时，昵称为空。平台给了头像时，服务端会把它下载下来存成自己的对象键，登录返回的 `avatarUrl` 是 CloudFront 地址。下载失败或账号已经有头像时，不改已有头像。`account.countryCode` 是用户自己保存的国家。`suggestedCountryCode` 按本次登录 IP 判定，只给资料页预填，不写入账号。查不到，或这个国家未启用时为空。游客的昵称是 `Guest` 加 4 或 5 个英文字母，直接进入首页。

登录后按 `account.accountType` 区分 `GUEST` 和 `REGULAR`。游客保留业务登录，跳过 Chat SDK 登录。收到 `40316` 时按[游客权限](guest-permissions.md)引导转正，不刷新凭证。

已登录游客保留原用户号时调用 [POST /app/auth/upgrade](guest-upgrade.md)。转正由服务端自动退房，沿用本次登录的凭证和 WebSocket。

登录、当前账号和其他用户主页统一使用 `avatarUrl`、`backgroundUrl`。待审时本人看最新原图，其他人看上一张仍通过的图或默认图。本人响应增加可选的 `avatarKey`、`backgroundKey`、`avatarReviewStatus`、`backgroundReviewStatus`，详见[图片审核展示](image-review.md)。人工通过可以纠正机审拒绝，人工拒绝后恢复默认图。人工已定案时后到的机审只留档。未配置默认图时使用客户端占位图。

审核通过不推送。重新获取资料时以响应地址为准，上传预览不能覆盖业务返回值。只改其他字段时省略图片键，传空串仍表示清图并取消该场景未完成的申请。

同一账号后登录的设备会使前一台设备失效。前一台再请求时返回 `40105`。

### 登录与房间会话

`Authorization` 标识登录身份。`X-Room-Session-Id` 取自[进房接口](room-members.md)返回的 `sessionId`，只用于对应房间会话。刷新 Access Token 时保留有效的房间会话和长连接。重试原请求时保留原房间会话头和进房请求编号，避免切房后给旧操作换上新会话。

退出登录、注销、被顶号或账号封禁时退出 RTC，清理该次登录的房间状态并关闭长连接。`40311` 至 `40314` 是房间业务错误，不触发登录刷新。需要核对在房状态时请求 `GET /app/room/current`。

## 第三方账号绑定与解绑

账号设置页仅对正式账号（`REGULAR`）开放。三个接口均使用公共请求头和当前 Voice 的 `Authorization`。`account.loginMethod` 表示首次注册方式，当前绑定状态由下方查询接口提供。请勿在设置页调用 `/app/auth/login` 进行绑定，以免切换账号或自动注册。

| 操作 | POST 路径 | JSON 请求体 |
|---|---|---|
| 进入设置页或写入成功后查询 | `/app/auth/identity/list` | `{}` |
| 关联平台授权的身份 | `/app/auth/identity/bind` | `{"method":"APPLE","identityToken":"本次平台授权凭证"}` |
| 确认解绑 | `/app/auth/identity/unbind` | `{"method":"GOOGLE"}` |

查询按 Google、Facebook、Apple 固定顺序返回三个平台。以下示例中 Google 是唯一可用的登录方式。

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    { "method": "GOOGLE", "bound": true, "canUnbind": false },
    { "method": "FACEBOOK", "bound": false, "canUnbind": false },
    { "method": "APPLE", "bound": false, "canUnbind": false }
  ]
}
```

- `bound=false` 显示 Not Linked。点击后调用所选平台的授权 SDK，成功后向绑定接口提交与登录相同类型的凭证。取消授权时保留当前页面，无需请求。无需传用户号、邮箱或平台用户号。
- `bound=true` 且 `canUnbind=true` 展示 Unlink。点击后提示“解绑后将无法通过该平台登录当前账号”，确认后再提交。仅剩一个已绑定的第三方平台时，该平台的 `canUnbind=false`。即使使用旧列表提交解绑，服务端也会返回 HTTP 409、业务码 `40909`，保留该绑定。
- 同一平台最多绑定一个身份，每个身份只能属于一个 Voice 用户。相同身份重复绑定、对已解绑的平台再次解绑均成功。被其他用户占用时不能转移或合并账号。
- 两个写接口成功均为 `code=0`、`data=null`。保留当前账号、两张 Voice 凭证、房间与 IM 会话，重新查询绑定状态。操作过程中禁用重复点击，切换账号后丢弃旧账号尚未提交的授权结果。
- 可以解绑首次注册或本次登录的平台。后续使用任一仍绑定的平台均可登录同一账号。已解绑的身份可重新绑定，如仍未被绑定，使用它调用普通登录接口会按现有规则尝试注册新账号。

## 注销账号

`POST /app/auth/cancel` 使用当前登录凭证和公共请求头，无请求体。成功时 `code=0`、`data=null`。仅在用户主动确认注销账号时调用。日常退出登录仍用 `POST /app/auth/logout`。

注销后立即解散本人拥有的房间，即使已有解散申请也无需等待审核。系统移除本人在其他房间的管理员身份、本人关注的房间、双向用户关注与好友关系，重算关联用户的关注、粉丝及好友数。全部第三方绑定解除，原用户号不回收。

客户端退出 RTC 和 IM，关闭 WS，清理两种凭证、房间会话、关系名单及该账号的红点，返回登录页。其他房间成员按已有 `ROOM_DISSOLVED` 流程退房。注销后不再用原凭证刷新或自动重连。

## 当前账号

`GET /app/auth/account`

打开 App，并且本地 Access Token 还没过期时调用。请求头带 Access Token。成功返回当前账号，字段与登录响应里的 `account` 相同。`statistics` 含关注、粉丝、好友数量和上限，`redDots` 是三类红点，见 [relation.md](relation.md) 的「自己的资料」。

普通用户的 `status` 为 `INCOMPLETE` 时表示资料未完成，其余进入首页。有效业务请求默认每隔 5 分钟最多续期一次。续期时从当前时间重新计算 30 天。

`POST /app/auth/profile` 完善资料，只给 `INCOMPLETE` 的普通用户。通过后状态变为 `NORMAL`。成功时 `code = 0`，`data` 为空。需要最新资料时调用 `GET /app/auth/account`。

`POST /app/auth/profile/update` 更新资料，任何已登录账号都可以调用。请求体和完善资料相同。校验相同，不修改账号状态。未满 18 岁返回 `40304`，这次修改不保存。改了 `countryCode` 时，同步该用户所有房间的国家。资料修改与房间国家同步一起提交。

保存成功时 `code = 0`，`data` 为空。前端按 `code` 判断保存结果，不再从响应读取账号资料或用空值覆盖本地账号。需要刷新资料时，调用 `GET /app/auth/account`。

## 刷新凭证

`POST /app/auth/refresh`

Access Token 过期，或业务接口返回 `40103` 时调用。不带 `Authorization`。

```json
{ "refreshToken": "刷新凭证" }
```

成功后用响应里的新 Access Token 和新 Refresh Token 覆盖本地的两张旧凭证，然后重试刚才失败的业务请求。

```json
{
  "tokenType": "Bearer",
  "accessToken": "新的访问凭证",
  "refreshToken": "新的刷新凭证",
  "expiresIn": 1800,
  "refreshExpiresIn": 864000
}
```

刷新只换凭证，不把 30 天往后延。`refreshExpiresIn` 是这次登录还剩的秒数。新 Access Token 不会长于这段剩余时间。

刷新成功后，旧 Access Token 最多还能用 120 秒。旧 Refresh Token 不能再换另一对新凭证。响应丢失时，仅在 60 秒内用原 Refresh Token 重试。

- 同一轮刷新仍有效时，重试返回同一对凭证。
- 如果之后又成功刷新过，迟到的重试返回 HTTP 409，业务码 `40906`。丢弃这次结果，保留最新凭证，停止重试旧凭证。若新的刷新还在进行，等待它完成。确实无法取得最新凭证时重新登录。
- 超过 60 秒再使用已轮换的旧凭证会触发重放保护，返回 `40106` 并注销会话。

HTTP 和 WebSocket 重连共用一个刷新任务。保存成功响应前，确认本地 Refresh Token 仍等于发起请求时使用的值，再一起替换两张凭证，避免乱序响应覆盖新登录。

同一分钟内刷新超过 30 次，返回 `42900`。这时不要清凭证，稍后用原凭证再试。

## 枚举

| 字段 | 取值 |
|---|---|
| 登录 method、首次注册 loginMethod | `FACEBOOK`、`GOOGLE`、`APPLE`、`GUEST` |
| 绑定与解绑 method | `GOOGLE`、`FACEBOOK`、`APPLE` |
| accountType | `GUEST`、`REGULAR` |
| status | `INCOMPLETE`、`NORMAL`、`BANNED`、`CANCELLED` |
| X-Platform | `IOS`、`ANDROID` |

## 错误码

响应体里的 `code` 决定下一步。文案由客户端按错误码自己显示。

| code | 下一步 |
|---|---|
| 40000 | 修正请求参数 |
| 40101 | 平台授权无效或登录期间绑定已变更，重新授权。绑定失败时保留当前 Voice 登录 |
| 40102 | 未带 Access Token，去登录 |
| 40103 | Access Token 无效或过期，刷新一次 |
| 40104 | Refresh Token 无效或过期，清凭证并登录 |
| 40105 | 这次登录已失效，清凭证并登录 |
| 40106 | 旧 Refresh Token 已使用，清凭证并登录 |
| 40301 | 账号已封禁，不要刷新 |
| 40302 | 当前设备已达到注册上限 |
| 40303 | 当前 IP 已达到注册上限 |
| 40316 | 游客不能管理第三方账号，保留登录状态 |
| 40901 | 稍后重试，不要清凭证 |
| 40906 | 刷新结果已被更新，保留最新凭证，不再重试旧凭证 |
| 40907 | 当前平台已绑定另一身份，刷新列表，提示先解绑原身份 |
| 40908 | 该第三方账号已绑定其他 Voice 用户，提示更换第三方账号，不切换登录 |
| 40909 | 至少保留一个登录方式，刷新绑定列表 |
| 42900 | 刷新太频繁，稍后重试，不要清凭证 |
| 50300 | 登录暂时不可用，稍后重试，不要清凭证 |

业务错误和 `403` 不触发刷新。网络失败也不清凭证。

## 测试登录过期

仅在 `local` 或 `test` 环境提供 `POST /app/test/token/update`。启用 `prod` 时不注册此接口。测试前设置环境变量 `VOICE_TEST_TOKEN_OPERATORS`，值为获准操作的 8 位 App 用户号，多个用英文逗号分隔。默认无人有权操作。

按本文开头的要求携带设备头和**操作人**的 Access Token。请求体中的 `userId` 是要调整的**目标账号**，可以是操作人自己。

```json
{
  "userId": "01234567",
  "expireSeconds": 30
}
```

`expireSeconds` 为正整数，单位秒。上例将目标当前登录的 Access Token、Refresh Token 和会话的剩余有效期缩短到最多 30 秒。原先更早到期的凭证保留原截止时间，包括刷新后的旧 Access Token。已失效的凭证不会恢复。成功返回 `code=0`，`data` 为空。

1. 测试账号登录后，暂停自动刷新及后台业务请求。调整期间避免同时登录、退出或刷新同一账号。
2. 调用本接口。该请求只认证操作人，不触发滑动续期。后续普通业务请求仍按原规则续期。
3. 等待指定秒数后，用目标当前的 Access Token 调用 `GET /app/auth/account`，预期 `40103`。再用对应的 Refresh Token 调用 `POST /app/auth/refresh`，预期 `40104`。

| 业务码 | 处理方式 |
|---|---|
| `40000` | 检查 8 位用户号和有效秒数 |
| `40300` | 检查操作人是否在测试授权名单中 |
| `40400` | 目标用户没有有效登录，先在测试设备上登录 |
| `40900` | 登录或凭证已发生变化，确认当前测试会话后再操作 |
