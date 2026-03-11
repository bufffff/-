import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { wsClient, MSG_TYPE } from '@/utils/websocket'

export const useChatStore = defineStore('chat', () => {
  const connected = ref(false)
  const qaMessages = ref({})   // { [courseId]: [{ id, userId, userName, role, content, time }] }
  const privateChats = ref({}) // { [peerId]: [{ id, fromId, fromName, content, time, isMe }] }
  const privateSessions = ref([]) // [{ id, name, role, lastMsg, lastTime, unread }]
  const currentQaCourseId = ref(null)
  const unreadTotal = ref(0)

  const qaList = computed(() => {
    const cid = currentQaCourseId.value
    if (!cid) return []
    return qaMessages.value[cid] || []
  })

  function init(user) {
    if (!user) return
    wsClient.connect(user)
    wsClient.on('open', () => { connected.value = true })
    wsClient.on('close', () => { connected.value = false })
    wsClient.on('error', () => { connected.value = false })

    wsClient.on(MSG_TYPE.QA_MSG, (data) => {
      const { courseId, message } = data
      if (!courseId || !message) return
      if (!qaMessages.value[courseId]) qaMessages.value[courseId] = []
      qaMessages.value[courseId].push({
        id: message.id || Date.now() + Math.random(),
        userId: message.userId,
        userName: message.userName,
        role: message.role,
        content: message.content,
        time: message.time || new Date().toISOString()
      })
      // 触发响应式更新
      qaMessages.value = { ...qaMessages.value }
    })

    wsClient.on(MSG_TYPE.QA_LIST, (data) => {
      const { courseId, list } = data
      if (courseId && Array.isArray(list)) {
        qaMessages.value[courseId] = list
        qaMessages.value = { ...qaMessages.value }
      }
    })

    wsClient.on(MSG_TYPE.IM_MSG, (data) => {
      const { fromId, fromName, toId, content, time, id, isMe } = data
      if (!content) return
      // 如果是自己发送的回显，则会带 isMe=true，此时会话归到对方（toId）；否则归到发送方（fromId）
      const peerId = String(isMe ? toId : fromId)
      if (!privateChats.value[peerId]) privateChats.value[peerId] = []
      privateChats.value[peerId].push({
        id: id || Date.now(),
        fromId,
        fromName,
        content,
        time: time || new Date().toISOString(),
        isMe: !!isMe
      })
      privateChats.value = { ...privateChats.value }
      // 只有收到别人发来的消息时才增加未读数
      if (!isMe) {
        updateSessionUnread(peerId, 1)
      }
    })

    // 一对一历史记录已经通过 REST 接口 /messages/private 统一加载，
    // 这里的 IM_LIST 响应暂不再覆盖本地状态，避免清空刚加载的历史消息
    wsClient.on(MSG_TYPE.IM_LIST, () => {})

    wsClient.on(MSG_TYPE.SYS, (data) => {
      const { fromId, fromName, toId, content, time, id } = data
  if (!content) return
  const peerId = String(fromId)        // 一律挂在发送方的 id 下面
  if (!privateChats.value[peerId]) privateChats.value[peerId] = []
  privateChats.value[peerId].push({
    id: id || Date.now(),
    fromId,
    fromName,
    content,
    time: time || new Date().toISOString(),
    isMe: false
  })
  privateChats.value = { ...privateChats.value }
  updateSessionUnread(peerId, 1)
    })
  }

  function updateSessionUnread(peerId, delta = 0) {
    const s = privateSessions.value.find(s => String(s.id) === String(peerId))
    if (s) {
      s.unread = (s.unread || 0) + delta
      s.lastMsg = s.lastMsg
      privateSessions.value = [...privateSessions.value]
    }
    unreadTotal.value = privateSessions.value.reduce((sum, s) => sum + (s.unread || 0), 0)
  }

  function joinQaRoom(courseId) {
    currentQaCourseId.value = courseId
    if (wsClient.isConnected()) {
      wsClient.send({ type: MSG_TYPE.QA_JOIN, courseId })
    }
  }

  function leaveQaRoom() {
    if (currentQaCourseId.value && wsClient.isConnected()) {
      wsClient.send({ type: MSG_TYPE.QA_LEAVE, courseId: currentQaCourseId.value })
    }
    currentQaCourseId.value = null
  }

  function sendQaMessage(content) {
    const cid = currentQaCourseId.value
    if (!cid || !content?.trim()) return false
    if (wsClient.isConnected()) {
      return wsClient.send({
        type: MSG_TYPE.QA_MSG,
        courseId: cid,
        content: content.trim()
      })
    }
    return false
  }

  function addQaMessageLocal(message) {
    const cid = currentQaCourseId.value
    if (!cid || !message?.content) return
    if (!qaMessages.value[cid]) qaMessages.value[cid] = []
    qaMessages.value[cid].push({
      id: message.id || Date.now() + Math.random(),
      userId: message.userId,
      userName: message.userName || '我',
      role: message.role || 'student',
      content: message.content,
      time: message.time || new Date().toISOString()
    })
    qaMessages.value = { ...qaMessages.value }
  }

  function sendPrivateMessage(peerId, content) {
    if (!peerId || !content?.trim()) return false
    return wsClient.send({
      type: MSG_TYPE.IM_MSG,
      toId: String(peerId),
      content: content.trim()
    })
  }

  // 历史记录统一由 REST 接口加载，这里保留方法签名以兼容调用方，但不再通过 WebSocket 拉取
  function loadPrivateHistory(peerId) {
    // no-op
  }

  function setPrivateSessions(sessions) {
    privateSessions.value = sessions || []
    unreadTotal.value = privateSessions.value.reduce((sum, s) => sum + (s.unread || 0), 0)
  }

  function addPrivateMessage(peerId, message, isMe = true) {
    const key = String(peerId)
    if (!privateChats.value[key]) privateChats.value[key] = []
    privateChats.value[key].push({ ...message, isMe })
    privateChats.value = { ...privateChats.value }
  }

  function clearUnread(peerId) {
    const s = privateSessions.value.find(s => String(s.id) === String(peerId))
    if (s) {
      s.unread = 0
      privateSessions.value = [...privateSessions.value]
    }
    unreadTotal.value = privateSessions.value.reduce((sum, s) => sum + (s.unread || 0), 0)
  }

  function disconnect() {
    leaveQaRoom()
    wsClient.close()
    connected.value = false
  }

  return {
    connected,
    qaMessages,
    qaList,
    currentQaCourseId,
    privateChats,
    privateSessions,
    unreadTotal,
    init,
    joinQaRoom,
    leaveQaRoom,
    sendQaMessage,
    addQaMessageLocal,
    sendPrivateMessage,
    loadPrivateHistory,
    setPrivateSessions,
    addPrivateMessage,
    clearUnread,
    updateSessionUnread,
    disconnect
  }
})
