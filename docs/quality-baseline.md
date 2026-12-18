# 质量基线

2026-12-08。本文件只记录现状。重复实现、超长方法、架构和并发问题没有改。

本地命令使用 JDK 21.0.13.1 与 Maven 3.9.11。`mvn -B verify` 通过。测试失败均为 0：`voice-app-service` 3 个，`voice-app-web` 8 个（含 `ControllerArchitectureTest`）。`voice-app-base` 没有测试。

这次 verify 解析的是本机已经安装的 `voice-core` 构件，没有在 core 通过之后再执行 `mvn -B install`。

## 门禁

`verify` 上挂着 Checkstyle 10.21.4、PMD 7.7.0（含 CPD，最少 100 个 token）、SpotBugs 4.9.3。属性 `quality.enforce` 默认为 `true`。

存量违规按下面的粒度写入基线，规则本身开着。新文件没有对应条目。

| 工具 | 基线粒度 | 本仓库条目 |
|---|---|---|
| Checkstyle | 文件 + 检查 | 24 |
| PMD | 全类名 + 规则 | 3 个类，4 条违规 |
| CPD | 一组重复文件 | 0。100 token 下没有重复 |
| SpotBugs | 类 + 缺陷模式 | 0 |

引入基线前，Checkstyle 43 条：`JavadocVariable` 29，`MissingJavadocMethod` 13，`ConstantName` 1。SpotBugs 0 条。

旧文件上同一检查或同一规则的新增违规仍被豁免。

Checkstyle 10.21.4 的 `JavadocVariable` 不接受记录组件这个 token，记录组件的字段注释没有被这条规则检查。

SpotBugs 4.9 的 `Annotation` 过滤只认类上的注解。Lombok 把 `lombok.Generated` 标在方法上，所以 `EI_EXPOSE_REP`、`EI_EXPOSE_REP2` 按 `get`/`set`/`is` 方法名排除。手写的同名访问器也不会被这两条规则拦住。本仓库当前没有因此需要写入类基线的缺陷。

ArchUnit 只断言：`@RestController` 的公开方法不把 `dataobject` 当作参数或返回类型（含泛型）。`ControllerArchitectureTest` 通过。

## 重复实现

CPD（100 token）为 0。按去掉空行和注释后的 12 行窗口扫描，`MediaFacade` 与 `voice-admin` 的 `AdminMediaServiceImpl` 有 7 段重叠。两边都是：校验空文件、读字节、按场景上传、记下资源、返回对象键和地址。读失败时都抛出 `BizException`，而且没有带上 `IOException`（PMD `PreserveStackTrace`，`MediaFacade` 第 58 行）。这次没有抽公共实现。

## 超长方法与复杂度

PMD 的 `NcssCount`（方法默认阈值 100）没有违规。按花括号扫描、签名行带访问修饰符的方法，没有达到 40 行的。

`LoginFilter` 一处方法圈复杂度超过 PMD 默认阈值，已进基线。

`ErrorCode` 一类字段名和访问器同名的 PMD 违规有 2 条，已进基线。

## 架构

`ControllerArchitectureTest` 通过：Controller 的公开方法没有把 `dataobject` 暴露成对外模型。

Controller 仍只做入参、OpenAPI 和 `ApiResponse`。`MediaFacade` 把上传请求转成 Core 命令。登录、跨域、客户端头过滤器留在本仓库。没有把这些过滤器和后台的过滤器合并。

## 并发

`LoginContext`、`ClientContext` 使用 `ThreadLocal` 保存当前请求的账号和客户端头，请求结束时清掉。这次没有改清理时机。

基线里没有 Redis `KEYS`、`FLUSHDB`、`FLUSHALL`。

## 未解决

- `MediaFacade` 与后台 `AdminMediaServiceImpl` 的上传步骤仍然各写一份。
- `MediaFacade` 读文件失败时丢掉了原始 `IOException`。
- `LoginFilter` 的圈复杂度仍超过默认阈值。
- 过滤器、启动类上缺的字段和方法注释，以及 `log` 的命名，留在 Checkstyle 基线里。
- 记录组件字段注释不在 Checkstyle 的检查范围内。
