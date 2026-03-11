const express = require('express')
const cors = require('cors')
// const mysql = require('mysql2/promise')  // 暂时注释掉，使用内存数据库
const jwt = require('jsonwebtoken')

const app = express()
const PORT = 8080
const JWT_SECRET = 'your-secret-key-123456' // 在生产环境中请使用更复杂的密钥

// 中间件
app.use(cors())
app.use(express.json())

// 使用内存数据库（简化版，用于测试）
const users = [
  {
    id: 1,
    username: 'admin',
    password: '123456',  // 实际项目中应该加密存储
    email: 'admin@example.com',
    real_name: '系统管理员',
    role: 'admin',
    avatar: ''
  },
  {
    id: 2,
    username: 'teacher1',
    password: '123456',
    email: 'teacher1@example.com',
    real_name: '张老师',
    role: 'teacher',
    avatar: ''
  },
  {
    id: 3,
    username: 'student1',
    password: '123456',
    email: 'student1@example.com',
    real_name: '李同学',
    role: 'student',
    avatar: ''
  }
]

console.log('✅ 使用内存数据库（简化版）')
console.log('提示: 重启服务器后用户数据会重置')

// 登录接口
app.post('/auth/login', async (req, res) => {
  const { username, password } = req.body
  
  try {
    const user = users.find(u => u.username === username)
    
    if (!user) {
      return res.status(401).json({ message: '用户名或密码错误' })
    }
    
    // 简化版：直接比较密码（实际生产环境中应该使用 bcrypt）
    if (user.password !== password) {
      return res.status(401).json({ message: '用户名或密码错误' })
    }
    
    const token = jwt.sign(
      { id: user.id, username: user.username, role: user.role },
      JWT_SECRET,
      { expiresIn: '24h' }
    )
    
    res.json({
      token,
      user: {
        id: user.id,
        username: user.username,
        email: user.email,
        real_name: user.real_name,
        role: user.role,
        avatar: user.avatar || ''
      }
    })
  } catch (error) {
    console.error('登录错误:', error)
    res.status(500).json({ message: '服务器错误' })
  }
})

// 注册接口
app.post('/auth/register', async (req, res) => {
  const { username, password, email, role } = req.body
  
  try {
    // 检查用户名是否已存在
    const existing = users.find(u => u.username === username)
    
    if (existing) {
      return res.status(400).json({ message: '用户名已存在' })
    }
    
    // 简化版：直接存储密码（实际生产环境中应该使用 bcrypt 加密）
    const newUser = {
      id: users.length + 1,
      username,
      password, // 实际项目中应该加密
      email,
      role: role || 'student',
      real_name: username,
      avatar: ''
    }
    
    users.push(newUser)
    
    res.json({ success: true, message: '注册成功' })
  } catch (error) {
    console.error('注册错误:', error)
    res.status(500).json({ message: '注册失败' })
  }
})

// 获取用户信息接口
app.get('/auth/user', async (req, res) => {
  const token = req.headers.authorization?.replace('Bearer ', '')
  
  if (!token) {
    return res.status(401).json({ message: '未授权' })
  }
  
  try {
    const decoded = jwt.verify(token, JWT_SECRET)
    
    const user = users.find(u => u.username === decoded.username)
    
    if (!user) {
      return res.status(404).json({ message: '用户不存在' })
    }
    
    const { password, ...userInfo } = user
    res.json(userInfo)
  } catch (error) {
    console.error('获取用户信息错误:', error)
    res.status(401).json({ message: 'Token 无效' })
  }
})

// 启动服务器
app.listen(PORT, () => {
  console.log(`🚀 后端服务器已启动`)
  console.log(`📡 地址: http://localhost:${PORT}`)
  console.log(`📝 API 路径: /auth/login, /auth/register, /auth/user`)
})

