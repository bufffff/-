<template>
  <div class="teacher-course-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>课程与资源管理</span>
          <el-button type="primary" @click="openEdit()">新建课程</el-button>
        </div>
      </template>

        <el-table :data="courseList" border style="width: 100%" row-key="id">
          <el-table-column prop="name" label="课程名称" />
          <el-table-column prop="students" label="选课人数" width="100" />
          <el-table-column prop="status" label="状态" width="120">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.status)" size="small">
                {{ statusLabel(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="updatedAt" label="更新时间" width="160" />
          <el-table-column label="操作" width="360">
            <template #default="{ row }">
              <el-button type="primary" text @click="openEdit(row)" :disabled="row.status === 'pending'">编辑</el-button>
              <el-button
                type="success"
                text
                @click="submitForReview(row)"
                :disabled="row.status === 'published' || row.status === 'pending'"
              >
                提交审核
              </el-button>
              <el-button type="warning" text @click="manageChapters(row)" :disabled="row.status === 'pending'">目录管理</el-button>
            </template>
          </el-table-column>
        </el-table>
    </el-card>

    <!-- 课程编辑抽屉 -->
    <el-drawer v-model="drawerVisible" :title="form.id ? '编辑课程' : '新建课程'" size="50%">
      <el-form :model="form" label-width="100px" :rules="rules" ref="formRef">
        <el-form-item label="课程名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入课程名称" />
        </el-form-item>
        <el-form-item label="课程封面" prop="cover">
          <div class="cover-upload">
            <el-input v-model="form.cover" placeholder="封面图片 URL 或上传图片" style="margin-bottom: 10px" />
            <el-upload
              class="cover-uploader"
              action="#"
              :show-file-list="false"
              :before-upload="beforeUpload"
              :auto-upload="false"
              accept="image/*"
            >
              <img v-if="form.cover" :src="form.cover" class="cover-preview" />
              <el-icon v-else class="cover-uploader-icon"><Plus /></el-icon>
            </el-upload>
            <div class="upload-tip">支持 JPG、PNG 格式，建议尺寸 300x200</div>
          </div>
        </el-form-item>
        <el-form-item label="课程简介" prop="description">
          <el-input 
            type="textarea" 
            :rows="5" 
            v-model="form.description" 
            placeholder="请输入课程简介，介绍课程的主要内容、学习目标等"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="课程分类" prop="category">
          <el-select v-model="form.category" placeholder="请选择分类" style="width: 100%">
            <el-option label="编程" value="编程" />
            <el-option label="通识" value="通识" />
            <el-option label="数学" value="数学" />
            <el-option label="外语" value="外语" />
            <el-option label="计算机" value="计算机" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="课程价格">
          <el-input-number v-model="form.price" :min="0" :precision="2" :step="10" />
          <span style="margin-left: 10px; color: #999;">元（0表示免费）</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="drawerVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-drawer>

    <!-- 目录管理抽屉 -->
    <el-drawer v-model="chapterDrawerVisible" title="课程目录管理" size="60%">
      <div v-if="currentCourse">
        <div style="margin-bottom: 20px;">
          <el-alert :title="`正在管理课程：${currentCourse.name}`" type="info" :closable="false" />
        </div>
        <el-button type="primary" @click="addChapter" style="margin-bottom: 15px;">
          <el-icon><Plus /></el-icon> 添加章节
        </el-button>
        <el-table :data="chapters" border>
          <el-table-column type="index" label="序号" width="60" />
          <el-table-column prop="title" label="章节标题">
            <template #default="{ row }">
              <el-input v-if="row.editing" v-model="row.title" />
              <span v-else>{{ row.title }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="description" label="章节描述">
            <template #default="{ row }">
              <el-input v-if="row.editing" v-model="row.description" type="textarea" :rows="2" />
              <span v-else>{{ row.description || '暂无描述' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="videoUrl" label="视频地址" min-width="320">
            <template #default="{ row }">
              <div v-if="row.editing" class="chapter-video-editor">
                <el-input
                  v-model="row.videoUrl"
                  placeholder="可填写视频 URL（mp4 直链或 B 站链接），或上传本地视频"
                  clearable
                />
                <div class="chapter-video-actions">
                  <el-upload
                    :show-file-list="false"
                    :http-request="(opts) => uploadChapterVideo(opts, row)"
                    :before-upload="beforeVideoUpload"
                    accept="video/*"
                  >
                    <el-button type="primary" size="small">上传本地视频</el-button>
                  </el-upload>
                  <el-progress
                    v-if="row.uploading"
                    :percentage="row.uploadPercent || 0"
                    :stroke-width="8"
                    style="width: 180px"
                  />
                  <span v-else class="video-tip">支持：URL 或本地 mp4（上传后自动填入地址）</span>
                </div>
              </div>
              <span v-else>{{ row.videoUrl ? '已配置' : '未配置' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200">
            <template #default="{ row, $index }">
              <el-button v-if="row.editing" type="success" text @click="saveChapter(row, $index)">保存</el-button>
              <el-button v-else type="primary" text @click="editChapter(row)">编辑</el-button>
              <el-button type="danger" text @click="deleteChapter($index)">删除</el-button>
              <el-button type="info" text @click="moveChapter($index, 'up')" :disabled="$index === 0">上移</el-button>
              <el-button type="info" text @click="moveChapter($index, 'down')" :disabled="$index === chapters.length - 1">下移</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import api from '@/api'

const formRef = ref()
const drawerVisible = ref(false)
const chapterDrawerVisible = ref(false)
const currentCourse = ref(null)

const courseList = ref([])

const form = ref({
  id: null,
  name: '',
  cover: '',
  description: '',
  category: '',
  price: 0
})

const chapters = ref([])

const rules = {
  name: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  description: [{ required: true, message: '请输入课程简介', trigger: 'blur' }]
}

const statusLabel = (status) => {
  const s = (status || 'draft').toLowerCase()
  if (s === 'published') return '已发布'
  if (s === 'pending') return '待审核'
  if (s === 'rejected') return '已驳回'
  if (s === 'archived') return '已归档'
  return '草稿'
}

const statusTagType = (status) => {
  const s = (status || 'draft').toLowerCase()
  if (s === 'published') return 'success'
  if (s === 'pending') return 'warning'
  if (s === 'rejected') return 'danger'
  if (s === 'archived') return 'info'
  return ''
}

const loadMyCourses = async () => {
  try {
    const res = await api.get('/teacher/courses')
    const list = res.data || []
    courseList.value = list.map(c => ({
      id: c.id,
      name: c.title || c.name || '',
      students: c.studentCount || 0,
      status: (c.status || 'draft').toLowerCase(),
      updatedAt: c.updatedAt || '',
      category: c.category || '',
      cover: c.cover || '',
      description: c.description || '',
      price: c.price || 0
    }))
  } catch (e) {
    console.error('加载教师课程失败', e)
    ElMessage.error(e?.response?.data?.message || '加载课程失败，请确认已登录教师账号')
  }
}

const openEdit = (row) => {
  if (row) {
    form.value = { 
      id: row.id,
      name: row.name || '',
      cover: row.cover || '',
      description: row.description || '',
      category: row.category || '',
      price: row.price || 0
    }
  } else {
    form.value = {
      id: null,
      name: '',
      cover: '',
      description: '',
      category: '',
      price: 0
    }
  }
  drawerVisible.value = true
}

const save = () => {
  formRef.value.validate((valid) => {
    if (!valid) return
    ;(async () => {
      try {
        const payload = {
          title: form.value.name,
          description: form.value.description,
          cover: form.value.cover,
          category: form.value.category,
          price: form.value.price
        }
        if (form.value.id) {
          await api.put(`/teacher/courses/${form.value.id}`, payload)
          ElMessage.success('课程更新成功（如课程已发布，将进入待审核）')
        } else {
          await api.post('/teacher/courses', payload)
          ElMessage.success('课程创建成功（草稿）')
        }
        drawerVisible.value = false
        await loadMyCourses()
      } catch (e) {
        console.error('保存课程失败', e)
        ElMessage.error(e?.response?.data?.message || '保存失败')
      }
    })()
  })
}

const submitForReview = async (row) => {
  try {
    await api.post(`/teacher/courses/${row.id}/submit`)
    ElMessage.success('已提交审核，请等待管理员通过')
    await loadMyCourses()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '提交失败')
  }
}

const beforeUpload = (file) => {
  const isImage = file.type.startsWith('image/')
  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  // 这里可以添加实际上传逻辑
  const reader = new FileReader()
  reader.onload = (e) => {
    form.value.cover = e.target.result
  }
  reader.readAsDataURL(file)
  return false // 阻止自动上传
}

const beforeVideoUpload = (file) => {
  const ok = file.type?.startsWith('video/') || file.name?.toLowerCase().endsWith('.mp4')
  if (!ok) {
    ElMessage.error('只能上传视频文件（建议 mp4）')
    return false
  }
  return true
}

const uploadChapterVideo = async (options, row) => {
  const { file, onProgress, onSuccess, onError } = options
  try {
    row.uploading = true
    row.uploadPercent = 0

    const form = new FormData()
    form.append('file', file)

    const res = await api.post('/files/upload/video', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: (evt) => {
        const total = evt.total || file.size || 0
        const percent = total > 0 ? Math.round((evt.loaded * 100) / total) : 0
        row.uploadPercent = Math.min(99, Math.max(0, percent))
        onProgress?.({ percent: row.uploadPercent })
      }
    })

    const url = res?.data?.url
    if (!url) throw new Error('上传成功但未返回 url')
    row.videoUrl = url
    row.uploadPercent = 100
    ElMessage.success('视频上传成功，已自动填入章节视频地址')
    onSuccess?.(res.data)
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '上传失败')
    onError?.(e)
  } finally {
    row.uploading = false
  }
}

const manageChapters = (row) => {
  currentCourse.value = row
  ;(async () => {
    try {
      const res = await api.get(`/teacher/courses/${row.id}/chapters`)
      const list = res.data || []
      chapters.value = list.map(ch => ({
        id: ch.id,
        title: ch.title || '',
        description: ch.description || '',
        videoUrl: ch.videoUrl ?? ch.video_url ?? '',
        orderNum: ch.orderNum ?? 0,
        videoDuration: ch.videoDuration ?? ch.video_duration ?? 0,
        editing: false,
        uploading: false,
        uploadPercent: 0
      }))
      chapterDrawerVisible.value = true
    } catch (e) {
      console.error('加载章节失败', e)
      ElMessage.error(e?.response?.data?.message || '加载章节失败')
    }
  })()
}

const addChapter = () => {
  chapters.value.push({
    id: null,
    title: '新章节',
    description: '',
    videoUrl: '',
    orderNum: chapters.value.length + 1,
    videoDuration: 0,
    editing: true,
    uploading: false,
    uploadPercent: 0
  })
}

const editChapter = (row) => {
  row.editing = true
}

const saveChapter = async (row, index) => {
  if (!row.title) {
    ElMessage.warning('请输入章节标题')
    return
  }
  try {
    const payload = {
      id: row.id || null,
      courseId: currentCourse.value.id,
      parentId: 0,
      title: row.title,
      description: row.description || '',
      orderNum: index + 1,
      videoUrl: row.videoUrl || '',
      videoDuration: row.videoDuration || 0,
      isFree: 0
    }
    const res = await api.post('/teacher/chapters', payload)
    const saved = res.data || {}
    row.id = saved.id || row.id
    row.orderNum = saved.orderNum ?? row.orderNum
    row.editing = false
    ElMessage.success('章节已保存（如课程已发布，将进入待审核）')
    await loadMyCourses()
  } catch (e) {
    console.error('保存章节失败', e)
    ElMessage.error(e?.response?.data?.message || '保存章节失败')
  }
}

const deleteChapter = async (index) => {
  const row = chapters.value[index]
  if (!row) return
  try {
    if (row.id) {
      await api.delete(`/teacher/chapters/${row.id}`)
    }
    chapters.value.splice(index, 1)
    ElMessage.success('章节已删除')
    await loadMyCourses()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

const moveChapter = async (index, direction) => {
  const targetIndex = direction === 'up' ? index - 1 : index + 1
  if (targetIndex >= 0 && targetIndex < chapters.value.length) {
    const temp = chapters.value[index]
    chapters.value[index] = chapters.value[targetIndex]
    chapters.value[targetIndex] = temp
    // 重新写入 orderNum（已落库的章节才同步）
    for (let i = 0; i < chapters.value.length; i++) {
      const ch = chapters.value[i]
      ch.orderNum = i + 1
      if (ch.id) {
        try {
          await api.post('/teacher/chapters', {
            id: ch.id,
            courseId: currentCourse.value.id,
            parentId: 0,
            title: ch.title,
            description: ch.description || '',
            orderNum: ch.orderNum,
            videoUrl: ch.videoUrl || '',
            videoDuration: ch.videoDuration || 0,
            isFree: 0
          })
        } catch {
          // 单条失败不阻塞整体顺序调整
        }
      }
    }
    ElMessage.success('章节顺序已调整并保存')
  }
}

onMounted(loadMyCourses)
</script>

<style scoped>
.teacher-course-manage {
  max-width: 1200px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.cover-upload {
  width: 100%;
}

.cover-uploader {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  width: 300px;
  height: 200px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-uploader:hover {
  border-color: #409eff;
}

.cover-uploader-icon {
  font-size: 28px;
  color: #8c939d;
}

.cover-preview {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.upload-tip {
  font-size: 12px;
  color: #999;
  margin-top: 5px;
}

.chapter-video-editor {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.chapter-video-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.video-tip {
  color: #999;
  font-size: 12px;
}
</style>

