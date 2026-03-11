# Mock 模式说明

## 问题说明

当后端 API 还未开发完成时，前端访问会报 500 错误：

```
Failed to load resource: the server responded with a status of 500 (Internal Server Error)
```

这是因为前端尝试连接 `http://localhost:8080`，但后端服务器还没有启动。

## 解决方案

本项目已经集成了 **Mock 模式**，可以在没有后端的情况下测试前端功能。

### 1. 启用 Mock 模式

打开 `src/stores/user.js` 文件，确保：

```javascript
// 是否使用 Mock 模式（当后端未启动时）
const USE_MOCK = true  // ← 设置为 true
```

### 2. Mock 账户

系统内置了三个测试账户，无需注册即可登录：

| 用户名 | 密码 | 角色 | 说明 |
|--------|------|------|------|
| admin | 123456 | 管理员 | 拥有所有权限 |
| teacher1 | 123456 | 教师 | 可以创建课程 |
| student1 | 123456 | 学生 | 可以选课学习 |

### 3. 测试登录

1. 访问 `http://localhost:5174/login`
2. 使用以上任一账户登录
3. 登录成功后会跳转到首页

### 4. 测试注册

1. 在登录页面点击"立即注册"
2. 填写注册信息
3. 选择角色（学生/教师）
4. 点击注册

**注意**：注册后会自动添加到 Mock 用户列表，刷新页面后即可使用新账户登录。

### 5. 切换真实 API

当后端开发完成后，只需将 `USE_MOCK` 设置为 `false`：

```javascript
const USE_MOCK = false  // 使用真实 API
```

并启动后端服务器：
```bash
# 根据你的后端技术栈启动服务
# 例如：npm start 或 java -jar app.jar
```

## Mock 数据说明

Mock 用户数据存储在 `src/mock/auth.js` 文件中：

```javascript
const mockUsers = [
  {
    id: 1,
    username: 'admin',
    password: '123456',
    email: 'admin@example.com',
    role: 'admin'
  },
  // ...
]
```

## 工作原理

1. **登录时**：Mock 代码检查用户名和密码是否匹配
2. **注册时**：Mock 代码将新用户添加到内存中的用户列表
3. **数据持久化**：使用 localStorage 保存登录状态和用户信息

## 当前状态

✅ **已集成 Mock 模式** - 无需后端即可测试前端功能

✅ **登录功能** - 可以使用测试账户登录

✅ **注册功能** - 可以注册新用户

✅ **权限控制** - 不同角色显示不同的菜单和功能

## 测试步骤

1. **启动前端**：
   ```bash
   npm run dev
   ```

2. **访问登录页面**：
   打开 `http://localhost:5174/login`

3. **测试登录**：
   - 用户名：`admin` / 密码：`123456` → 管理员界面
   - 用户名：`teacher1` / 密码：`123456` → 教师界面
   - 用户名：`student1` / 密码：`123456` → 学生界面

4. **测试注册**：
   - 填写新用户信息
   - 选择角色
   - 注册后使用新账户登录

5. **测试功能**：
   - 浏览课程
   - 查看个人中心
   - 测试不同角色的权限差异

## 常见问题

### Q: 为什么登录后没有看到"后台管理"菜单？

A: 只有管理员角色可以看到。请使用 `admin` / `123456` 登录。

### Q: 注册的用户信息会保存到数据库吗？

A: 目前使用 Mock 模式，用户信息保存在内存中，刷新页面后会消失。

### Q: 如何查看注册的新用户？

A: 注册成功后，新用户会自动添加到 `mockUsers` 数组中。你可以在浏览器控制台查看或修改 `src/mock/auth.js` 文件。

### Q: 后端开发完成后如何切换？

A: 只需将 `USE_MOCK` 改为 `false`，并确保后端 API 服务器正常运行。

## 项目文件位置

- Mock API 实现：`src/mock/auth.js`
- User Store：`src/stores/user.js`
- 登录页面：`src/views/Login.vue`

## 下一步

当后端 API 开发完成后：

1. 将 `USE_MOCK` 设置为 `false`
2. 启动后端服务器
3. 测试真实 API 连接
4. 部署到生产环境


