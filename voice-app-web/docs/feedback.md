# 问题反馈 · App 与运营后台对接

**2026-12-18**　登录与注册问题支持免登录反馈，已登录也能提交。按问题类型选择上传和提交接口。两个提交接口的请求体相同，附件统一传 `objectKeys`。纯文字反馈直接提交。反馈正文和附件均免审核，提交成功后运营后台即可查看。

## 本次改动

`X-Device-Model` 和 `X-OS-Version` 均为选填请求头，可以只传其中一项。未传或只传空白时，对应字段为 `null`。服务端从**提交反馈时**的请求头记录 App 版本、平台、机型、系统版本和语言。两个提交接口的请求体和成功响应不变，表单无需增加输入项。后台通过原有反馈列表查看这五项信息。

## 前端接入顺序

- **App**　打开反馈页时加载问题类型。用户单选类型、填写描述后即可提交。带附件时先逐个上传，全部成功后按用户选择顺序提交 `objectKeys`。
- **运营后台**　进入页面后可并行加载类型选项和第一页列表。用 `issueType` 查找中文 `label`，列表和详情共用。选择「全部」时省略 `issueType`，重置到第一页。

| 调用方 | 操作 | POST 完整路径 | 请求格式 | 成功时的 `data` |
|---|---|---|---|---|
| App | 查询问题类型 | `/app/feedback/issue-types` | 无请求体 | 类型选项数组 |
| App 免登录 | 上传登录与注册问题附件 | `/app/media/images/upload-anonymous?scene=LOGIN_FEEDBACK` | `multipart/form-data` | `objectKey` 和 `url` |
| App 已登录 | 上传其他问题附件 | `/app/media/images/upload?scene=FEEDBACK` | `multipart/form-data` | `objectKey` 和 `url`，与其他媒体上传一致 |
| App 免登录 | 提交登录与注册问题 | `/app/feedback/submit-anonymous` | `application/json` | `null` |
| App 已登录 | 提交其他问题 | `/app/feedback/submit` | `application/json` | `null` |
| 运营后台 | 查询问题类型 | `/admin/user/feedback/issue-types` | 无请求体 | 类型选项数组 |
| 运营后台 | 查看反馈及附件 | `/admin/user/feedback/list` | `application/json` | `items`、`total`、`page`、`size` |

> **已按旧版接入的 App** 请改用单文件字段 `file`，读取 `data.objectKey`。提交字段由 `attachmentNos` 改为 `objectKeys`。旧编号不能直接使用，未提交的旧附件需重新上传。
>
> **运营后台** 列表请求移除 `userId`，响应保留提交人 `userId`。附件由 `attachments` 对象数组改为 `urlList` 字符串数组。

## 1. 请求约定

测试域名为 `https://api-test.aerynlabs.com`。本机 App 使用 `http://127.0.0.1:8080`，后台使用 `http://127.0.0.1:8081`。表中路径已包含服务前缀。HTTP 2xx 且 `code = 0` 表示成功。失败时按 `code` 处理，`message` 用于提示，`requestId` 用于排查。

### App 请求头

类型查询共用 `/app/feedback/issue-types`，附件上传和反馈提交按问题类型选择接口。登录与注册问题使用 `-anonymous` 接口，有效的登录凭证可以保留。

| 当前身份 | 类型查询默认返回 | 提交规则 |
|---|---|---|
| 未登录 | 仅 `LOGIN_REGISTRATION`（Login & Registration） | 仅限通过 `LOGIN_FEEDBACK` 上传的图片和视频，合计最多 3 个 |
| 已登录游客、正式账号 | 其余 7 项 | 普通问题使用 `FEEDBACK`。已打开的登录与注册反馈表单仍可通过免登录接口提交 |

未登录时省略 `Authorization`，公共请求头照常携带。免登录提交接口收到有效凭证后会记录当前提交账号。登录前上传的登录问题附件可在登录后继续提交。附件按场景和对象键校验，不限制上传账号。携带无效凭证会触发正常的鉴权错误，服务端不会将此类请求转为匿名。

| 请求头 | 取值 |
|---|---|
| `Authorization` | `Bearer {accessToken}`，类型查询、登录与注册反馈上传和提交可选，其他反馈上传和提交必传 |
| `X-Device-Id` | 设备号，1 至 128 个字符 |
| `X-App-Version` | 例如 `1.0.0`，最长 32 个字符 |
| `X-Platform` | `IOS` 或 `ANDROID` |
| `X-Device-Model` | 选填，手机机型，如 `iPhone 15 Pro` 或 `SM-S928B`，最多 128 个字符 |
| `X-OS-Version` | 选填，操作系统版本，如 `18.2.1` 或 `15`，最多 32 个字符 |
| `Accept-Language` | 单个语言标签，如 `en`、`ar` 或 `zh-CN`，不传带权重的语言列表 |

