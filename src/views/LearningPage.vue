<template>
  <div class="learning-container">
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card class="sidebar-card">
          <template #header>
            <h4>课程目录</h4>
          </template>
          <el-tree
            :data="chapters"
            :props="{ children: 'children', label: 'title' }"
            default-expand-all
            @node-click="handleChapterClick"
          >
            <template #default="{ node, data }">
              <span class="chapter-item">
                <el-icon v-if="data.type === 'video'"><VideoPlay /></el-icon>
                <el-icon v-else><Folder /></el-icon>
                <span :class="{ 'active-chapter': data.id === currentChapterId }">
                  {{ node.label }}
                </span>
              </span>
            </template>
          </el-tree>
        </el-card>
      </el-col>
      
      <el-col :span="18">
        <el-card class="content-card">
          <template #header>
            <div class="chapter-header">
              <h3>{{ currentChapter?.title || '请选择章节' }}</h3>
              <div class="progress-info">
                <span>学习进度: {{ progress }}%</span>
                <el-progress :percentage="progress" :stroke-width="8" />
              </div>
            </div>
          </template>
          
          <div v-if="currentChapter" class="video-container">
            <!-- 视频播放器 -->
            <div ref="videoWrapperRef" class="video-player-wrapper">
              <div v-if="!canStudy" class="video-error-tip">
                <el-icon class="video-error-icon"><VideoPlay /></el-icon>
                <p>课程待审核，暂不可学习</p>
                <p class="video-error-hint">
                  当前状态：<el-tag :type="courseStatus === 'rejected' ? 'danger' : 'warning'">{{ statusLabel(courseStatus) }}</el-tag>
                </p>
              </div>
              <div v-if="videoLoadError" class="video-error-tip">
                <el-icon class="video-error-icon"><VideoPlay /></el-icon>
                <p>视频加载失败（网络超时或无法访问外链）</p>
                <p class="video-error-hint">可将视频文件放入项目 <code>public/video</code> 目录，并在章节中配置为 <code>/video/xxx.mp4</code></p>
              </div>
              <!-- B站视频：用 iframe 播放 -->
              <iframe
                v-else-if="canStudy && isBilibiliUrl(currentVideoUrl)"
                :src="normalizedBilibiliUrl"
                frameborder="0"
                allowfullscreen
                style="width: 100%; height: 480px;"
              ></iframe>

              <!-- 2. 其他视频：有 URL 时才用 video 播放 -->
              <video
                v-else-if="canStudy && currentVideoUrl"
                ref="videoPlayer"
                :src="activeVideoSrc"
                style="width: 100%; height: 480px;"
                @loadedmetadata="onVideoLoaded"
                @timeupdate="onTimeUpdate"
                @play="onPlay"
                @pause="onPause"
                @ended="onVideoEnded"
                @error="onVideoError"
              ></video>

              <!-- 3. 没配置视频地址 -->
              <div v-else class="video-error-tip">
                当前章节暂未配置视频地址
              </div>
              
              <!-- 自定义控制栏：原生视频时进度/播放/清晰度同步，B 站时仅保留上下集+全屏 -->
              <div v-if="canStudy" class="custom-controls">
                <div class="time-display">
                  <span>{{ formatTime(currentTime) }} / {{ formatTime(duration) }}</span>
                </div>
                <div v-if="isNativeVideo" class="progress-bar-wrapper">
                  <el-slider
                    v-model="currentTime"
                    :min="0"
                    :max="duration"
                    :step="0.1"
                    @change="handleSeek"
                    :format-tooltip="formatTime"
                  />
                </div>
                <div class="control-buttons">
                  <el-button-group>
                    <el-button @click="previousVideo" :disabled="!hasPrevious">
                      <el-icon><ArrowLeft /></el-icon>
                      上一个
                    </el-button>
                    <el-button v-if="isNativeVideo" type="primary" @click="playOrPause" :disabled="!isNativeVideo">
                      <el-icon v-if="isPlaying"><VideoPause /></el-icon>
                      <el-icon v-else><VideoPlay /></el-icon>
                      {{ isPlaying ? '暂停' : '播放' }}
                    </el-button>
                    <el-button
                      v-else
                      type="primary"
                      @click="toggleBiliTracking"
                      :disabled="!duration || duration <= 0"
                    >
                      {{ biliTracking ? '暂停计时' : '开始计时' }}
                    </el-button>
                    <el-button @click="nextVideo" :disabled="!hasNext">
                      下一个
                      <el-icon><ArrowRight /></el-icon>
                    </el-button>
                  </el-button-group>
                  
                  <el-dropdown v-if="isNativeVideo" @command="changeQuality" style="margin-left: 10px">
                    <el-button>
                      <el-icon><Setting /></el-icon>
                      清晰度: {{ currentQuality }}
                      <el-icon class="el-icon--right"><ArrowDown /></el-icon>
                    </el-button>
                    <template #dropdown>
                      <el-dropdown-menu>
                        <el-dropdown-item
                          v-for="quality in videoQualities"
                          :key="quality.value"
                          :command="quality.value"
                          :disabled="quality.value === currentQuality"
                        >
                          {{ quality.label }}
                        </el-dropdown-item>
                      </el-dropdown-menu>
                    </template>
                  </el-dropdown>

                  <el-button
                    v-if="!isNativeVideo"
                    @click="markBiliCompleted"
                    style="margin-left: 10px"
                    :disabled="!duration || duration <= 0"
                  >
                    标记完成
                  </el-button>
                  
                  <el-button @click="toggleFullscreen" style="margin-left: 10px">
                    <el-icon><FullScreen /></el-icon>
                    全屏
                  </el-button>
                </div>
              </div>
            </div>
            
            <!-- 学习进度统计 -->
            <div v-if="canStudy" class="progress-stats">
              <el-row :gutter="20">
                <el-col :span="6">
                  <div class="stat-item">
                    <div class="stat-label">本章进度</div>
                    <div class="stat-value">{{ progress }}%</div>
                    <el-progress :percentage="progress" :stroke-width="6" />
                  </div>
                </el-col>
                <el-col :span="6">
                  <div class="stat-item">
                    <div class="stat-label">课程总进度</div>
                    <div class="stat-value">{{ courseProgress }}%</div>
                    <el-progress :percentage="courseProgress" :stroke-width="6" color="#67c23a" />
                  </div>
                </el-col>
                <el-col :span="6">
                  <div class="stat-item">
                    <div class="stat-label">已学习时长</div>
                    <div class="stat-value">{{ formatTime(totalStudyTime) }}</div>
                  </div>
                </el-col>
                <el-col :span="6">
                  <div class="stat-item">
                    <div class="stat-label">最后学习时间</div>
                    <div class="stat-value">{{ lastStudyTime || '暂无' }}</div>
                  </div>
                </el-col>
              </el-row>
            </div>
            
            <el-tabs v-model="activeTab">
              <el-tab-pane label="课程介绍" name="intro">
                <p class="chapter-intro">
                  {{ currentChapter.description || `本节课程围绕「${currentChapter.title}」展开，结合示例帮助你更好理解相关知识点。` }}
                </p>
              </el-tab-pane>
              
              <el-tab-pane label="笔记" name="notes">
                <div class="notes-section">
                  <div class="note-input-section">
                    <el-input
                      v-model="noteContent"
                      type="textarea"
                      placeholder="记录学习笔记...（可在视频播放时记录当前时间点的笔记）"
                      :rows="4"
                    />
                    <div class="note-actions">
                      <span class="current-time-tip">
                        当前时间: {{ formatTime(currentTime) }}
                      </span>
                      <el-button type="primary" @click="saveNote">
                        <el-icon><DocumentAdd /></el-icon>
                        保存笔记
                      </el-button>
                    </div>
                  </div>

                  
                  <div class="notes-list">
                    <div v-if="notes.length === 0" class="empty-notes">
                      <el-empty description="暂无笔记，开始记录你的学习心得吧" :image-size="100" />
                    </div>
                    <div v-for="note in notes" :key="note.id" class="note-item">
                      <div class="note-header">
                        <span class="note-time-point">{{ formatTime(note.timePoint) }}</span>
                        <span class="note-time">{{ note.time }}</span>
                        <span class="note-actions">
                          <el-button type="primary" text size="small" @click="seekToTimePoint(note.timePoint)">跳转到此处</el-button>
                          <el-button type="danger" text size="small" @click="deleteNote(note.id)">删除</el-button>
                        </span>
                      </div>
                      <p class="note-content">{{ note.content }}</p>
                    </div>
                  </div>
                </div>
              </el-tab-pane>
              
              <el-tab-pane label="讨论区" name="discussion">
                <el-input
                  v-model="commentContent"
                  type="textarea"
                  :rows="3"
                  :placeholder="replyTarget ? `回复 @${replyTarget.userName}：` : '发表你的问题或见解...'"
                />
                <div class="discussion-actions">
                  <span v-if="replyTarget" class="replying-to">
                    正在回复：{{ replyTarget.userName }}
                    <el-button text size="small" @click="cancelReply">取消</el-button>
                  </span>
                  <el-button
                    type="primary"
                    style="margin-top: 10px"
                    :disabled="!commentContent.trim()"
                    @click="submitDiscussion"
                  >
                    发送
                  </el-button>
                </div>
                
                <div class="messages-list">
                  <div
                    v-for="msg in comments"
                    :key="msg.id"
                    class="message-item"
                    :class="{ 'is-reply': msg.parentId }"
                  >
                    <div class="message-header">
                      <span class="message-user">{{ msg.userName }}</span>
                      <el-tag v-if="msg.role === 'teacher'" size="small" type="warning">教师</el-tag>
                      <el-tag v-else-if="msg.role === 'admin'" size="small" type="danger">管理员</el-tag>
                      <span class="message-time">{{ msg.time }}</span>
                    </div>
                    <p class="message-text">
                      <span v-if="msg.parentId" class="reply-label">回复</span>{{ msg.content }}
                    </p>
                    <div class="message-actions">
                      <el-button text type="primary" size="small" @click="startReply(msg)">回复</el-button>
                      <el-button
                        text
                        type="danger"
                        size="small"
                        @click="deleteDiscussion(msg)"
                      >
                        删除
                      </el-button>
                    </div>
                  </div>
                  <el-empty v-if="comments.length === 0" description="暂无讨论，快发起第一个问题吧" :image-size="80" />
                </div>
              </el-tab-pane>
            </el-tabs>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { 
  VideoPlay, Folder, VideoPause, ArrowLeft, ArrowRight, 
  Setting, ArrowDown, FullScreen, DocumentAdd
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useNotesStore } from '@/stores/notes'
import { useProgressStore } from '@/stores/progress'
import { getCourseChapters, getCourseDetail } from '@/api/course'
import api from '@/api'
import { useUserStore } from '@/stores/user'

