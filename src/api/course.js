import api from './index'

// 获取课程列表
export const getCourses = (params) => api.get('/courses', { params })

// 获取课程详情
export const getCourseDetail = (courseId) => api.get(`/courses/${courseId}`)

// 选课
export const enrollCourse = (courseId) => api.post(`/courses/${courseId}/enroll`)

// 退课
export const unenrollCourse = (courseId) => api.post(`/courses/${courseId}/unenroll`)

// 获取课程章节
export const getCourseChapters = (courseId) => api.get(`/courses/${courseId}/chapters`)

// 获取视频播放地址
export const getVideoUrl = (videoId) => api.get(`/videos/${videoId}/url`)

// 保存学习进度
export const saveProgress = (data) => api.post('/progress', data)

// 获取学习进度
export const getProgress = (courseId) => api.get(`/progress/${courseId}`)

