<template>
  <div class="exam-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <h3>在线测试</h3>
          <el-input
            v-model="searchKeyword"
            placeholder="搜索测试"
            style="width: 300px"
            clearable
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </div>
      </template>
      
      <el-table :data="filteredExams" border style="width: 100%">
        <el-table-column prop="title" label="测试名称" min-width="200" />
        <el-table-column prop="course" label="所属课程" width="180" />
        <el-table-column label="题目数量" width="100" align="center">
          <template #default="{ row }">
            {{ row.questions?.length || 0 }} 题
          </template>
        </el-table-column>
        <el-table-column prop="totalScore" label="总分" width="80" align="center" />
        <el-table-column prop="duration" label="考试时长" width="120" align="center">
          <template #default="{ row }">
            {{ row.duration }} 分钟
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag v-if="row.hasTaken" type="success">已完成</el-tag>
            <el-tag v-else type="warning">未完成</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="成绩" width="150">
          <template #default="{ row }">
            <span v-if="row.hasTaken" :class="getScoreClass(row.score, row.totalScore)">
              {{ row.score }} / {{ row.totalScore }}
            </span>
            <span v-else class="no-score">--</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button 
              v-if="!row.hasTaken"
              type="primary" 
              @click="startExam(row)"
            >
              开始测试
            </el-button>
            <el-button-group v-else>
              <el-button type="success" @click="viewResult(row)">
                查看成绩
              </el-button>
              <el-button type="info" @click="retakeExam(row)">
                重新测试
              </el-button>
            </el-button-group>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useExamStore } from '@/stores/exam'
import { getExams } from '@/api/exam'
import api from '@/api'

const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'
const router = useRouter()
const examStore = useExamStore()
const searchKeyword = ref('')
const exams = ref([])

onMounted(async () => {
  if (USE_MOCK) {
    loadExams()
    loadExamStatus()
  } else {
    try {
      const res = await getExams()
      const list = (res.data || []).map(exam => ({
        id: exam.id,
        title: exam.title,
        duration: exam.duration || 60,
        totalScore: exam.totalScore || 100,
        course: exam.courseId ? `课程${exam.courseId}` : '通用',
        questions: [],
        hasTaken: false,
        score: null
      }))
      exams.value = list
      const token = localStorage.getItem('token')
      if (token) {
        const recordsRes = await api.get('/exams/records')
        const records = recordsRes.data || []
        exams.value.forEach(exam => {
          const record = records.find(r => r.examId === exam.id)
          if (record) {
            exam.hasTaken = true
            exam.score = record.score
          }
        })
      }
    } catch (e) {
      console.error('加载测试列表失败', e)
    }
  }
})

const loadExams = () => {
  const publishedExams = examStore.getPublishedExams()
  exams.value = publishedExams.map(exam => ({
    ...exam,
    hasTaken: false,
    score: null
  }))
}

const loadExamStatus = () => {
  const recordsKey = 'exam_records'
  const stored = localStorage.getItem(recordsKey)
  if (stored) {
    try {
      const records = JSON.parse(stored)
      exams.value.forEach(exam => {
        const record = records.find(r => r.examId === exam.id)
        if (record) {
          exam.hasTaken = true
          exam.score = record.score
        }
      })
    } catch (_) {}
  }
}

const filteredExams = computed(() => {
  if (!searchKeyword.value) return exams.value
  const keyword = searchKeyword.value.toLowerCase()
  return exams.value.filter(exam =>
    (exam.title || '').toLowerCase().includes(keyword) ||
    (exam.course || '').toLowerCase().includes(keyword)
  )
})

const getScoreClass = (score, totalScore) => {
  const percentage = (score / totalScore) * 100
  if (percentage >= 90) return 'score-excellent'
  if (percentage >= 80) return 'score-good'
  if (percentage >= 60) return 'score-pass'
  return 'score-fail'
}

const startExam = (exam) => {
  ElMessageBox.confirm(
    `测试名称：${exam.title}\n题目数量：${exam.questions?.length ?? '加载中'} 题\n考试时长：${exam.duration} 分钟\n总分：${exam.totalScore} 分\n\n开始测试后计时开始，请合理安排时间。`,
    '确认开始测试',
    {
      confirmButtonText: '开始测试',
      cancelButtonText: '取消',
      type: 'info',
    }
  ).then(() => {
    router.push(`/exam/${exam.id}`)
  }).catch(() => {})
}

const viewResult = (exam) => {
  // 从本地存储加载详细结果
  const key = `exam_result_${exam.id}`
  const stored = localStorage.getItem(key)
  
  if (stored) {
    try {
      const result = JSON.parse(stored)
      // 显示成绩详情
      ElMessageBox.alert(
        `试卷：${result.examTitle}\n得分：${result.score}/${result.totalScore}分\n正确率：${result.accuracy}%\n正确题数：${result.correctCount}/${result.totalCount}\n用时：${result.duration}分钟\n提交时间：${result.submitTime}`,
        '测试成绩',
        {
          confirmButtonText: '查看详情',
          type: 'info'
        }
      ).then(() => {
        router.push(`/exam/${exam.id}`)
      })
    } catch (error) {
      ElMessage.error('加载成绩失败')
    }
  } else {
    ElMessage.warning('暂无详细记录')
  }
}

const retakeExam = (exam) => {
  ElMessageBox.confirm(
    '确定要重新测试吗？之前的成绩将被覆盖。',
    '确认重新测试',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(() => {
    router.push(`/exam/${exam.id}`)
  }).catch(() => {})
}
</script>

<style scoped>
.exam-list {
  max-width: 1200px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-header h3 {
  margin: 0;
}

.score-excellent {
  color: #67c23a;
  font-weight: bold;
}

.score-good {
  color: #409eff;
  font-weight: bold;
}

.score-pass {
  color: #e6a23c;
  font-weight: bold;
}

.score-fail {
  color: #f56c6c;
  font-weight: bold;
}

.no-score {
  color: #999;
}
</style>