const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'
const route = useRoute()
const courseId = route.params.courseId
const notesStore = useNotesStore()
const progressStore = useProgressStore()
const userStore = useUserStore()
const chapterId = route.params.chapterId

const videoPlayer = ref(null)
const videoWrapperRef = ref(null)
const currentChapterId = ref(chapterId ? parseInt(chapterId) : null)
const isPlaying = ref(false)
const activeTab = ref('intro')
const progress = ref(0)
const courseProgress = ref(35) // 课程总进度
const noteContent = ref('')
const commentContent = ref('')
const currentTime = ref(0)
const duration = ref(0)
const totalStudyTime = ref(0)
const lastStudyTime = ref('')
const currentQuality = ref('高清')
const saveProgressTimer = ref(null)
const videoLoadError = ref(false)
const lastProgressPersistMs = ref(0)
const lastProgressPersistSecond = ref(-1)
const courseStatus = ref('published')
const biliStudySeconds = ref(0)
const biliTracking = ref(false)
const biliTimer = ref(null)

const statusLabel = (status) => {
  const s = (status || '').toLowerCase()
  if (s === 'published') return '已发布'
  if (s === 'pending') return '待审核'
  if (s === 'rejected') return '已驳回'
  if (s === 'draft') return '草稿'
  if (s === 'archived') return '已归档'
  return status || '未知'
}

