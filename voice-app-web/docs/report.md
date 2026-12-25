# 举报功能前端对接文档

[App 举报](#app-举报) · [系统受理回执](#系统受理回执) · [运营后台](#运营后台) · [异常处理](#异常处理)

App 从入口确定举报对象，用户选择原因、填写说明、上传证据后提交。提交成功立即提示，受理回执通过现有 WebSocket 单独送达。运营后台查看快照和证据后，点击「处理完成」即可结案。

## 接口速查

测试环境为 `https://api-test.aerynlabs.com`。下表均为 **POST**，路径已含应用前缀。有请求体时默认使用 `application/json`，上传文件使用 `multipart/form-data`。

| 使用端 | 操作 | 完整路径 | 请求 | 成功时的 `data` |
|---|---|---|---|---|
| App | 获取原因 | `/app/report/reason-types` | 无请求体 | 原因数组 |
| App | 上传文件 | `/app/media/images/upload?scene=REPORT` | 单个 `file` | `objectKey`、`url` |
| App | 提交举报 | `/app/report/submit` | 见下方入口表和表单 | `null` |
| 后台 | 获取原因 | `/admin/user/report/reason-types` | 无请求体 | 原因数组 |
| 后台 | 查询列表 | `/admin/user/report/list` | 分页及筛选条件 | `items`、`total`、`page`、`size` |
| 后台 | 查看详情 | `/admin/user/report/detail` | `{"id":"31"}` | 记录、快照和证据 |
| 后台 | 处理完成 | `/admin/user/report/handle` | 必填 `id`，可选 `remark` | `null` |

HTTP 2xx 且 `code = 0` 表示成功。提交举报和处理完成使用相同的成功响应，其他接口下文只展示 `data` 中的内容。

```json
{"code":0,"message":"ok","data":null,"requestId":"req-1"}
```

## App 举报

登录游客和正式账号都可以举报。三个接口沿用 [App 公共请求头](token-auth.md)。以下示例中的 `X-Device-Model` 和 `X-OS-Version` 均可省略。

```http
Authorization: Bearer {accessToken}
X-Device-Id: {deviceId}
X-App-Version: 1.0.0
X-Platform: IOS
X-Device-Model: iPhone 15 Pro
X-OS-Version: 18.2.1
Accept-Language: zh-CN
```

`X-Platform` 取 `IOS` 或 `ANDROID`。中文语言标签（如 `zh-CN`）返回中文原因及回执，其他语言返回英文。

### 入口与目标

入口统一显示 **Report**。本人资料、本人发布的动态、评论、回复、消息和自己拥有的房间隐藏该入口。举报房间语音问题走房间顶部菜单，可附录屏，平台不提供历史语音回放。

从入口设置 `source`，按下表补齐对应字段。`targetType` 由服务端根据入口确定，供后台展示。编号均按字符串传递，8 位用户号和 7 位房间号保留前导零。

| 入口 | 提交的 `source` | 对应 `targetType` | 除表单外需要提交的字段 |
|---|---|---|---|
| 动态卡片更多菜单 | `MOMENT_CARD` | `MOMENT` | `targetId` 填动态 ID |
| 长按评论或回复 | `MOMENT_COMMENT` | `MOMENT_COMMENT` | `targetId` 填选中的评论或回复 ID |
| 房间顶部更多菜单 | `ROOM_MENU` | `ROOM` | `targetId` 填房间号 |
| 房间用户资料卡 | `ROOM_USER_CARD` | `USER` | `targetId` 填用户号，`roomNo` 填房间号 |
| 个人主页更多菜单 | `USER_PROFILE` | `USER` | `targetId` 填用户号 |
| 私聊用户资料 | `PRIVATE_CHAT_USER` | `USER` | `targetId` 填用户号 |
| 长按公屏消息 | `ROOM_MESSAGE` | `ROOM_MESSAGE` | `roomNo`、`targetUserId`、`messageType`、`messageContent` |
| 长按私聊消息 | `PRIVATE_MESSAGE` | `PRIVATE_MESSAGE` | `targetUserId`、`messageType`、`messageContent` |

**单条消息**取所选消息的发送人用户号 `targetUserId` 和原始内容。无需消息 ID、`targetId` 或整段会话。原文只读，用户说明单独填入 `details`。

| `messageType` | `messageContent` |
|---|---|
| `TEXT` | 非空消息原文，保留原始空格和换行 |
| `IMAGE` | 将消息原图按 `REPORT` 单独上传，填返回的图片 `objectKey`。原图属于消息快照，额外证据仍可提交 3 个 |

### 原因与表单

进入表单调用 `POST /app/report/reason-types`。所有对象共用同一组原因。每项形如 `{"reasonType":"FRAUD","label":"诈骗及欺诈"}`，显示 `label`，提交 `reasonType`。

| reasonType | 中文 | English |
|---|---|---|
| `SEXUAL_CONTENT` | 色情及不雅内容 | Sexual or Inappropriate Content |
| `HARASSMENT` | 骚扰、辱骂及歧视 | Harassment, Abuse or Discrimination |
| `VIOLENCE` | 暴力及威胁 | Violence or Threats |
| `FRAUD` | 诈骗及欺诈 | Fraud or Scam |
| `SPAM` | 垃圾信息及广告 | Spam or Advertising |
| `IMPERSONATION` | 冒充他人 | Impersonation |
| `OFFICIAL_IMPERSONATION` | 冒充官方 | Impersonating the Platform or Official Staff |
| `PRIVACY_VIOLATION` | 侵犯隐私 | Privacy Violation |
| `CHILD_SAFETY` | 未成年人安全问题 | Child Safety Concerns |
| `OTHER` | 其他 | Other |

| 提交字段 | 类型 | 规则 |
|---|---|---|
| `source` | string | 必填，按入口自动带入 |
| `reasonType` | string | 必填，单选 |
| `details` | string | 补充说明，去掉首尾空白后最多 500 个可见字符。选 `OTHER` 时必填，其余选填 |
| `objectKeys` | string[] | 选填，按选择顺序提交图片和视频对象键，合计最多 3 项，不能重复。无附件时可省略或传 `[]` |

举报人由登录身份确定。表单不收集联系方式。

### 上传证据

`POST /app/media/images/upload?scene=REPORT`

每次提交一个表单字段 `file`。单文件最大 **50 MiB**，整个请求最大 52 MiB。支持 JPEG、PNG、WebP、HEIC 等现有图片格式（不含 SVG）以及 MP4、MOV。举报图片和视频均免审核，上传成功后可直接提交。

```json
{
  "objectKey": "report/20261222/0123456789abcdef0123456789abcdef.mp4",
  "url": "https://cdn.example.com/report/20261222/0123456789abcdef0123456789abcdef.mp4"
}
```

- `url` 为普通 CDN 地址，可直接展示。提交时只用本次 `REPORT` 场景返回的 `objectKey`。若 `url` 为空，可保留本地文件供预览。
- 支持预览和移除附件，达到 3 个隐藏添加入口。上传失败保留已选内容，重试失败项。
- 所有选中文件都上传成功后再提交。请求期间禁用提交按钮，失败时保留表单和已上传的对象键。请求超时后避免自动重发，以免生成重复举报。

### 提交举报

`POST /app/report/submit`

举报动态并附录屏。

```json
{
  "source": "MOMENT_CARD",
  "targetId": "100086",
  "reasonType": "SPAM",
  "details": "发布广告",
  "objectKeys": ["report/20261222/0123456789abcdef0123456789abcdef.mp4"]
}
```

举报房间公屏中的单条文字。

```json
{
  "source": "ROOM_MESSAGE",
  "roomNo": "0123456",
  "targetUserId": "12345678",
  "messageType": "TEXT",
  "messageContent": "选中的消息原文",
  "reasonType": "HARASSMENT"
}
```

举报私聊中的单张图片。

```json
{
  "source": "PRIVATE_MESSAGE",
  "targetUserId": "12345678",
  "messageType": "IMAGE",
  "messageContent": "report/20261222/0123456789abcdef0123456789abcdef.png",
  "reasonType": "OTHER",
  "details": "请核实图片内容"
}
```

收到成功响应后关闭表单并提示 **Report submitted successfully.** 无需等待 WebSocket，也无需在本地再生成一条系统消息。

## 系统受理回执

复用现有 `wss://api-test.aerynlabs.com/ws/presence` 长连接，握手使用 `Authorization: Bearer {accessToken}`。无需新建连接、订阅或轮询。

举报和所选附件提交成功后，服务端仅向举报人发送受理回执。中文示例如下。

```json
{
  "type": "report_received",
  "eventId": "817",
  "content": "我们已收到您的举报，感谢您为维护平台秩序做出的努力。我们会在24小时内尽快处理。"
}
```

1. 按当前账号和字符串 `eventId` 去重，将 `content` 原样保存到系统消息。`eventId` 是回执事件号。
2. 保存成功后回送下面的确认帧，使用收到的 `eventId`。已保存的重复事件也要确认，界面只展示一次。
3. 重连后服务端在 `hello` 之后逐条补发未确认的回执。确认帧独立于正常心跳。

```json
{"type":"report_ack","eventId":"817"}
```

回执仅表示平台收到举报。App 不展示处理进度、最终结果或举报历史。

## 运营后台

菜单为「用户管理 → 举报管理」，路由 `/user/report`，组件 `user/report/index`。所有后台接口使用 `Authorization: Bearer {token}`，时间按 UTC+3 展示。

| 权限 | 页面操作 |
|---|---|
| `user:report:list` | 进入页面、加载原因、查询列表、查看详情 |
| `user:report:handle` | 对待处理记录执行「处理完成」 |

### 原因和列表

`POST /admin/user/report/reason-types` 无请求体，返回与 App 相同的原因编码，`label` 为中文。选择「全部」时省略 `reasonType`。

`POST /admin/user/report/list` 仅按举报人用户号和举报原因精确筛选。无条件查询传 `{}`，切换条件时重置到第一页。`page` 默认 1，`size` 默认 20，最多 100。列表按提交时间正序排列，同一时间按举报编号正序。

```json
{
  "page": 1,
  "size": 20,
  "reporterUserId": "01234567",
  "reasonType": "SPAM"
}
```

返回的 `data` 示例

```json
{
  "page": 1,
  "size": 20,
  "total": 1,
  "items": [
    {
      "id": "31",
      "reporterUserId": "01234567",
      "targetUserId": "12345678",
      "source": "MOMENT_CARD",
      "sourceName": "动态卡片",
      "targetType": "MOMENT",
      "targetTypeName": "动态",
      "targetId": "100086",
      "reasonType": "SPAM",
      "reasonName": "垃圾信息及广告",
      "details": "发布广告",
      "status": "PENDING",
      "statusName": "待处理",
      "created": "2026-12-22T10:15:00",
      "handlerId": null,
      "handledAt": null
    }
  ]
}
```

- `id` 为举报记录编号，按字符串保存，查看详情和处理时使用这个字段。`targetId` 为被举报对象的业务编号，单条消息举报时为空。
- `reporterUserId` 为举报人用户号。`targetUserId` 为被举报人用户号，举报房间时为空，房主号见详情的 `contentSnapshot.ownerUserId`。
- `created` 为提交时间。完成后 `handlerId` 为后台处理人员主键，`handledAt` 为处理时间。

### 查看详情

`POST /admin/user/report/detail`

```json
{"id":"31"}
```

`data` 包含列表单条记录的全部字段，另有 `modified`（更新时间）、`handleRemark`（内部备注）、`attachments`（补充证据）和 `contentSnapshot`（提交时的内容快照）。以下仅展示详情增加的字段。

```json
{
  "modified": "2026-12-22T10:15:00",
  "handleRemark": null,
  "attachments": [
    {
      "objectKey": "report/20261222/0123456789abcdef0123456789abcdef.mp4",
      "url": "https://cdn.example.com/report/20261222/0123456789abcdef0123456789abcdef.mp4",
      "contentType": "video/mp4"
    }
  ],
  "contentSnapshot": {
    "origin": "SERVER",
    "momentId": "100086",
    "userId": "12345678",
    "content": "示例动态正文",
    "imageKeys": [],
    "imageUrls": []
  }
}
```

`attachments` 按提交顺序返回，无证据时为 `[]`。根据 `contentType` 展示图片或播放视频，直接使用返回的 CDN 地址 `url`。消息原图单独使用 `contentSnapshot.contentUrl`。文字按纯文本展示。

| `targetType` | `contentSnapshot` 字段 |
|---|---|
| `USER` | `userId`、`nickname`、`avatarKey/avatarUrl`、`backgroundKey/backgroundUrl`、`introduction`、`gender`，房间资料卡还含 `roomNo` |
| `MOMENT` | `momentId`、`userId`、`content`、`imageKeys`、`imageUrls` |
| `MOMENT_COMMENT` | `commentId`、`momentId`、`userId`、`content`、`parentId`、`replyToUserId` |
| `ROOM` | `roomNo`、`ownerUserId`、`name`、`coverKey/coverUrl`、`introduction`、`announcement` |
| `ROOM_MESSAGE`、`PRIVATE_MESSAGE` | `userId`、`messageType`、`content`，公屏还含 `roomNo`。图片的 `content` 为原图对象键，使用 `contentUrl` 查看 |

快照中无值字段可省略。`origin=SERVER` 表示服务端取证，`origin=CLIENT` 表示消息内容和发送人由客户端提供，需客服结合证据人工核实。语音问题仅查看用户主动上传的证据，无历史语音可回放。

### 处理完成

**仅对 `status = PENDING` 且有 `user:report:handle` 权限的记录显示「处理完成」。** 页面只需提供可选的内部备注输入框。`COMPLETED` 表示已完成，记录只读。

`POST /admin/user/report/handle`

```json
{
  "id": "31",
  "remark": "已核实并处理"
}
```

- `id` 必填，`remark` 可省略。只传 `{"id":"31"}` 也可直接完成。处理状态、处理人、处理时间均由服务端填写。
- 提交期间禁用按钮。成功后关闭弹窗、刷新列表和已打开的详情，展示 `statusName` 和 `handleRemark`。
- 多人同时处理时仅首次成功。收到 `40900` 时提示记录不存在或已处理，刷新列表，不自动重试。
- 处理仅作内部登记。需要处罚时使用现有管理功能独立操作，举报人不会收到处理结果通知。

## 异常处理

| 业务码 | 建议操作 |
|---|---|
| `40000` | 按 `message` 检查入口参数、说明和附件。保留表单，允许修正后重试 |
| `401xx` | 按对应端现有登录流程恢复会话 |
| `40300` | 当前账号无操作权限，刷新权限并隐藏对应入口 |
| `40400` | 举报对象或记录已不存在，提示用户并刷新来源页面 |
| `40900` | 后台处理冲突，刷新列表和详情 |
| `40901` | 操作繁忙，保留已填写内容，稍后重试 |

排查问题时提供 `requestId`，避免将私聊原文、截图、录屏及文件地址写入日志。
