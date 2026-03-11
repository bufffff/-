# 在线学习平台 - Spring Boot 后端

技术选型：**Spring Boot** 作为后端框架，提供 RESTful API；**MySQL** 存储结构化数据；**Redis** 作为缓存提升高并发响应速度。

## 环境要求

- JDK 17+
- Maven 3.8+
- MySQL 8.0+（已创建数据库 `online_learning` 并执行 `docs/database.sql`）
- Redis 6+（可选；未安装时在 `pom.xml` 中注释掉 `spring-boot-starter-data-redis` 依赖即可启动）

## 数据库初始化

在项目根目录执行（与前端同级的 `docs/database.sql`）：

```bash
mysql -u root -p < docs/database.sql
```

或在 MySQL 客户端中执行 `docs/database.sql`。脚本会创建表并插入测试用户（admin / teacher1 / student1，密码均为 `123456`）。

## 配置

修改 `src/main/resources/application.yml`：

- **MySQL**：`spring.datasource.url`、`username`、`password`
- **Redis**（可选）：若未安装 Redis，可暂时注释 `spring-boot-starter-data-redis` 依赖或在配置中指定 `spring.data.redis.host` 为无效值并增加排除配置，避免启动报错

## 启动

```bash
cd backend-spring
./mvnw spring-boot:run
```

Windows:

```cmd
cd backend-spring
mvnw.cmd spring-boot:run
```

启动成功后，API 地址：`http://localhost:8080`。  
前端开发时通过 Vite 代理将 `http://localhost:5173/api/*` 转发到 `http://localhost:8080/*`。

## 接口说明（与前端约定）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /auth/login | 登录，请求体 `{ "username", "password" }`，返回 `{ "token", "user" }` |
| POST | /auth/register | 注册，请求体 `{ "username", "password", "email", "role?" }` |
| GET  | /auth/user | 获取当前用户，请求头 `Authorization: Bearer <token>` |

## 与前端对接

1. 前端在项目根目录 `.env` 或 `.env.development` 中设置 `VITE_USE_MOCK=false`。
2. 启动本后端（端口 8080）。
3. 启动前端 `npm run dev`（端口 5173），登录时请求会通过代理访问后端，实现连接数据库后的真实登录与用户信息。