### 运营后台请求头

使用 `Authorization: Bearer {adminToken}`，列表请求另加 `Content-Type: application/json`。后台使用自己的登录凭证，查看权限为 `user:feedback:list`。

### Postman 快速联调

导入 [Voice-Feedback.postman_collection.json](Voice-Feedback.postman_collection.json)。按本机环境填写 `appVersion`、`platform` 和 `language`。机型和系统版本默认不发送，需要联调时勾选对应请求头并填写 `deviceModel` 或 `osVersion`。设置 `baseUrl` 和 `adminBaseUrl` 为上方对应域名或本机地址，不含服务前缀。填写 `deviceId`、`accessToken` 和 `adminToken`，令牌只填原值。

登录与注册问题可使用「未登录」或「已登录 · 登录问题」请求，其他问题使用「App」请求。先查询问题类型。纯文字场景直接执行「提交纯文字反馈」。附件场景每次选择一个文件，上传成功后集合按场景分别追加 `anonymousFeedbackKeys` 或 `feedbackKeys`，确认键的顺序后执行「提交带附件反馈」。切换账号或环境时清空对应的附件变量。最后执行后台类型查询和列表查询，用提交的类型筛选核对结果。

## 2. 问题类型

两个接口均为 POST，无需请求体。成功时 `data` 为有序数组。App 单选必填，后台筛选可选。展示使用 `label`，提交和筛选只传区分大小写的 `issueType`。

| 接口 | `data` 中的单个选项示例 |
|---|---|
| `/app/feedback/issue-types` | `{"issueType":"VOICE_ROOM","label":"Voice Room"}` |
| `/admin/user/feedback/issue-types` | `{"issueType":"VOICE_ROOM","label":"语音房"}` |

App 当前固定返回英文，后台固定返回中文。下表列出全部类型。App 只显示当前接口返回的选项，后台始终可筛选全部 8 项。

| `issueType` | App 显示文案 | 运营后台 |
|---|---|---|
| `LOGIN_REGISTRATION` | Login & Registration | 登录与注册 |
| `VOICE_ROOM` | Voice Room | 语音房 |
| `CHAT` | Chat | 聊天 |
| `RECHARGE` | Recharge | 充值 |
| `SECURITY` | Security | 账号安全 |
| `USER_EXPERIENCE` | User Experience | 使用体验 |
| `LAG_CRASH` | Lag/App Crashes | 卡顿或闪退 |
| `SUGGESTIONS` | Suggestions | 意见建议 |

## 3. App 上传附件

| 问题类型 | POST 路径 | Query 中的 `scene` | `Authorization` |
|---|---|---|---|
| 登录与注册 | `/app/media/images/upload-anonymous` | `LOGIN_FEEDBACK` | 可选 |
| 其他问题 | `/app/media/images/upload` | `FEEDBACK` | 必填 |

免登录上传接口只接受 `LOGIN_FEEDBACK`。两个接口的文件格式与返回结构一致。提交时按类型传 `issueType`，无需再传 `scene`。

| 参数 | 位置 | 类型 | 必填 | 说明 |
|---|---|---|---|---|
| `scene` | Query | string | 是 | 按上表选择，不能混用 |
| `file` | multipart 表单 | File | 是 | 单个非空文件，使用原始二进制，由网络库生成 boundary |

- **多选上传**　图片和视频可混选，每个文件单独发一次请求，多个请求可以并行。按本地文件关联 `objectKey`，避免并发返回改变展示顺序。单个请求失败时只需重传失败的文件。
- **格式和大小**　单个文件最多 50 MiB（52,428,800 字节），整份 multipart 请求最多 52 MiB。上传繁忙（`40901`）时保留文件，稍后重试。视频支持 MP4、MOV。图片支持 JPEG、PNG、WebP、GIF、HEIC、HEIF、AVIF 等，不支持 SVG。服务端根据文件头识别类型。
- **附件数量**　上传阶段不累计计数。每条反馈在提交时校验图片与视频合计最多 3 个。用户可以删除或替换已选文件。
- **预览和保留**　上传前可本地预览，上传成功后可直接使用返回的 `url`。移除预览时同步移除对应对象键，无需调用删除接口。只上传不会生成反馈。未提交的文件不自动清理，未使用的对象键不按时间失效。

