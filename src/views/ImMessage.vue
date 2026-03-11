<template>
  <div class="im-message">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>一对一即时通讯</span>
          <el-tag :type="chatStore.connected ? 'success' : 'info'" size="small">
            {{ chatStore.connected ? '已连接' : '连接中…' }}
          </el-tag>
        </div>
      </template>

      <el-row :gutter="0" class="im-body">
        <el-col :span="8" class="session-list-wrap">
          <div class="session-list">
            <div class="list-title">会话列表</div>
            <div
              v-for="s in sessions"
              :key="s.id"
              class="session-item"
              :class="{ active: currentPeer?.id === s.id }"
              @click="openChat(s)"
            >
              <el-avatar :size="40">{{ (s.name || '用').charAt(0) }}</el-avatar>
              <div class="session-info">
                <div class="session-name">{{ s.name }}</div>
                <div class="session-preview">{{ s.lastMsg || '暂无消息' }}</div>
              </div>
              <el-badge v-if="s.unread > 0" :value="s.unread" class="session-badge" />
            </div>
            <el-empty v-if="sessions.length === 0" description="暂无会话" :image-size="60" />
          </div>
        </el-col>
        <el-col :span="16" class="chat-wrap">
          <template v-if="currentPeer">
            <div class="chat-header">
              <span>{{ currentPeer.name }}</span>
              <el-tag size="small">{{ currentPeer.role === 'teacher' ? '教师' : '学生' }}</el-tag>
            </div>
            <div class="chat-messages" ref="chatMessagesRef">
              <div
                v-for="(msg, idx) in currentMessages"
                :key="`${msg.id}-${msg.time}-${idx}`"
                class="chat-msg"
                :class="{ 'is-me': msg.isMe }"
              >
                <div class="chat-msg-content">{{ msg.content }}</div>
                <div class="chat-msg-time">{{ formatTime(msg.time) }}</div>
              </div>
              <el-empty v-if="currentMessages.length === 0" description="暂无消息，发一句打个招呼吧" :image-size="80" />
            </div>
            <div class="chat-input">
              <el-input
                v-model="inputContent"
                type="textarea"
                :rows="2"
                placeholder="输入消息..."
                maxlength="500"
                show-word-limit
                @keydown.enter.ctrl="sendMessage"
              />
              <el-button
                type="primary"
                :disabled="!inputContent.trim()"
                @click="sendMessage"
              >
                发送
              </el-button>
            </div>
          </template>
          <el-empty v-else description="请从左侧选择一位用户开始对话" />
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, nextTick } from 'vue'
import { useChatStore } from '@/stores/chat'
import { useUserStore } from '@/stores/user'
import api from '@/api'

const chatStore = useChatStore()
const userStore = useUserStore()
const inputContent = ref('')
const chatMessagesRef = ref(null)
const currentPeer = ref(null)

// 从后端获取的真实联系人列表（除当前用户外的其他用户）
const contacts = ref([])

const sessions = computed(() => {
  const base = chatStore.privateSessions?.length ? chatStore.privateSessions : contacts.value
  return base || []
})

const currentMessages = computed(() => {
  if (!currentPeer.value) return []
  const chats = chatStore.privateChats
  const obj = typeof chats === 'object' && chats !== null && 'value' in chats ? chats.value : chats
  return (obj || {})[String(currentPeer.value.id)] || []
})

function formatTime(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  const now = new Date()
  const isToday = d.toDateString() === now.toDateString()
  return isToday ? d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }) : d.toLocaleString('zh-CN')
}

function openChat(peer) {
  currentPeer.value = peer
  chatStore.clearUnread(peer.id)
  chatStore.loadPrivateHistory(peer.id)
  nextTick(() => scrollToBottom())
}

function sendMessage() {
  if (!currentPeer.value || !inputContent.value.trim()) return
  const content = inputContent.value.trim()
  const time = new Date().toISOString()
  const myId = userStore.userInfo?.id || userStore.userInfo?.userId || 'guest'
  const myName = userStore.userInfo?.name || userStore.userInfo?.username || '我'

  // 1. 本地先插入一条，自己能马上看到
  chatStore.addPrivateMessage(currentPeer.value.id, {
    id: Date.now(),
    fromId: myId,
    fromName: myName,
    content,
    time
  }, true)

  // 2. 通过 WebSocket 发给对方（只给对方，不再回到自己）
  if (chatStore.connected) {
    chatStore.sendPrivateMessage(currentPeer.value.id, content)
  }

  // 3. 持久化到后端
  api.post('/messages/private', {
    receiverId: currentPeer.value.id,
    content
  }).catch(e => {
    console.error('保存私信失败', e)
  })

  inputContent.value = ''
  nextTick(() => scrollToBottom())
}

