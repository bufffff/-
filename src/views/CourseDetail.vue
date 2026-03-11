<template>
  <div class="course-detail">
    <el-card v-if="course">
      <!-- 课程头部信息 -->
      <div class="course-header">
        <div class="course-cover-section">
          <img :src="course.cover || placeholder" class="detail-cover" />
        </div>
        <div class="course-info-section">
          <h2 class="course-title">{{ course.name }}</h2>
          <div class="course-meta-info">
            <span class="teacher-info">
              <el-icon><User /></el-icon>
              {{ course.teacher }}
            </span>
            <span class="student-count">
              <el-icon><UserFilled /></el-icon>
              {{ course.studentCount }}人学习
            </span>
            <span class="category-tag">
              <el-tag :type="getCategoryType(course.category)">
                {{ getCategoryName(course.category) }}
              </el-tag>
            </span>
          </div>
          <div class="course-price-section">
            <span class="price" :class="{ free: course.price === 0 }">
              {{ course.price === 0 ? '免费' : `¥${course.price}` }}
            </span>
            <span class="chapters-count">{{ course.chapters || 0 }}个章节</span>
          </div>
          <div class="course-actions">
            <el-button
              v-if="!course.enrolled"
              type="primary"
              size="large"
              @click="enrollCourse"
            >
              <el-icon><Plus /></el-icon>
              立即学习
            </el-button>
            <el-button-group v-else>
              <el-button type="success" size="large" @click="goToLearn">
                <el-icon><VideoPlay /></el-icon>
                继续学习
              </el-button>
              <el-button type="warning" size="large" @click="unenrollCourse">
                <el-icon><Minus /></el-icon>
                退课
              </el-button>
            </el-button-group>
          </div>
        </div>
      </div>

      <!-- 课程简介 -->
      <el-divider />
      <div class="course-description">
        <h3>课程简介</h3>
        <p>{{ course.description || '暂无简介' }}</p>
      </div>

      <!-- 课程目录 -->
      <el-divider />
      <div class="course-chapters">
        <h3>课程目录</h3>
        <el-timeline v-if="course.chapterList && course.chapterList.length > 0">
          <el-timeline-item
            v-for="(chapter, index) in course.chapterList"
            :key="chapter.id"
            :timestamp="`第${index + 1}章`"
            placement="top"
          >
            <el-card>
              <h4>{{ chapter.title }}</h4>
              <p v-if="chapter.description">{{ chapter.description }}</p>
              <div class="chapter-actions">
                <el-button
                  v-if="course.enrolled"
                  type="primary"
                  text
                  @click="goToChapter(chapter.id)"
                >
                  开始学习
                </el-button>
                <el-tag v-else type="info" size="small">选课后可学习</el-tag>
              </div>
            </el-card>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无课程目录" />
      </div>

      <!-- 课程讨论 / 答疑 -->
      <el-divider />
      <div class="course-discussion">
        <h3>课程讨论 / 答疑</h3>
        <div v-if="comments.length === 0" class="empty-comments">
          <el-empty description="暂无讨论，快发起第一个问题吧" :image-size="80" />
        </div>
        <div v-else class="comment-list">
          <div
            v-for="c in comments"
            :key="c.id"
            class="comment-item"
            :class="{ 'is-reply': c.parentId }"
          >
            <div class="comment-meta">
              <span class="comment-user">{{ c.userName }}</span>
              <el-tag v-if="c.role === 'teacher'" size="small" type="warning">教师</el-tag>
              <el-tag v-else-if="c.role === 'admin'" size="small" type="danger">管理员</el-tag>
              <span class="comment-time">{{ c.time }}</span>
            </div>
            <div class="comment-content">
              <span v-if="c.parentId" class="reply-label">回复</span>{{ c.content }}
            </div>
            <div class="comment-actions">
              <el-button text type="primary" size="small" @click="startReply(c)">回复</el-button>
              <el-button
                text
                type="danger"
                size="small"
                @click="deleteComment(c)"
              >
                删除
              </el-button>
            </div>
          </div>
        </div>

        <div class="comment-editor">
          <el-input
            v-model="commentContent"
            type="textarea"
            :rows="3"
            :placeholder="replyTarget ? `回复 @${replyTarget.userName}：` : '输入你的问题或观点...'"
          />
          <div class="comment-editor-actions">
            <span v-if="replyTarget" class="replying-to">
              正在回复：{{ replyTarget.userName }}
              <el-button text size="small" @click="cancelReply">取消</el-button>
            </span>
            <el-button
              type="primary"
              :disabled="!commentContent.trim()"
              @click="submitComment"
            >
              发表
            </el-button>
            <el-button text @click="goToQa">进入课程答疑区</el-button>
          </div>
        </div>
      </div>
    </el-card>

    <el-card v-else>
      <el-empty description="课程不存在" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, UserFilled, Plus, Minus, VideoPlay } from '@element-plus/icons-vue'
