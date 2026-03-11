// Mock API for authentication
// 用于在没有后端的情况下测试前端功能

// 模拟用户数据
const mockUsers = [
  {
    id: 1,
    username: 'admin',
    password: '123456',
    real_name: '系统管理员',
    role: 'admin',
    avatar: ''
  },
  {
    id: 2,
    username: 'teacher1',
    password: '123456',
    real_name: '张老师',
    role: 'teacher',
    avatar: ''
  },
  {
    id: 3,
    username: 'student1',
    password: '123456',
    real_name: '李同学',
    role: 'student',
    avatar: ''
  }
]

// 模拟 Token
const generateToken = () => {
  return 'mock_token_' + Math.random().toString(36).substring(7)
}

// 模拟登录延迟
const delay = (ms) => new Promise(resolve => setTimeout(resolve, ms))

export const mockLogin = async (credentials) => {
  await delay(1000) // 模拟网络延迟
  
  const user = mockUsers.find(
    u => u.username === credentials.username && u.password === credentials.password
  )
  
  if (!user) {
    throw new Error('用户名或密码错误')
  }
  
  const token = generateToken()
  
  return {
    token,
    user: {
      id: user.id,
      username: user.username,
      email: user.email,
      real_name: user.real_name,
      role: user.role,
      avatar: user.avatar
    }
  }
}

export const mockRegister = async (userData) => {
  await delay(1000) // 模拟网络延迟
  
  // 检查用户名是否已存在
  const exists = mockUsers.find(u => u.username === userData.username)
  if (exists) {
    throw new Error('用户名已存在')
  }
  
  // 检查邮箱是否已存在
  // 创建新用户
  const newUser = {
    id: mockUsers.length + 1,
    username: userData.username,
    password: userData.password,
    real_name: userData.real_name || userData.username,
    role: userData.role || 'student',
    avatar: ''
  }
  
  mockUsers.push(newUser)
  
  return {
    success: true,
    message: '注册成功，请登录',
    user: {
      id: newUser.id,
      username: newUser.username,
      role: newUser.role
    }
  }
}

export const mockGetUserInfo = async (token) => {
  await delay(500)
  
  // 从 localStorage 获取用户信息
  const stored = localStorage.getItem('userInfo')
  if (stored) {
    return JSON.parse(stored)
  }
  
  return null
}


