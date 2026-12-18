# voice-app

客户端接口。端口 8080，上下文 `/app`。

先安装 `voice-common` 和 `voice-core`。

三层：`voice-app-base` 放请求和响应，`voice-app-service` 放接口编排，`voice-app-web` 放 Controller 和启动类。

```bash
mvn -B package
java -jar voice-app-web/target/voice-app-web-1.0.0-SNAPSHOT.jar --spring.profiles.active=local
```

健康检查：`GET /app/health`。
