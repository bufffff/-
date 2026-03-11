import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '@/api'
import { mockLogin, mockRegister, mockGetUserInfo } from '@/mock/auth'

// 是否使用 Mock 模式：.env 中 VITE_USE_MOCK=true 为 Mock，false 时连接真实后端（Spring Boot / Node）
const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'

export const useUserStore = defineStore('user', () => {
  // 从本地存储恢复登录状态
  const storedToken = localStorage.getItem('token') || ''
  let parsedUser = null
  const rawUser = localStorage.getItem('userInfo')
  if (rawUser) {
    try {
      parsedUser = JSON.parse(rawUser)
    } catch {
      parsedUser = null
    }
  }

  const userInfo = ref(parsedUser)
  const token = ref(storedToken)
  const role = ref(parsedUser?.role || 'student') // student, teacher, admin
  const isLoggedIn = ref(!!storedToken)
  
  // 登录
  const login = async (credentials) => {
    try {
      let data
      
      if (USE_MOCK) {
        // 使用 Mock API
        data = await mockLogin(credentials)
      } else {
        // 使用真实 API
        const response = await api.post('/auth/login', credentials)
        data = response.data
      }
      
      const { token: userToken, user } = data
      // 兼容后端字段：real_name / realName -> name，便于 Element Plus 等使用
      const normalized = user ? {
        ...user,
        name: user.name ?? user.real_name ?? user.realName ?? user.username
      } : null
      token.value = userToken
      userInfo.value = normalized
      role.value = (normalized?.role) || 'student'
      isLoggedIn.value = true
      
      localStorage.setItem('token', userToken)
      localStorage.setItem('userInfo', JSON.stringify(normalized))
      
      return { success: true }
    } catch (error) {
      const msg = error.response?.data?.message || error.response?.data?.error || error.message || '登录失败'
      console.error('登录失败:', error.response?.data || error.message)
      return { success: false, message: msg }
    }
  }
  
  // 注册
  const register = async (userData) => {
    try {
      let data
      
      if (USE_MOCK) {
        // 使用 Mock API
        data = await mockRegister(userData)
        return { success: true, message: data.message }
      } else {
        // 使用真实 API
        const response = await api.post('/auth/register', userData)
        data = response.data
        return { success: true, data }
      }
    } catch (error) {
      console.error('注册失败:', error)
      return { success: false, message: error.message || error.response?.data?.message || '注册失败' }
    }
  }
  
  // 登出
  const logout = () => {
    token.value = ''
    userInfo.value = null
    role.value = 'student'
    isLoggedIn.value = false
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }
  
  // 获取用户信息
  const getUserInfo = async () => {
    try {
      let data
      
      if (USE_MOCK) {
        // 使用 Mock API
        data = await mockGetUserInfo(token.value)
        if (data) {
          userInfo.value = data
          role.value = data.role || 'student'
          return { success: true, data }
        }
      } else {
        // 使用真实 API（后端可能返回 real_name / realName 等，前端统一为 name）
        const response = await api.get('/auth/user')
        data = response.data
        const normalized = data ? {
          ...data,
          name: data.name ?? data.real_name ?? data.realName ?? data.username
        } : null
        userInfo.value = normalized
        role.value = normalized?.role || 'student'
        return { success: true, data: normalized }
      }
      
      return { success: false }
    } catch (error) {
      logout()
      return { success: false }
    }
  }

  // 更新个人资料（姓名与头像）
  const updateProfile = async (payload) => {
    try {
      let data

      if (USE_MOCK) {
        // Mock 模式：只更新前端本地数据
        const current = userInfo.value || {}
        const next = {
          ...current,
          name: payload.name || current.name,
          avatar: payload.avatar ?? current.avatar
        }
        userInfo.value = next
        localStorage.setItem('userInfo', JSON.stringify(next))
        return { success: true, data: next }
      } else {
        const response = await api.put('/auth/profile', {
          name: payload.name,
          avatar: payload.avatar
        })
        data = response.data
        const normalized = data ? {
          ...data,
          name: data.name ?? data.real_name ?? data.realName ?? data.username
        } : null
        userInfo.value = normalized
        role.value = normalized?.role || role.value
        localStorage.setItem('userInfo', JSON.stringify(normalized))
        return { success: true, data: normalized }
      }
    } catch (error) {
      const msg = error.response?.data?.message || error.message || '更新失败'
      console.error('更新个人资料失败:', error.response?.data || error.message)
      return { success: false, message: msg }
    }
  }
  
  return {
    userInfo,
    token,
    role,
    isLoggedIn,
    login,
    register,
    logout,
    getUserInfo,
    updateProfile
  }
})

