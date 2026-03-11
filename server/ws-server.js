/**
 * 实时通讯 WebSocket 服务端
 * 支持课程公共答疑区（多人在线讨论）与一对一即时通讯
 */
import { WebSocketServer } from 'ws'

const PORT = 3001
const wss = new WebSocketServer({ port: PORT })

const userMap = new Map()   // ws => { id, name, role }
const qaRooms = new Map()   // courseId => Set(ws)
// 统一使用字符串形式的 userId 作为 key，避免 1 与 "1" 不匹配导致私信无法送达
const userSockets = new Map() // userId(string) => ws

function broadcastToRoom(courseId, data, excludeWs = null) {
  const room = qaRooms.get(courseId)
  if (!room) return
  const payload = JSON.stringify(data)
  room.forEach(ws => {
    if (ws !== excludeWs && ws.readyState === 1) ws.send(payload)
  })
}

function sendToUser(userId, data) {
  const ws = userSockets.get(String(userId))
  if (ws && ws.readyState === 1) ws.send(JSON.stringify(data))
}

wss.on('connection', (ws, req) => {
  const url = new URL(req.url || '', `http://${req.headers.host}`)
  const token = url.searchParams.get('token') || 'guest'
  const name = url.searchParams.get('name') || '访客'
  const role = url.searchParams.get('role') || 'student'

  const userId = String(token)
  const user = { id: userId, name, role }
  userMap.set(ws, user)
  userSockets.set(userId, ws)

  ws.send(JSON.stringify({ type: 'sys', message: '连接成功' }))

  ws.on('message', (raw) => {
    try {
      const data = JSON.parse(raw.toString())
      if (data.type === 'ping') {
        ws.send(JSON.stringify({ type: 'pong' }))
        return
      }

      if (data.type === 'qa_join') {
        const courseId = String(data.courseId || '')
        if (!qaRooms.has(courseId)) qaRooms.set(courseId, new Set())
        qaRooms.get(courseId).add(ws)
        const room = qaRooms.get(courseId)
        const list = []
        room.forEach(w => {
          const u = userMap.get(w)
          if (u) list.push(u)
        })
        ws.send(JSON.stringify({ type: 'qa_list', courseId, list: [] }))
        return
      }

      if (data.type === 'qa_leave') {
        const courseId = String(data.courseId || '')
        const room = qaRooms.get(courseId)
        if (room) {
          room.delete(ws)
          if (room.size === 0) qaRooms.delete(courseId)
        }
        return
      }

      if (data.type === 'qa_msg') {
        const courseId = String(data.courseId || '')
        const content = data.content || ''
        const u = userMap.get(ws)
        if (!u || !content) return
        const message = {
          id: Date.now() + Math.random(),
          userId: u.id,
          userName: u.name,
          role: u.role,
          content,
          time: new Date().toISOString()
        }
        broadcastToRoom(courseId, { type: 'qa_msg', courseId, message }, null)
        ws.send(JSON.stringify({ type: 'qa_msg', courseId, message }))
        return
      }

      if (data.type === 'im_msg') {
        const toId = data.toId
        const content = data.content || ''
        const u = userMap.get(ws)
        if (!u || !toId || !content) return
        const payload = {
          type: 'im_msg',
          fromId: u.id,
          fromName: u.name,
          toId,
          content,
          time: new Date().toISOString(),
          id: Date.now()
        }
        sendToUser(toId, payload)
        return
      }

      if (data.type === 'im_list') {
        const peerId = data.peerId
        const chats = []
        ws.send(JSON.stringify({ type: 'im_list', peerId, list: chats }))
        return
      }
    } catch (e) {
      console.error(e)
    }
  })

  ws.on('close', () => {
    const u = userMap.get(ws)
    if (u) userSockets.delete(String(u.id))
    userMap.delete(ws)
    qaRooms.forEach(room => room.delete(ws))
  })
})

console.log(`[WebSocket] 实时通讯服务已启动: ws://localhost:${PORT}`)
