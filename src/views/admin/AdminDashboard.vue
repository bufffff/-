<template>
  <div class="admin-dashboard">
    <h2>后台管理</h2>
    <p class="dashboard-desc">系统管理员对全平台用户、课程、互动内容、系统数据的综合管理、审核与统计分析</p>

    <!-- 综合管理入口 -->
    <div class="section-title">综合管理</div>
    <el-row :gutter="20" class="manage-cards">
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="manage-card" shadow="hover" @click="goUsers">
          <el-statistic title="用户管理" :value="stats.totalUsers">
            <template #prefix>
              <el-icon><User /></el-icon>
            </template>
          </el-statistic>
          <div class="manage-meta">全平台用户 · 角色与状态</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="manage-card" shadow="hover" @click="goCourses">
          <el-statistic title="课程管理" :value="stats.totalCourses">
            <template #prefix>
              <el-icon><Reading /></el-icon>
            </template>
          </el-statistic>
          <div class="manage-meta">课程列表 · 选课与审核</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="manage-card" shadow="hover" @click="goContent">
          <el-statistic title="互动与审核" :value="stats.pending">
            <template #prefix>
              <el-icon><ChatDotRound /></el-icon>
            </template>
          </el-statistic>
          <div class="manage-meta">内容审核 · 答疑与讨论</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="manage-card" shadow="hover" @click="goMonitor">
          <el-statistic title="系统数据" :value="stats.todayActive">
            <template #prefix>
              <el-icon><DataLine /></el-icon>
            </template>
          </el-statistic>
          <div class="manage-meta">运行监控 · 资源与运维</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 统计分析 -->
    <div class="section-title">统计分析</div>
    <el-row :gutter="20">
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card">
          <el-statistic title="总用户数" :value="stats.totalUsers">
            <template #prefix>
              <el-icon><User /></el-icon>
            </template>
          </el-statistic>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card">
          <el-statistic title="总课程数" :value="stats.totalCourses">
            <template #prefix>
              <el-icon><Reading /></el-icon>
            </template>
          </el-statistic>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card">
          <el-statistic title="今日活跃" :value="stats.todayActive">
            <template #prefix>
              <el-icon><DataAnalysis /></el-icon>
            </template>
          </el-statistic>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card">
          <el-statistic title="待审核" :value="stats.pending">
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-statistic>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :xs="24" :md="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>用户角色分布</span>
            </div>
          </template>
          <div ref="rolePieRef" class="chart-card__chart"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>平台数据概览</span>
            </div>
          </template>
          <div ref="overviewBarRef" class="chart-card__chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :xs="24" :md="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>快捷入口</span>
            </div>
          </template>
          <el-space wrap>
            <el-button type="primary" @click="goUsers">用户管理</el-button>
            <el-button type="success" @click="goCourses">课程管理</el-button>
            <el-button type="warning" @click="goContent">内容审核</el-button>
            <el-button @click="goInteraction">互动内容</el-button>
            <el-button type="info" @click="goMonitor">系统监控</el-button>
            <el-button @click="backup">立即备份</el-button>
          </el-space>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>待审核内容</span>
            </div>
          </template>
          <el-table :data="pendingContent" border size="small">
            <el-table-column prop="type" label="类型" width="100" />
            <el-table-column prop="title" label="标题/摘要" show-overflow-tooltip />
            <el-table-column prop="owner" label="提交人" width="100" />
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button text type="success" size="small" @click="approve(row)">通过</el-button>
                <el-button text type="danger" size="small" @click="reject(row)">拒绝</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="24">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>系统运行监控</span>
              <el-button text type="primary" @click="goMonitor">详情</el-button>
            </div>
          </template>
          <el-descriptions :column="4" border size="small">
            <el-descriptions-item label="平台用户总数">{{ stats.totalUsers }}</el-descriptions-item>
            <el-descriptions-item label="在学学生数">{{ stats.roleStudent }}</el-descriptions-item>
            <el-descriptions-item label="已发布课程数">{{ stats.activeCourses }}</el-descriptions-item>
            <el-descriptions-item label="总选课人次">{{ stats.totalEnrolls }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { User, Reading, DataAnalysis, Search, ChatDotRound, DataLine } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'

const router = useRouter()

const stats = ref({
  totalUsers: 0,
  totalCourses: 0,
  todayActive: 0,
  pending: 0,
  activeCourses: 0,
  todayVisits: 0,
  roleStudent: 0,
  roleTeacher: 0,
  roleAdmin: 0,
  totalEnrolls: 0,
  examCount: 0,
  notesCount: 0,
  discussCount: 0
})

const rolePieRef = ref(null)
const overviewBarRef = ref(null)
let roleChart
let overviewChart

const renderCharts = () => {
  nextTick(() => {
    // 用户角色分布饼图
    if (rolePieRef.value) {
      if (!roleChart) {
        roleChart = echarts.init(rolePieRef.value)
      }
      roleChart.setOption({
        tooltip: { trigger: 'item' },
        legend: { bottom: 0 },
        series: [
          {
            name: '角色',
            type: 'pie',
            radius: ['40%', '70%'],
            avoidLabelOverlap: false,
            itemStyle: {
              borderRadius: 6,
              borderColor: '#fff',
              borderWidth: 2
            },
            label: { formatter: '{b}: {c} ({d}%)' },
            data: [
              { value: stats.value.roleStudent, name: '学生' },
              { value: stats.value.roleTeacher, name: '教师' },
              { value: stats.value.roleAdmin, name: '管理员' }
            ]
          }
        ]
      })
    }

    // 平台数据概览柱状图
    if (overviewBarRef.value) {
      if (!overviewChart) {
        overviewChart = echarts.init(overviewBarRef.value)
      }
      overviewChart.setOption({
        tooltip: { trigger: 'axis' },
        xAxis: {
          type: 'category',
          data: ['已发布课程', '考试场次', '讨论数（抽样）', '学习笔记（抽样）']
        },
        yAxis: { type: 'value' },
        series: [
          {
            type: 'bar',
            data: [
              stats.value.activeCourses,
              stats.value.examCount,
              stats.value.discussCount,
              stats.value.notesCount
            ],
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

// 待审核内容：基于真实课程（草稿/未发布）、试题和讨论，做一个轻量级汇总展示
const pendingContent = ref([])

const loadAdminData = async () => {
  try {
    const { default: api } = await import('@/api/index')

    // 1. 用户列表（通过 auth/contacts 间接获取全部用户，当前接口未提供专门的 admin 用户列表）
    const contactsRes = await api.get('/auth/contacts')
    const users = contactsRes.data || []
    // contacts 不包含当前管理员自己，这里简单按角色估算总数时 +1
    const totalUsers = users.length + 1
    const roleCount = users.reduce(
      (acc, u) => {
        const r = (u.role || 'student').toLowerCase()
        if (r === 'teacher') acc.teacher++
        else if (r === 'admin') acc.admin++
        else acc.student++
        return acc
      },
      { student: 0, teacher: 0, admin: 1 } // 预留当前管理员
    )

    // 2. 课程与选课统计
    const courseRes = await api.get('/courses')
    const courses = courseRes.data || []
    const totalCourses = courses.length
    const publishedCourses = courses.filter(c => (c.status || '').toLowerCase() === 'published')
    const totalEnrolls = publishedCourses.reduce((sum, c) => sum + (c.studentCount || 0), 0)

    // 3. 考试统计
    const examRes = await api.get('/exams')
    const exams = examRes.data || []

    // 4. 学习笔记 & 讨论条数（使用部分课程的 notes / messages 接口进行抽样统计）
    let notesCount = 0
    let discussCount = 0
    for (const course of courses.slice(0, 5)) {
      try {
        const res = await api.get('/notes', { params: { courseId: course.id } })
        const list = res.data || []
        notesCount += Array.isArray(list) ? list.length : 0
      } catch {
        // 忽略单门课程失败
      }
    }

    // 5. 基于真实数据构造“待审核内容”（真实未发布课程）
    const pendingCourses = courses
      .filter(c => (c.status || '').toLowerCase() !== 'published')
      .map(c => ({
        id: `course-${c.id}`,
        courseId: c.id,
        type: '课程',
        title: c.title || c.name,
        owner: c.teacherName || '教师',
        submittedAt: ''
      }))

    // 简单从部分课程的讨论中抽取若干条统计讨论总数（抽样），不再加入待审核列表
    for (const c of courses.slice(0, 3)) {
      try {
        const res = await api.get('/messages', { params: { courseId: c.id } })
        const list = res.data || []
        discussCount += Array.isArray(list) ? list.length : 0
      } catch {
        // 忽略单门课程失败
      }
    }

    pendingContent.value = pendingCourses

    stats.value.totalUsers = totalUsers
    stats.value.totalCourses = totalCourses
    stats.value.roleStudent = roleCount.student
    stats.value.roleTeacher = roleCount.teacher
    stats.value.roleAdmin = roleCount.admin
    stats.value.totalEnrolls = totalEnrolls
    stats.value.examCount = exams.length
    stats.value.notesCount = notesCount
    stats.value.discussCount = discussCount
    stats.value.activeCourses = publishedCourses.length
    stats.value.pending = pendingContent.value.length
    // todayActive / todayVisits 暂无专门接口，先保持为 0，可按需要接入日志统计服务
    renderCharts()
  } catch (e) {
    console.error('加载后台管理数据失败', e)
    ElMessage.error('加载后台管理数据失败，请稍后重试')
  }
}

onMounted(() => {
  loadAdminData()
  window.addEventListener('resize', () => {
    roleChart && roleChart.resize()
    overviewChart && overviewChart.resize()
  })
})

const approve = async (row) => {
  try {
    if (row.type === '课程' && row.courseId) {
      const { default: api } = await import('@/api/index')
      await api.post(`/admin/courses/${row.courseId}/approve`)
    }
    pendingContent.value = pendingContent.value.filter(item => item.id !== row.id)
    stats.value.pending = Math.max(0, stats.value.pending - 1)
    ElMessage.success('已通过')
  } catch (e) {
    console.error('审核通过失败', e)
    ElMessage.error('审核通过失败，请稍后重试')
  }
}

const reject = async (row) => {
  try {
    if (row.type === '课程' && row.courseId) {
      const { default: api } = await import('@/api/index')
      await api.post(`/admin/courses/${row.courseId}/reject`)
    }
    pendingContent.value = pendingContent.value.filter(item => item.id !== row.id)
    stats.value.pending = Math.max(0, stats.value.pending - 1)
    ElMessage.warning('已拒绝')
  } catch (e) {
    console.error('审核拒绝失败', e)
    ElMessage.error('审核拒绝失败，请稍后重试')
  }
}

const goUsers = () => router.push('/admin/users')
const goCourses = () => router.push('/admin/courses')
const goContent = () => router.push('/admin/content')
const goInteraction = () => router.push('/admin/interaction')
const goMonitor = () => router.push('/admin/monitor')
const backup = () => ElMessage.success('已触发备份任务（示例）')
</script>

<style scoped>
.admin-dashboard {
  max-width: 1400px;
  margin: 0 auto;
}

.admin-dashboard h2 {
  margin: 0;
  color: #303133;
}

.dashboard-desc {
  margin: 8px 0 20px;
  color: #606266;
  font-size: 14px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 12px;
}

.manage-cards {
  margin-bottom: 24px;
}

.manage-card {
  cursor: pointer;
  text-align: center;
}

.manage-card:hover {
  border-color: #409eff;
}

.manage-meta {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}

.stat-card {
  text-align: center;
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
</style>