const canStudy = computed(() => (courseStatus.value || '').toLowerCase() === 'published')

// 讨论区：复用课程详情页的评论结构
const comments = ref([])
const replyTarget = ref(null)

// 视频清晰度选项
const videoQualities = [
  { label: '标清 (360p)', value: '360p' },
  { label: '高清 (720p)', value: '720p' },
  { label: '超清 (1080p)', value: '1080p' }
]

// 视频URL（来自章节的 videoUrl/video_url，可能是 MP4 直链，也可能是 B站链接）
const currentVideoUrl = computed(() => {
  if (!currentChapter.value) return ''
  return currentChapter.value.videoUrl ?? currentChapter.value.video_url ?? ''
})

// 根据当前清晰度选择实际播放的 URL（支持多清晰度）
const activeVideoSrc = computed(() => {
  const ch = currentChapter.value
  if (!ch || !currentVideoUrl.value) return ''
  const base = currentVideoUrl.value
  const q = currentQuality.value
  const url360 = ch.videoUrl360 ?? ch.video_url_360 ?? ''
  const url720 = ch.videoUrl720 ?? ch.video_url_720 ?? ''
  const url1080 = ch.videoUrl1080 ?? ch.video_url_1080 ?? ''
  if (q === '360p' && url360) return url360
  if (q === '720p' && url720) return url720
  if (q === '1080p' && url1080) return url1080
  return base
})

