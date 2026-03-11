<template>
  <div class="teacher-exam-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>试卷管理</span>
          <el-button type="primary" @click="openDialog()">
            <el-icon><Plus /></el-icon>
            新建试卷
          </el-button>
        </div>
      </template>

      <el-table :data="examList" row-key="id" border style="width: 100%">
        <el-table-column prop="title" label="试卷名称" min-width="200" />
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
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'published' ? 'success' : 'warning'">
              {{ row.status === 'published' ? '已发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="participants" label="参与人数" width="100" align="center" />
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button text type="success" @click="publishExam(row)" :disabled="row.status === 'published'">
              发布
            </el-button>
            <el-button text type="info" @click="viewResults(row)">成绩统计</el-button>
            <el-button text type="danger" @click="deleteExam(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 试卷编辑对话框 -->
    <el-dialog 
      v-model="dialogVisible" 
      :title="form.id ? '编辑试卷' : '新建试卷'" 
      width="900px"
      :close-on-click-modal="false"
    >
      <el-form :model="form" label-width="100px" :rules="rules" ref="formRef">
        <el-form-item label="试卷名称" prop="title">
          <el-input v-model="form.title" placeholder="请输入试卷名称" />
        </el-form-item>
        <el-form-item label="所属课程" prop="course">
          <el-input v-model="form.course" placeholder="请输入课程名称" />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="考试时长" prop="duration">
              <el-input-number 
                v-model="form.duration" 
                :min="10" 
                :max="300" 
                :step="5"
                style="width: 100%"
              />
              <span style="margin-left: 10px; color: #999;">分钟</span>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="总分" prop="totalScore">
              <el-input-number 
                v-model="form.totalScore" 
                :min="10" 
                :max="200" 
                :step="5"
                style="width: 100%"
              />
              <span style="margin-left: 10px; color: #999;">分</span>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="试卷说明">
          <el-input 
            type="textarea" 
            :rows="3" 
            v-model="form.description" 
            placeholder="试卷说明（可选）"
          />
        </el-form-item>
        
        <el-divider>题目选择</el-divider>
        
        <el-form-item label="从题库选择">
          <el-select 
            v-model="selectedCourse" 
            placeholder="选择课程" 
            style="width: 200px; margin-right: 10px"
            @change="loadQuestions"
          >
            <el-option label="全部课程" value="all" />
            <el-option label="Vue.js 从入门到精通" value="vue" />
            <el-option label="前端工程化实践" value="fe" />
          </el-select>
          <el-select 
            v-model="filterQuestionType" 
            placeholder="题型筛选" 
            style="width: 150px"
            @change="loadQuestions"
          >
            <el-option label="全部" value="all" />
            <el-option label="单选题" value="choice" />
            <el-option label="判断题" value="judge" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-table 
            ref="questionTableRef"
            :data="availableQuestions" 
            row-key="id"
            border 
            max-height="300"
            @selection-change="handleQuestionSelection"
          >
            <el-table-column type="selection" width="55" :reserve-selection="true" />
            <el-table-column prop="title" label="题目" min-width="300" show-overflow-tooltip />
            <el-table-column prop="type" label="题型" width="100">
              <template #default="{ row }">
                <el-tag :type="row.type === 'choice' ? 'success' : 'info'" size="small">
                  {{ row.type === 'choice' ? '单选' : '判断' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="score" label="分值" width="80" align="center" />
            <el-table-column prop="course" label="所属课程" width="150" />
            <el-table-column label="操作" width="80">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="previewQuestion(row)">
                  预览
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <div style="margin-top: 10px; color: #999; font-size: 12px;">
            提示：勾选题目后会自动添加到已选题目列表
          </div>
        </el-form-item>

        <el-form-item label="已选题目">
          <div v-if="form.questions && form.questions.length > 0" class="selected-questions">
            <el-tag
              v-for="(q, index) in (form.questions || [])"
              :key="q.id"
              closable
              @close="removeQuestion(index)"
              style="margin-right: 10px; margin-bottom: 10px"
            >
              {{ index + 1 }}. {{ (q.title || '').substring(0, 30) }}{{ (q.title || '').length > 30 ? '...' : '' }}
              <span style="color: #409eff;">({{ q.score }}分)</span>
            </el-tag>
          </div>
          <el-empty v-else description="请从上方题库中选择题目" :image-size="80" />
          <div class="question-summary">
            <span>共 {{ form.questions?.length || 0 }} 题，总分 {{ calculateTotalScore() }} 分</span>
          </div>
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 成绩统计对话框 -->
    <el-dialog v-model="resultsDialogVisible" title="成绩统计" width="800px">
      <div v-if="currentExam">
        <el-descriptions :column="3" border>
          <el-descriptions-item label="试卷名称">{{ currentExam.title }}</el-descriptions-item>
          <el-descriptions-item label="参与人数">{{ currentExam.participants }}</el-descriptions-item>
          <el-descriptions-item label="平均分">{{ currentExam.avgScore || 0 }}分</el-descriptions-item>
        </el-descriptions>
        
        <el-table :data="currentExam.results || []" :row-key="(row, index) => row.studentId ?? String(index)" border style="margin-top: 20px">
          <el-table-column prop="studentName" label="学生姓名" />
          <el-table-column prop="score" label="得分" width="100" align="center" />
          <el-table-column prop="accuracy" label="正确率" width="100" align="center">
            <template #default="{ row }">
              {{ row.accuracy }}%
            </template>
          </el-table-column>
          <el-table-column prop="submitTime" label="提交时间" width="180" />
          <el-table-column label="操作" width="100">
            <template #default="{ row }">
              <el-button text type="primary" @click="viewStudentDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { storeToRefs } from 'pinia'
import { useExamStore } from '@/stores/exam'

const formRef = ref()
const questionTableRef = ref()
const dialogVisible = ref(false)
const resultsDialogVisible = ref(false)
const selectedCourse = ref('all')
const filterQuestionType = ref('all')
const currentExam = ref(null)
const examStore = useExamStore()

// 用 storeToRefs 拿到 ref，保证 questionBank.value / examList.value 是数组
const { questionBank, examList } = storeToRefs(examStore)

const form = ref({
  id: null,
  title: '',
  course: '',
  duration: 60,
  totalScore: 100,
  description: '',
  questions: []
})

const rules = {
  title: [{ required: true, message: '请输入试卷名称', trigger: 'blur' }],
  course: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  duration: [{ required: true, message: '请输入考试时长', trigger: 'blur' }],
  totalScore: [{ required: true, message: '请输入总分', trigger: 'blur' }]
}

const availableQuestions = computed(() => {
  const bank = questionBank.value
  let result = Array.isArray(bank) ? [...bank] : []
  
  if (selectedCourse.value !== 'all') {
    result = result.filter(q => q && q.course && q.course.includes(selectedCourse.value === 'vue' ? 'Vue.js' : '工程化'))
  }
  
  if (filterQuestionType.value !== 'all') {
    result = result.filter(q => q && q.type === filterQuestionType.value)
  }
  
  return result
})

onMounted(() => {
  loadQuestions()
})

const loadQuestions = () => {
  // 加载题目逻辑已在 computed 中实现
}

const handleQuestionSelection = (selection) => {
  // 合并已选题目，避免重复
  const existingIds = new Set(form.value.questions.map(q => q.id))
  const newQuestions = selection
    .filter(q => !existingIds.has(q.id))
    .map(q => ({
      id: q.id,
      title: q.title,
      type: q.type,
      options: q.options ? [...q.options] : [],
      answer: q.answer,
      score: q.score,
      explanation: q.explanation || '',
      course: q.course
    }))
  
  form.value.questions = [...form.value.questions, ...newQuestions]
  
  // 更新表格选中状态
  nextTick(() => {
    if (questionTableRef.value) {
      form.value.questions.forEach(q => {
        const row = availableQuestions.value.find(aq => aq.id === q.id)
        if (row) {
          questionTableRef.value.toggleRowSelection(row, true)
        }
      })
    }
  })
}

const removeQuestion = (index) => {
  const removedQuestion = form.value.questions[index]
  form.value.questions.splice(index, 1)
  
  // 取消表格中的选中状态
  nextTick(() => {
    if (questionTableRef.value) {
      const row = availableQuestions.value.find(aq => aq.id === removedQuestion.id)
      if (row) {
        questionTableRef.value.toggleRowSelection(row, false)
      }
    }
  })
}

const calculateTotalScore = () => {
  return form.value.questions?.reduce((sum, q) => sum + (q.score || 0), 0) || 0
}

const openDialog = (row) => {
  if (row) {
    form.value = {
      id: row.id,
      title: row.title,
      course: row.course,
      duration: row.duration,
      totalScore: row.totalScore,
      description: row.description || '',
      questions: row.questions ? [...row.questions] : []
    }
  } else {
    form.value = {
      id: null,
      title: '',
      course: '',
      duration: 60,
      totalScore: 100,
      description: '',
      questions: []
    }
  }
  dialogVisible.value = true
  
  // 恢复表格选中状态
  nextTick(() => {
    if (questionTableRef.value && form.value.questions.length > 0) {
      questionTableRef.value.clearSelection()
      form.value.questions.forEach(q => {
        const row = availableQuestions.value.find(aq => aq.id === q.id)
        if (row) {
          questionTableRef.value.toggleRowSelection(row, true)
        }
      })
    }
  })
}

const save = () => {
  formRef.value.validate((valid) => {
    if (!valid) return
    
    if (form.value.questions.length === 0) {
      ElMessage.warning('请至少选择一道题目')
      return
    }
    
    const totalScore = calculateTotalScore()
    if (totalScore !== form.value.totalScore) {
      ElMessageBox.confirm(
        `已选题目总分为 ${totalScore} 分，与设置的总分 ${form.value.totalScore} 分不一致，是否使用已选题目总分？`,
        '总分不一致',
        {
          confirmButtonText: '使用已选总分',
          cancelButtonText: '取消',
          type: 'warning',
        }
      ).then(() => {
        form.value.totalScore = totalScore
        doSave()
      }).catch(() => {})
    } else {
      doSave()
    }
  })
}

const doSave = () => {
  if (form.value.id) {
    examStore.updateExam({
      ...form.value,
      status: examList.value.find(e => e.id === form.value.id)?.status || 'draft'
    })
    ElMessage.success('试卷更新成功')
  } else {
    examStore.addExam({
      ...form.value,
      status: 'draft'
    })
    ElMessage.success('试卷创建成功')
  }
  dialogVisible.value = false
}

const publishExam = (row) => {
  ElMessageBox.confirm(
    '确定要发布该试卷吗？发布后学生可以参与测试。',
    '确认发布',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(() => {
    examStore.updateExam({
      ...row,
      status: 'published'
    })
    ElMessage.success('试卷已发布')
  }).catch(() => {})
}

const deleteExam = (row) => {
  ElMessageBox.confirm(
    '确定要删除该试卷吗？删除后无法恢复。',
    '确认删除',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(() => {
    examStore.deleteExam(row.id)
    ElMessage.success('试卷已删除')
  }).catch(() => {})
}

const viewResults = (row) => {
  currentExam.value = { ...row }
  
  // 从 store 获取最新的成绩数据
  const exam = examList.value.find(e => e.id === row.id)
  if (exam) {
    currentExam.value.results = exam.results || []
    currentExam.value.participants = exam.participants || 0
    currentExam.value.avgScore = exam.avgScore || 0
  }
  
  resultsDialogVisible.value = true
}

const viewStudentDetail = (row) => {
  ElMessage.info(`查看 ${row.studentName} 的答题详情（功能待完善）`)
}

const previewQuestion = (row) => {
  let content = `【${row.type === 'choice' ? '单选题' : '判断题'}】${row.title}\n\n`
  if (row.type === 'choice' && row.options) {
    row.options.forEach((opt, idx) => {
      content += `${String.fromCharCode(65 + idx)}. ${opt}\n`
    })
  }
  content += `\n正确答案：${row.answer}`
  
  ElMessageBox.alert(content, '题目预览', {
    confirmButtonText: '确定',
    type: 'info'
  })
}
</script>

<style scoped>
.teacher-exam-manage {
  max-width: 1400px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.selected-questions {
  min-height: 60px;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
}

.question-summary {
  margin-top: 10px;
  font-size: 14px;
  color: #666;
  font-weight: bold;
}
</style>

