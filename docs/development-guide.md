# 项目开发指南

## 开发环境要求

- Node.js >= 16.0.0
- npm >= 7.0.0
- Git

## 快速开始

### 1. 克隆项目

```bash
git clone <repository-url>
cd XiangMu
```

### 2. 安装依赖

```bash
npm install
```

### 3. 启动开发服务器

```bash
npm run dev
```

访问 http://localhost:5173

### 4. 构建生产版本

```bash
npm run build
```

构建产物将在 `dist` 目录生成。

## 项目开发规范

### 代码风格

本项目使用 ESLint 和 Prettier 进行代码规范。

```bash
# 检查代码
npm run lint

# 自动修复
npm run lint:fix
```

### 目录结构说明

```
src/
├── api/              # API 接口定义
│   ├── index.js     # Axios 配置和拦截器
│   ├── course.js    # 课程相关 API
│   ├── exam.js      # 测试相关 API
│   ├── note.js      # 笔记相关 API
│   └── message.js   # 消息相关 API
│
├── components/       # 公共组件
│
├── layouts/         # 布局组件
│   └── MainLayout.vue  # 主布局
│
├── router/          # 路由配置
│   └── index.js     # 路由和权限守卫
│
├── stores/          # Pinia 状态管理
│   └── user.js      # 用户状态
│
├── views/           # 页面组件
│   ├── Login.vue           # 登录页
│   ├── Home.vue            # 首页
│   ├── CourseCenter.vue    # 课程中心
│   ├── LearningPage.vue    # 在线学习
│   ├── ExamPage.vue        # 在线测试
│   ├── PersonalCenter.vue  # 个人中心
│   └── admin/              # 后台管理
│       └── AdminDashboard.vue
│
├── utils/           # 工具函数
├── assets/         # 静态资源
├── App.vue         # 根组件
├── main.js         # 应用入口
└── style.css       # 全局样式
```

### 命名规范

**文件命名：**
- 组件文件：PascalCase (如 `UserProfile.vue`)
- 工具文件：camelCase (如 `formatDate.js`)
- 常量文件：UPPER_SNAKE_CASE (如 `API_CONSTANTS.js`)

**变量命名：**
- 变量、函数：camelCase
- 常量：UPPER_SNAKE_CASE
- 组件：PascalCase

### 组件开发规范

**单文件组件结构：**

```vue
<template>
  <!-- 模板 -->
</template>

<script setup>
// 1. 导入依赖
import { ref, computed } from 'vue'

// 2. Props 定义
const props = defineProps({
  title: String,
  count: Number
})

// 3. Emits 定义
const emit = defineEmits(['update', 'delete'])

// 4. 状态定义
const state = ref(0)

// 5. 计算属性
const computedValue = computed(() => {
  return state.value * 2
})

// 6. 方法定义
const handleClick = () => {
  emit('update')
}
</script>

<style scoped>
/* 样式 */
</style>
```

### API 开发规范

**API 调用示例：**

```javascript
import api from '@/api'

// GET 请求
const getData = async (params) => {
  try {
    const response = await api.get('/endpoint', { params })
    return response.data
  } catch (error) {
    console.error('请求失败:', error)
    throw error
  }
}

// POST 请求
const postData = async (data) => {
  try {
    const response = await api.post('/endpoint', data)
    return response.data
  } catch (error) {
    console.error('提交失败:', error)
    throw error
  }
}
```

### 状态管理规范

**Pinia Store 示例：**

```javascript
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import api from '@/api'

export const useExampleStore = defineStore('example', () => {
  // State
  const items = ref([])
  const loading = ref(false)

  // Getters
  const count = computed(() => items.value.length)

  // Actions
  const fetchItems = async () => {
    loading.value = true
    try {
      const response = await api.get('/items')
      items.value = response.data
    } catch (error) {
      console.error('获取失败:', error)
    } finally {
      loading.value = false
    }
  }

  return {
    items,
    loading,
    count,
    fetchItems
  }
})
```

## 功能开发指南

### 添加新页面

1. 在 `src/views/` 创建新组件
2. 在 `src/router/index.js` 添加路由
3. 在 `src/api/` 添加对应 API（如需要）

示例：

```javascript
// src/router/index.js
{
  path: 'new-page',
  name: 'NewPage',
  component: () => import('@/views/NewPage.vue'),
  meta: { title: '新页面', requiresAuth: true }
}
```

### 添加新组件

1. 在 `src/components/` 创建组件
2. 在需要使用的页面导入并使用

```vue
<script setup>
import NewComponent from '@/components/NewComponent.vue'
</script>
```

### 集成第三方库

**安装依赖：**

```bash
npm install library-name
```

**在代码中使用：**

```javascript
import { someFunction } from 'library-name'
```

## 调试技巧

### Vue Devtools

安装 Vue Devtools 浏览器扩展：
- Chrome: https://chrome.google.com/webstore
- Firefox: https://addons.mozilla.org

### 控制台调试

```javascript
// 使用 console.log 调试
console.log('变量值:', variable)

// 使用 debugger 断点
debugger
```

### 网络请求调试

在浏览器开发者工具的 Network 标签查看：
- 请求 URL
- 请求方法
- 请求参数
- 响应数据
- 响应状态

## 常见问题

### 1. 依赖安装失败

**问题：** npm install 失败

**解决：**
```bash
# 清除缓存
npm cache clean --force

# 删除 node_modules 和 package-lock.json
rm -rf node_modules package-lock.json

# 重新安装
npm install
```

### 2. 端口被占用

**问题：** 5173 端口被占用

**解决：**
```bash
# 修改 vite.config.js 中的端口
server: {
  port: 3000  // 改成其他端口
}
```

### 3. 路由跳转不生效

**解决：**
- 检查路由配置是否正确
- 检查权限守卫是否拦截
- 检查路由 path 是否匹配

### 4. 组件不显示

**解决：**
- 检查组件导入路径
- 检查组件是否注册
- 检查 v-if/v-show 条件

## 性能优化建议

1. **组件懒加载** - 使用动态导入减少首屏加载
2. **图片优化** - 使用 WebP 格式，启用懒加载
3. **代码分割** - 使用 Vite 自动代码分割
4. **防抖节流** - 优化搜索、滚动等高频操作
5. **虚拟滚动** - 处理长列表

## Git 工作流程

```bash
# 创建新分支
git checkout -b feature/new-feature

# 提交代码
git add .
git commit -m "feat: 添加新功能"

# 推送到远程
git push origin feature/new-feature

# 合并到主分支（需要 Pull Request）
```

### Commit 规范

- `feat:` 新功能
- `fix:` 修复 bug
- `docs:` 文档更新
- `style:` 代码格式调整
- `refactor:` 重构代码
- `test:` 测试相关
- `chore:` 构建过程或辅助工具变动

## 参考资源

- [Vue 3 官方文档](https://cn.vuejs.org/)
- [Vite 官方文档](https://cn.vitejs.dev/)
- [Vue Router 文档](https://router.vuejs.org/)
- [Pinia 文档](https://pinia.vuejs.org/)
- [Element Plus 文档](https://element-plus.org/)

## 联系方式

如有问题，请提交 Issue 或联系项目维护者。