// 当前章节是否支持多清晰度
const hasMultipleQualities = computed(() => {
  const ch = currentChapter.value
  if (!ch) return false
  const urls = [
    ch.videoUrl360 ?? ch.video_url_360,
    ch.videoUrl720 ?? ch.video_url_720,
    ch.videoUrl1080 ?? ch.video_url_1080
  ].filter(Boolean)
  return urls.length >= 2
})

// 判断是否为 B站相关链接（嵌入地址或普通视频页地址）
const isBilibiliUrl = (url) => {
  if (!url) return false
  return url.includes('bilibili.com')
}

// 是否为原生 video 播放（非 B 站 iframe），原生视频才能用自定义控制栏同步
const isNativeVideo = computed(() => currentVideoUrl.value && !isBilibiliUrl(currentVideoUrl.value))

// 统一转换为可用于 iframe 的 B站嵌入地址
const normalizedBilibiliUrl = computed(() => {
  if (!currentVideoUrl.value) return ''
  let url = currentVideoUrl.value.trim()

  // 处理以 // 开头的协议相对地址
  if (url.startsWith('//')) {
    url = 'https:' + url
  }

  // 如果已经是嵌入地址，直接返回
  if (url.startsWith('https://player.bilibili.com')) {
    return url
  }

  // 如果是普通视频页，例如 https://www.bilibili.com/video/BVxxxxx?p=1
  // 则提取 bvid 并构造嵌入播放器地址
  if (url.includes('bilibili.com/video/')) {
    // 简单截取 BV 号
    const match = url.match(/\/video\/(BV[0-9A-Za-z]+)/)
    const bvid = match ? match[1] : null
    if (bvid) {
      // 默认 p=1，外链播放
      return `https://player.bilibili.com/player.html?isOutside=true&bvid=${bvid}&p=1`
    }
  }

  // 兜底：仍然返回原始地址（虽然不一定能播，但不会影响其他类型链接）
  return url
})

const defaultChapters = [
  {
    id: 1,
    title: '第一章：基础入门',
    type: 'chapter',
    children: [
      { id: 11, title: '1.1 环境搭建', type: 'video', duration: 630, videoUrl: 'https://mdn.github.io/learning-area/html/multimedia-and-embedding/video-and-audio-content/rabbit320.mp4', description: '学习如何搭建开发环境' },
      { id: 12, title: '1.2 第一个程序', type: 'video', duration: 525, videoUrl: 'https://mdn.github.io/learning-area/html/multimedia-and-embedding/video-and-audio-content/rabbit320.mp4', description: '编写第一个Vue程序' }
    ]
  },
  {
    id: 2,
    title: '第二章：核心概念',
    type: 'chapter',
    children: [
      { id: 21, title: '2.1 响应式系统', type: 'video', duration: 920, videoUrl: 'https://mdn.github.io/learning-area/html/multimedia-and-embedding/video-and-audio-content/rabbit320.mp4', description: '深入理解Vue的响应式系统' },
      { id: 22, title: '2.2 组件开发', type: 'video', duration: 1210, videoUrl: 'https://mdn.github.io/learning-area/html/multimedia-and-embedding/video-and-audio-content/rabbit320.mp4', description: '学习组件化开发' }
    ]
  }
]
const chapters = ref(USE_MOCK ? defaultChapters : [])

// 获取所有视频章节
const allVideoChapters = computed(() => {
  const videos = []
  chapters.value.forEach(chapter => {
    if (chapter.children) {
      chapter.children.forEach(child => {
        if (child.type === 'video') {
          videos.push(child)
        }
      })
    }
  })
  return videos
})

// 当前视频索引
const currentVideoIndex = computed(() => {
  return allVideoChapters.value.findIndex(v => v.id === currentChapterId.value)
})

// 是否有上一个/下一个视频
const hasPrevious = computed(() => currentVideoIndex.value > 0)
const hasNext = computed(() => currentVideoIndex.value < allVideoChapters.value.length - 1)

const currentChapter = ref(null)

// 笔记从 store 按当前课程+章节筛选，支持时间点跳转
const notes = computed(() => {
  if (USE_MOCK) notesStore.loadFromStorage()
  return notesStore.getNotesByChapter(courseId, currentChapterId.value)
})

const messages = ref([
  {
    id: 1,
    user: '张三',
    avatar: '',
    content: '老师讲得很好，理解了响应式的原理',
    time: '2024-01-10 10:25'
  },
  {
    id: 2,
    user: '李四',
    avatar: '',
    content: '这块内容有点难，谁能帮忙解释一下？',
    time: '2024-01-10 10:30'
  }
])

