import { defineStore } from 'pinia'
import { ref } from 'vue'

// 共享的题库和试卷数据存储
export const useExamStore = defineStore('exam', () => {
  // 题库数据（从题库管理页面共享）
  const questionBank = ref([
    { 
      id: 1, 
      title: 'Vue 3 使用的响应式核心是？', 
      type: 'choice', 
      options: ['Object.defineProperty', 'Proxy', 'getter/setter', '观察者模式'], 
      answer: 'B', 
      score: 10, 
      course: 'Vue.js 从入门到精通',
      explanation: 'Vue 3 使用 Proxy 作为响应式系统的核心，相比 Vue 2 的 Object.defineProperty，Proxy 可以监听数组和对象的所有操作。'
    },
    { 
      id: 2, 
      title: 'Composition API 可以在 Vue 2 中使用', 
      type: 'judge', 
      answer: 'false', 
      score: 5, 
      course: 'Vue.js 从入门到精通',
      explanation: 'Composition API 是 Vue 3 的新特性，虽然可以通过 @vue/composition-api 插件在 Vue 2 中使用，但原生不支持。'
    },
    {
      id: 3,
      title: '以下哪个不是 Vue 3 的新特性？',
      type: 'choice',
      options: ['Composition API', 'Teleport', 'Fragment', 'v-model'],
      answer: 'D',
      score: 10,
      course: 'Vue.js 从入门到精通',
      explanation: 'v-model 在 Vue 2 中已经存在，不是 Vue 3 的新特性。'
    },
    {
      id: 4,
      title: 'Vite 的主要优势是构建速度快',
      type: 'judge',
      answer: 'true',
      score: 5,
      course: '前端工程化实践',
      explanation: 'Vite 利用 ES modules 和浏览器原生支持，在开发时无需打包，因此构建速度非常快。'
    },
    {
      id: 5,
      title: 'Webpack 和 Vite 的主要区别是什么？',
      type: 'choice',
      options: ['打包方式', '开发服务器', '构建速度', '以上都是'],
      answer: 'D',
      score: 15,
      course: '前端工程化实践',
      explanation: 'Webpack 和 Vite 在打包方式、开发服务器实现和构建速度方面都有显著区别。'
    },
    {
      id: 6,
      title: 'Vue 3 支持多个根节点（Fragment）',
      type: 'judge',
      answer: 'true',
      score: 10,
      course: 'Vue.js 从入门到精通',
      explanation: 'Vue 3 支持 Fragment，允许组件有多个根节点，这是 Vue 2 不支持的特性。'
    },
    {
      id: 7,
      title: 'Composition API 的主要优势是什么？',
      type: 'choice',
      options: ['更好的性能', '更好的类型推导', '更好的逻辑复用', '更简单的语法'],
      answer: 'C',
      score: 10,
      course: 'Vue.js 从入门到精通',
      explanation: 'Composition API 的主要优势是更好的逻辑复用，可以将相关的逻辑组织在一起，提高代码的可维护性。'
    }
  ])

  // 试卷列表
  const examList = ref([
    {
      id: 1,
      title: 'Vue.js 综合测试',
      course: 'Vue.js 从入门到精通',
      questions: [
        { id: 1, title: 'Vue 3 使用的响应式核心是？', type: 'choice', options: ['Object.defineProperty', 'Proxy', 'getter/setter', '观察者模式'], answer: 'B', score: 10, explanation: 'Vue 3 使用 Proxy 作为响应式系统的核心，相比 Vue 2 的 Object.defineProperty，Proxy 可以监听数组和对象的所有操作。' },
        { id: 7, title: 'Composition API 的主要优势是什么？', type: 'choice', options: ['更好的性能', '更好的类型推导', '更好的逻辑复用', '更简单的语法'], answer: 'C', score: 10, explanation: 'Composition API 的主要优势是更好的逻辑复用，可以将相关的逻辑组织在一起，提高代码的可维护性。' },
        { id: 2, title: 'Composition API 可以在 Vue 2 中使用', type: 'judge', answer: 'false', score: 10, explanation: 'Composition API 是 Vue 3 的新特性，虽然可以通过 @vue/composition-api 插件在 Vue 2 中使用，但原生不支持。' },
        { id: 3, title: '以下哪个不是 Vue 3 的新特性？', type: 'choice', options: ['Composition API', 'Teleport', 'Fragment', 'v-model'], answer: 'D', score: 15, explanation: 'v-model 在 Vue 2 中已经存在，不是 Vue 3 的新特性。' },
        { id: 6, title: 'Vue 3 支持多个根节点（Fragment）', type: 'judge', answer: 'true', score: 10, explanation: 'Vue 3 支持 Fragment，允许组件有多个根节点，这是 Vue 2 不支持的特性。' }
      ],
      totalScore: 100,
      duration: 60,
      status: 'published',
      description: '测试你对Vue.js基础知识的掌握程度',
      participants: 0,
      avgScore: 0,
      results: []
    }
  ])

  // 添加题目到题库
  const addQuestion = (question) => {
    const newId = Math.max(...questionBank.value.map(q => q.id), 0) + 1
    questionBank.value.push({ ...question, id: newId })
  }

  // 更新题目
  const updateQuestion = (question) => {
    const index = questionBank.value.findIndex(q => q.id === question.id)
    if (index > -1) {
      questionBank.value[index] = { ...question }
    }
  }

  // 删除题目
  const deleteQuestion = (questionId) => {
    questionBank.value = questionBank.value.filter(q => q.id !== questionId)
  }

  // 添加试卷
  const addExam = (exam) => {
    const newId = Math.max(...examList.value.map(e => e.id), 0) + 1
    examList.value.push({
      ...exam,
      id: newId,
      status: exam.status || 'draft',
      participants: 0,
      avgScore: 0,
      results: []
    })
  }

  // 更新试卷
  const updateExam = (exam) => {
    const index = examList.value.findIndex(e => e.id === exam.id)
    if (index > -1) {
      examList.value[index] = { ...exam }
    }
  }

  // 删除试卷
  const deleteExam = (examId) => {
    examList.value = examList.value.filter(e => e.id !== examId)
  }

  // 获取已发布的试卷（学生端可见）
  const getPublishedExams = () => {
    return examList.value.filter(e => e.status === 'published')
  }

  // 保存考试结果
  const saveExamResult = (examId, result) => {
    const exam = examList.value.find(e => e.id === examId)
    if (exam) {
      // 更新参与人数
      const existingResult = exam.results.find(r => r.studentId === result.studentId)
      if (!existingResult) {
        exam.participants++
      }

      // 更新或添加结果
      const resultIndex = exam.results.findIndex(r => r.studentId === result.studentId)
      const resultData = {
        studentId: result.studentId,
        studentName: result.studentName,
        score: result.score,
        accuracy: result.accuracy,
        submitTime: result.submitTime,
        duration: result.duration
      }
      
      if (resultIndex > -1) {
        exam.results[resultIndex] = resultData
      } else {
        exam.results.push(resultData)
      }

      // 计算平均分
      if (exam.results.length > 0) {
        const totalScore = exam.results.reduce((sum, r) => sum + r.score, 0)
        exam.avgScore = Math.round(totalScore / exam.results.length)
      }
    }
  }

  return {
    questionBank,
    examList,
    addQuestion,
    updateQuestion,
    deleteQuestion,
    addExam,
    updateExam,
    deleteExam,
    getPublishedExams,
    saveExamResult
  }
})