### 请求示例

以下示例为未登录上传，替换设备号和文件路径即可使用。已登录提交登录问题时沿用相同地址，可以加上 `Authorization: Bearer {accessToken}`。其他问题使用 `/app/media/images/upload?scene=FEEDBACK` 并携带凭证。每个文件调用一次。

```bash
curl 'https://api-test.aerynlabs.com/app/media/images/upload-anonymous?scene=LOGIN_FEEDBACK' \
  -H "X-Device-Id: $DEVICE_ID" \
  -H 'X-App-Version: 1.0.0' \
  -H 'X-Platform: ANDROID' \
  -H 'X-Device-Model: SM-S928B' \
  -H 'X-OS-Version: 15' \
  -H 'Accept-Language: en' \
  -F 'file=@./photo.png'
```

### 成功响应

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "objectKey": "feedback/login/20261218/0123456789abcdef0123456789abcdef.png",
    "url": "https://cdn.example.invalid/feedback/login/20261218/0123456789abcdef0123456789abcdef.png"
  },
  "requestId": "feedback-media-example"
}
```

`data` 是单个对象。将 `objectKey` 字符串原样保存到本次表单。`url` 是可直接访问的媒体地址，提交反馈只传 `objectKey`。

## 4. App 提交反馈

| 问题类型 | POST 路径 | `issueType` | `Authorization` |
|---|---|---|---|
| 登录与注册 | `/app/feedback/submit-anonymous` | 仅 `LOGIN_REGISTRATION` | 可选 |
| 其他问题 | `/app/feedback/submit` | 除 `LOGIN_REGISTRATION` 外的 7 项 | 必填 |

两个接口都使用 `application/json`。只提交下表字段，不传 `userId` 或 `scene`。

| 字段 | 类型 | 必填 | 约定 |
|---|---|---|---|
| `issueType` | string | 是 | 问题类型代码，区分大小写 |
| `description` | string | 是 | 去掉首尾空白后 1 至 500 个可见字符，组合表情按字素计数 |
| `whatsapp` | string | 否 | 只允许 `0` 至 `9`，保留前导零。可省略、传 `null` 或空字符串。不要加 `+`、空格或横线 |
| `objectKeys` | string[] | 否 | 按展示顺序传对应场景的 0 至 3 个 `objectKey`，不允许重复。无附件可省略或传 `[]` |

原型中的联系邮箱改为选填的 WhatsApp。建议使用数字键盘，按字符串提交。等选中的文件全部上传成功后再启用确认按钮，提交中防止重复点击。

### 登录与注册问题提交示例

`POST /app/feedback/submit-anonymous` 可省略 `Authorization`，也可以携带有效凭证。将上传返回的 `objectKey` 按展示顺序放入 `objectKeys`。没有附件时可省略该字段。

```json
{
  "issueType": "LOGIN_REGISTRATION",
  "description": "登录后一直停留在登录页",
  "whatsapp": "0012345678",
  "objectKeys": [
    "feedback/login/20261218/0123456789abcdef0123456789abcdef.png"
  ]
}
```

未登录调用 `/app/feedback/submit` 或尝试提交其他已定义类型，返回 HTTP 401、业务码 `40102`。已登录时，问题类型与接口不匹配或附件场景错误，返回 HTTP 400、业务码 `40000`。

### 已登录用户的图片和视频混合提交

`POST /app/feedback/submit` 需要携带 `Authorization`。以下两个对象键分别来自两次上传。提交时只传对象键，不传 `userId`、URL 或文件内容。同一附件可用于多条反馈，单条反馈内不能重复。

```json
{
  "issueType": "VOICE_ROOM",
  "description": "进房后听不到声音",
  "whatsapp": "0012345678",
  "objectKeys": [
    "feedback/20261217/0123456789abcdef0123456789abcdef.png",
    "feedback/20261217/abcdef0123456789abcdef0123456789.mov"
  ]
}
```

### 已登录纯文字提交

`POST /app/feedback/submit`

```json
{"issueType": "SUGGESTIONS", "description": "希望增加夜间模式"}
```

### 成功响应

提交成功后提示用户并清空本次表单和对象键，返回上一页。无需轮询审核结果。

```json
{"code": 0, "message": "ok", "data": null, "requestId": "feedback-submit-example"}
```

### App 异常处理

附件不可用时整条反馈提交失败，示例响应如下。

```json
{
  "code": 40000,
  "message": "反馈附件不存在",
  "data": null,
  "requestId": "feedback-invalid-example"
}
```

| 场景 | 处理 |
|---|---|
| HTTP 400 / `40000` | 检查请求头、类型、描述、WhatsApp、文件格式、大小和数量。保留输入内容，按 `message` 提示修正 |
| 附件不存在、跨场景或单次重复 | 同样返回 `40000`。保留正文，检查对象键、上传场景和选择顺序。不要静默改为纯文字提交 |
| HTTP 401 / `40103` | 沿用 App 刷新流程。刷新成功后仅重试一次，上传时重新构建文件请求体 |
| HTTP 401 / `40100`、`40102`、`40105` | 重新登录。切换账号后清除原账号的表单和附件对象键 |
| HTTP 403 / `40301` | 账号已封禁，按现有封禁流程处理 |
| 上传被网关拒绝或未返回 JSON | 提示上传失败，保留本地文件，检查文件大小和网络后重试 |
| 提交超时或结果未知 | 保留表单，不自动重复提交。重复提交可能生成多条反馈。排查时提供路径、时间和可用的 `requestId`，不记录凭证、原文或号码 |

## 5. 运营后台查询反馈

在「用户管理 → 用户反馈」查看全部反馈，包括未登录提交的登录与注册问题。最新记录排在最前。正文和附件均免审核，列表已经包含完整内容。详情弹窗直接使用当前行数据，页面只提供查询和附件预览。

| 对接项 | 值 |
|---|---|
| 完整接口 | `POST /admin/user/feedback/list`，已包含 `/admin` 前缀 |
| 权限 | `user:feedback:list` |
| 页面 | 路由名 `UserFeedback`，路径 `/user/feedback`，组件 `user/feedback/index` |

### 请求参数

分页和筛选条件放在 JSON 请求体中。查询全部反馈的第一页传 `{}`，不能省略请求体。仅支持按问题类型筛选。切换类型时建议回到第一页。

| 字段 | 类型 | 必填 | 约定 |
|---|---|---|---|
| `page` | integer | 否 | 从 1 开始，缺省或小于 1 时取 1 |
| `size` | integer | 否 | 缺省 20，小于 1 时取 1，大于 100 时取 100 |
| `issueType` | string | 否 | 传第 2 节中的大写代码。精确匹配，留空取消筛选 |

按问题类型筛选

```json
{
  "page": 1,
  "size": 20,
  "issueType": "VOICE_ROOM"
}
```

### 成功响应

示例中的预览链接仅用于展示格式，实际预览请使用接口返回的完整 URL。

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "items": [
      {
        "id": 21,
        "userId": "01234567",
        "issueType": "VOICE_ROOM",
        "description": "进房后听不到声音",
        "whatsapp": "0012345678",
        "appVersion": "1.2.3",
        "platform": "ANDROID",
        "deviceModel": "SM-S928B",
        "osVersion": "15",
        "language": "ar",
        "created": "2026-12-17T10:15:30",
        "urlList": [
          "https://cdn.example.invalid/feedback/20261217/0123456789abcdef0123456789abcdef.png",
          "https://cdn.example.invalid/feedback/20261217/abcdef0123456789abcdef0123456789.mov"
        ]
      }
    ],
    "total": 1,
    "page": 1,
    "size": 20
  },
  "requestId": "feedback-list-example"
}
```

