# 系统设计文档

## 1. 系统架构设计

### 1.1 整体架构

本系统采用前后端完全分离的架构，前端使用 Vue 3 + Vite，后端提供 RESTful API 接口。

```
┌─────────────┐      HTTP/WebSocket       ┌─────────────┐
│  Vue 3 前端  │ ───────────────────────→ │  后端 API   │
│             │ ←─────────────────────── │             │
└─────────────┘                          └─────────────┘
                                                    │
                                                    ├─→ MySQL 数据库
                                                    ├─→ Redis 缓存
                                                    └─→ WebSocket 服务器
```

### 1.2 技术架构

**前端技术栈：**
- Vue 3（Composition API）
- Vite（构建工具）
- Vue Router（路由管理）
- Pinia（状态管理）
- Element Plus（UI组件库）
- Axios（HTTP请求）

**后端技术栈（计划）：**
- Spring Boot / Node.js
- MySQL（关系型数据库）
- Redis（缓存）
- WebSocket（实时通信）

## 2. 功能模块设计

### 2.1 用户与权限管理模块

**功能描述：**
- 用户注册、登录、登出
- 三种角色：学生、教师、管理员
- JWT 认证机制
- 路由权限控制

**关键接口：**
- POST /api/auth/register - 用户注册
- POST /api/auth/login - 用户登录
- GET /api/auth/user - 获取用户信息
- POST /api/auth/logout - 退出登录

### 2.2 课程中心模块

**功能描述：**
- 课程浏览、搜索、筛选
- 课程详情查看
- 选课/退课功能
- 课程分类管理

**关键接口：**
- GET /api/courses - 获取课程列表
- GET /api/courses/:id - 获取课程详情
- POST /api/courses/:id/enroll - 选课
- POST /api/courses/:id/unenroll - 退课

### 2.3 在线学习与进度跟踪模块

**功能描述：**
- 视频在线播放
- 播放进度实时保存
- 清晰度切换
- 断点续看
- 学习进度可视化

**关键接口：**
- GET /api/videos/:id/url - 获取视频播放地址
- POST /api/progress - 保存学习进度
- GET /api/progress/:courseId - 获取学习进度

**实现要点：**
- 使用第三方视频播放器（如 video.js）
- 使用 throttle 防抖技术，避免频繁提交进度
- 使用 LocalStorage 作为本地缓存

### 2.4 在线测试与评估模块

**功能描述：**
- 教师端：试题管理、试卷组卷、测试发布
- 学生端：在线答题、自动交卷
- 系统自动判卷
- 成绩统计与反馈

**关键接口：**
- GET /api/exams - 获取测试列表
- GET /api/exams/:id - 获取测试详情
- POST /api/exams/:id/start - 开始测试
- POST /api/exams/submit - 提交答案
- GET /api/exams/:id/result - 获取测试结果

### 2.5 实时互动答疑模块

**功能描述：**
- WebSocket 实时通信
- 课程公共讨论区
- 一对一即时通讯
- 消息历史记录

**关键接口：**
- GET /api/messages - 获取消息列表
- POST /api/messages - 发送消息
- WebSocket: ws://host/ws/:userId - WebSocket 连接

**实现要点：**
- 使用 Socket.io 或原生 WebSocket
- 心跳检测保持连接
- 消息队列处理离线消息

### 2.6 学习辅助与个人中心模块

**功能描述：**
- 视频时间点笔记
- 个人学习数据统计
- 课程收藏
- 学习报告生成

**关键接口：**
- GET /api/notes - 获取笔记列表
- POST /api/notes - 创建笔记
- PUT /api/notes/:id - 更新笔记
- DELETE /api/notes/:id - 删除笔记
- GET /api/user/statistics - 获取学习统计

### 2.7 后台管理模块

**功能描述：**
- 用户管理（审核、禁用）
- 课程审核与发布
- 系统监控
- 数据统计分析

**关键接口：**
- GET /api/admin/users - 获取用户列表
- PUT /api/admin/users/:id - 更新用户状态
- GET /api/admin/courses - 获取待审核课程
- GET /api/admin/statistics - 获取系统统计

## 3. 数据库设计

详见 [database-design.md](./database-design.md)

## 4. 安全设计

### 4.1 认证与授权

**JWT 认证：**
- 用户登录后，后端生成 JWT Token
- 前端将 Token 存储于 LocalStorage
- 每次请求在 Header 中携带 Token
- 后端验证 Token 有效性

**权限控制：**
- 路由级别权限控制
- 接口级别权限验证
- 角色基础访问控制（RBAC）

### 4.2 安全防护

- SQL 注入防护：使用参数化查询
- XSS 攻击防护：输入输出转义
- CSRF 防护：使用 Token 验证
- 密码加密：使用 BCrypt 加密算法
- HTTPS 传输：生产环境启用 HTTPS

## 5. 性能优化策略

### 5.1 前端优化

- 组件懒加载
- 路由懒加载
- 图片懒加载
- 虚拟滚动（长列表）
- 防抖与节流

### 5.2 后端优化

- 数据库索引优化
- Redis 缓存热点数据
- 分页查询
- 数据库连接池
- API 响应压缩

### 5.3 视频优化

- CDN 分发
- 多码率自适应
- 视频切片（HLS）
- 预加载策略

## 6. 部署方案

### 6.1 前端部署

- 使用 Nginx 作为静态文件服务器
- 配置 Gzip 压缩
- 配置缓存策略
- 配置 HTTPS

**Nginx 配置示例：**
```nginx
server {
    listen 80;
    server_name example.com;
    
    location / {
        root /var/www/html;
        try_files $uri $uri/ /index.html;
    }
}
```

### 6.2 后端部署

- 使用 Nginx 作为反向代理
- 使用 PM2 管理 Node.js 进程
- 或使用 Docker 容器化部署

## 7. 系统测试

### 7.1 测试策略

**功能测试：**
- 单元测试（关键业务逻辑）
- 集成测试（接口测试）
- E2E 测试（关键用户流程）

**性能测试：**
- 并发压力测试
- 视频加载性能测试
- WebSocket 连接稳定性测试

**安全测试：**
- SQL 注入测试
- XSS 攻击测试
- 权限验证测试

### 7.2 测试工具

- 单元测试：Jest, Vitest
- 接口测试：Postman, Apifox
- E2E 测试：Cypress, Playwright
- 性能测试：JMeter, LoadRunner

## 8. 项目文件说明

### 8.1 前端目录结构

```
src/
├── api/              # API 接口定义
├── components/       # 公共组件
├── layouts/         # 布局组件
├── router/          # 路由配置
├── stores/          # 状态管理
├── views/           # 页面组件
├── utils/           # 工具函数
└── assets/          # 静态资源
```

### 8.2 后端目录结构（计划）

```
backend/
├── controller/      # 控制器
├── service/         # 业务逻辑
├── model/          # 数据模型
├── middleware/     # 中间件
├── config/         # 配置文件
├── utils/          # 工具函数
└── routes/         # 路由
```

## 9. 项目里程碑

- [x] 前端基础架构搭建
- [x] 路由与权限管理
- [x] 用户认证模块
- [x] 核心页面框架
- [ ] 后端 API 开发
- [ ] 数据库实现
- [ ] WebSocket 实现
- [ ] 视频播放集成
- [ ] 系统测试
- [ ] 部署上线

## 10. 参考资料

- [Vue 3 官方文档](https://cn.vuejs.org/)
- [Element Plus 文档](https://element-plus.org/)
- [Spring Boot 官方文档](https://spring.io/projects/spring-boot)
- [WebSocket 协议](https://tools.ietf.org/html/rfc6455)

