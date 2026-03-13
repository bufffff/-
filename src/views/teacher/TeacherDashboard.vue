<template>
  <div class="teacher-dashboard">
    <h3 class="section-title">教学数据概览</h3>
    <el-row :gutter="20">
      <el-col :xs="24" :md="6">
        <el-card>
          <div class="stat-title">课程总数</div>
          <div class="stat-value">{{ stats.totalCourses }}</div>
          <el-progress :percentage="100" :stroke-width="10" status="success" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="6">
        <el-card>
          <div class="stat-title">选课学生总数</div>
          <div class="stat-value">{{ stats.totalStudents }}</div>
          <div class="stat-desc">各课程选课人数合计</div>
          <el-progress :percentage="65" :stroke-width="10" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="6">
        <el-card>
          <div class="stat-title">学生总体进度</div>
          <div class="stat-value">{{ stats.avgProgress }}%</div>
          <div class="stat-desc">全体学生平均完成度</div>
          <el-progress :percentage="stats.avgProgress" :stroke-width="10" status="success" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="6">
        <el-card>
          <div class="stat-title">测试场次</div>
          <div class="stat-value">{{ stats.tests }}</div>
          <el-progress :percentage="45" :stroke-width="10" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :xs="24" :md="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>课程选课人数与进度</span>
              <el-button type="primary" size="small" @click="goCourseManage">课程管理</el-button>
            </div>
          </template>
          <div ref="courseBarRef" class="chart-card__chart"></div>
          <el-table :data="courseList" border style="width: 100%; margin-top: 12px">
            <el-table-column prop="name" label="课程" min-width="160" />
            <el-table-column prop="students" label="选课人数" width="100" align="center" />
            <el-table-column label="学生总体进度" width="160">
              <template #default="{ row }">
                <el-progress :percentage="row.progress" :stroke-width="8" />
                <span class="progress-text">{{ row.progress }}%</span>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>测试与学情</span>
              <el-button-group>
                <el-button type="primary" size="small" @click="goQuestionBank">题库管理</el-button>
                <el-button type="success" size="small" @click="goExamManage">试卷管理</el-button>
                <el-button type="warning" size="small" @click="goStudentProgress">学情监控</el-button>
              </el-button-group>
            </div>
          </template>
          <div ref="examBarRef" class="chart-card__chart"></div>
          <el-table :data="examList" border style="width: 100%; margin-top: 12px">
            <el-table-column prop="title" label="测试" />
            <el-table-column prop="course" label="课程" />
            <el-table-column prop="avgScore" label="均分" width="100" />
            <el-table-column prop="submitCount" label="提交人数" width="100" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :xs="24" :md="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>答疑区（最近）</span>
            </div>
          </template>
          <div class="qa-list">
            <div v-for="item in qaList" :key="item.id" class="qa-item">
              <div class="qa-title">{{ item.course }} · {{ item.chapter }}</div>
              <div class="qa-content">{{ item.content }}</div>
              <div class="qa-meta">
                <span>{{ item.student }}</span>
                <span>{{ item.time }}</span>
                <el-button type="primary" text size="small">回复</el-button>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>一对一消息（最近）</span>
            </div>
          </template>
          <div class="qa-list">
            <div v-for="msg in imMessages" :key="msg.id" class="qa-item">
              <div class="qa-title">{{ msg.student }}</div>
              <div class="qa-content">{{ msg.content }}</div>
              <div class="qa-meta">
                <span>{{ msg.time }}</span>
                <el-button type="primary" text size="small" @click="goIm">去聊天</el-button>
              </div>
            </div>
            <el-empty v-if="imMessages.length === 0" description="暂无一对一消息，先去即时通讯聊聊吧" :image-size="60" />
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useChatStore } from '@/stores/chat'
import * as echarts from 'echarts'

const router = useRouter()
const userStore = useUserStore()
const chatStore = useChatStore()

const loading = ref(false)
const stats = ref({
  totalCourses: 0,
  totalStudents: 0,
  avgProgress: 0,
  tests: 0
})

const courseList = ref([])
const examList = ref([])
const qaList = ref([])

const courseBarRef = ref(null)
const examBarRef = ref(null)
let courseChart
let examChart

const teacherName = computed(() => userStore.userInfo?.name || userStore.userInfo?.username || '')

// 一对一消息列表：基于全局聊天 store 的真实会话记录
const imMessages = computed(() => {
  const chats = chatStore.privateChats
  const obj = typeof chats === 'object' && chats !== null && 'value' in chats ? chats.value : chats
  const all = []
  Object.entries(obj || {}).forEach(([peerId, list]) => {
    ;(list || []).forEach(msg => {
      all.push({
        id: msg.id,
        peerId,
        student: msg.fromName || '学生',
        content: msg.content,
        time: msg.time
      })
    })
  })
  // 按时间倒序，取最近若干条
  return all
    .filter(m => !!m.content)
    .sort((a, b) => new Date(b.time || 0) - new Date(a.time || 0))
    .slice(0, 10)
})