### 列表与预览

`data.items` 是当前页数组，无记录时为 `[]`。`total` 是符合条件的总条数，`page` 和 `size` 是实际页码和每页条数。

| `data.items[]` 字段 | 类型 | 展示约定 |
|---|---|---|
| `id` | integer | 反馈记录编号，可用作表格行标识 |
| `userId` | string 或 null | 有值时保留 8 位及前导零。空值显示「未登录」，不提供用户跳转 |
| `issueType` | string | 使用后台类型接口返回的中文 `label`，未匹配时显示原代码 |
| `description` | string | 以纯文本展示，保留换行，不解析 HTML |
| `whatsapp` | string 或 null | 未填写时可显示「—」。保留前导零，不转为数字 |
| `appVersion` | string 或 null | 提交反馈时的 App 版本号 |
| `platform` | string 或 null | 手机平台，`IOS` 或 `ANDROID` |
| `deviceModel` | string 或 null | 手机机型，按原文展示 |
| `osVersion` | string 或 null | 操作系统版本，保留完整版本字符串 |
| `language` | string 或 null | 提交时的客户端语言标签 |
| `created` | string | 提交时间，UTC+3，示例字符串未附时区，不能直接当成 UTC |
| `urlList` | string[] | 图片和视频的完整地址，按提交顺序排列，最多 3 项。纯文字反馈为 `[]` |

