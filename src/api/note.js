import api from './index'

// 创建笔记
export const createNote = (data) => api.post('/notes', data)

// 获取笔记列表
export const getNotes = (params) => api.get('/notes', { params })

// 更新笔记
export const updateNote = (noteId, data) => api.put(`/notes/${noteId}`, data)

// 删除笔记
export const deleteNote = (noteId) => api.delete(`/notes/${noteId}`)

