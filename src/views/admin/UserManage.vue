<template>
  <div class="admin-user-manage">
    <el-card class="stats-card">
      <template #header><span>用户统计</span></template>
      <el-descriptions :column="4" border>
        <el-descriptions-item label="总用户数">{{ userList.length }}</el-descriptions-item>
        <el-descriptions-item label="学生">{{ roleCount.student }}</el-descriptions-item>
        <el-descriptions-item label="教师">{{ roleCount.teacher }}</el-descriptions-item>
        <el-descriptions-item label="管理员">{{ roleCount.admin }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card style="margin-top: 20px">
      <template #header>
        <div class="card-header">
          <span>全平台用户管理</span>
          <el-space>
            <el-input v-model="searchKeyword" placeholder="搜索用户名" style="width: 240px">
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <el-button type="primary" @click="openEdit()">新增用户</el-button>
          </el-space>
        </div>
      </template>

      <el-table :data="filteredUsers" border style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="用户名" />
        <el-table-column prop="role" label="角色" width="120">
          <template #default="{ row }">
            <el-tag :type="roleType(row.role)">{{ roleLabel(row.role) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="row.status === 'active' ? 'success' : 'danger'">
              {{ row.status === 'active' ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="registerAt" label="注册时间" width="160" />
        <el-table-column label="操作" width="240">
          <template #default="{ row }">
            <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button text type="danger" @click="toggle(row)">
              {{ row.status === 'active' ? '禁用' : '启用' }}
            </el-button>
            <el-button text type="warning" @click="reset(row)">重置密码</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="用户编辑" width="520px">
      <el-form :model="form" label-width="90px" :rules="rules" ref="formRef">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="form.role" placeholder="选择角色" style="width: 180px">
            <el-option label="学生" value="student" />
            <el-option label="教师" value="teacher" />
            <el-option label="管理员" value="admin" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch
            v-model="form.statusSwitch"
            active-text="正常"
            inactive-text="禁用"
          />
        </el-form-item>
        <el-form-item label="密码" prop="password" v-if="!form.id">
          <el-input type="password" v-model="form.password" placeholder="初始化密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'

const formRef = ref()
const dialogVisible = ref(false)
const searchKeyword = ref('')

const userList = ref([])

const form = ref({
  id: null,
  username: '',
  role: 'student',
  statusSwitch: true,
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const filteredUsers = computed(() => {
  if (!searchKeyword.value) return userList.value
  const kw = searchKeyword.value.toLowerCase()
  return userList.value.filter(
    u => u.username.toLowerCase().includes(kw)
  )
})

const roleCount = computed(() => {
  const list = userList.value
  return {
    student: list.filter(u => u.role === 'student').length,
    teacher: list.filter(u => u.role === 'teacher').length,
    admin: list.filter(u => u.role === 'admin').length
  }
})

const roleLabel = (role) => {
  if (role === 'admin') return '管理员'
  if (role === 'teacher') return '教师'
  return '学生'
}
const roleType = (role) => {
  if (role === 'admin') return 'danger'
  if (role === 'teacher') return 'warning'
  return 'success'
}

const loadUsers = async () => {
  try {
    const { default: api } = await import('@/api/index')
    // 当前后端没有单独的管理员用户列表接口，这里复用联系人接口获取所有用户
    const res = await api.get('/auth/contacts')
    const list = res.data || []
    userList.value = list.map((u, idx) => ({
      id: u.id || idx + 1,
      username: u.username,
      role: (u.role || 'student').toLowerCase(),
      status: u.status === 0 ? 'disabled' : 'active',
      registerAt: u.createdAt || ''
    }))
  } catch (e) {
    console.error('加载用户列表失败', e)
    // 至少保证内置的几个账号存在
    if (userList.value.length === 0) {
      userList.value = [
        { id: 1, username: 'admin', email: 'admin@example.com', role: 'admin', status: 'active', registerAt: '' },
        { id: 2, username: 'teacher1', email: 'teacher1@example.com', role: 'teacher', status: 'active', registerAt: '' },
        { id: 3, username: 'student1', email: 'student1@example.com', role: 'student', status: 'active', registerAt: '' }
      ]
    }
  }
}

onMounted(loadUsers)

const openEdit = (row) => {
  if (row) {
    form.value = {
      id: row.id,
      username: row.username,
      role: row.role,
      statusSwitch: row.status === 'active',
      password: ''
    }
  } else {
    form.value = {
      id: null,
      username: '',
      role: 'student',
      statusSwitch: true,
      password: ''
    }
  }
  dialogVisible.value = true
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    const payload = {
      username: form.value.username,
      realName: form.value.username,
      role: form.value.role,
      status: form.value.statusSwitch ? 1 : 0
    }
    try {
      const { default: api } = await import('@/api/index')
      if (form.value.id) {
        // 更新用户（不修改密码）
        await api.put(`/auth/admin/users/${form.value.id}`, payload)
        ElMessage.success('用户更新成功')
      } else {
        // 创建用户，需要传入初始密码
        const createPayload = { ...payload, password: form.value.password }
        await api.post('/auth/admin/users', createPayload)
        ElMessage.success('用户创建成功')
      }
      dialogVisible.value = false
      await loadUsers()
    } catch (e) {
      ElMessage.error(e.response?.data?.message || '保存用户失败')
    }
  })
}

const toggle = async (row) => {
  try {
    const { default: api } = await import('@/api/index')
    const newStatus = row.status === 'active' ? 0 : 1
    await api.put(`/auth/admin/users/${row.id}`, { status: newStatus })
    row.status = newStatus === 1 ? 'active' : 'disabled'
    ElMessage.info(row.status === 'active' ? '已启用' : '已禁用')
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '修改状态失败')
  }
}

const reset = async (row) => {
  try {
    const { default: api } = await import('@/api/index')
    await api.post(`/auth/admin/users/${row.id}/reset-password`)
    ElMessage.success(`已为 ${row.username} 重置密码为 123456`)
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '重置密码失败')
  }
}
</script>

<style scoped>
.admin-user-manage {
  max-width: 1200px;
  margin: 0 auto;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.stats-card {
  margin-bottom: 0;
}
</style>

