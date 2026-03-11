<template>
  <div class="personal-center">
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card class="profile-card">
          <div class="profile-info">
            <el-avatar :size="80" :src="userInfo.avatar">
              <span v-if="!userInfo.avatar">{{ userInfo.name?.charAt(0) || '用' }}</span>
            </el-avatar>
            <h3>{{ userInfo.name }}</h3>
            <p class="user-role">{{ roleText }}</p>
            <el-button type="primary" link size="small" @click="openEditProfile">
              编辑资料
            </el-button>
            <el-divider />
            <div class="profile-stats">
              <div class="stat-item">
                <div class="stat-value">{{ stats.courses }}</div>
                <div class="stat-label">已学课程</div>
              </div>
              <div class="stat-item">
                <div class="stat-value">{{ stats.studyHoursText }}</div>
                <div class="stat-label">学习时长</div>
              </div>
              <div class="stat-item">
                <div class="stat-value">{{ stats.completedExams }}</div>
                <div class="stat-label">已完成测试</div>
              </div>
              <div class="stat-item">
                <div class="stat-value" :class="stats.avgScoreClass">{{ stats.avgScoreText }}</div>
                <div class="stat-label">测试平均分</div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="18">
        <el-tabs v-model="activeTab">
          <el-tab-pane label="学习记录" name="learning">
            <el-card>
              <el-table :data="learningRecords" style="width: 100%">
                <el-table-column prop="courseName" label="课程名称" />
                <el-table-column prop="chapter" label="章节" />
                <el-table-column prop="learnTime" label="学习时长" />
                <el-table-column label="学习时间">
                  <template #default="{ row }">
                    {{ row.updateTime }}
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="150">
                  <template #default="{ row }">
                    <el-button type="primary" size="small" @click="router.push(row.learnPath || '/courses')">继续学习</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </el-tab-pane>
          
          <el-tab-pane label="测试记录" name="exams">
            <el-card>
              <el-table :data="examRecords" style="width: 100%" border>
                <el-table-column prop="examName" label="测试名称" min-width="200" />
                <el-table-column label="成绩" width="200">
                  <template #default="{ row }">
                    <div class="score-cell">
                      <span class="score-value" :class="getScoreClass(row.score, row.totalScore)">
                        {{ row.score }} / {{ row.totalScore }}
                      </span>
                      <el-progress 
                        :percentage="row.accuracy" 
                        :color="getProgressColor(row.accuracy)"
                        :stroke-width="8"
                        style="width: 100px; margin-left: 10px"
                      />
                    </div>
                  </template>
                </el-table-column>
                <el-table-column prop="accuracy" label="正确率" width="100" align="center">
                  <template #default="{ row }">
                    <el-tag :type="getAccuracyType(row.accuracy)" size="small">
                      {{ row.accuracy }}%
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="submitTime" label="提交时间" width="180" />
                <el-table-column label="操作" width="150" fixed="right">
                  <template #default="{ row }">
                    <el-button type="primary" size="small" @click="viewExamDetail(row)">
                      查看详情
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </el-tab-pane>
          
          <el-tab-pane label="我的笔记" name="notes">
            <el-card>
              <p class="notes-tip">笔记在学习页视频播放时按时间点记录，点击「去播放」可跳转到该时间点继续学习。</p>
              <div v-if="notes.length === 0" class="empty-notes">
                <el-empty description="暂无笔记，在学习页观看视频时可记录笔记" />
              </div>
              <div
                v-for="note in notes"
                :key="note.id"
                class="note-item"
              >
                <div class="note-header">
                  <span class="note-course">{{ note.courseName || '课程' }}</span>
                  <span class="note-time-point-tag">{{ formatNoteTimePoint(note.timePoint) }}</span>
                  <span class="note-time">{{ note.time }}</span>
                </div>
                <p class="note-content">{{ note.content }}</p>
                <div class="note-footer">
                  <span class="note-chapter">{{ note.chapterTitle || '本章节' }}</span>
                  <el-button size="small" type="primary" @click="goToPlay(note)">去播放</el-button>
                  <el-button size="small" type="danger" text @click="deleteNote(note.id)">删除</el-button>
                </div>
              </div>
            </el-card>
          </el-tab-pane>
        </el-tabs>
      </el-col>
    </el-row>

    <!-- 编辑资料弹窗 -->
    <el-dialog
      v-model="editDialogVisible"
      title="编辑个人资料"
      width="420px"
    >
      <el-form label-width="80px">
        <el-form-item label="姓名">
          <el-input v-model="editForm.name" placeholder="请输入显示姓名" />
        </el-form-item>
        <el-form-item label="头像">
          <el-upload
            class="avatar-uploader"
            :show-file-list="false"
            :before-upload="handleAvatarBeforeUpload"
          >
            <img v-if="editForm.avatar" :src="editForm.avatar" class="avatar-preview" />
            <div v-else class="avatar-upload-placeholder">
              <el-icon><Plus /></el-icon>
              <span class="avatar-upload-text">从本地选择图片</span>
            </div>
          </el-upload>
          <div class="avatar-tip">支持从电脑本地选择图片，不选择则使用默认头像。</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="editDialogVisible = false">取 消</el-button>
          <el-button type="primary" :loading="savingProfile" @click="saveProfile">
            保 存
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useNotesStore } from '@/stores/notes'
import { useProgressStore } from '@/stores/progress'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()
const notesStore = useNotesStore()
const progressStore = useProgressStore()

