<template>
  <div class="admin-system-monitor">
    <h3 class="section-title">系统数据与运行监控</h3>

    <!-- 平台数据统计（来自数据库真实数据） -->
    <div class="subsection">平台数据统计</div>
    <el-row :gutter="20">
      <el-col :xs="24" :sm="12" :md="6">
        <el-card>
          <el-statistic title="用户总数" :value="platformStats.users" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card>
          <el-statistic title="课程总数" :value="platformStats.courses" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card>
          <el-statistic title="试卷/测试数" :value="platformStats.exams" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card>
          <el-statistic title="学习笔记数（抽样）" :value="platformStats.notes" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 资源与运行状态（结合业务数据进行概览） -->
    <div class="subsection">资源与运行状态</div>
    <el-row :gutter="20">
      <el-col :xs="24" :md="8">
        <el-card>
          <template #header>
            <div class="card-header"><span>资源占用</span></div>
          </template>
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="已发布课程数">{{ platformStats.publishedCourses }}</el-descriptions-item>
            <el-descriptions-item label="在学学生数">{{ platformStats.students }}</el-descriptions-item>
            <el-descriptions-item label="总选课人次">{{ platformStats.totalEnrolls }}</el-descriptions-item>
            <el-descriptions-item label="课程讨论条数（抽样）">{{ platformStats.discuss }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="8">
        <el-card>
          <template #header>
            <div class="card-header"><span>运行状态</span></div>
          </template>
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="平台用户数">{{ platformStats.users }}</el-descriptions-item>
            <el-descriptions-item label="教师人数">{{ platformStats.teachers }}</el-descriptions-item>
            <el-descriptions-item label="考试场次">{{ platformStats.exams }}</el-descriptions-item>
            <el-descriptions-item label="学习笔记数（抽样）">{{ platformStats.notes }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="8">
        <el-card>
          <template #header>
            <div class="card-header"><span>运维操作</span></div>
          </template>
          <el-space direction="vertical" style="width: 100%">
            <el-button type="primary" @click="backup">立即备份</el-button>
            <el-button type="warning" @click="restart">重启服务</el-button>
            <el-button type="danger" @click="clearCache">清理缓存</el-button>
          </el-space>
        </el-card>
      </el-col>
    </el-row>

    <!-- 统计分析摘要（基于业务统计） -->
    <div class="subsection">统计分析摘要</div>
    <el-card>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="平台用户总数">{{ platformStats.users }}</el-descriptions-item>
        <el-descriptions-item label="在学学生数">{{ platformStats.students }}</el-descriptions-item>
        <el-descriptions-item label="已发布课程数">{{ platformStats.publishedCourses }}</el-descriptions-item>
        <el-descriptions-item label="总选课人次">{{ platformStats.totalEnrolls }}</el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'

const platformStats = ref({
  users: 0,
  students: 0,
  teachers: 0,
  courses: 0,
  publishedCourses: 0,
  exams: 0,
  notes: 0,
  totalEnrolls: 0,
  discuss: 0
})

const loadSystemStats = async () => {
  try {
    const { default: api } = await import('@/api/index')

    // 用户统计
    const contactsRes = await api.get('/auth/contacts')
    const users = contactsRes.data || []
    let students = 0
    let teachers = 0
    let admins = 1 // 当前管理员
    users.forEach(u => {
      const r = (u.role || 'student').toLowerCase()
      if (r === 'teacher') teachers++
      else if (r === 'admin') admins++
      else students++
    })

    // 课程与选课
    const courseRes = await api.get('/courses')
    const courses = courseRes.data || []
    const published = courses.filter(c => (c.status || '').toLowerCase() === 'published')
    const totalEnrolls = published.reduce((sum, c) => sum + (c.studentCount || 0), 0)

    // 考试
    const examRes = await api.get('/exams')
    const exams = examRes.data || []

    // 笔记与讨论（抽样几门课程）
    let notesCount = 0
    let discussCount = 0
    for (const c of courses.slice(0, 5)) {
      try {
        const notesRes = await api.get('/notes', { params: { courseId: c.id } })
        const nList = notesRes.data || []
        notesCount += Array.isArray(nList) ? nList.length : 0
      } catch {}

      try {
        const msgRes = await api.get('/messages', { params: { courseId: c.id } })
        const mList = msgRes.data || []
        discussCount += Array.isArray(mList) ? mList.length : 0
      } catch {}
    }

    platformStats.value.users = users.length + 1
    platformStats.value.students = students
    platformStats.value.teachers = teachers
    platformStats.value.courses = courses.length
    platformStats.value.publishedCourses = published.length
    platformStats.value.exams = exams.length
    platformStats.value.notes = notesCount
    platformStats.value.totalEnrolls = totalEnrolls
    platformStats.value.discuss = discussCount
  } catch (e) {
    console.error('加载系统监控数据失败', e)
    ElMessage.error('加载系统监控数据失败，请稍后重试')
  }
}

onMounted(() => {
  loadSystemStats()
})

const backup = () => ElMessage.success('已触发备份任务（示例）')
const restart = () => ElMessage.info('已触发服务重启（示例）')
const clearCache = () => ElMessage.success('缓存清理完成（示例）')
</script>

<style scoped>
.admin-system-monitor {
  max-width: 1200px;
  margin: 0 auto;
}

.section-title {
  margin: 0 0 20px;
  font-size: 18px;
  color: #303133;
}

.subsection {
  font-size: 15px;
  font-weight: 600;
  color: #606266;
  margin: 24px 0 12px;
}

.subsection:first-of-type {
  margin-top: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
