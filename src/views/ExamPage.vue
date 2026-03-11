<template>
  <div class="exam-container">
    <el-card>
      <template #header>
        <div class="exam-header">
          <h3>{{ examInfo.title }}</h3>
          <div class="exam-timer">
            <el-icon><Clock /></el-icon>
            <span>剩余时间: {{ formatTime(remainingTime) }}</span>
          </div>
        </div>
      </template>
      
      <el-alert
        :title="`共 ${examInfo.questions?.length || 0} 道题，总分 ${examInfo.totalScore} 分`"
        type="info"
        :closable="false"
        style="margin-bottom: 20px"
      />
      
      <!-- 答题进度 -->
      <div class="answer-progress">
        <div class="progress-info">
          <span>答题进度：{{ answeredCount }} / {{ examInfo.questions?.length || 0 }}</span>
          <el-progress 
            :percentage="Math.round((answeredCount / (examInfo.questions?.length || 1)) * 100)" 
            :stroke-width="8"
            :color="getProgressColor(Math.round((answeredCount / (examInfo.questions?.length || 1)) * 100))"
          />
        </div>
        <div class="question-nav">
          <el-button 
            v-for="(q, index) in examInfo.questions" 
            :key="q.id"
            :type="getQuestionButtonType(q.id, index)"
            size="small"
            circle
            @click="scrollToQuestion(index)"
          >
            {{ index + 1 }}
          </el-button>
        </div>
      </div>
      
      <el-form ref="examFormRef" :model="answers">
        <div
          v-for="(question, index) in examInfo.questions"
          :key="question.id"
          class="question-item"
        >
          <el-card>
            <h4 class="question-title">
              {{ index + 1 }}. {{ question.title }}
              <span class="question-score">({{ question.score }}分)</span>
            </h4>
            
            <el-form-item
              v-if="question.type === 'choice'"
              :label="`选项${String.fromCharCode(65 + i)}`"
              v-for="(option, i) in question.options"
              :key="i"
            >
              <el-radio-group v-model="answers[question.id]">
                <el-radio :label="String.fromCharCode(65 + i)">
                  {{ option }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
            
            <el-form-item v-if="question.type === 'judge'">
              <el-radio-group v-model="answers[question.id]">
                <el-radio label="true">正确</el-radio>
                <el-radio label="false">错误</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-card>
        </div>
      </el-form>
      
      <div class="exam-footer">
        <el-button type="primary" size="large" @click="submitExam">
          提交试卷
        </el-button>
      </div>
    </el-card>
    
    <!-- 成绩对话框 -->
    <el-dialog v-model="resultDialogVisible" title="测试结果" width="800px" :close-on-click-modal="false">
      <div class="result-content">
        <div class="result-summary">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="试卷名称">{{ examResult.examTitle }}</el-descriptions-item>
            <el-descriptions-item label="总分">{{ examResult.totalScore }}分</el-descriptions-item>
            <el-descriptions-item label="得分" :span="2">
              <span class="score-display" :class="getScoreClass(examResult.score, examResult.totalScore)">
                {{ examResult.score }}分
              </span>
            </el-descriptions-item>
            <el-descriptions-item label="正确率">
              <el-progress 
                :percentage="examResult.accuracy" 
                :color="getProgressColor(examResult.accuracy)"
                :stroke-width="20"
              />
              {{ examResult.accuracy }}%
            </el-descriptions-item>
            <el-descriptions-item label="正确题数">
              {{ examResult.correctCount }} / {{ examResult.totalCount }}
            </el-descriptions-item>
            <el-descriptions-item label="用时">{{ examResult.duration }}分钟</el-descriptions-item>
            <el-descriptions-item label="提交时间">{{ examResult.submitTime }}</el-descriptions-item>
          </el-descriptions>
        </div>
        
        <el-divider>答题详情</el-divider>
        
        <div class="result-details">
          <div 
            v-for="(detail, index) in examResult.details" 
            :key="detail.questionId"
            class="detail-item"
            :class="{ 'correct': detail.isCorrect, 'wrong': !detail.isCorrect }"
          >
            <div class="detail-header">
              <span class="question-number">{{ index + 1 }}.</span>
              <span class="question-title">{{ detail.questionTitle }}</span>
              <el-tag :type="detail.isCorrect ? 'success' : 'danger'" size="small">
                {{ detail.isCorrect ? `+${detail.score}分` : '0分' }}
              </el-tag>
            </div>
            <div class="detail-answers">
              <div class="answer-item">
                <span class="answer-label">你的答案：</span>
                <span :class="{ 'correct-answer': detail.isCorrect, 'wrong-answer': !detail.isCorrect }">
                  {{ formatAnswer(detail.userAnswer) }}
                </span>
              </div>
              <div class="answer-item" v-if="!detail.isCorrect">
                <span class="answer-label">正确答案：</span>
                <span class="correct-answer">{{ formatAnswer(detail.correctAnswer) }}</span>
              </div>
            </div>
            <div v-if="detail.explanation" class="explanation">
              <el-icon><InfoFilled /></el-icon>
              <span>解析：{{ detail.explanation }}</span>
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="viewDetail">查看详细报告</el-button>
        <el-button type="primary" @click="backToCourse">返回课程</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Clock, InfoFilled } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useExamStore } from '@/stores/exam'