function scrollToBottom() {
  if (chatMessagesRef.value) {
    chatMessagesRef.value.scrollTop = chatMessagesRef.value.scrollHeight
  }
}

watch(currentMessages, () => {
  nextTick(() => scrollToBottom())
}, { deep: true })

onMounted(async () => {
  // 确保拿到后端返回的真实用户信息（含 id），避免使用 guest 导致 WebSocket 收发不到
  if (!userStore.userInfo) {
    const res = await userStore.getUserInfo()
    if (!res.success) {
      console.error('获取用户信息失败，无法初始化即时通讯')
      return
    }
  }
  const user = userStore.userInfo || { id: 'guest', name: '访客', role: userStore.role }
  chatStore.init(user)
  try {
    const res = await api.get('/auth/contacts')
    contacts.value = (res.data || []).map(u => ({
      id: u.id,
      name: u.realName || u.username,
      role: u.role || 'student',
      lastMsg: '',
      lastTime: null,
      unread: 0
    }))
    chatStore.setPrivateSessions(contacts.value)
  } catch (e) {
    // 出错时保持空列表，不影响页面其它功能
    contacts.value = []
  }

  // 加载历史私信记录（包括数据库初始化的 private 消息）
  try {
    const res = await api.get('/messages/private')
    const list = res.data || []
    const sessionsMap = {}
    const chatsMap = {}
    const meId = String(user.id || user.userId)

    list.forEach(m => {
      const fromId = String(m.userId)
      const content = m.content
      const time = m.time
      // 对端 ID：如果我是发送者，则对端是 receiverId；否则对端是 senderId
      const peerId = fromId === meId ? String(m.receiverId) : fromId
      if (!peerId) return

      const key = String(peerId)
      if (!sessionsMap[key]) {
        const contact = contacts.value.find(c => String(c.id) === key)
        sessionsMap[key] = {
          id: peerId,
          name: contact?.name || m.userName || '用户',
          role: contact?.role || m.role || 'student',
          lastMsg: content,
          lastTime: time,
          unread: 0
        }
      } else {
        sessionsMap[key].lastMsg = content
        sessionsMap[key].lastTime = time
      }

      if (!chatsMap[key]) chatsMap[key] = []
      chatsMap[key].push({
        id: m.id,
        fromId,
        fromName: m.userName,
        content,
        time,
        isMe: fromId === meId
      })
    })

    // 合并「所有联系人」和「有历史消息的会话」，保证数据库中所有用户都出现在会话列表
    const sessionsArr = contacts.value.map(c => {
      const s = sessionsMap[String(c.id)]
      return s
        ? { ...c, lastMsg: s.lastMsg, lastTime: s.lastTime, unread: c.unread }
        : c
    })
    chatStore.setPrivateSessions(sessionsArr)

    // 写入聊天记录
    Object.entries(chatsMap).forEach(([peerId, msgs]) => {
      msgs.forEach(msg => {
        chatStore.addPrivateMessage(Number(peerId), msg, msg.isMe)
      })
    })
  } catch (e) {
    // 历史私信加载失败时忽略，仍可使用 WebSocket 实时聊天
  }
})
</script>

<style scoped>
.im-message {
  max-width: 1000px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.im-body {
  min-height: 500px;
}

.session-list-wrap {
  border-right: 1px solid #ebeef5;
}

.session-list {
  padding: 8px 0;
}

.list-title {
  padding: 8px 16px;
  font-weight: 600;
  color: #303133;
}

.session-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  cursor: pointer;
  transition: background 0.2s;
}

.session-item:hover,
.session-item.active {
  background: #f5f7fa;
}

.session-info {
  flex: 1;
  min-width: 0;
}

.session-name {
  font-weight: 500;
  color: #303133;
}

.session-preview {
  font-size: 12px;
  color: #909399;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-wrap {
  display: flex;
  flex-direction: column;
  padding: 0;
  background: #fafafa;
}

.chat-header {
  padding: 12px 16px;
  background: #fff;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  gap: 8px;
}

.chat-messages {
  flex: 1;
  min-height: 360px;
  max-height: 400px;
  overflow-y: auto;
  padding: 16px;
}

.chat-msg {
  margin-bottom: 12px;
  max-width: 75%;
}

.chat-msg.is-me {
  margin-left: auto;
}

.chat-msg.is-me .chat-msg-content {
  background: #409eff;
  color: #fff;
}

.chat-msg-content {
  display: inline-block;
  padding: 8px 12px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 1px 2px rgba(0,0,0,0.06);
}

.chat-msg-time {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

.chat-input {
  padding: 12px 16px;
  background: #fff;
  border-top: 1px solid #ebeef5;
  display: flex;
  gap: 12px;
  align-items: flex-end;
}

.chat-input .el-input {
  flex: 1;
}
</style>
