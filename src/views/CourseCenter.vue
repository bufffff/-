<template>
  <div class="course-center">
    <el-row>
      <el-col :span="24">
        <el-card>
          <template #header>
            <div class="card-header">
              <h3>课程中心</h3>
              <el-input
                v-model="searchKeyword"
                placeholder="搜索课程"
                style="width: 300px"
                @input="handleSearch"
              >
                <template #prefix>
                  <el-icon><Search /></el-icon>
                </template>
              </el-input>
            </div>
          </template>
          
          <div class="filter-section">
            <el-tabs v-model="activeCategory">
              <el-tab-pane label="全部课程" name="all"></el-tab-pane>
              <el-tab-pane label="编程" name="编程"></el-tab-pane>
              <el-tab-pane label="通识" name="通识"></el-tab-pane>
              <el-tab-pane label="数学" name="数学"></el-tab-pane>
              <el-tab-pane label="外语" name="外语"></el-tab-pane>
              <el-tab-pane label="计算机" name="计算机"></el-tab-pane>
            </el-tabs>
            <div class="sort-section">
              <el-select v-model="sortBy" placeholder="排序方式" style="width: 150px" @change="handleSort">
                <el-option label="最新发布" value="newest" />
                <el-option label="最受欢迎" value="popular" />
                <el-option label="选课人数" value="students" />
              </el-select>
              <el-select v-model="enrollFilter" placeholder="选课状态" style="width: 120px; margin-left: 10px" @change="handleFilter">
                <el-option label="全部" value="all" />
                <el-option label="已选课" value="enrolled" />
                <el-option label="未选课" value="notEnrolled" />
              </el-select>
            </div>
          </div>
          
          <el-row :gutter="20" style="margin-top: 20px">
            <el-col
              v-for="course in filteredCourses"
              :key="course.id"
              :xs="24"
              :sm="12"
              :md="8"
              :lg="6"
            >
              <el-card class="course-card" shadow="hover" @click="viewCourse(course.id)">
                <img :src="course.cover || placeholder" class="course-cover" />
                <div class="course-info">
                  <h4 class="course-title">{{ course.name }}</h4>
                  <p class="course-desc">{{ course.description }}</p>
                  <div class="course-meta">
                    <span class="course-teacher">{{ course.teacher }}</span>
                    <span class="course-students">{{ course.studentCount }}人学习</span>
                  </div>
                  <div class="course-extra">
                    <span class="course-price">{{ course.price === 0 ? '免费' : `¥${course.price}` }}</span>
                    <span class="course-chapters">{{ course.chapters || 0 }}个章节</span>
                  </div>
                  <el-button
                    v-if="!course.enrolled"
                    type="primary"
                    class="course-btn"
                    @click.stop="enrollCourse(course.id)"
                  >
                    立即学习
                  </el-button>
                  <el-button-group v-else>
                    <el-button type="success" class="course-btn" @click.stop="goToLearn(course.id)">
                      继续学习
                    </el-button>
                    <el-button type="warning" class="course-btn" @click.stop="unenrollCourse(course.id)">
                      退课
                    </el-button>
                  </el-button-group>
                </div>
              </el-card>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCourses, enrollCourse as apiEnroll, unenrollCourse as apiUnenroll } from '@/api/course'

const router = useRouter()

const searchKeyword = ref('')
const activeCategory = ref('all')
const sortBy = ref('newest')
const enrollFilter = ref('all')
const loading = ref(false)

const placeholder = 'https://placehold.co/300x200' // 通用占位图

// 为每门课程配置更贴近主题的封面图（可根据需要替换为你自己的图片）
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

// 按学科类别配置一张默认封面
const categoryCoverMap = {
  编程:
    'https://images.pexels.com/photos/2706379/pexels-photo-2706379.jpeg?auto=compress&cs=tinysrgb&w=600',
  通识:
    'https://images.pexels.com/photos/374748/pexels-photo-374748.jpeg?auto=compress&cs=tinysrgb&w=600',
  数学:
    'https://images.pexels.com/photos/4144234/pexels-photo-4144234.jpeg?auto=compress&cs=tinysrgb&w=600',
  外语:
    'https://images.pexels.com/photos/256417/pexels-photo-256417.jpeg?auto=compress&cs=tinysrgb&w=600',
  计算机:
    'https://images.pexels.com/photos/160107/pexels-photo-160107.jpeg?auto=compress&cs=tinysrgb&w=600'
}

const courses = ref([])
const enrolledIds = ref(new Set())

function getCourseCover(c) {
  const title = c.title || c.name
  const category = c.category

  // 1. 如果数据库里本身有 cover 字段，且不是旧的 /covers/ 占位路径，则使用
  if (c.cover && typeof c.cover === 'string' && c.cover.trim() !== '') {
    const trimmed = c.cover.trim()
    // 旧 SQL 中使用了 /covers/xxx.jpg，但前端并没有这些静态文件，会 404，这里直接改用映射规则
    if (!trimmed.startsWith('/covers/')) {
      return trimmed
    }
  }

  // 2. 按课程标题精确匹配一张图
  if (title && titleCoverMap[title]) {
    return titleCoverMap[title]
  }

  // 3. 按类别给一张默认图
  if (category && categoryCoverMap[category]) {
    return categoryCoverMap[category]
  }

  // 4. 最后兜底占位图
  return placeholder
}

