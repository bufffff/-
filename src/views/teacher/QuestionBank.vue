<template>
  <div class="teacher-question-bank">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>题库管理</span>
          <el-space>
            <el-select v-model="filterType" placeholder="题型" style="width: 140px">
              <el-option label="全部" value="all" />
              <el-option label="单选" value="choice" />
              <el-option label="判断" value="judge" />
            </el-select>
            <el-button type="primary" @click="openDialog()">新建题目</el-button>
          </el-space>
        </div>
      </template>

      <el-table :data="filteredQuestions" border style="width: 100%">
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column prop="title" label="题干" min-width="300" show-overflow-tooltip />
        <el-table-column prop="type" label="题型" width="100">
          <template #default="{ row }">
            <el-tag :type="row.type === 'choice' ? 'success' : 'info'">
              {{ row.type === 'choice' ? '单选题' : '判断题' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="course" label="所属课程" width="180" />
        <el-table-column prop="score" label="分值" width="80" align="center" />
        <el-table-column prop="answer" label="正确答案" width="100" align="center">
          <template #default="{ row }">
            <el-tag type="warning">{{ row.answer }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button text type="info" @click="previewQuestion(row)">预览</el-button>
            <el-button text type="danger" @click="remove(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="题目编辑" width="620px">
      <el-form :model="form" label-width="90px" :rules="rules" ref="formRef">
        <el-form-item label="题干" prop="title">
          <el-input type="textarea" :rows="2" v-model="form.title" />
        </el-form-item>
        <el-form-item label="题型" prop="type">
          <el-select v-model="form.type" placeholder="选择题型" style="width: 160px">
            <el-option label="单选" value="choice" />
            <el-option label="判断" value="judge" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.type === 'choice'" label="选项" prop="options">
          <div class="options-list">
            <div v-for="(opt, idx) in form.options" :key="idx" class="option-item">
              <el-input 
                v-model="form.options[idx]" 
                :placeholder="`选项 ${String.fromCharCode(65 + idx)}`"
                style="width: 400px; margin-right: 10px"
              />
              <el-button 
                text 
                type="danger" 
                @click="removeOption(idx)"
                :disabled="form.options.length <= 2"
              >
                删除
              </el-button>
            </div>
          </div>
          <el-button text type="primary" @click="addOption" style="margin-top: 10px">
            <el-icon><Plus /></el-icon>
            添加选项
          </el-button>
        </el-form-item>
        <el-form-item label="正确答案" prop="answer">
          <el-select 
            v-if="form.type === 'choice'" 
            v-model="form.answer" 
            placeholder="选择正确答案"
            style="width: 200px"
          >
            <el-option
              v-for="(opt, idx) in form.options"
              :key="idx"
              :label="`${String.fromCharCode(65 + idx)}. ${opt}`"
              :value="String.fromCharCode(65 + idx)"
            />
          </el-select>
          <el-radio-group v-else v-model="form.answer">
            <el-radio label="true">正确</el-radio>
            <el-radio label="false">错误</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="解析">
          <el-input 
            type="textarea" 
            :rows="3" 
            v-model="form.explanation" 
            placeholder="题目解析（可选，用于学生查看答案时显示）"
          />
        </el-form-item>
        <el-form-item label="分值" prop="score">
          <el-input-number v-model="form.score" :min="1" :max="50" />
        </el-form-item>
        <el-form-item label="所属课程">
          <el-input v-model="form.course" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { useExamStore } from '@/stores/exam'

const formRef = ref()
const dialogVisible = ref(false)
const filterType = ref('all')
const examStore = useExamStore()

// 从 store 获取题库数据
const questionList = computed(() => examStore.questionBank)

const form = ref({
  id: null,
  title: '',
  type: 'choice',
  options: ['', '', '', ''],
  answer: '',
  score: 5,
  course: '',
  explanation: ''
})

const rules = {
  title: [{ required: true, message: '请输入题干', trigger: 'blur' }],
  type: [{ required: true, message: '请选择题型', trigger: 'change' }],
  answer: [{ required: true, message: '请选择正确答案', trigger: 'change' }],
  options: [
    { 
      validator: (rule, value, callback) => {
        if (form.value.type === 'choice' && (!value || value.length < 2)) {
          callback(new Error('至少需要2个选项'))
        } else if (form.value.type === 'choice' && value.some(opt => !opt.trim())) {
          callback(new Error('选项内容不能为空'))
        } else {
          callback()
        }
      }, 
      trigger: 'blur' 
    }
  ]
}

const filteredQuestions = computed(() => {
  if (filterType.value === 'all') return questionList.value
  return questionList.value.filter(q => q.type === filterType.value)
})

const openDialog = (row) => {
  if (row) {
    form.value = {
      id: row.id,
      title: row.title,
      type: row.type,
      options: row.options ? [...row.options] : ['', '', '', ''],
      answer: row.answer,
      score: row.score,
      course: row.course,
      explanation: row.explanation || ''
    }
  } else {
    form.value = {
      id: null,
      title: '',
      type: 'choice',
      options: ['', '', '', ''],
      answer: '',
      score: 5,
      course: '',
      explanation: ''
    }
  }
  dialogVisible.value = true
}

const addOption = () => {
  if (form.value.options.length >= 10) {
    ElMessage.warning('最多只能添加10个选项')
    return
  }
  form.value.options.push('')
}

const removeOption = (index) => {
  if (form.value.options.length <= 2) {
    ElMessage.warning('至少需要2个选项')
    return
  }
  form.value.options.splice(index, 1)
  // 如果删除的选项是正确答案，清空答案
  const deletedOption = String.fromCharCode(65 + index)
  if (form.value.answer === deletedOption) {
    form.value.answer = ''
  } else if (form.value.answer > deletedOption) {
    // 如果正确答案在删除选项之后，需要调整答案
    const currentIndex = form.value.answer.charCodeAt(0) - 65
    form.value.answer = String.fromCharCode(65 + currentIndex - 1)
  }
}

const previewQuestion = (row) => {
  let content = `【${row.type === 'choice' ? '单选题' : '判断题'}】${row.title}\n\n`
  if (row.type === 'choice' && row.options) {
    row.options.forEach((opt, idx) => {
      content += `${String.fromCharCode(65 + idx)}. ${opt}\n`
    })
  }
  content += `\n正确答案：${row.answer}`
  if (row.explanation) {
    content += `\n\n解析：${row.explanation}`
  }
  
  ElMessageBox.alert(content, '题目预览', {
    confirmButtonText: '确定',
    type: 'info'
  })
}

const save = () => {
  formRef.value.validate((valid) => {
    if (!valid) return
    
    // 验证选项
    if (form.value.type === 'choice') {
      const validOptions = form.value.options.filter(opt => opt.trim())
      if (validOptions.length < 2) {
        ElMessage.warning('至少需要2个有效选项')
        return
      }
      if (!form.value.answer) {
        ElMessage.warning('请选择正确答案')
        return
      }
    }
    
    const questionData = {
      ...form.value,
      options: form.value.type === 'choice' ? form.value.options.filter(opt => opt.trim()) : []
    }
    
    if (form.value.id) {
      examStore.updateQuestion(questionData)
      ElMessage.success('题目更新成功')
    } else {
      examStore.addQuestion(questionData)
      ElMessage.success('题目创建成功')
    }
    dialogVisible.value = false
  })
}

const remove = (id) => {
  ElMessageBox.confirm(
    '确定要删除这道题目吗？删除后无法恢复。',
    '确认删除',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(() => {
    examStore.deleteQuestion(id)
    ElMessage.success('题目已删除')
  }).catch(() => {})
}
</script>

<style scoped>
.teacher-question-bank {
  max-width: 1200px;
  margin: 0 auto;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.options-list {
  margin-bottom: 10px;
}

.option-item {
  display: flex;
  align-items: center;
  margin-bottom: 10px;
}
</style>

