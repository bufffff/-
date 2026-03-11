<template>
  <div class="teacher-student-progress">
    <h3 class="section-title">教学数据查看</h3>
    <el-row :gutter="20" class="summary-row">
      <el-col :xs="24" :sm="8">
        <el-card class="summary-card">
          <el-statistic title="选课学生总数" :value="summary.totalStudents" />
          <div class="summary-desc">当前筛选下的学生人数</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card class="summary-card">
          <el-statistic title="平均完成进度" :value="summary.avgProgress" suffix="%" />
          <div class="summary-desc">学生总体学习进度</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card class="summary-card">
          <div class="stat-title">各课程选课人数</div>
          <div class="stat-value-text">{{ summary.courseEnrollText }}</div>
          <div class="summary-desc">按课程统计选课人数</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top: 20px">
      <template #header>
        <div class="card-header">
          <span>学生学习进度与成绩明细</span>
          <el-select v-model="selectedCourse" placeholder="选择课程" style="width: 220px">
            <el-option
              v-for="course in courseOptions"
              :key="course.value"
              :label="course.label"
              :value="course.value"
            />
          </el-select>
        </div>
      </template>

      <el-table :data="filteredStudents" border style="width: 100%">
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="progress-detail">
              <h4>详细学习进度</h4>
              <el-timeline>
                <el-timeline-item
                  v-for="chapter in row.chapters"
                  :key="chapter.id"
                  :timestamp="chapter.title"
                  placement="top"
                >
                  <el-card>
                    <div class="chapter-progress">
                      <el-progress :percentage="chapter.progress" :stroke-width="6" />
                      <div class="chapter-info">
                        <span>观看时长: {{ formatTime(chapter.studyTime) }} / {{ formatTime(chapter.duration) }}</span>
                        <el-tag v-if="chapter.progress === 100" type="success" size="small">已完成</el-tag>
                        <el-tag v-else-if="chapter.progress > 0" type="warning" size="small">学习中</el-tag>
                        <el-tag v-else type="info" size="small">未开始</el-tag>
                      </div>
                    </div>
                  </el-card>
                </el-timeline-item>
              </el-timeline>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="学生" width="120" />
        <el-table-column prop="course" label="课程" width="200" />
        <el-table-column label="学习进度" width="250">
          <template #default="{ row }">
            <div class="progress-cell">
              <el-progress :percentage="row.progress" :stroke-width="10" />
              <div class="progress-text">
                <span>{{ row.progress }}%</span>
                <span class="completed-chapters">{{ row.completedChapters }}/{{ row.totalChapters }} 章节</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="lastActive" label="最近学习" width="160" />
        <el-table-column prop="totalStudyTime" label="总学习时长" width="120">
          <template #default="{ row }">
            {{ formatTime(row.totalStudyTime) }}
          </template>
        </el-table-column>
        <el-table-column label="测试成绩" width="180">
          <template #default="{ row }">
            <div v-if="row.exams && row.exams.length > 0">
              <div v-for="exam in row.exams" :key="exam.id" class="exam-item">
                <span>{{ exam.title }}</span>
                <span class="score" :class="getScoreClass(exam.score)">{{ exam.score }}分</span>
              </div>
            </div>
            <span v-else class="no-exam">暂无测试</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button text type="primary" @click="viewDetail(row)">查看详情</el-button>
            <el-button text type="success" @click="sendMessage(row)">沟通</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'

const selectedCourse = ref('all')

const courseOptions = [
  { label: '全部课程', value: 'all' },
  { label: 'Vue.js 从入门到精通', value: 'vue' },
  { label: '前端工程化实践', value: 'fe' }
]