const loadDashboard = async () => {
  loading.value = true
  try {
    const me = userStore.userInfo
    if (!me) {
      ElMessage.warning('请先登录教师账户')
      return
    }

    const teacherId = me.id || me.userId
    const { default: api } = await import('@/api/index')

    // 1. 加载所有课程与测试
    const [courseRes, examRes] = await Promise.all([
      api.get('/courses'),
      api.get('/exams')
    ])

    const allCourses = courseRes.data || []
    const allExams = examRes.data || []

    // 只统计当前教师创建的课程
    const myCourses = allCourses.filter(c => c.teacherId === teacherId)
    const myCourseIds = myCourses.map(c => c.id)
    const myCourseTitleMap = myCourses.reduce((map, c) => {
      map[c.id] = c.title || c.name
      return map
    }, {})

    // 课程概览
    const totalCourses = myCourses.length
    const totalStudents = myCourses.reduce((sum, c) => sum + (c.studentCount || 0), 0)

    // 2. 统计测试：以老师课程下的考试为准
    const myExams = allExams.filter(e => myCourseIds.includes(e.courseId))
    stats.value.tests = myExams.length

    // 调用后端聚合接口，获取每张试卷的提交人数与均分
    const examStatsMap = {}
    for (const e of myExams) {
      try {
        const res = await api.get(`/exams/${e.id}/stats`)
        examStatsMap[e.id] = res.data || {}
      } catch {
        // 单张试卷统计失败时忽略，避免影响整体页面
      }
    }

    examList.value = myExams.map(e => {
      const st = examStatsMap[e.id] || {}
      return {
        id: e.id,
        title: e.title,
        course: myCourseTitleMap[e.courseId] || '未知课程',
        avgScore: st.avgScore ?? '-',
        submitCount: st.submitCount ?? '-'
      }
    })

    // 3. 课程表：使用真实课程与选课人数
    courseList.value = myCourses.map(c => ({
      id: c.id,
      name: c.title || c.name,
      students: c.studentCount || 0,
      // 当前没有教师维度的进度汇总，这里使用占位 0，后续可接入后端聚合接口
      progress: 0
    }))

    // 4. 最近答疑：从各课程的讨论区拉取最新评论
    const qaItems = []
    for (const course of myCourses) {
      try {
        const res = await api.get('/messages', { params: { courseId: course.id } })
        const list = res.data || []
        list.slice(-5).forEach(m => {
          qaItems.push({
            id: m.id,
            course: course.title || course.name,
            chapter: '', // 目前留言未区分章节
            content: m.content,
            student: m.userName || '',
            time: m.time || ''
          })
        })
      } catch {
        // 单门课程失败时忽略，避免影响整体仪表盘
      }
    }
    // 按时间倒序取最近若干条
    qaList.value = qaItems.reverse().slice(0, 10)

    // 5. 顶部统计
    stats.value.totalCourses = totalCourses
    stats.value.totalStudents = totalStudents
    // 暂无真实聚合进度，保持为 0，后端支持后可替换
    stats.value.avgProgress = 0

    // 6. 渲染图表
    renderCharts()
  } catch (e) {
    console.error('加载教学中心数据失败', e)
    ElMessage.error('加载教学中心数据失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

const renderCharts = () => {
  nextTick(() => {
    // 课程选课人数柱状图
    if (courseBarRef.value) {
      if (!courseChart) {
        courseChart = echarts.init(courseBarRef.value)
      }
      courseChart.setOption({
        tooltip: { trigger: 'axis' },
        xAxis: {
          type: 'category',
          data: courseList.value.map(c => c.name)
        },
        yAxis: { type: 'value' },
        series: [
          {
            type: 'bar',
            data: courseList.value.map(c => c.students),
            itemStyle: {
              color: '#67C23A'
            },
            barWidth: '40%'
          }
        ]
      })
    }

    // 每门课程测试数量柱状图
    if (examBarRef.value) {
      if (!examChart) {
        examChart = echarts.init(examBarRef.value)
      }
      const testCountMap = {}
      examList.value.forEach(e => {
        const key = e.course || '未关联课程'
        testCountMap[key] = (testCountMap[key] || 0) + 1
      })
      const courseNames = Object.keys(testCountMap)
      const testCounts = courseNames.map(name => testCountMap[name])

      examChart.setOption({
        tooltip: { trigger: 'axis' },
        xAxis: {
          type: 'category',
          data: courseNames
        },
        yAxis: { type: 'value' },
        series: [
          {
            type: 'bar',
            data: testCounts,
            itemStyle: {
              color: '#409EFF'
            },
            barWidth: '40%'
          }
        ]
      })
    }
  })
}

onMounted(() => {
  // 如果刷新后还未拉取用户信息，先尝试恢复
  if (!userStore.userInfo) {
    userStore.getUserInfo().then(loadDashboard)
  } else {
    loadDashboard()
  }

  window.addEventListener('resize', () => {
    courseChart && courseChart.resize()
    examChart && examChart.resize()
  })
})

const goCourseManage = () => router.push('/teacher/courses')
const goQuestionBank = () => router.push('/teacher/question-bank')
const goExamManage = () => router.push('/teacher/exams')
const goStudentProgress = () => router.push('/teacher/students')
const goIm = () => router.push('/im')
</script>

<style scoped>
.teacher-dashboard {
  max-width: 1400px;
  margin: 0 auto;
}

.section-title {
  margin: 0 0 16px;
  font-size: 18px;
  color: #303133;
}

.stat-title {
  color: #999;
  margin-bottom: 8px;
}

.stat-desc {
  font-size: 12px;
  color: #909399;
  margin-bottom: 8px;
}

.progress-text {
  font-size: 12px;
  color: #606266;
  margin-left: 8px;
}

.stat-value {
  font-size: 26px;
  font-weight: bold;
  margin-bottom: 8px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chart-card__chart {
  width: 100%;
  height: 260px;
}

.qa-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.qa-item {
  background: #f7f9fc;
  border-radius: 8px;
  padding: 12px;
}

.qa-title {
  font-weight: 600;
  margin-bottom: 4px;
}

.qa-content {
  color: #666;
  margin-bottom: 6px;
}

.qa-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: #999;
}
</style>

