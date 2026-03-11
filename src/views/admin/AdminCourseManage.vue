<template>
  <div class="admin-course-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>全平台课程管理</span>
          <el-space>
            <el-input v-model="searchKeyword" placeholder="搜索课程名称/教师" style="width: 220px" clearable>
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <el-select v-model="auditFilter" placeholder="审核状态" style="width: 120px">
              <el-option label="全部" value="all" />
              <el-option label="已发布" value="published" />
              <el-option label="待审核" value="pending" />
            </el-select>
          </el-space>
        </div>
      </template>

      <el-table :data="filteredCourses" border style="width: 100%" row-key="id">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="课程名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="teacher" label="授课教师" width="100" />
        <el-table-column prop="studentCount" label="选课人数" width="100" align="center" />
        <el-table-column prop="category" label="分类" width="100">
          <template #default="{ row }">
            {{ categoryLabel(row.category) }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'published' ? 'success' : 'warning'" size="small">
              {{ row.status === 'published' ? '已发布' : '待审核' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="publishDate" label="发布时间" width="120" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="viewDetail(row)">查看</el-button>
            <el-button v-if="row.status !== 'published'" text type="success" size="small" @click="approveCourse(row)">通过</el-button>
            <el-button text type="danger" size="small" @click="rejectCourse(row)">下架</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card style="margin-top: 20px">
      <template #header>
        <span>课程数据统计</span>
      </template>
      <el-descriptions :column="4" border>
        <el-descriptions-item label="课程总数">{{ courseList.length }}</el-descriptions-item>
        <el-descriptions-item label="已发布">{{ courseList.filter(c => c.status === 'published').length }}</el-descriptions-item>
        <el-descriptions-item label="待审核">{{ courseList.filter(c => c.status === 'pending').length }}</el-descriptions-item>
        <el-descriptions-item label="总选课人次">{{ totalEnrolls }}</el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'

const searchKeyword = ref('')
const auditFilter = ref('all')
const courseList = ref([])

const categoryLabel = (cat) => {
  const map = {
    编程: '编程',
    通识: '通识',
    数学: '数学',
    外语: '外语',
    计算机: '计算机',
    frontend: '前端',
    backend: '后端',
    mobile: '移动',
    data: '数据',
    ai: '人工智能'
  }
  return map[cat] || cat || '其他'
}

const loadCourses = async () => {
  try {
    const { default: api } = await import('@/api/index')
    const res = await api.get('/admin/courses', { params: { status: 'all' } })
    const list = res.data || []
    courseList.value = list.map(c => ({
      id: c.id,
      name: c.title || c.name,
      teacher: c.teacherName || '教师',
      studentCount: c.studentCount || 0,
      category: c.category || '其他',
      status: (c.status || 'published').toLowerCase(),
      publishDate: c.updatedAt || ''
    }))
  } catch (e) {
    console.error('加载课程失败', e)
    ElMessage.error('加载课程失败，请稍后重试')
  }
}

onMounted(loadCourses)

const filteredCourses = computed(() => {
  let list = courseList.value
  if (searchKeyword.value) {
    const kw = searchKeyword.value.toLowerCase()
    list = list.filter(
      c =>
        c.name.toLowerCase().includes(kw) ||
        (c.teacher && c.teacher.toLowerCase().includes(kw))
    )
  }
  if (auditFilter.value !== 'all') {
    list = list.filter(c => c.status === auditFilter.value)
  }
  return list
})

const totalEnrolls = computed(() => courseList.value.reduce((sum, c) => sum + (c.studentCount || 0), 0))

const viewDetail = (row) => {
  ElMessage.info(`查看课程「${row.name}」详情（可跳转课程详情页）`)
}

const approveCourse = async (row) => {
  try {
    const { default: api } = await import('@/api/index')
    await api.post(`/admin/courses/${row.id}/approve`)
    ElMessage.success('已通过发布')
    await loadCourses()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  }
}

const rejectCourse = (row) => {
  ElMessageBox.confirm(`确定下架课程「${row.name}」吗？`, '确认', {
    type: 'warning'
  })
    .then(async () => {
      const { default: api } = await import('@/api/index')
      await api.post(`/admin/courses/${row.id}/reject`)
      ElMessage.warning('已驳回/下架')
      await loadCourses()
    })
    .catch(() => {})
}
</script>

<style scoped>
.admin-course-manage {
  max-width: 1200px;
  margin: 0 auto;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