import { getCourseDetail, getCourseChapters, enrollCourse as apiEnroll, unenrollCourse as apiUnenroll } from '@/api/course'
import api from '@/api'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const courseId = parseInt(route.params.courseId)

const placeholder = 'https://placehold.co/600x400'

// 课程封面映射（与课程中心保持一致风格）
const titleCoverMap = {
  'Java 入门与进阶':
    'https://static.zhiqiantong.cn/upload/mavendemo/course/20201020/1603179644258478434.jpg?auto=compress&cs=tinysrgb&w=600',
  '大学语文':
    'https://images.pexels.com/photos/46274/pexels-photo-46274.jpeg?auto=compress&cs=tinysrgb&w=600',
  '高等数学 A':
    'https://ts4.tc.mm.bing.net/th/id/OIP-C.557y31bg4n0CnYBGGz8UxAHaEJ?rs=1&pid=ImgDetMain&o=7&rm=3?auto=compress&cs=tinysrgb&w=600',
  '大学英语':
    'https://images.pexels.com/photos/256417/pexels-photo-256417.jpeg?auto=compress&cs=tinysrgb&w=600',
  '日语入门':
    'https://www.riben5.com/zb_users/plugin/iddahe_com_editor/data/pic_default/1.jpg?auto=compress&cs=tinysrgb&w=600',
  '线性代数':
    'https://pic3.zhimg.com/v2-091b12ef058d9ac2046448971c3fd163_r.jpg?auto=compress&cs=tinysrgb&w=600',
  '数据结构与算法':
    'https://dn-simplecloud.shiyanlou.com/1451869843376.png?auto=compress&cs=tinysrgb&w=600'
}

const categoryCoverMap = {
  编程:
    'https://images.pexels.com/photos/2706379/pexels-photo-2706379.jpeg?auto=compress&cs=tinysrgb&w=800',
  通识:
    'https://images.pexels.com/photos/374748/pexels-photo-374748.jpeg?auto=compress&cs=tinysrgb&w=800',
  数学:
    'https://images.pexels.com/photos/4144234/pexels-photo-4144234.jpeg?auto=compress&cs=tinysrgb&w=800',
  外语:
    'https://images.pexels.com/photos/256417/pexels-photo-256417.jpeg?auto=compress&cs=tinysrgb&w=800',
  计算机:
    'https://images.pexels.com/photos/160107/pexels-photo-160107.jpeg?auto=compress&cs=tinysrgb&w=800'
}

function getCourseCover(d) {
  const title = d.title || d.name
  const category = d.category

  // 1. 如果后端返回了可用的 cover，并且不是旧的 /covers/ 占位路径，就直接用
  if (d.cover && typeof d.cover === 'string' && d.cover.trim() !== '') {
    const trimmed = d.cover.trim()
    if (!trimmed.startsWith('/covers/')) {
      return trimmed
    }
  }

  // 2. 按课程标题匹配
  if (title && titleCoverMap[title]) {
    return titleCoverMap[title]
  }

  // 3. 按类别匹配
  if (category && categoryCoverMap[category]) {
    return categoryCoverMap[category]
  }

  // 4. 兜底占位
  return placeholder
}
const course = ref(null)
const loading = ref(true)
const comments = ref([])
const commentContent = ref('')
const replyTarget = ref(null)
const userStore = useUserStore()
const currentUser = computed(() => userStore.userInfo || {})

onMounted(() => {
  loadCourse()
})

async function loadCourse() {
  loading.value = true
  try {
    const [detailRes, chaptersRes] = await Promise.all([
      getCourseDetail(courseId),
      getCourseChapters(courseId)
    ])
    const d = detailRes.data
    const chapterList = (chaptersRes.data || []).map(ch => ({
      id: ch.id,
      title: ch.title,
      description: ch.description
    }))
    let enrolled = false
    try {
      const my = await api.get('/courses/my')
      enrolled = (my.data || []).some(e => e.courseId === courseId)
    } catch (_) {}
    course.value = {
      id: d.id,
      name: d.title || d.name,
      description: d.description || '',
      teacher: d.teacherName || d.teacher || '',
      studentCount: d.studentCount ?? 0,
      category: d.category || 'other',
      enrolled,
      cover: getCourseCover(d),
      price: d.price ?? 0,
      chapters: d.totalChapters ?? chapterList.length,
      chapterList
    }

    // 加载课程讨论 / 答疑
    await loadComments()
  } catch (e) {
    console.error(e)
    course.value = null
  } finally {
    loading.value = false
  }
}

async function loadComments() {
  try {
    const res = await api.get('/messages', { params: { courseId } })
    comments.value = res.data || []
  } catch (e) {
    comments.value = []
  }
}

const getCategoryName = (category) => {
  const map = {
    frontend: '前端开发',
    backend: '后端开发',
    mobile: '移动开发',
    data: '数据科学',
    ai: '人工智能',
    other: '其他'
  }
  return map[category] || '其他'
}