onMounted(async () => {
  if (USE_MOCK) {
    notesStore.loadFromStorage()
    courseStatus.value = 'published'
  } else {
    try {
      const detailRes = await getCourseDetail(courseId)
      courseStatus.value = (detailRes?.data?.status || 'draft').toLowerCase()
      const res = await getCourseChapters(courseId)
      const list = (res.data || []).map(ch => ({
        id: ch.id,
        title: ch.title,
        type: 'chapter',
        children: [{
          id: ch.id,
          title: ch.title,
          type: 'video',
          duration: ch.videoDuration ?? ch.video_duration ?? 0,
          videoUrl: ch.videoUrl ?? ch.video_url ?? '',
          description: ch.description ?? ''
        }]
      }))
      chapters.value = list
      await progressStore.fetchCourseProgress(courseId)
      await notesStore.loadFromApi({ courseId })
      // 加载课程讨论
      await loadComments()
    } catch (e) {
      console.error('加载章节失败', e)
    }
  }
  const seekTime = route.query.t
  if (seekTime != null && seekTime !== '') {
    const sec = Math.max(0, parseFloat(seekTime))
    setTimeout(() => {
      currentTime.value = sec
      if (videoPlayer.value) videoPlayer.value.currentTime = sec
    }, 500)
  }
  if (!currentChapterId.value && allVideoChapters.value.length > 0) {
    currentChapterId.value = allVideoChapters.value[0].id
  }
  updateCurrentChapter()
  loadCourseProgress()
  watch(() => route.params.chapterId, (newId) => {
    if (newId) {
      currentChapterId.value = parseInt(newId)
      updateCurrentChapter()
    }
  })
})

onUnmounted(() => {
  // 清理定时器
  if (saveProgressTimer.value) {
    clearTimeout(saveProgressTimer.value)
  }
  stopBiliTracking()
  // 保存最终进度
  persistProgressNow({ force: true })
})

const stopBiliTracking = () => {
  biliTracking.value = false
  if (biliTimer.value) {
    clearInterval(biliTimer.value)
    biliTimer.value = null
  }
}

const startBiliTracking = () => {
  stopBiliTracking()
  if (!canStudy.value) return
  if (!currentChapter.value) return
  if (!isBilibiliUrl(currentVideoUrl.value)) return
  if (!duration.value || duration.value <= 0) return

  biliTracking.value = true
  biliTimer.value = setInterval(() => {
    if (!biliTracking.value) return
    if (!canStudy.value) return
    if (document.visibilityState !== 'visible') return
    if (!duration.value || duration.value <= 0) return

    const durationSec = Math.max(1, Math.round(duration.value))
    const next = Math.min(durationSec, (Number(biliStudySeconds.value) || 0) + 1)
    biliStudySeconds.value = next
    // 用 currentTime 统一驱动“笔记时间点/展示”
    currentTime.value = next
    // 播放中节流同步
    persistProgressNow({ force: false })

    if (next >= durationSec) {
      // 计时到达时长：标记完成并强制同步
      stopBiliTracking()
      progress.value = 100
      persistProgressNow({ force: true })
      ElMessage.success('本章节学习完成')
    }
  }, 1000)
}

const toggleBiliTracking = () => {
  if (!isBilibiliUrl(currentVideoUrl.value)) return
  if (biliTracking.value) {
    stopBiliTracking()
    persistProgressNow({ force: true })
  } else {
    startBiliTracking()
  }
}

const markBiliCompleted = () => {
  if (!isBilibiliUrl(currentVideoUrl.value)) return
  if (!duration.value || duration.value <= 0) {
    ElMessage.warning('该章节未配置视频时长（videoDuration），无法自动计算进度')
    return
  }
  const durationSec = Math.max(1, Math.round(duration.value))
  biliStudySeconds.value = durationSec
  currentTime.value = durationSec
  progress.value = 100
  stopBiliTracking()
  persistProgressNow({ force: true })
  ElMessage.success('已标记本章节完成')
}

