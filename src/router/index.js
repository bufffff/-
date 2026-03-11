import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/Home.vue'),
        meta: { title: '首页', requiresAuth: true }
      },
      {
        path: 'courses',
        name: 'Courses',
        component: () => import('@/views/CourseCenter.vue'),
        meta: { title: '课程中心', requiresAuth: true }
      },
      {
        path: 'courses/:courseId',
        name: 'CourseDetail',
        component: () => import('@/views/CourseDetail.vue'),
        meta: { title: '课程详情', requiresAuth: true }
      },
      {
        path: 'learn/:courseId/:chapterId?',
        name: 'Learn',
        component: () => import('@/views/LearningPage.vue'),
        meta: { title: '在线学习', requiresAuth: true }
      },
      {
        path: 'exams',
        name: 'ExamList',
        component: () => import('@/views/ExamList.vue'),
        meta: { title: '在线测试', requiresAuth: true }
      },
      {
        path: 'exam/:examId',
        name: 'Exam',
        component: () => import('@/views/ExamPage.vue'),
        meta: { title: '在线测试', requiresAuth: true }
      },
      {
        path: 'qa',
        name: 'CourseQa',
        component: () => import('@/views/CourseQa.vue'),
        meta: { title: '课程答疑', requiresAuth: true }
      },
      {
        path: 'im',
        name: 'ImMessage',
        component: () => import('@/views/ImMessage.vue'),
        meta: { title: '即时通讯', requiresAuth: true }
      },
      {
        path: 'my-center',
        name: 'MyCenter',
        component: () => import('@/views/PersonalCenter.vue'),
        meta: { title: '个人中心', requiresAuth: true }
      },
      {
        path: 'admin',
        name: 'Admin',
        component: () => import('@/views/admin/AdminDashboard.vue'),
        meta: { title: '后台管理', requiresAuth: true, requiresRole: 'admin' }
      },
      {
        path: 'admin/users',
        name: 'AdminUsers',
        component: () => import('@/views/admin/UserManage.vue'),
        meta: { title: '用户管理', requiresAuth: true, requiresRole: 'admin' }
      },
      {
        path: 'admin/courses',
        name: 'AdminCourses',
        component: () => import('@/views/admin/AdminCourseManage.vue'),
        meta: { title: '课程管理', requiresAuth: true, requiresRole: 'admin' }
      },
      {
        path: 'admin/content',
        name: 'AdminContent',
        component: () => import('@/views/admin/ContentAudit.vue'),
        meta: { title: '内容审核', requiresAuth: true, requiresRole: 'admin' }
      },
      {
        path: 'admin/interaction',
        name: 'AdminInteraction',
        component: () => import('@/views/admin/AdminInteraction.vue'),
        meta: { title: '互动内容', requiresAuth: true, requiresRole: 'admin' }
      },
      {
        path: 'admin/monitor',
        name: 'AdminMonitor',
        component: () => import('@/views/admin/SystemMonitor.vue'),
        meta: { title: '系统监控', requiresAuth: true, requiresRole: 'admin' }
      },
      {
        path: 'teacher',
        name: 'TeacherDashboard',
        component: () => import('@/views/teacher/TeacherDashboard.vue'),
        meta: { title: '教学中心', requiresAuth: true, requiresRole: 'teacher' }
      },
      {
        path: 'teacher/courses',
        name: 'TeacherCourseManage',
        component: () => import('@/views/teacher/CourseManage.vue'),
        meta: { title: '课程管理', requiresAuth: true, requiresRole: 'teacher' }
      },
      {
        path: 'teacher/question-bank',
        name: 'TeacherQuestionBank',
        component: () => import('@/views/teacher/QuestionBank.vue'),
        meta: { title: '题库管理', requiresAuth: true, requiresRole: 'teacher' }
      },
      {
        path: 'teacher/exams',
        name: 'TeacherExamManage',
        component: () => import('@/views/teacher/ExamManage.vue'),
        meta: { title: '试卷管理', requiresAuth: true, requiresRole: 'teacher' }
      },
      {
        path: 'teacher/students',
        name: 'TeacherStudentProgress',
        component: () => import('@/views/teacher/StudentProgress.vue'),
        meta: { title: '学情监控', requiresAuth: true, requiresRole: 'teacher' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  
  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    next({ path: '/login', query: { redirect: to.fullPath } })
  } else if (to.meta.requiresRole && userStore.role !== to.meta.requiresRole) {
    next({ path: '/home' })
  } else {
    next()
  }
})

export default router