const activeTab = ref('learning')

const userInfo = computed(() => userStore.userInfo || {
  name: '用户',
  avatar: '',
  email: ''
})

const roleText = computed(() => {
  const roleMap = {
    student: '学生',
    teacher: '教师',
    admin: '管理员'
  }
  return roleMap[userStore.role] || '学生'
})

// 个人学习数据统计：已学课程、学习时长、测试成绩等（使用 progressData，需在 onMounted 中先调用 getAllProgress）
const stats = computed(() => {
  const all = progressStore.progressData
  const courseIds = new Set(Object.keys(all || {}))
  let totalSeconds = 0
  Object.values(all || {}).forEach(chapters => {
    Object.values(chapters || {}).forEach(p => {
      if (p && typeof p.time === 'number') totalSeconds += p.time
    })
  })
  const hours = Math.floor(totalSeconds / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  const studyHoursText = hours > 0 ? `${hours}h${minutes}min` : `${minutes}min`
  const completedExams = examRecords.value.length
  const totalScore = examRecords.value.reduce((sum, r) => sum + (r.score || 0), 0)
  const avgScore = completedExams > 0 ? Math.round(totalScore / completedExams) : 0
  let avgScoreClass = 'score-pass'
  if (avgScore >= 90) avgScoreClass = 'score-excellent'
  else if (avgScore >= 80) avgScoreClass = 'score-good'
  else if (avgScore < 60) avgScoreClass = 'score-fail'
  return {
    courses: courseIds.size,
    studyHoursText,
    completedExams,
    avgScoreText: completedExams > 0 ? `${avgScore}分` : '-',
    avgScoreClass
  }
})

const learningRecords = ref([])
const examRecords = ref([])

const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'

async function loadExamRecords() {
  if (USE_MOCK) {
    const recordsKey = 'exam_records'
    const stored = localStorage.getItem(recordsKey)
    if (stored) {
      try {
        const records = JSON.parse(stored)
        examRecords.value = records.map(r => ({
          examId: r.examId,
          examName: r.examTitle || r.examName,
          score: r.score,
          totalScore: r.totalScore || 100,
          accuracy: r.accuracy,
          submitTime: r.submitTime
        }))
      } catch (_) {}
    }
    return
  }
  try {
    const api = (await import('@/api/index')).default
    const res = await api.get('/exams/records')
    examRecords.value = (res.data || []).map(r => ({
      examId: r.examId,
      examName: r.examName || r.title,
      score: r.score,
      totalScore: r.totalScore || 100,
      accuracy: typeof r.accuracy === 'number' ? r.accuracy : 0,
      submitTime: r.submittedAt || r.submitTime || ''
    }))
  } catch (e) {
    console.error('加载测试记录失败', e)
  }
}

async function loadLearningRecords() {
  if (USE_MOCK) {
    learningRecords.value = [
      { courseName: 'Vue.js 从入门到精通', chapter: '第二章：核心概念', learnTime: '2小时30分钟', updateTime: '2024-01-10 14:30', learnPath: '/learn/1/21' },
      { courseName: '前端工程化实践', chapter: '第一章：工具链配置', learnTime: '1小时15分钟', updateTime: '2024-01-09 10:20', learnPath: '/learn/2/1' }
    ]
    return
  }
  try {
    const api = (await import('@/api/index')).default
    const my = await api.get('/courses/my')
    const enrollList = my.data || []

    // 课程标题映射：courseId -> title
    const titleMap = {}
    enrollList.forEach(e => {
      if (e.courseId != null) {
        titleMap[Number(e.courseId)] = e.courseTitle || '课程'
      }
    })

    // 进度数据：来自 progressStore.getAllProgress() 填充的 progressData
    const all = progressStore.progressData || {}

    const records = Object.entries(all).map(([cid, chapters]) => {
      const courseIdNum = Number(cid)
      let totalSeconds = 0
      let lastUpdated = null
      Object.values(chapters || {}).forEach(p => {
        if (p && typeof p.time === 'number') totalSeconds += p.time
        if (p && p.updatedAt) {
          const t = new Date(p.updatedAt)
          if (!isNaN(t.getTime())) {
            if (!lastUpdated || t > lastUpdated) lastUpdated = t
          }
        }
      })
      const enroll = enrollList.find(e => Number(e.courseId) === courseIdNum)
      const courseName = titleMap[courseIdNum] || enroll?.courseTitle || '课程'
      const learnTime = formatDurationText(totalSeconds)
      const updateTime = (enroll && enroll.lastStudyTime) || formatDateTime(lastUpdated) || '-'
      return {
        courseName,
        chapter: '-',
        learnTime,
        updateTime,
        learnPath: `/learn/${courseIdNum}`
      }
    })

    // 按最近学习时间倒序
    learningRecords.value = records.sort((a, b) => {
      const ta = new Date(a.updateTime || 0).getTime()
      const tb = new Date(b.updateTime || 0).getTime()
      return tb - ta
    })
  } catch (e) {
    learningRecords.value = []
  }
}

function formatDurationText(totalSeconds) {
  if (!totalSeconds || totalSeconds <= 0) return '-'
  const hours = Math.floor(totalSeconds / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  if (hours > 0) return `${hours}小时${minutes}分钟`
  return `${minutes}分钟`
}

function formatDateTime(d) {
  if (!d) return ''
  const date = d instanceof Date ? d : new Date(d)
  if (isNaN(date.getTime())) return ''
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hh = String(date.getHours()).padStart(2, '0')
  const mm = String(date.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${day} ${hh}:${mm}`
}

const getScoreClass = (score, totalScore) => {
  const percentage = (score / totalScore) * 100
  if (percentage >= 90) return 'score-excellent'
  if (percentage >= 80) return 'score-good'
  if (percentage >= 60) return 'score-pass'
  return 'score-fail'
}

const getProgressColor = (percentage) => {
  if (percentage >= 90) return '#67c23a'
  if (percentage >= 80) return '#409eff'
  if (percentage >= 60) return '#e6a23c'
  return '#f56c6c'
}

const getAccuracyType = (accuracy) => {
  if (accuracy >= 90) return 'success'
  if (accuracy >= 80) return 'info'
  if (accuracy >= 60) return 'warning'
  return 'danger'
}

const viewExamDetail = (row) => {
  const key = `exam_result_${row.examId}`
  const stored = USE_MOCK ? localStorage.getItem(key) : null
  if (stored) {
    try {
      const result = JSON.parse(stored)
      ElMessageBox.alert(
        `试卷：${result.examTitle}\n得分：${result.score}/${result.totalScore}分\n正确率：${result.accuracy}%\n正确题数：${result.correctCount}/${result.totalCount}\n用时：${result.duration}分钟\n提交时间：${result.submitTime}`,
        '测试详情',
        { confirmButtonText: '确定', type: 'info' }
      )
    } catch (_) {
      ElMessage.error('加载详情失败')
    }
    return
  }
  ElMessageBox.alert(
    `试卷：${row.examName}\n得分：${row.score}/${row.totalScore || 100}分\n正确率：${row.accuracy}%\n提交时间：${row.submitTime}`,
    '测试详情',
    { confirmButtonText: '确定', type: 'info' }
  )
}

onMounted(async () => {
  await progressStore.getAllProgress()
  loadExamRecords()
  loadLearningRecords()
  if (USE_MOCK) notesStore.loadFromStorage()
  else await notesStore.loadFromApi()
})

const notes = computed(() => notesStore.getAllNotes())

function formatNoteTimePoint(sec) {
  if (sec == null) return ''
  const m = Math.floor(Number(sec) / 60)
  const s = Math.floor(Number(sec) % 60)
  return `视频 ${m}:${String(s).padStart(2, '0')}`
}

function goToPlay(note) {
  router.push({ path: `/learn/${note.courseId}/${note.chapterId}`, query: { t: note.timePoint } })
}

function deleteNote(id) {
  notesStore.deleteNote(id)
  ElMessage.success('笔记已删除')
}

// 编辑个人资料：姓名与头像
const editDialogVisible = ref(false)
const editForm = ref({
  name: '',
  avatar: ''
})

function openEditProfile() {
  editForm.value.name = userInfo.value.name || ''
  editForm.value.avatar = userInfo.value.avatar || ''
  editDialogVisible.value = true
}

const savingProfile = ref(false)

async function saveProfile() {
  if (!editForm.value.name) {
    ElMessage.warning('姓名不能为空')
    return
  }
  savingProfile.value = true
  const result = await userStore.updateProfile({
    name: editForm.value.name,
    avatar: editForm.value.avatar
  })
  savingProfile.value = false
  if (result.success) {
    ElMessage.success('个人资料已更新')
    editDialogVisible.value = false
  } else {
    ElMessage.error(result.message || '更新失败')
  }
}

function handleAvatarBeforeUpload(file) {
  const isImage = file.type?.startsWith('image/')
  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return false
  }

  // 限制原始文件大小，避免过大的图片
  const MAX_SIZE = 2 * 1024 * 1024 // 2MB
  if (file.size > MAX_SIZE) {
    ElMessage.error('图片过大，请选择不超过 2MB 的图片')
    return false
  }

  const reader = new FileReader()
  reader.onload = (e) => {
    const img = new Image()
    img.onload = () => {
      // 将头像裁剪为正方形并缩放到固定尺寸，控制 Base64 长度
      const side = Math.min(img.width, img.height)
      const sx = (img.width - side) / 2
      const sy = (img.height - side) / 2
      const SIZE = 256
      const canvas = document.createElement('canvas')
      canvas.width = SIZE
      canvas.height = SIZE
      const ctx = canvas.getContext('2d')
      if (!ctx) {
        editForm.value.avatar = e.target?.result || ''
        return
      }
      ctx.drawImage(img, sx, sy, side, side, 0, 0, SIZE, SIZE)
      // 使用 jpeg 并稍微压缩，进一步减小体积
      const dataUrl = canvas.toDataURL('image/jpeg', 0.85)
      editForm.value.avatar = dataUrl
    }
    img.src = e.target?.result || ''
  }
  reader.readAsDataURL(file)
  // 阻止自动上传，由我们手动读取并保存到后端
  return false
}

onMounted(() => {
  loadExamRecords()
  notesStore.loadFromStorage()
})
</script>

<style scoped>
.personal-center {
  max-width: 1200px;
  margin: 0 auto;
}

.profile-card {
  text-align: center;
}

.profile-info h3 {
  margin: 15px 0 5px;
}

.user-role {
  color: #999;
  font-size: 14px;
}

.profile-stats {
  display: flex;
  justify-content: space-around;
  margin-top: 20px;
}

.stat-item {
  text-align: center;
}

.stat-value {
  font-size: 24px;
  font-weight: bold;
  color: #409eff;
  margin-bottom: 5px;
}

.stat-label {
  font-size: 12px;
  color: #999;
}

.avatar-uploader {
  display: inline-block;
}

.avatar-preview {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  display: block;
  object-fit: cover;
}

.avatar-upload-placeholder {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  border: 1px dashed #d9d9d9;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #909399;
  cursor: pointer;
}

.avatar-upload-text {
  font-size: 12px;
  margin-top: 4px;
}

.avatar-tip {
  font-size: 12px;
  color: #909399;
  margin-left: 10px;
}

.note-item {
  border-bottom: 1px solid #eee;
  padding-bottom: 15px;
  margin-bottom: 15px;
}

.note-item:last-child {
  border-bottom: none;
  margin-bottom: 0;
}

.note-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
}

.note-course {
  font-weight: bold;
  color: #409eff;
}

.note-time {
  font-size: 12px;
  color: #999;
}

.note-content {
  color: #666;
  line-height: 1.6;
}

.notes-tip {
  font-size: 13px;
  color: #909399;
  margin-bottom: 16px;
}

.empty-notes {
  padding: 24px 0;
}

.note-time-point-tag {
  font-size: 12px;
  background: #409eff;
  color: #fff;
  padding: 2px 8px;
  border-radius: 4px;
  margin-left: 8px;
}

.note-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px solid #eee;
}

.note-chapter {
  font-size: 12px;
  color: #909399;
}

.score-cell {
  display: flex;
  align-items: center;
}

.score-value {
  font-weight: bold;
  font-size: 16px;
}

.score-excellent {
  color: #67c23a;
}

.score-good {
  color: #409eff;
}

.score-pass {
  color: #e6a23c;
}

.score-fail {
  color: #f56c6c;
}
</style>