// 按“视频时间”同步学习进度（播放中节流，暂停/切换/结束立即同步）
const persistProgressNow = (opts = {}) => {
  const { force = false } = opts
  if (!currentChapter.value || !currentChapterId.value) return
  if (!duration.value || duration.value <= 0) return

  const nowMs = Date.now()
  // 原生 video 用真实 currentTime；B 站用学习计时（biliStudySeconds/currentTime）
  const curSec = Math.max(0, Math.min(duration.value, Number(currentTime.value) || 0))
  const durationSec = Math.max(1, Math.round(duration.value))
  let curSecond = Math.floor(curSec)
  // ended/强制保存时，避免 floor(time) + round(duration) 导致最后只有 99%
  if (force && curSecond >= durationSec - 1) curSecond = durationSec
  const minIntervalMs = 5000 // 播放中每 5 秒落一次（避免刷接口）

  if (!force) {
    if (curSecond === lastProgressPersistSecond.value) return
    if (nowMs - lastProgressPersistMs.value < minIntervalMs) return
  }

  lastProgressPersistMs.value = nowMs
  lastProgressPersistSecond.value = curSecond

  // 统一走 progressStore：会同步到 localStorage + 内存 +（非 Mock）后端
  progressStore.saveProgress(Number(courseId), currentChapterId.value, curSecond, durationSec)
  progress.value = Math.min(100, Math.round((curSecond / durationSec) * 100))
  updateCourseProgress()
  lastStudyTime.value = new Date().toLocaleString()
}

// 兼容旧调用点：保留函数名，但内部走统一持久化逻辑
const saveProgressLocal = () => persistProgressNow({ force: true })

// 加载课程评论（按课程维度，与详情页 & 课程答疑区同步）
const loadComments = async () => {
  try {
    const res = await api.get('/messages', { params: { courseId } })
    comments.value = res.data || []
  } catch (e) {
    comments.value = []
  }
}

// 保存进度到服务器（非 Mock 时调用后端 API）
const saveProgressToServer = async () => {
  if (!currentChapter.value || duration.value === 0) return
  progressStore.saveProgress(Number(courseId), currentChapterId.value, Math.round(currentTime.value), duration.value)
}

// 从本地或 store（已从接口同步）加载进度
const loadProgressLocal = () => {
  if (!currentChapterId.value) return
  const data = progressStore.getChapterProgress(Number(courseId), currentChapterId.value)
  if (data) {
    currentTime.value = data.time || 0
    progress.value = data.percentage || 0
    if (isBilibiliUrl(currentVideoUrl.value)) {
      biliStudySeconds.value = Number(currentTime.value) || 0
      startBiliTracking()
    } else if (videoPlayer.value && videoPlayer.value.readyState >= 2) {
      videoPlayer.value.currentTime = currentTime.value
    } else {
      stopBiliTracking()
    }
  } else {
    currentTime.value = 0
    progress.value = 0
    if (isBilibiliUrl(currentVideoUrl.value)) {
      biliStudySeconds.value = 0
      startBiliTracking()
    } else {
      stopBiliTracking()
    }
  }
}

// 更新课程总进度（从 progressStore 或本地）
const updateCourseProgress = () => {
  const chapterIds = allVideoChapters.value.map(v => v.id)
  const { percentage, completedCount } = progressStore.getCourseProgress(Number(courseId), chapterIds)
  courseProgress.value = percentage
  let totalTime = 0
  allVideoChapters.value.forEach(video => {
    const p = progressStore.getChapterProgress(Number(courseId), video.id)
    if (p && typeof p.time === 'number') totalTime += p.time
  })
  totalStudyTime.value = totalTime
}

const loadCourseProgress = () => {
  updateCourseProgress()
}

const updateCurrentChapter = () => {
  videoLoadError.value = false
  for (const chapter of chapters.value) {
    if (chapter.id === currentChapterId.value) {
      // 优先用带 videoUrl 的子节点（接口返回的章节结构里视频在 children[0]）
      const child = (chapter.children || []).find(c => c.id === currentChapterId.value) || (chapter.children || [])[0]
      currentChapter.value = child && (child.videoUrl || child.video_url) ? child : chapter
      if (currentChapter.value.duration) duration.value = currentChapter.value.duration
      setTimeout(() => loadProgressLocal(), 100)
      return
    }
    for (const child of chapter.children || []) {
      if (child.id === currentChapterId.value) {
        currentChapter.value = child
        if (child.duration) duration.value = child.duration
        setTimeout(() => loadProgressLocal(), 100)
        return
      }
    }
  }
}

const handleChapterClick = (data) => {
  if (!canStudy.value) {
    ElMessage.warning('课程待审核，暂不可学习')
    return
  }
  if (data.type === 'video') {
    // 保存当前进度
    persistProgressNow({ force: true })
    // 切换到新章节
    currentChapterId.value = data.id
    updateCurrentChapter()
    // 更新路由
    if (route.path !== `/learn/${courseId}/${data.id}`) {
      // router.push(`/learn/${courseId}/${data.id}`)
    }
  }
}

const previousVideo = () => {
  if (!canStudy.value) {
    ElMessage.warning('课程待审核，暂不可学习')
    return
  }
  if (!hasPrevious.value) return
  persistProgressNow({ force: true })
  const prevIndex = currentVideoIndex.value - 1
  currentChapterId.value = allVideoChapters.value[prevIndex].id
  updateCurrentChapter()
  ElMessage.success('已切换到上一个视频')
}

