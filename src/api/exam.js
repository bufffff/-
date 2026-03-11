import api from './index'

// 获取测试列表
export const getExams = (params) => api.get('/exams', { params })

// 获取测试详情
export const getExamDetail = (examId) => api.get(`/exams/${examId}`)

// 开始测试
export const startExam = (examId) => api.post(`/exams/${examId}/start`)

// 提交答案
export const submitAnswer = (data) => api.post('/exams/submit', data)

// 获取测试结果
export const getExamResult = (examId) => api.get(`/exams/${examId}/result`)

