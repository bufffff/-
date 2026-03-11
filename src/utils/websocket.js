/**
 * 实时通讯 WebSocket 客户端
 * 支持课程公共答疑区与一对一即时通讯
 */

const WS_URL = import.meta.env.VITE_WS_URL || 'ws://localhost:3001'
const RECONNECT_INTERVAL = 3000
const MAX_RECONNECT = 10

// 消息类型
export const MSG_TYPE = {
  AUTH: 'auth',
  QA_JOIN: 'qa_join',
  QA_LEAVE: 'qa_leave',
  QA_MSG: 'qa_msg',
  QA_LIST: 'qa_list',
  IM_MSG: 'im_msg',
  IM_LIST: 'im_list',
  IM_READ: 'im_read',
  SYS: 'sys',
  PONG: 'pong'
}

class WebSocketClient {
  constructor() {
    this.ws = null
    this.url = WS_URL
    this.reconnectCount = 0
    this.heartbeatTimer = null
    this.handlers = new Map()
    this.connected = false
  }

  connect(user) {
    if (this.ws?.readyState === WebSocket.OPEN) return
    const token = user?.id || user?.userId || 'guest'
    const name = user?.name || user?.username || '访客'
    const role = user?.role || 'student'
    const url = `${this.url}?token=${encodeURIComponent(token)}&name=${encodeURIComponent(name)}&role=${encodeURIComponent(role)}`
    try {
      this.ws = new WebSocket(url)
      this.ws.onopen = () => {
        this.connected = true
        this.reconnectCount = 0
        this.startHeartbeat()
        this.emit('open', {})
      }
      this.ws.onclose = (e) => {
        this.connected = false
        this.stopHeartbeat()
        this.emit('close', e)
        if (this.reconnectCount < MAX_RECONNECT && e.code !== 1000) {
          this.reconnectCount++
          setTimeout(() => this.connect(user), RECONNECT_INTERVAL)
        }
      }
      this.ws.onerror = (e) => this.emit('error', e)
      this.ws.onmessage = (event) => {
        try {
          const data = JSON.parse(event.data)
          this.emit(data.type || 'message', data)
        } catch (_) {
          this.emit('message', { raw: event.data })
        }
      }
    } catch (err) {
      this.emit('error', err)
    }
  }

  startHeartbeat() {
    this.heartbeatTimer = setInterval(() => {
      if (this.ws?.readyState === WebSocket.OPEN) {
        this.send({ type: 'ping' })
      }
    }, 25000)
  }

  stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  send(payload) {
    if (this.ws?.readyState !== WebSocket.OPEN) return false
    const data = typeof payload === 'string' ? payload : JSON.stringify(payload)
    this.ws.send(data)
    return true
  }

  on(type, handler) {
    if (!this.handlers.has(type)) this.handlers.set(type, [])
    this.handlers.get(type).push(handler)
  }

  off(type, handler) {
    const list = this.handlers.get(type)
    if (!list) return
    if (handler) {
      const i = list.indexOf(handler)
      if (i > -1) list.splice(i, 1)
    } else {
      this.handlers.set(type, [])
    }
  }

  emit(type, data) {
    const list = this.handlers.get(type) || []
    list.forEach(fn => fn(data))
    const all = this.handlers.get('*') || []
    all.forEach(fn => fn({ type, ...data }))
  }

  close() {
    this.stopHeartbeat()
    if (this.ws) {
      this.ws.close(1000)
      this.ws = null
    }
    this.connected = false
  }

  isConnected() {
    return this.ws?.readyState === WebSocket.OPEN
  }
}

export const wsClient = new WebSocketClient()
export default wsClient
