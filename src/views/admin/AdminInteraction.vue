<template>
  <div class="admin-interaction">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>互动内容综合管理</span>
          <el-select v-model="filterType" placeholder="类型" style="width: 140px">
            <el-option label="全部" value="all" />
            <el-option label="课程答疑" value="qa" />
            <el-option label="即时消息" value="im" />
            <el-option label="讨论/评论" value="discussion" />
          </el-select>
        </div>
      </template>

      <el-table :data="filteredList" border style="width: 100%">
        <el-table-column prop="type" label="类型" width="100">
          <template #default="{ row }">
            <el-tag size="small">{{ row.typeLabel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="content" label="内容摘要" min-width="240" show-overflow-tooltip />
        <el-table-column prop="userName" label="用户" width="100" />
        <el-table-column prop="target" label="所属/对象" width="140" />
        <el-table-column prop="time" label="时间" width="160" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 'normal' ? 'success' : 'danger'" size="small">
              {{ row.status === 'normal' ? '正常' : '已处理' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="viewDetail(row)">查看</el-button>
            <el-button v-if="row.status === 'normal'" text type="warning" size="small" @click="warn(row)">警告</el-button>
            <el-button v-if="row.status === 'normal'" text type="danger" size="small" @click="remove(row)">删除/隐藏</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card style="margin-top: 20px">
      <template #header>
        <span>互动数据统计</span>
      </template>
      <el-descriptions :column="4" border>
        <el-descriptions-item label="答疑条数">{{ interactionList.filter(i => i.type === 'qa').length }}</el-descriptions-item>
        <el-descriptions-item label="讨论/评论">{{ interactionList.filter(i => i.type === 'discussion').length }}</el-descriptions-item>
        <el-descriptions-item label="已处理违规">{{ interactionList.filter(i => i.status !== 'normal').length }}</el-descriptions-item>
        <el-descriptions-item label="待审核">{{ interactionList.filter(i => i.status === 'normal').length }}</el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const filterType = ref('all')

// 后端真实互动数据
const interactionList = ref([])

const loadInteractions = async () => {
  try {
    const { default: api } = await import('@/api/index')
    const res = await api.get('/messages/admin')
    interactionList.value = Array.isArray(res.data) ? res.data : []
  } catch (e) {
    console.error('加载互动内容失败', e)
    ElMessage.error(e?.response?.data?.message || '加载互动内容失败')
  }
}

const filteredList = computed(() => {
  if (filterType.value === 'all') return interactionList.value
  const typeMap = { qa: 'qa', im: 'im', discussion: 'discussion' }
  return interactionList.value.filter(i => i.type === typeMap[filterType.value])
})

const viewDetail = (row) => {
  ElMessage.info(`查看：${row.content.substring(0, 30)}...`)
}

const warn = (row) => {
  ElMessageBox.confirm(`确定对用户「${row.userName}」发送警告吗？`, '警告用户', {
    type: 'warning'
  }).then(() => {
    ElMessage.success('已发送警告（示例）')
  }).catch(() => {})
}

const remove = (row) => {
  ElMessageBox.confirm('确定删除或隐藏该条互动内容？', '确认', {
    type: 'warning'
  }).then(() => {
    row.status = 'handled'
    ElMessage.warning('已处理')
  }).catch(() => {})
}

onMounted(() => {
  loadInteractions()
})
</script>

<style scoped>
.admin-interaction {
  max-width: 1200px;
  margin: 0 auto;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
