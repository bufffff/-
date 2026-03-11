# 在线学习平台 - 微服务后端

基于 Spring Boot 3.2 + Spring Cloud Gateway 的微服务架构，包含：网关、用户服务、课程服务、考试服务。

## 模块与端口

| 模块 | 端口 | 说明 |
|------|------|------|
| gateway | 8080 | API 网关，统一入口，路由到各服务 |
| user-service | 8081 | 用户与认证（登录、注册、JWT、用户信息） |
| course-service | 8082 | 课程、章节、选课、进度、笔记 |
| exam-service | 8083 | 考试、题目、成绩记录 |

## 编译

在 `backend-ms` 目录下：

```bash
mvn clean install
```

## 启动（本地开发）

**依赖**：MySQL（3306）、Redis（6379）已启动，且已执行项目根目录下 `docs/database.sql`。

按顺序在 4 个终端中执行：

```bash
# 1. 用户服务
cd user-service && mvn spring-boot:run

# 2. 课程服务
cd course-service && mvn spring-boot:run

# 3. 考试服务
cd exam-service && mvn spring-boot:run

# 4. 网关（最后启动）
cd gateway && mvn spring-boot:run
```

前端访问 `http://localhost:5173`，请求经 Vite 代理到网关 `http://localhost:8080`，由网关转发到对应服务。

## 路由规则（网关）

- `/api/auth/**`、`/api/user/**` → user-service:8081（去掉 `/api` 前缀后转发）
- `/api/courses/**`、`/api/chapters/**`、`/api/enrollments/**`、`/api/progress/**`、`/api/notes/**` → course-service:8082
- `/api/exams/**`、`/api/questions/**`、`/api/records/**` → exam-service:8083
- `/` → user-service:8081（根路径说明）

详见 `docs/微服务架构说明.md`。