- 建议将上述五项合并在「客户端环境」列，按纯文本渲染。每个字段均可为空，缺失时显示「—」。匿名反馈也可展示设备信息，无需查询账号。列表请求及筛选条件不变。
- 遍历 `urlList`，按 URL 路径的扩展名选择预览方式。`.mp4` 和 `.mov` 使用视频播放器，其余按图片展示。浏览器无法预览时可提供打开原文件的入口。
- 直接使用返回的地址，不拼接域名，不向文件地址转发后台登录头。请勿在日志中记录附件链接。
- 超级管理员可直接查看。其他角色在角色管理中分配「用户管理 → 用户反馈」后刷新菜单和权限。无需展示审核、处理状态或回复按钮。

### 后台异常处理

| 情况 | 处理建议 |
|---|---|
| HTTP 400 / `40000` | 检查问题类型和 JSON 请求体。保留筛选条件并显示 `message` |
| HTTP 401 / `40100`、`40102`、`40103` | 清理后台登录态并返回后台登录页 |
| 列表接口 HTTP 403 / `40300` | 检查查看权限或强制改密提示。不要反复重试 |
| 单个附件链接返回 HTTP 403 | 保留列表和后台登录态，检查 CDN 对 `feedback/` 目录的分发配置 |

排查问题时提供请求路径、时间、`code` 和 `requestId`。不要将登录凭证、联系方式、反馈原文和附件链接写入日志或埋点。

## 6. 联调验收

| 操作 | 预期结果 |
|---|---|
| 机型和系统版本只传一项、都不传或传空白 | 反馈提交成功，已传的有效值正常保存，其他项为 `null` |
| 机型超过 128 个字符或系统版本超过 32 个字符 | HTTP 400 / `40000`，请检查公共请求头 |
| 登录与免登录提交时更换设备头 | 后台分别显示提交时的环境，历史空字段正常展示 |
| 分别请求两端类型接口 | App 未登录返回登录与注册，已登录返回其他 7 项，后台始终返回全部 8 项 |
| 未登录调用 `/app/feedback/submit` | HTTP 401、`40102`，即使提交登录问题也会拒绝 |
| 携带有效凭证通过免登录接口上传并提交 `LOGIN_REGISTRATION` | 成功，后台显示当前提交账号及附件 |
| 未登录调用原上传接口，即使传 `LOGIN_FEEDBACK` | HTTP 401 |
| 新接口传 `FEEDBACK`、原接口传 `LOGIN_FEEDBACK`  | HTTP 400，不上传文件 |
| 使用已登录游客提交纯文字反馈 | 后台立即查到，`whatsapp` 为 `null`，`urlList` 为 `[]` |
| 分别上传 4 个文件，任选 3 个调整顺序后提交，填写 `0012345678` | 上传均可成功，后台按提交顺序返回附件，号码保留前导零 |
| 一次提交 4 个对象键，或提交重复、不存在、其他场景的键 | 返回 `40000`，没有新增反馈。合法对象键可以重新提交 |
| 上传后隔天再提交未使用的文件 | 对象键仍可用，提交后可在后台查看 |
| 只上传未提交或从草稿移除文件 | 后台没有新增反馈，资源保留 |
| 选择空文件、超过大小限制的文件或不支持的格式 | 上传失败。其他已成功上传的文件可继续使用 |
| WhatsApp 含 `+`、空格或字母，或描述超过 500 个可见字符 | 提交失败，保留表单并提示修正 |
| 对比上传成功与后台查询返回的同一附件 | 配置相同域名时，上传返回的 `url` 与后台 `urlList` 中对应地址一致，图片和视频均可直接访问 |
| 未登录提交登录问题 | 可提交纯文字或匿名上传的 1～3 个附件，后台显示未登录。其他反馈类型返回 HTTP 401 |
| 未登录上传登录问题附件，登录后用原对象键提交同一问题 | 提交成功，记录当前账号。同一场景的附件可重复使用 |
| 普通接口 `/app/feedback/submit` 提交登录问题或后台账号缺少权限 | 前者返回 HTTP 400，后台无权限返回 HTTP 403 |
