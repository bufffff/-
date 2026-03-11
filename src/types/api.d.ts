/**
 * 前端 API 与后端（Spring Boot RESTful）对接的类型约定
 * 便于 TypeScript/IDE 提示与联调，后端需按此约定返回数据
 */

/** 用户角色 */
export type UserRole = 'student' | 'teacher' | 'admin'

/** 用户信息（与后端 User / 登录响应一致） */
export interface UserInfo {
  id: number
  username: string
  real_name?: string
  name?: string
  role: UserRole
  avatar?: string
}

/** 登录请求 */
export interface LoginRequest {
  username: string
  password: string
}

/** 登录响应（Spring Boot 返回格式） */
export interface LoginResponse {
  token: string
  user: UserInfo
}

/** 注册请求 */
export interface RegisterRequest {
  username: string
  password: string
  role?: UserRole
  real_name?: string
}

/** 课程（与后端 Course 一致） */
export interface Course {
  id: number
  title?: string
  name?: string
  description?: string
  cover?: string
  category?: string
  teacher_id?: number
  teacher?: string
  student_count?: number
  status?: string
  price?: number
  chapters?: number
  [key: string]: unknown
}

/** 学习进度（与后端 learning_progress 一致） */
export interface LearningProgress {
  courseId: number
  chapterId: number
  time?: number
  percentage?: number
  duration?: number
}

/** 笔记（与后端 notes 一致） */
export interface Note {
  id?: number
  user_id?: number
  chapter_id?: number
  course_id?: number
  content: string
  position?: number
  time_point?: number
  created_at?: string
  [key: string]: unknown
}

/** 试卷/测试（与后端 exams 一致） */
export interface Exam {
  id: number
  title: string
  course_id?: number
  course?: string
  duration: number
  total_score: number
  status?: string
  questions?: unknown[]
  [key: string]: unknown
}

/** 测试提交结果 */
export interface ExamSubmitResult {
  score: number
  totalScore: number
  accuracy: number
  correctCount: number
  totalCount: number
  isPassed?: boolean
}
