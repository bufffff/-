<template>
  <div class="course-qa">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>课程公共答疑区</span>
          <el-tag :type="chatStore.connected ? 'success' : 'info'" size="small">
            {{ chatStore.connected ? '实时连接' : '连接中…' }}
          </el-tag>
        </div>
      </template>

      <el-row :gutter="20">
        <el-col :span="6">
          <div class="course-list">
            <div class="list-title">选择课程</div>
            <el-menu
              :default-active="String(chatStore.currentQaCourseId)"
              @select="onSelectCourse"
            >
              <el-menu-item
                v-for="c in courseList"
                :key="c.id"
                :index="String(c.id)"
              >
                <span>{{ c.name }}</span>
              </el-menu-item>
            </el-menu>
          </div>
        </el-col>
        <el-col :span="18">
          <template v-if="chatStore.currentQaCourseId">
            <div class="qa-room-title">
              {{ currentCourseName }} — 师生互动答疑
            </div>
            <div class="qa-messages" ref="messagesRef">
              <div
                v-for="msg in chatStore.qaList"
                :key="msg.id"
                class="qa-msg"
                :class="{ 'is-teacher': msg.role === 'teacher', 'is-reply': msg.parentId }"
              >
                <div class="msg-meta">
                  <el-tag v-if="msg.role === 'teacher'" type="warning" size="small">教师</el-tag>
                  <el-tag v-else-if="msg.role === 'admin'" type="danger" size="small">管理员</el-tag>
                  <span class="msg-name">{{ msg.userName }}</span>
                  <span class="msg-time">{{ formatTime(msg.time) }}</span>
                </div>
                <div class="msg-content">
                  <span v-if="msg.parentId" class="reply-label">回复</span>{{ msg.content }}
                </div>
                <div class="msg-actions">
                  <el-button text type="primary" size="small" @click="startReply(msg)">回复</el-button>
                  <el-button
                    text
                    type="danger"
                    size="small"
                    @click="deleteMessage(msg)"
                  >
                    删除
                  </el-button>
                </div>
              </div>
              <el-empty v-if="chatStore.qaList.length === 0" description="暂无讨论，发起第一个提问吧" :image-size="80" />
            </div>
            <div class="qa-input">
              <el-input
                v-model="inputContent"
                type="textarea"
                :rows="2"
                placeholder="输入问题或回复（支持师生实时互动）"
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
          <el-empty v-else description="请从左侧选择一门课程进入答疑区" />
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useChatStore } from '@/stores/chat'
import { useUserStore } from '@/stores/user'
import { getCourses } from '@/api/course'
import api from '@/api'

const chatStore = useChatStore()
const userStore = useUserStore()
const inputContent = ref('')
const messagesRef = ref(null)
const replyTarget = ref(null)

// 从真实课程接口加载课程列表
const courseList = ref([])

const currentCourseName = computed(() => {
  const id = chatStore.currentQaCourseId
  return courseList.value.find(c => c.id === id)?.name || ''
})

function formatTime(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  const now = new Date()
  const isToday = d.toDateString() === now.toDateString()
  return isToday ? d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }) : d.toLocaleString('zh-CN')
}

function onSelectCourse(courseId) {
  const id = Number(courseId)
  chatStore.joinQaRoom(id)
}

function sendMessage() {
  if (!inputContent.value.trim()) return
  const content = inputContent.value.trim()
  if (chatStore.connected) {
    const ok = chatStore.sendQaMessage(content)
    if (ok) {
      persistMessage(content)
      inputContent.value = ''
      replyTarget.value = null
    }
  } else {
    const user = userStore.userInfo || {}
    chatStore.addQaMessageLocal({
      userId: user.id || user.userId || 'guest',
      userName: user.name || user.username || '我',
      role: userStore.role || 'student',
      content,
      time: new Date().toISOString()
    })
    persistMessage(content)
    inputContent.value = ''
    replyTarget.value = null
  }
}

async function persistMessage(content) {
  const cid = chatStore.currentQaCourseId
  if (!cid || !content?.trim()) return
  try {
    await api.post('/messages', {
      courseId: cid,
      content: content.trim(),
      parentId: replyTarget.value ? replyTarget.value.id : null
    })
  } catch (e) {
    // 持久化失败不影响当前会话显示
    console.error('保存讨论消息失败', e)
  }
}

function startReply(msg) {
  replyTarget.value = msg
  inputContent.value = `@${msg.userName} `
}

function canDelete(msg) {
  const me = userStore.userInfo || {}
  if (!me) return false
  if (userStore.role === 'admin') return true
  return msg.userId === me.id
}

async function deleteMessage(msg) {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '删除评论', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await api.delete(`/messages/${msg.id}`)
    // 从本地列表移除
    const cid = chatStore.currentQaCourseId
    if (cid && chatStore.qaMessages[cid]) {
      chatStore.qaMessages[cid] = chatStore.qaMessages[cid].filter(m => m.id !== msg.id)
    }
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.response?.data?.message || '删除失败')
    }
  }
}

watch(() => chatStore.qaList.length, () => {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}, { flush: 'post' })

onMounted(async () => {
  const user = userStore.userInfo || { id: 'guest', name: '访客', role: userStore.role }
  chatStore.init(user)
  try {
    const res = await getCourses()
    const list = res.data || []
    courseList.value = list.map(c => ({
      id: c.id,
      name: c.title || c.name
    }))
  } catch (e) {
    courseList.value = []
  }
  if (courseList.value.length) {
    const firstId = courseList.value[0].id
    chatStore.joinQaRoom(firstId)
    await loadHistory(firstId)
  }
})

watch(() => chatStore.currentQaCourseId, async (id) => {
  if (id) {
    await loadHistory(id)
  }
})

async function loadHistory(courseId) {
  try {
    const res = await api.get('/messages', { params: { courseId } })
    const list = res.data || []
    // 先清空当前课程在本地的历史记录，再用接口返回的数据统一填充，
    // 确保数据库中所有初始化讨论都能完整展示
    if (!chatStore.qaMessages[courseId]) {
      chatStore.qaMessages[courseId] = []
    } else {
      chatStore.qaMessages[courseId] = []
    }
    list.forEach(m => {
      chatStore.addQaMessageLocal({
        id: m.id,
        userId: m.userId,
        userName: m.userName,
        role: m.role,
        content: m.content,
        time: m.time
      })
    })
  } catch (e) {
    console.error('加载课程讨论历史失败', e)
  }
}

onUnmounted(() => {
  chatStore.leaveQaRoom()
})
</script>

<style scoped>
.course-qa {
  max-width: 1200px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.course-list {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
}

.list-title {
  padding: 12px 16px;
  background: #f5f7fa;
  font-weight: 600;
  color: #303133;
}

.qa-room-title {
  padding: 8px 0 16px;
  font-size: 16px;
  color: #303133;
}

.qa-messages {
  height: 400px;
  overflow-y: auto;
  padding: 12px;
  background: #fafafa;
  border-radius: 8px;
  margin-bottom: 16px;
}

.qa-msg {
  margin-bottom: 12px;
  padding: 10px 12px;
  background: #fff;
  border-radius: 8px;
  border-left: 3px solid #409eff;
}

.qa-msg.is-teacher {
  border-left-color: #e6a23c;
  background: #fdf6ec;
}

.msg-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
  font-size: 12px;
  color: #909399;
}

.msg-name {
  font-weight: 500;
  color: #303133;
}

.msg-content {
  color: #606266;
  line-height: 1.5;
}

.qa-input {
  display: flex;
  gap: 12px;
  align-items: flex-end;
}

.qa-input .el-input {
  flex: 1;
}
</style>