import { getExamDetail, submitAnswer } from '@/api/exam'

const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const examStore = useExamStore()
const examId = route.params.examId

const examFormRef = ref(null)
const remainingTime = ref(3600) // 60分钟
const resultDialogVisible = ref(false)
const answers = ref({})
const answeredCount = ref(0)

const examInfo = ref({
  title: 'Vue.js 综合测试',
  totalScore: 100,
  startTime: Date.now(),
  questions: [
    {
      id: 1,
      type: 'choice',
      title: 'Vue 3 使用的是什么响应式系统？',
      options: ['Object.defineProperty', 'Proxy', 'getter/setter', '观察者模式'],
      answer: 'B',
      score: 10,
      explanation: 'Vue 3 使用 Proxy 作为响应式系统的核心，相比 Vue 2 的 Object.defineProperty，Proxy 可以监听数组和对象的所有操作。'
    },
    {
      id: 2,
      type: 'choice',
      title: 'Composition API 的主要优势是什么？',
      options: ['更好的性能', '更好的类型推导', '更好的逻辑复用', '更简单的语法'],
      answer: 'C',
      score: 10,
      explanation: 'Composition API 的主要优势是更好的逻辑复用，可以将相关的逻辑组织在一起，提高代码的可维护性。'
    },
    {
      id: 3,
      type: 'judge',
      title: 'Vue 3 的 Composition API 可以在 Vue 2 中使用',
      answer: 'false',
      score: 10,
      explanation: 'Composition API 是 Vue 3 的新特性，虽然可以通过 @vue/composition-api 插件在 Vue 2 中使用，但原生不支持。'
    },
    {
      id: 4,
      type: 'choice',
      title: '以下哪个不是 Vue 3 的新特性？',
      options: ['Composition API', 'Teleport', 'Fragment', 'v-model'],
      answer: 'D',
      score: 15,
      explanation: 'v-model 在 Vue 2 中已经存在，不是 Vue 3 的新特性。'
    },
    {
      id: 5,
      type: 'judge',
      title: 'Vue 3 支持多个根节点（Fragment）',
      answer: 'true',
      score: 10,
      explanation: 'Vue 3 支持 Fragment，允许组件有多个根节点，这是 Vue 2 不支持的特性。'
    }
  ]
})

const examResult = ref({
  score: 85,
  accuracy: 85,
  duration: 35
})

let timer = null

const startTimer = () => {
  if (timer) clearInterval(timer)
  timer = setInterval(() => {
    remainingTime.value--
    if (remainingTime.value <= 0) {
      clearInterval(timer)
      ElMessage.warning('时间到，自动提交试卷')
      doSubmit()
    }
  }, 1000)
}