const nextVideo = () => {
  if (!canStudy.value) {
    ElMessage.warning('课程待审核，暂不可学习')
    return
  }
  if (!hasNext.value) return
  persistProgressNow({ force: true })
  const nextIndex = currentVideoIndex.value + 1
  currentChapterId.value = allVideoChapters.value[nextIndex].id
  updateCurrentChapter()
  ElMessage.success('已切换到下一个视频')
}

const playOrPause = () => {
  if (!canStudy.value) {
    ElMessage.warning('课程待审核，暂不可学习')
    return
  }
  if (!videoPlayer.value) return
  
  if (isPlaying.value) {
    videoPlayer.value.pause()
  } else {
    videoPlayer.value.play()
  }
}

const handleSeek = (val) => {
  if (videoPlayer.value) {
    videoPlayer.value.currentTime = val
    currentTime.value = val
    persistProgressNow({ force: true })
  }
}

// 视频事件处理
const onVideoLoaded = () => {
  videoLoadError.value = false
  if (videoPlayer.value) {
    duration.value = videoPlayer.value.duration || 0
    const seekTo = seekAfterQualitySwitch.value >= 0 ? seekAfterQualitySwitch.value : currentTime.value
    seekAfterQualitySwitch.value = -1
    if (seekTo > 0) {
      videoPlayer.value.currentTime = seekTo
      currentTime.value = seekTo
    }
  }
}

const onVideoError = () => {
  videoLoadError.value = true
}

const onTimeUpdate = () => {
  if (videoPlayer.value) {
    currentTime.value = videoPlayer.value.currentTime
    // 播放中按时间节流同步（不会一直防抖导致永远不保存）
    persistProgressNow({ force: false })
  }
}

const onPlay = () => {
  isPlaying.value = true
}

const onPause = () => {
  isPlaying.value = false
  // 暂停时立即保存进度（落盘 +（非 Mock）写库）
  persistProgressNow({ force: true })
}

const onVideoEnded = () => {
  isPlaying.value = false
  // 视频播放完成，标记为100%
  progress.value = 100
  // ended 时保证 time=duration 并立即同步到各处
  currentTime.value = duration.value
  persistProgressNow({ force: true })
  ElMessage.success('恭喜！本章节学习完成')
  
  // 自动播放下一个视频（可选）
  // if (hasNext.value) {
  //   setTimeout(() => nextVideo(), 2000)
  // }
}

// 切换清晰度时保留的播放位置（切换后 seek 回去）
const seekAfterQualitySwitch = ref(-1)

// 切换清晰度
const changeQuality = (quality) => {
  if (quality === currentQuality.value) return
  if (videoPlayer.value) {
    seekAfterQualitySwitch.value = videoPlayer.value.currentTime
  }
  currentQuality.value = quality
  ElMessage.success(`已切换到 ${videoQualities.find(q => q.value === quality)?.label}`)
}

// 全屏（对整个播放区域：视频+控制栏）
const toggleFullscreen = () => {
  const el = videoWrapperRef.value
  if (!el) return
  if (document.fullscreenElement) {
    document.exitFullscreen()
  } else {
    el.requestFullscreen?.() || el.webkitRequestFullscreen?.()
  }
}

const formatTime = (sec) => {
  const m = Math.floor(sec / 60)
  const s = Math.floor(sec % 60)
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
}

const saveNote = () => {
  if (!noteContent.value.trim()) {
    ElMessage.warning('请输入笔记内容')
    return
  }
  const chapter = currentChapter.value
  notesStore.addNote({
    courseId,
    courseName: courseNameForNotes,
    chapterId: currentChapterId.value,
    chapterTitle: chapter?.title || '',
    content: noteContent.value,
    timePoint: Math.floor(currentTime.value),
    time: new Date().toLocaleString()
  })
  noteContent.value = ''
  ElMessage.success('笔记已保存，可在个人中心「我的笔记」查看')
}

const courseNameMap = { 1: 'Vue.js 从入门到精通', 2: '前端工程化实践', 3: 'React Native 开发', 4: 'Python 数据分析', 5: '机器学习入门' }
const courseNameForNotes = courseNameMap[courseId] || '当前课程'

const deleteNote = (noteId) => {
  notesStore.deleteNote(noteId)
  ElMessage.success('笔记已删除')
}

