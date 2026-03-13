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
import { computed, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/api'

const filterType = ref('all')
const detailVisible = ref(false)
const currentRow = ref(null)

// 审核列表：从后端 /api/messages/admin 拉取最近互动内容（课程讨论 + 私信）
const auditList = ref([])

const loadAuditList = async () => {
  try {
    const res = await api.get('/messages/admin')
    const list = res.data || []
    auditList.value = list.map((m) => {
      const content = m.content || ''
      const len = content.length
      let risk = 'low'
      if (len > 200) risk = 'high'
      else if (len > 80) risk = 'medium'
      return {
        id: m.id,
        raw: m,
        // 后端提供的 typeLabel：课程答疑 / 讨论 / 即时消息
        type: m.typeLabel || '讨论',
        title: len > 40 ? content.slice(0, 40) + '...' : content,
        owner: m.userName || '',
        submittedAt: m.time || '',
        risk
      }
    })
  } catch (e) {
    console.error('加载内容审核列表失败', e)
    ElMessage.error('加载内容审核列表失败，请稍后重试')
  }
}

const filteredList = computed(() => {
  if (filterType.value === 'all') return auditList.value
  // 目前后台审核主要针对「讨论/答疑/即时消息」，因此课程/试题类型暂无数据
  if (filterType.value === 'discussion') {
    return auditList.value
  }
  return []
})

const viewDetail = (row) => {
  currentRow.value = row
  detailVisible.value = true
}

const approve = (row) => {
  // 目前通过操作仅在前端移除，真正的“通过”表示已人工检查无需再处理
  auditList.value = auditList.value.filter(i => i.id !== row.id)
  ElMessage.success('已通过')
}

const reject = async (row) => {
  try {
    // 拒绝即删除该条消息，调用后端删除接口
    await api.delete(`/messages/${row.id}`)
    auditList.value = auditList.value.filter(i => i.id !== row.id)
    ElMessage.warning('已拒绝并删除该内容')
  } catch (e) {
    console.error('删除内容失败', e)
    ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

const mute = (row) => {
  // 当前未实现禁言后端逻辑，这里仅作提示
  ElMessage.info(`已对 ${row.owner} 进行禁言（占位提示，可后续接入真实接口）`)
}

onMounted(() => {
  loadAuditList()
})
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

