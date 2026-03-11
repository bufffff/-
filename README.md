# 在线学习平台

基于 Vue 3 + Vite 构建的现代化在线学习平台，采用前后端分离架构，支持课程管理、在线学习、测试评估、实时互动等功能。

## 项目概述

本项目旨在设计并实现一个功能完善的在线学习平台，为学生和教师提供优质的数字化教学环境。

### 核心功能模块

1. **用户与权限管理** - 支持学生、教师、管理员三类角色的注册、登录与权限控制
2. **课程中心** - 课程创建、浏览、搜索、选课等完整课程管理
3. **在线学习** - 视频点播、学习进度跟踪、断点续看
4. **在线测试** - 试题库管理、自动组卷、自动判卷、成绩反馈
5. **实时互动答疑** - WebSocket 实时通讯、课程讨论区、一对一答疑
6. **学习辅助** - 笔记功能、学习数据统计、个人中心
7. **后台管理** - 用户管理、课程审核、系统监控

## 技术栈

### 前端技术
- **Vue 3** - 渐进式 JavaScript 框架
- **Vite** - 下一代前端构建工具
- **Vue Router** - 官方路由管理器
- **Pinia** - 状态管理
- **Element Plus** - UI 组件库
- **Axios** - HTTP 请求库

### 后端技术
- **Spring Boot** - RESTful API（见 `backend-spring/`）
- **Node.js** - 辅助接口或 WebSocket（见 `backend/`、`server/ws-server.js`）
- **MySQL** - 关系型数据库，表结构见 `docs/database.sql`
- **Redis** - 缓存（可选），配置见 `backend-spring` 的 `application.yml`
- **WebSocket** - 实时答疑与即时通讯，运行 `npm run ws` 启动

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
├── index.html           # HTML 模板
├── vite.config.js       # Vite 配置文件
└── package.json         # 项目配置
```

## 快速开始

### 安装依赖

```bash
npm install
```

### 启动开发服务器（仅前端，Mock 数据）

```bash
npm run dev
```

访问 `http://localhost:5173`。默认使用 Mock 登录（无需后端）。

### 连接后端与数据库（最终效果）

1. 初始化 MySQL：执行 `docs/database.sql` 创建库表及测试账号（admin / teacher1 / student1，密码 123456）。
2. 启动 Spring Boot：`cd backend-spring && ./mvnw spring-boot:run`（端口 8080）。
3. 关闭前端 Mock：在 `.env.development` 中设置 `VITE_USE_MOCK=false`。
4. 启动前端：`npm run dev`，使用上述账号登录即可走真实接口与数据库。

详见 **`docs/技术选型与对接说明.md`**。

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
- ✨ 响应式设计，支持移动端
- 📚 完整的课程管理系统
- 🎥 视频在线播放与进度跟踪
- 📝 在线测试与自动判卷
- 💬 实时互动答疑
- 📊 数据可视化与统计分析
- 🔒 安全的用户认证与权限控制

## 开发计划

### 已完成
- [x] 项目基础架构搭建
- [x] 路由配置与权限控制
- [x] 用户认证模块
- [x] 课程中心页面
- [x] 在线学习页面框架
- [x] 在线测试页面框架
- [x] 个人中心页面
- [x] 后台管理框架

### 待完成
- [ ] 课程/进度/测试等接口在 Spring Boot 中的完整实现
- [ ] 视频播放器与 CDN 集成
- [ ] 单元测试与集成测试
- [ ] 生产环境部署与性能优化

## 系统设计

### 架构设计
采用前后端完全分离的架构，前端负责用户交互，后端提供 RESTful API 接口。

### 数据库设计
包含用户表、课程表、章节表、视频表、试题表、笔记表、消息表等核心数据表。

### 安全设计
- JWT 用户认证
- 接口权限控制
- SQL 注入防护
- XSS 攻击防护

## 贡献指南

欢迎提交 Issue 和 Pull Request！

## 许可证

MIT