const studentList = ref([
  {
    id: 1,
    name: '李同学',
    course: 'Vue.js 从入门到精通',
    courseKey: 'vue',
    progress: 72,
    completedChapters: 3,
    totalChapters: 4,
    totalStudyTime: 3240, // 秒
    lastActive: '今天 09:20',
    chapters: [
      { id: 11, title: '1.1 环境搭建', progress: 100, studyTime: 630, duration: 630 },
      { id: 12, title: '1.2 第一个程序', progress: 100, studyTime: 525, duration: 525 },
      { id: 21, title: '2.1 响应式系统', progress: 85, studyTime: 782, duration: 920 },
      { id: 22, title: '2.2 组件开发', progress: 0, studyTime: 0, duration: 1210 }
    ],
    exams: [
      { id: 1, title: 'Vue 基础测验', score: 85 },
      { id: 2, title: '组件测验', score: 78 }
    ]
  },
  {
    id: 2,
    name: '王同学',
    course: '前端工程化实践',
    courseKey: 'fe',
    progress: 54,
    completedChapters: 2,
    totalChapters: 5,
    totalStudyTime: 2100,
    lastActive: '昨天 21:10',
    chapters: [
      { id: 1, title: '第一章：工具链配置', progress: 100, studyTime: 1200, duration: 1200 },
      { id: 2, title: '第二章：构建优化', progress: 60, studyTime: 900, duration: 1500 },
      { id: 3, title: '第三章：代码规范', progress: 0, studyTime: 0, duration: 800 },
      { id: 4, title: '第四章：测试框架', progress: 0, studyTime: 0, duration: 1000 },
      { id: 5, title: '第五章：部署流程', progress: 0, studyTime: 0, duration: 1100 }
    ],
    exams: [
      { id: 1, title: '构建工具测验', score: 74 }
    ]
  },
  {
    id: 3,
    name: '张同学',
    course: 'Vue.js 从入门到精通',
    courseKey: 'vue',
    progress: 100,
    completedChapters: 4,
    totalChapters: 4,
    totalStudyTime: 3285,
    lastActive: '今天 14:30',
    chapters: [
      { id: 11, title: '1.1 环境搭建', progress: 100, studyTime: 630, duration: 630 },
      { id: 12, title: '1.2 第一个程序', progress: 100, studyTime: 525, duration: 525 },
      { id: 21, title: '2.1 响应式系统', progress: 100, studyTime: 920, duration: 920 },
      { id: 22, title: '2.2 组件开发', progress: 100, studyTime: 1210, duration: 1210 }
    ],
    exams: [
      { id: 1, title: 'Vue 基础测验', score: 92 },
      { id: 2, title: '组件测验', score: 88 }
    ]
  }
])

const filteredStudents = computed(() => {
  if (selectedCourse.value === 'all') return studentList.value
  return studentList.value.filter(s => s.courseKey === selectedCourse.value)
})

// 教学数据汇总：选课人数、学生总体进度、各课程选课人数
const summary = computed(() => {
  const list = filteredStudents.value
  const totalStudents = list.length
  const avgProgress = totalStudents > 0
    ? Math.round(list.reduce((sum, s) => sum + s.progress, 0) / totalStudents)
    : 0
  const byCourse = {}
  list.forEach(s => {
    byCourse[s.course] = (byCourse[s.course] || 0) + 1
  })
  const courseEnrollText = Object.entries(byCourse)
    .map(([name, count]) => `${name}:${count}人`)
    .join('；') || '-'
  return {
    totalStudents,
    avgProgress,
    courseEnrollText
  }
})

const formatTime = (seconds) => {
  if (!seconds) return '0:00'
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  const secs = seconds % 60
  if (hours > 0) {
    return `${hours}:${String(minutes).padStart(2, '0')}:${String(secs).padStart(2, '0')}`
  }
  return `${minutes}:${String(secs).padStart(2, '0')}`
}

const getScoreClass = (score) => {
  if (score >= 90) return 'score-excellent'
  if (score >= 80) return 'score-good'
  if (score >= 60) return 'score-pass'
  return 'score-fail'
}

const viewDetail = (row) => {
  ElMessage.info(`查看 ${row.name} 的详细学习报告（功能待完善）`)
}

const sendMessage = (row) => {
  ElMessage.info(`已向 ${row.name} 发送消息（示例）`)
}
</script>

<style scoped>
.teacher-student-progress {
  max-width: 1200px;
  margin: 0 auto;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.progress-cell {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.progress-text {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #666;
}

.completed-chapters {
  color: #999;
}

.exam-item {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #666;
  margin-bottom: 5px;
}

.exam-item:last-child {
  margin-bottom: 0;
}

.score {
  font-weight: bold;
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

.no-exam {
  color: #999;
  font-size: 12px;
}

.progress-detail {
  padding: 20px;
  background: #f9fafc;
}

.progress-detail h4 {
  margin: 0 0 20px;
  color: #333;
}

.chapter-progress {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.chapter-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: #666;
}

.section-title {
  margin: 0 0 16px;
  font-size: 18px;
  color: #303133;
}

.summary-row {
  margin-bottom: 0;
}

.summary-card {
  text-align: center;
}

.summary-card .stat-title {
  font-size: 14px;
  color: #909399;
  margin-bottom: 8px;
}

.summary-desc {
  margin-top: 8px;
  font-size: 12px;
}

.stat-value-text {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  line-height: 1.5;
}
</style>

