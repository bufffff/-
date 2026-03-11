# 后端服务器说明

## 快速启动

### 1. 安装依赖

```bash
cd backend
npm install
```

### 2. 配置数据库

修改 `index.js` 中的数据库配置：

```javascript
const db = mysql.createPool({
  host: 'localhost',
  user: 'root',
  password: 'your_password',  // 修改为你的 MySQL 密码
  database: 'online_learning'
})
```

### 3. 初始化数据库

```bash
# 在项目根目录执行
mysql -u root -p < docs/database.sql
```

### 4. 启动服务器

```bash
npm start
```

或使用开发模式（自动重启）：

```bash
npm run dev
```

启动成功后你会看到：

```
✅ 数据库连接成功
🚀 后端服务器已启动
📡 地址: http://localhost:8080
📝 API 路径: /auth/login, /auth/register, /auth/user
```

## 测试 API

### 使用 curl 测试登录

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"admin\",\"password\":\"123456\"}"
```

应该返回类似：

```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "user": {
    "id": 1,
    "username": "admin",
    "email": "admin@example.com",
    "real_name": "系统管理员",
    "role": "admin"
  }
}
```

### 使用 Postman 测试

1. 打开 Postman
2. 创建新请求
3. POST `http://localhost:8080/auth/login`
4. Body 选择 `raw` -> `JSON`
5. 输入：`{"username":"admin","password":"123456"}`
6. 点击 Send

## 常见问题

### Q1: 提示"数据库连接失败"

**解决方法：**
1. 确保 MySQL 服务正在运行
2. 检查用户名和密码是否正确
3. 确保已创建 `online_learning` 数据库：
   ```bash
   mysql -u root -p < docs/database.sql
   ```

### Q2: 提示"Access denied"

**解决方法：**
修改 `index.js` 中的数据库密码配置

### Q3: 端口 8080 被占用

**解决方法：**
1. 修改后端端口：
   ```javascript
   const PORT = 3000  // 改为其他端口
   ```
2. 同时修改 `vite.config.js` 中的代理配置：
   ```javascript
   target: 'http://localhost:3000'
   ```

### Q4: 登录返回 401 错误

**解决方法：**
目前代码中密码验证被注释掉了（用于快速测试），确保数据库中存在测试用户。

## 下一步

1. ✅ 后端运行成功后
2. 修改 `src/stores/user.js`，将 `USE_MOCK = false`
3. 刷新前端页面
4. 测试登录功能

## 测试账户

| 用户名 | 密码 | 角色 |
|--------|------|------|
| admin | 123456 | 管理员 |
| teacher1 | 123456 | 教师 |
| student1 | 123456 | 学生 |

## 文件说明

- `index.js` - 服务器主文件
- `package.json` - 依赖配置
- `README.md` - 说明文档



