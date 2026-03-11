<template>
  <div class="home-container">
    <el-row :gutter="20">
      <el-col :span="24">
        <el-card class="welcome-card">
          <h2>欢迎来到在线学习平台</h2>
          <p>开始你的学习之旅，探索丰富的课程资源</p>
        </el-card>
      </el-col>
    </el-row>
    
    <el-row :gutter="20" class="stats-row">
      <el-col :xs="24" :sm="12" :md="8">
        <el-card class="stat-card">
          <el-statistic title="我的课程" :value="stats.myCourses" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="8">
        <el-card class="stat-card">
          <el-statistic title="学习时长(小时)" :value="stats.studyHours" :precision="1" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="8">
        <el-card class="stat-card">
          <el-statistic title="已完成测试" :value="stats.completedExams" />
        </el-card>
      </el-col>
    </el-row>
    
    <el-row :gutter="20" style="margin-bottom: 20px">
      <el-col :span="24">
        <el-card class="highlight-card">
          <template #header>
            <div class="card-header">
              <h3>实时互动答疑</h3>
              <el-tag type="success">WebSocket 实时通讯</el-tag>
            </div>
          </template>
          <p class="highlight-desc">集成 WebSocket 技术，构建实时通讯系统。支持课程公共答疑区（师生互动）与一对一即时通讯，为学生提供及时的学习支持。</p>
          <div class="highlight-actions">
            <el-button type="primary" @click="router.push('/qa')">课程答疑区</el-button>
            <el-button type="success" @click="router.push('/im')">一对一即时通讯</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="24">
        <el-card>
          <template #header>
            <h3>最近学习</h3>
          </template>
          <el-table :data="recentCourses" style="width: 100%">
            <el-table-column prop="courseName" label="课程名称" />
            <el-table-column prop="progress" label="进度" width="200">
              <template #default="{ row }">
                <el-progress :percentage="row.progress" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button type="primary" size="small" @click="goToCourse(row.courseId)">
                  继续学习
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useProgressStore } from '@/stores/progress'
import api from '@/api'

const router = useRouter()
const progressStore = useProgressStore()

const stats = ref({
  myCourses: 0,
  studyHours: 0,
  completedExams: 0
})

const recentCourses = ref([])

const goToCourse = (courseId) => {
  router.push(`/learn/${courseId}`)
}

onMounted(async () => {
  try {
    const token = localStorage.getItem('token')

    // 我的课程：只有登录后才请求，避免未登录时后端报错
    let my = []
    if (token) {
      const myRes = await api.get('/courses/my')
      my = myRes.data || []
      stats.value.myCourses = my.length

      // 先用后端 enrollments.progress 占位，后面用章节进度统一覆盖
      recentCourses.value = my.slice(0, 3).map(item => ({
        courseId: item.courseId,
        courseName: item.courseTitle || '课程',
        progress: typeof item.progress === 'number' ? item.progress : 0
      }))
    } else {
      stats.value.myCourses = 0
      recentCourses.value = []
    }

    // 学习进度与学习时长
    await progressStore.getAllProgress()
    const all = progressStore.progressData || {}
    let totalSeconds = 0
    Object.values(all).forEach(chapters => {
      Object.values(chapters || {}).forEach(p => {
        if (p && typeof p.time === 'number') totalSeconds += p.time
      })
    })
    stats.value.studyHours = Number((totalSeconds / 3600).toFixed(1))

    // 统一按章节进度计算每门课程的完成度（与学习页/个人中心一致）
    const courseProgressMap = {}
    Object.entries(all || {}).forEach(([cid, chapters]) => {
      let sum = 0
      let count = 0
      Object.values(chapters || {}).forEach(p => {
        if (p && typeof p.percentage === 'number') {
          sum += p.percentage
          count++
        }
      })
      if (count > 0) {
        courseProgressMap[Number(cid)] = Math.round(sum / count)
      }
    })

    if (token && my.length > 0) {
      recentCourses.value = my.slice(0, 3).map(item => {
        const cidNum = Number(item.courseId)
        const pStore = courseProgressMap[cidNum]
        const pEnroll = typeof item.progress === 'number' ? item.progress : 0
        return {
          courseId: item.courseId,
          courseName: item.courseTitle || '课程',
          progress: typeof pStore === 'number' ? pStore : pEnroll
        }
      })
    }

    // 完成的测试次数：仅登录后才请求
    if (token) {
      const examRes = await api.get('/exams/records')
      stats.value.completedExams = (examRes.data || []).length
    } else {
      stats.value.completedExams = 0
    }
  } catch (e) {
    // 出错时保持默认 0，不影响页面展示
    console.error('加载首页统计数据失败', e)
  }
})
</script>

<style scoped>
.home-container {
  max-width: 1200px;
  margin: 0 auto;
}

.welcome-card {
  background: linear-gradient(135deg, #a5d8ee 0%, #e9afc8 100%);
  color: white;
  text-align: center;
  margin-bottom: 20px;
}

.welcome-card h2 {
  color: white;
  margin: 0;
}

.welcome-card p {
  color: rgba(255, 255, 255, 0.9);
  margin: 10px 0 0;
}

.stats-row {
  margin-bottom: 20px;
}

.stat-card {
  text-align: center;
}

.highlight-card .card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.highlight-desc {
  color: #606266;
  line-height: 1.6;
  margin: 0 0 16px;
}

.highlight-actions {
  display: flex;
  gap: 12px;
}
</style>