const getCategoryType = (category) => {
  const map = {
    frontend: 'success',
    backend: 'warning',
    mobile: 'info',
    data: '',
    ai: 'danger'
  }
  return map[category] || ''
}

const enrollCourse = async () => {
  try {
    await apiEnroll(courseId)
    course.value.enrolled = true
    course.value.studentCount = (course.value.studentCount || 0) + 1
    ElMessage.success('选课成功！可以开始学习了')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '选课失败，请稍后重试')
  }
}

const unenrollCourse = async () => {
  try {
    await ElMessageBox.confirm(
      '确定要退选该课程吗？退课后将无法继续学习。',
      '确认退课',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
    await apiUnenroll(courseId)
    course.value.enrolled = false
    course.value.studentCount = Math.max(0, (course.value.studentCount || 0) - 1)
    ElMessage.success('已退选该课程')
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(error.response?.data?.message || '退课失败，请稍后重试')
  }
}

const goToLearn = () => {
  if (course.value.chapterList && course.value.chapterList.length > 0) {
    router.push(`/learn/${courseId}/${course.value.chapterList[0].id}`)
  } else {
    router.push(`/learn/${courseId}`)
  }
}

const goToChapter = (chapterId) => {
  router.push(`/learn/${courseId}/${chapterId}`)
}

const canDelete = (c) => {
  const me = currentUser.value
  if (!me) return false
  if (userStore.role === 'admin') return true
  return c.userId === me.id
}

const startReply = (c) => {
  replyTarget.value = c
}

const cancelReply = () => {
  replyTarget.value = null
}

const submitComment = async () => {
  const content = commentContent.value.trim()
  if (!content) return
  try {
    const body = {
      courseId,
      content,
      parentId: replyTarget.value ? replyTarget.value.id : null
    }
    const res = await api.post('/messages', body)
    const saved = res.data
    comments.value.push(saved)
    commentContent.value = ''
    replyTarget.value = null
    ElMessage.success('已发表')
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '发表失败，请稍后重试')
  }
}

const deleteComment = async (c) => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '删除评论', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await api.delete(`/messages/${c.id}`)
    comments.value = comments.value.filter(item => item.id !== c.id)
    ElMessage.success('已删除')
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.response?.data?.message || '删除失败')
    }
  }
}

const goToQa = () => {
  router.push(`/qa?courseId=${courseId}`)
}
</script>

<style scoped>
.course-detail {
  max-width: 1200px;
  margin: 0 auto;
}

.course-header {
  display: flex;
  gap: 30px;
  margin-bottom: 20px;
}

.course-cover-section {
  flex-shrink: 0;
}

.detail-cover {
  width: 400px;
  height: 300px;
  object-fit: cover;
  border-radius: 8px;
}

.course-info-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.course-title {
  font-size: 28px;
  margin: 0 0 15px;
  color: #333;
}

.course-meta-info {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 15px;
  color: #666;
}

.teacher-info,
.student-count {
  display: flex;
  align-items: center;
  gap: 5px;
}

.course-price-section {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 20px;
}

.price {
  font-size: 32px;
  font-weight: bold;
  color: #f56c6c;
}

.price.free {
  color: #67c23a;
}

.chapters-count {
  color: #999;
  font-size: 14px;
}

.course-actions {
  margin-top: auto;
}

.course-description {
  margin: 20px 0;
}

.course-description h3 {
  margin-bottom: 15px;
  color: #333;
}

.course-description p {
  line-height: 1.8;
  color: #666;
  font-size: 15px;
}

.course-chapters {
  margin: 20px 0;
}

.course-discussion {
  margin: 20px 0 0;
}

.course-discussion h3 {
  margin-bottom: 16px;
}

.comment-list {
  margin-bottom: 16px;
}

.comment-item {
  padding: 10px 12px;
  border-bottom: 1px solid #f0f0f0;
}

.comment-item.is-reply {
  margin-left: 24px;
  border-left: 2px solid #e4e7ed;
}

.comment-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
}

.comment-user {
  font-weight: 500;
  color: #303133;
}

.comment-time {
  margin-left: auto;
}

.comment-content {
  color: #606266;
  line-height: 1.6;
}

.reply-label {
  font-size: 12px;
  color: #909399;
  margin-right: 4px;
}

.comment-actions {
  margin-top: 4px;
}

.comment-editor {
  margin-top: 12px;
}

.comment-editor-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}

.replying-to {
  font-size: 12px;
  color: #909399;
}

.course-chapters h3 {
  margin-bottom: 20px;
  color: #333;
}

.chapter-actions {
  margin-top: 10px;
}

@media (max-width: 768px) {
  .course-header {
    flex-direction: column;
  }
  
  .detail-cover {
    width: 100%;
    height: auto;
  }
}
</style>