onMounted(() => {
  // 加载试卷信息
  loadExam()
  startTimer()
  updateAnsweredCount()
  
  // 监听答案变化
  watch(answers, () => {
    updateAnsweredCount()
  }, { deep: true })
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

const loadExam = async () => {
  if (!USE_MOCK) {
    try {
      const res = await getExamDetail(examId)
      const d = res.data || {}
      const questions = (d.questions || []).map(q => ({
        id: q.id,
        type: q.type || 'choice',
        title: q.title,
        options: Array.isArray(q.options) ? q.options : (q.options ? Object.values(q.options) : []),
        answer: q.answer,
        score: q.score ?? 10,
        explanation: q.explanation || ''
      }))
      examInfo.value = {
        title: d.title || '测试',
        totalScore: d.totalScore ?? 100,
        startTime: Date.now(),
        questions
      }
      remainingTime.value = (d.duration || 60) * 60
      return
    } catch (e) {
      ElMessage.error('加载试卷失败')
      router.push('/exams')
      return
    }
  }
  const exam = examStore.examList.find(e => e.id === parseInt(examId))
  if (exam) {
    examInfo.value = {
      title: exam.title,
      totalScore: exam.totalScore,
      startTime: Date.now(),
      questions: (exam.questions || []).map(q => ({
        ...q,
        options: q.options || [],
        explanation: q.explanation || ''
      }))
    }
    remainingTime.value = (exam.duration || 60) * 60
  } else {
    ElMessage.error('试卷不存在')
    router.push('/exams')
  }
}

const formatTime = (seconds) => {
  if (seconds < 0) return '00:00'
  const hours = Math.floor(seconds / 3600)
  const mins = Math.floor((seconds % 3600) / 60)
  const secs = seconds % 60
  if (hours > 0) {
    return `${hours}:${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`
  }
  return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`
}

const updateAnsweredCount = () => {
  answeredCount.value = Object.keys(answers.value).filter(key => answers.value[key]).length
}

const getQuestionButtonType = (questionId, index) => {
  if (answers.value[questionId]) {
    return 'success' // 已答题
  }
  return 'default' // 未答题
}

const scrollToQuestion = (index) => {
  const questionElement = document.querySelectorAll('.question-item')[index]
  if (questionElement) {
    questionElement.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
}

const submitExam = async () => {
  if (timer) clearInterval(timer)
  
  // 检查是否所有题目都已作答
  const unanswered = examInfo.value.questions.filter(q => !answers.value[q.id])
  if (unanswered.length > 0) {
    ElMessageBox.confirm(
      `还有 ${unanswered.length} 道题未作答，确定要提交吗？`,
      '确认提交',
      {
        confirmButtonText: '确定提交',
        cancelButtonText: '继续答题',
        type: 'warning',
      }
    ).then(() => {
      doSubmit()
    }).catch(() => {
      // 恢复计时器
      startTimer()
    })
  } else {
    doSubmit()
  }
}

const doSubmit = async () => {
  try {
    if (!USE_MOCK) {
      const startTime = examInfo.value.startTime || Date.now() - (3600 - remainingTime.value) * 1000
      const durationMin = Math.floor((Date.now() - startTime) / 1000 / 60)
      const res = await submitAnswer({
        examId: Number(examId),
        answers: answers.value,
        duration: durationMin
      })
      const data = res.data || {}
      examResult.value = {
        examId,
        examTitle: examInfo.value.title,
        totalScore: data.totalScore ?? examInfo.value.totalScore,
        score: data.score ?? 0,
        accuracy: data.accuracy ?? 0,
        correctCount: data.correctCount ?? 0,
        totalCount: data.totalCount ?? examInfo.value.questions.length,
        duration: durationMin,
        submitTime: data.submitTime || new Date().toLocaleString(),
        details: (examInfo.value.questions || []).map(q => ({
          questionId: q.id,
          questionTitle: q.title,
          userAnswer: answers.value[q.id] || '未作答',
          correctAnswer: q.answer,
          isCorrect: false,
          score: 0,
          maxScore: q.score,
          explanation: q.explanation || ''
        }))
      }
      resultDialogVisible.value = true
      ElMessage.success('试卷提交成功！')
      return
    }
    const result = autoGrade()
    saveExamResult(result)
    updatePersonalCenter(result)
    examResult.value = result
    resultDialogVisible.value = true
    ElMessage.success('试卷提交成功！')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '提交失败，请稍后重试')
  }
}

// 自动判卷
const autoGrade = () => {
  let correctCount = 0
  let totalScore = 0
  const startTime = examInfo.value.startTime || Date.now() - (3600 - remainingTime.value) * 1000
  const duration = Math.floor((Date.now() - startTime) / 1000 / 60) // 分钟
  
  const details = examInfo.value.questions.map(question => {
    const userAnswer = answers.value[question.id]
    const isCorrect = userAnswer === question.answer
    const score = isCorrect ? question.score : 0
    
    if (isCorrect) {
      correctCount++
      totalScore += score
    }
    
    return {
      questionId: question.id,
      questionTitle: question.title,
      userAnswer: userAnswer || '未作答',
      correctAnswer: question.answer,
      isCorrect,
      score,
      maxScore: question.score,
      explanation: question.explanation || ''
    }
  })
  
  const accuracy = examInfo.value.questions.length > 0 
    ? Math.round((correctCount / examInfo.value.questions.length) * 100) 
    : 0
  
  return {
    examId: examId,
    examTitle: examInfo.value.title,
    totalScore: examInfo.value.totalScore,
    score: totalScore,
    accuracy: accuracy,
    correctCount: correctCount,
    totalCount: examInfo.value.questions.length,
    duration: duration,
    submitTime: new Date().toLocaleString(),
    details: details
  }
}

// 保存考试结果
const saveExamResult = (result) => {
  const key = `exam_result_${examId}`
  localStorage.setItem(key, JSON.stringify(result))
  
  // 保存到考试记录列表
  const recordsKey = 'exam_records'
  let records = JSON.parse(localStorage.getItem(recordsKey) || '[]')
  
  // 检查是否已存在该考试记录，如果存在则更新
  const existingIndex = records.findIndex(r => r.examId === parseInt(examId))
  const record = {
    examId: parseInt(examId),
    examTitle: result.examTitle,
    score: result.score,
    totalScore: result.totalScore,
    accuracy: result.accuracy,
    submitTime: result.submitTime,
    duration: result.duration,
    correctCount: result.correctCount,
    totalCount: result.totalCount
  }
  
  if (existingIndex > -1) {
    records[existingIndex] = record
  } else {
    records.unshift(record)
  }
  localStorage.setItem(recordsKey, JSON.stringify(records))
  
  // 保存到 store（用于教师端查看）
  const userStore = useUserStore()
  const studentName = userStore.userInfo?.real_name || userStore.userInfo?.username || '学生'
  const studentId = userStore.userInfo?.id || Date.now()
  
  examStore.saveExamResult(parseInt(examId), {
    studentId: studentId,
    studentName: studentName,
    score: result.score,
    accuracy: result.accuracy,
    submitTime: result.submitTime,
    duration: result.duration
  })
}

// 更新个人中心数据
const updatePersonalCenter = (result) => {
  // 这里可以触发个人中心的数据更新
  // 实际项目中可以通过事件总线或 store 来通知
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

const formatAnswer = (answer) => {
  if (answer === 'true') return '正确'
  if (answer === 'false') return '错误'
  if (answer === '未作答') return '未作答'
  return answer
}

const viewDetail = () => {
  ElMessageBox.alert(
    '详细报告功能：可以查看每道题的详细分析、知识点掌握情况等（功能待完善）',
    '详细报告',
    {
      confirmButtonText: '确定',
      type: 'info'
    }
  )
}

const backToCourse = () => {
  resultDialogVisible.value = false
  router.push('/courses')
}
</script>

<style scoped>
.exam-container {
  max-width: 1000px;
  margin: 0 auto;
}

.exam-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.exam-header h3 {
  margin: 0;
}

.exam-timer {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #f56c6c;
  font-weight: bold;
}

.question-item {
  margin-bottom: 20px;
}

.question-title {
  margin: 0 0 15px;
  font-size: 16px;
}

.question-score {
  color: #409eff;
  font-size: 14px;
  font-weight: normal;
}

.answer-progress {
  background: #f5f7fa;
  padding: 15px;
  border-radius: 8px;
  margin-bottom: 20px;
}

.progress-info {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 15px;
}

.progress-info span {
  white-space: nowrap;
  font-size: 14px;
  color: #666;
}

.progress-info .el-progress {
  flex: 1;
}

.question-nav {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
}

.exam-footer {
  text-align: center;
  margin-top: 30px;
  padding-top: 20px;
  border-top: 1px solid #e4e7ed;
}

.result-content {
  max-height: 600px;
  overflow-y: auto;
}

.result-summary {
  margin-bottom: 20px;
}

.score-display {
  font-size: 24px;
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

.result-details {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.detail-item {
  padding: 15px;
  border-radius: 8px;
  border-left: 4px solid #ddd;
}

.detail-item.correct {
  background: #f0f9ff;
  border-left-color: #67c23a;
}

.detail-item.wrong {
  background: #fef0f0;
  border-left-color: #f56c6c;
}

.detail-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.question-number {
  font-weight: bold;
  color: #409eff;
}

.question-title {
  flex: 1;
  font-weight: 500;
}

.detail-answers {
  margin-bottom: 10px;
}

.answer-item {
  margin-bottom: 5px;
  font-size: 14px;
}

.answer-label {
  color: #666;
  margin-right: 8px;
}

.correct-answer {
  color: #67c23a;
  font-weight: bold;
}

.wrong-answer {
  color: #f56c6c;
  font-weight: bold;
}

.explanation {
  padding: 10px;
  background: #fff;
  border-radius: 4px;
  color: #666;
  font-size: 13px;
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 10px;
}
</style>