const seekToTimePoint = (timePoint) => {
  const sec = Number(timePoint) || 0
  currentTime.value = sec
  if (videoPlayer.value) {
    videoPlayer.value.currentTime = sec
    videoPlayer.value.play()
  }
  ElMessage.success(`已跳转到 ${formatTime(sec)}`)
}

const canDeleteComment = (msg) => {
  const me = userStore.userInfo || {}
  if (!me) return false
  if (userStore.role === 'admin') return true
  return msg.userId === me.id
}

const startReply = (msg) => {
  replyTarget.value = msg
}

const cancelReply = () => {
  replyTarget.value = null
}

const submitDiscussion = async () => {
  const content = commentContent.value.trim()
  if (!content) return
  try {
    const body = {
      courseId,
      content,
      parentId: replyTarget.value ? replyTarget.value.id : null
    }
    const res = await api.post('/messages', body)
    const saved = res.data
    comments.value.push(saved)
    commentContent.value = ''
    replyTarget.value = null
    ElMessage.success('已发表')
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '发表失败，请稍后重试')
  }
}

const deleteDiscussion = async (msg) => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '删除评论', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await api.delete(`/messages/${msg.id}`)
    comments.value = comments.value.filter(item => item.id !== msg.id)
    ElMessage.success('已删除')
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.response?.data?.message || '删除失败')
    }
  }
}
</script>

<style scoped>
.learning-container {
  max-width: 1400px;
  margin: 0 auto;
}

.sidebar-card {
  height: calc(100vh - 100px);
  overflow-y: auto;
}

.sidebar-card h4 {
  margin: 0;
}

.chapter-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.active-chapter {
  color: #409eff;
  font-weight: bold;
}

.content-card {
  min-height: 600px;
}

.chapter-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chapter-header h3 {
  margin: 0;
}

.progress-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.progress-info span {
  white-space: nowrap;
  font-size: 14px;
}

.progress-info .el-progress {
  width: 150px;
}

.video-container {
  width: 100%;
}

.video-player-wrapper {
  margin-bottom: 20px;
  border-radius: 8px;
  overflow: hidden;
  background: #000;
}

.video-player {
  width: 100%;
  height: 500px;
  display: block;
  background: #000;
}

.video-error-tip {
  width: 100%;
  height: 500px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #606266;
  padding: 24px;
  text-align: center;
}

.video-error-icon {
  font-size: 48px;
  color: #c0c4cc;
  margin-bottom: 16px;
}

.video-error-tip p {
  margin: 0 0 8px;
}

.video-error-hint {
  font-size: 13px;
  color: #909399;
  margin-top: 8px;
}

.video-error-hint code {
  background: #ebeef5;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 12px;
}

.custom-controls {
  background: rgba(0, 0, 0, 0.8);
  padding: 15px;
  color: white;
}

.time-display {
  text-align: center;
  margin-bottom: 10px;
  font-size: 14px;
}
.bilibili-hint {
  color: rgba(255, 255, 255, 0.7);
  font-size: 13px;
}

.progress-bar-wrapper {
  margin-bottom: 15px;
}

.control-buttons {
  display: flex;
  justify-content: center;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.progress-stats {
  background: #f5f7fa;
  padding: 20px;
  border-radius: 8px;
  margin-bottom: 20px;
}

.stat-item {
  text-align: center;
}

.stat-label {
  font-size: 14px;
  color: #666;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 24px;
  font-weight: bold;
  color: #409eff;
  margin-bottom: 10px;
}

.video-controls {
  margin-bottom: 20px;
}

.notes-section,
.messages-list {
  margin-top: 20px;
}

.note-input-section {
  margin-bottom: 20px;
}

.note-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
}

.current-time-tip {
  font-size: 12px;
  color: #999;
}

.empty-notes {
  padding: 40px 0;
}

.note-item {
  background: #f5f7fa;
  padding: 15px;
  border-radius: 8px;
  margin-bottom: 15px;
  border-left: 3px solid #409eff;
}

.note-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.note-time-point {
  background: #409eff;
  color: white;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: bold;
}

.note-time {
  font-size: 12px;
  color: #999;
  flex: 1;
  margin-left: 10px;
}

.note-actions {
  display: flex;
  gap: 4px;
  align-items: center;
}

.note-content {
  margin: 0;
  line-height: 1.6;
  color: #333;
}

.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 15px;
}

.message-content {
  flex: 1;
  background: #f5f7fa;
  padding: 12px;
  border-radius: 8px;
}

.message-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 5px;
}

.message-user {
  font-weight: bold;
  color: #333;
}

.message-time {
  font-size: 12px;
  color: #999;
}

.message-content p {
  margin: 0;
}
</style>

