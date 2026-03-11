<template>
  <div class="admin-content-audit">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>平台内容审核</span>
          <el-select v-model="filterType" placeholder="筛选类型" style="width: 160px">
            <el-option label="全部" value="all" />
            <el-option label="课程" value="course" />
            <el-option label="试题" value="question" />
            <el-option label="讨论/答疑" value="discussion" />
          </el-select>
        </div>
      </template>

      <el-table :data="filteredList" border style="width: 100%">
        <el-table-column prop="type" label="类型" width="100" />
        <el-table-column prop="title" label="标题/摘要" min-width="200" show-overflow-tooltip />
        <el-table-column prop="owner" label="提交人" width="120" />
        <el-table-column prop="submittedAt" label="提交时间" width="160" />
        <el-table-column prop="risk" label="风险级别" width="100">
          <template #default="{ row }">
            <el-tag :type="row.risk === 'high' ? 'danger' : row.risk === 'medium' ? 'warning' : 'info'" size="small">
              {{ row.risk === 'high' ? '高' : row.risk === 'medium' ? '中' : '低' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240">
          <template #default="{ row }">
            <el-button text type="info" size="small" @click="viewDetail(row)">查看详情</el-button>
            <el-button text type="primary" size="small" @click="approve(row)">通过</el-button>
            <el-button text type="danger" size="small" @click="reject(row)">拒绝</el-button>
            <el-button text type="warning" size="small" v-if="row.type === '讨论'" @click="mute(row)">禁言</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="detailVisible" title="审核内容详情" width="560px">
      <el-descriptions v-if="currentRow" :column="1" border>
        <el-descriptions-item label="类型">{{ currentRow.type }}</el-descriptions-item>
        <el-descriptions-item label="标题/摘要">{{ currentRow.title }}</el-descriptions-item>
        <el-descriptions-item label="提交人">{{ currentRow.owner }}</el-descriptions-item>
        <el-descriptions-item label="提交时间">{{ currentRow.submittedAt }}</el-descriptions-item>
        <el-descriptions-item label="风险级别">{{ currentRow.risk === 'high' ? '高' : currentRow.risk === 'medium' ? '中' : '低' }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button type="primary" @click="approve(currentRow); detailVisible = false">通过</el-button>
        <el-button type="danger" @click="reject(currentRow); detailVisible = false">拒绝</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'

const filterType = ref('all')
const detailVisible = ref(false)
const currentRow = ref(null)

const auditList = ref([
  { id: 1, type: '课程', title: '前端性能优化', owner: '李老师', submittedAt: '2024-01-12 10:12', risk: 'medium' },
  { id: 2, type: '试题', title: 'Vue 响应式原理 单选题', owner: '张老师', submittedAt: '2024-01-12 09:50', risk: 'low' },
  { id: 3, type: '讨论', title: '“如何理解依赖收集”', owner: '王同学', submittedAt: '2024-01-12 09:20', risk: 'high' }
])

const filteredList = computed(() => {
  if (filterType.value === 'all') return auditList.value
  const map = { course: '课程', question: '试题', discussion: '讨论' }
  return auditList.value.filter(item => item.type === map[filterType.value])
})

const viewDetail = (row) => {
  currentRow.value = row
  detailVisible.value = true
}

const approve = (row) => {
  auditList.value = auditList.value.filter(i => i.id !== row.id)
  ElMessage.success('已通过')
}

const reject = (row) => {
  auditList.value = auditList.value.filter(i => i.id !== row.id)
  ElMessage.warning('已拒绝')
}

const mute = (row) => {
  ElMessage.info(`已对 ${row.owner} 进行禁言（示例）`)
}
</script>

<style scoped>
.admin-content-audit {
  max-width: 1200px;
  margin: 0 auto;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>