function normalizeCourse(c, enrolled) {
  return {
    id: c.id,
    name: c.title || c.name,
    description: c.description || '',
    teacher: c.teacherName || c.teacher || '',
    studentCount: c.studentCount ?? 0,
    category: c.category || 'other',
    enrolled: enrolled,
    cover: getCourseCover(c),
    price: c.price ?? 0,
    publishDate: c.updatedAt || new Date().toISOString().slice(0, 10),
    chapters: c.totalChapters ?? 0
  }
}

async function loadCourses() {
  loading.value = true
  try {
    const listRes = await getCourses()
    const list = listRes.data || []
    let myList = []
    try {
      const token = localStorage.getItem('token')
      if (token) {
        const { default: api } = await import('@/api/index')
        const my = await api.get('/courses/my')
        myList = my.data || []
      }
    } catch (_) {}
    const enrolledSet = new Set(myList.map(e => e.courseId))
    enrolledIds.value = enrolledSet
    courses.value = list.map(c => normalizeCourse(c, enrolledSet.has(c.id)))
  } catch (e) {
    console.error('加载课程失败', e)
    ElMessage.error('加载课程失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadCourses)

const filteredCourses = computed(() => {
  let result = [...courses.value]
  
  // 搜索过滤
  if (searchKeyword.value) {
    const keyword = searchKeyword.value.toLowerCase()
    result = result.filter(course =>
      course.name.toLowerCase().includes(keyword) ||
      course.description.toLowerCase().includes(keyword) ||
      course.teacher.toLowerCase().includes(keyword)
    )
  }
  
  // 分类过滤
  if (activeCategory.value !== 'all') {
    result = result.filter(course => course.category === activeCategory.value)
  }
  
  // 选课状态过滤
  if (enrollFilter.value === 'enrolled') {
    result = result.filter(course => course.enrolled)
  } else if (enrollFilter.value === 'notEnrolled') {
    result = result.filter(course => !course.enrolled)
  }
  
  // 排序
  if (sortBy.value === 'newest') {
    result.sort((a, b) => new Date(b.publishDate) - new Date(a.publishDate))
  } else if (sortBy.value === 'popular') {
    result.sort((a, b) => b.studentCount - a.studentCount)
  } else if (sortBy.value === 'students') {
    result.sort((a, b) => b.studentCount - a.studentCount)
  }
  
  return result
})

const handleSearch = () => {
  // 搜索逻辑已在 computed 中实现
}

const handleSort = () => {
  // 排序逻辑已在 computed 中实现
}

const handleFilter = () => {
  // 过滤逻辑已在 computed 中实现
}

const viewCourse = (courseId) => {
  router.push(`/courses/${courseId}`)
}

const enrollCourse = async (courseId) => {
  try {
    await apiEnroll(courseId)
    const course = courses.value.find(c => c.id === courseId)
    if (course) {
      course.enrolled = true
      course.studentCount = (course.studentCount || 0) + 1
    }
    enrolledIds.value.add(courseId)
    ElMessage.success('选课成功！可以开始学习了')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '选课失败，请稍后重试')
  }
}

const unenrollCourse = async (courseId) => {
  try {
    const course = courses.value.find(c => c.id === courseId)
    if (!course) return
    await ElMessageBox.confirm(
      '确定要退选该课程吗？退课后将无法继续学习。',
      '确认退课',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
    await apiUnenroll(courseId)
    course.enrolled = false
    course.studentCount = Math.max(0, (course.studentCount || 0) - 1)
    enrolledIds.value.delete(courseId)
    ElMessage.success('已退选该课程')
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(error.response?.data?.message || '退课失败，请稍后重试')
  }
}

const goToLearn = (courseId) => {
  router.push(`/learn/${courseId}`)
}
</script>

<style scoped>
.course-center {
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

.course-card {
  cursor: pointer;
  margin-bottom: 20px;
}

.course-cover {
  width: 100%;
  height: 180px;
  object-fit: cover;
}

.course-info {
  padding: 15px;
}

.course-title {
  font-size: 16px;
  margin: 0 0 8px;
  color: #333;
}

.course-desc {
  font-size: 14px;
  color: #666;
  margin: 0 0 10px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.course-meta {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #999;
  margin-bottom: 10px;
}

.course-btn {
  width: 100%;
}

.filter-section {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.sort-section {
  display: flex;
  align-items: center;
}

.course-extra {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #999;
  margin-bottom: 10px;
  padding-top: 5px;
  border-top: 1px solid #f0f0f0;
}

.course-price {
  color: #f56c6c;
  font-weight: bold;
}

.course-chapters {
  color: #909399;
}
</style>

