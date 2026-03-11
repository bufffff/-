import api from './index'

// 获取消息列表
export const getMessages = (params) => api.get('/messages', { params })

// 发送消息
export const sendMessage = (data) => api.post('/messages', data)

// 创建WebSocket连接
export const createWebSocket = (userId) => {
  const ws = new WebSocket(`ws://localhost:8080/ws/${userId}`)
  return ws
}

