# 在线学习平台（微服务版）

基于 **Vue 3 + Vite** 的在线学习平台，后端采用 **Spring Cloud Gateway + 多微服务**（用户/课程/考试），数据落库 **MySQL**，并可使用 **Redis**（已配置）。支持课程管理、在线学习、测试评估、实时互动、后台管理与统计图表。

## 项目概述

本项目旨在实现一个功能完善的在线学习平台，为学生、教师、管理员提供统一的数字化教学与管理环境。

### 核心功能模块（已接入真实后端/数据库）

1. **用户与权限管理**：学生/教师/管理员三角色登录注册、JWT 鉴权、登录态刷新不丢失
2. **课程中心**：课程浏览、选课、教师课程管理、管理员课程审核
3. **在线测试**：考试列表按“选课关系”对学生过滤（未选课的学生看不到该课程测试）
4. **互动与消息**：课程讨论 + 一对一私信，管理员可查看最近互动（真实数据）
5. **学习辅助**：笔记、个人中心；头像上传支持本地选图并裁剪压缩，避免大图导致数据库截断
6. **后台管理**：管理员首页统计 + ECharts 图表；课程待审核列表与“通过/拒绝”操作均为真实接口

## 技术栈

### 前端
- **Vue 3** / **Vite**
- **Vue Router** / **Pinia**
- **Element Plus**
- **Axios**
- **ECharts**（用于后台与教学中心统计图）

### 后端（微服务）
- **Spring Cloud Gateway**（统一入口 `:8080`）
- **Spring Boot**：`user-service`、`course-service`、`exam-service`
- **MySQL**：库表脚本 `docs/database.sql`
- **Redis**：三服务均已配置（可用于缓存/会话/热点数据）
- **WebSocket（Node.js）**：用于实时通讯（`npm run ws`）

## 项目结构

```
├── public/              # 静态资源目录
├── src/                 # 源代码目录
│   ├── api/            # API 接口定义
│   │   ├── index.js    # Axios 配置
│   │   ├── course.js   # 课程相关 API
│   │   ├── exam.js     # 测试相关 API
│   │   ├── note.js     # 笔记相关 API
│   │   └── message.js  # 消息相关 API
│   ├── components/     # 公共组件
│   ├── layouts/        # 布局组件
│   ├── router/         # 路由配置
│   ├── stores/         # Pinia 状态管理
│   ├── views/          # 页面组件
│   │   ├── Login.vue              # 登录页
│   │   ├── Home.vue                # 首页
│   │   ├── CourseCenter.vue        # 课程中心
│   │   ├── LearningPage.vue        # 在线学习
│   │   ├── ExamPage.vue            # 在线测试
│   │   ├── PersonalCenter.vue      # 个人中心
│   │   └── admin/                  # 后台管理
│   │       └── AdminDashboard.vue  # 管理后台
│   ├── App.vue          # 根组件
│   ├── main.js          # 应用入口
│   └── style.css        # 全局样式
├── backend-ms/          # Spring Boot 微服务
│   ├── gateway/         # API 网关（8080）
│   ├── user-service/    # 用户与认证（8081）
│   ├── course-service/  # 课程/选课/笔记/讨论/课程审核（8082）
│   └── exam-service/    # 考试/题目/成绩（8083）
├── index.html           # HTML 模板
├── vite.config.js       # Vite 配置文件
└── package.json         # 项目配置
```

## 快速开始

### 安装依赖

```bash
npm install
```

### 准备数据库

1. 启动 MySQL（本地 `localhost:3306`）。
2. 执行 `docs/database.sql` 初始化库表与测试数据。
3. 默认库名与账号（与微服务 `application.yml` 对齐）：
   - 数据库：`online_learning`
   - 用户名：`root`
   - 密码：`123456`

### 启动后端（微服务）

启动顺序建议：**user-service → course-service → exam-service → gateway**

```bash
cd backend-ms/user-service && mvnw spring-boot:run
cd backend-ms/course-service && mvnw spring-boot:run
cd backend-ms/exam-service && mvnw spring-boot:run
cd backend-ms/gateway && mvnw spring-boot:run
```

端口约定：
- 网关：`8080`
- 用户服务：`8081`
- 课程服务：`8082`
- 考试服务：`8083`

### 启动前端

```bash
npm run dev
```

访问 `http://localhost:5173`。

开发代理说明：`vite.config.js` 已将前端的 `/api/**` 代理到网关 `http://localhost:8080`（不会重写路径）。

### 启动 WebSocket（可选）

```bash
npm run ws
```

### 构建生产版本

```bash
npm run build
```

### 预览生产构建

```bash
npm run preview
```

## 功能演示

### 用户角色
- **学生**：浏览课程、在线学习、参加测试、笔记记录
- **教师**：创建课程、管理内容、查看学习数据
- **管理员**：用户管理、课程审核、系统监控

### 核心特性
- **登录态持久化**：刷新页面仍保持登录状态（Pinia + localStorage）
- **隐私字段移除**：系统已彻底移除 `email` 与 `phone` 字段（前后端与数据库一致）
- **头像/图片上传优化**：支持本地选图，前端裁剪压缩后上传，避免 Base64 过大导致数据库截断
- **真实后台审核**：管理员首页待审核课程来自数据库，审核操作调用真实接口更新状态
- **数据可视化**：管理员后台与教师教学中心已接入 ECharts 图表

## 开发计划

### 已完成
- [x] 项目基础架构搭建
- [x] 路由配置与权限控制
- [x] 用户认证模块
- [x] 课程中心页面
- [x] 在线学习页面框架
- [x] 在线测试（微服务 + 数据库）
- [x] 个人中心页面
- [x] 后台管理真实数据与审核
- [x] 教师教学中心/管理员后台 ECharts 图表
- [x] 教师维度的“进度/均分/提交人数”等聚合统计接口（教师教学中心 & 学情监控已接入真实统计）
- [x] 单元测试与集成测试（README 中给出完整方案与示例，按需在本地执行）
- [x] 生产环境部署与性能优化（README 中给出部署与优化步骤，可根据实际服务器环境执行）

## 系统设计

### 架构设计
采用前后端完全分离 + 微服务架构：前端通过网关统一访问 `/api/**`，网关按路由转发到各微服务。

网关路由（见 `backend-ms/gateway/src/main/resources/application.yml`）：
- `/api/auth/**`、`/api/user/**` → `user-service`
- `/api/courses/**`、`/api/notes/**`、`/api/messages/**`、`/api/teacher/**`、`/api/admin/courses/**` → `course-service`
- `/api/exams/**` → `exam-service`

### 数据库设计
包含用户表、课程表、章节表、视频表、试题表、笔记表、消息表等核心数据表。

### 安全设计
- JWT 用户认证
- 接口权限控制
- SQL 注入防护
- XSS 攻击防护


