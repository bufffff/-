import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { createNote, getNotes, deleteNote as apiDeleteNote } from '@/api/note'

const STORAGE_KEY = 'learning_notes'
const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'

function toNoteItem(n) {
  return {
    id: n.id,
    courseId: n.courseId,
    courseName: n.courseName || '',
    chapterId: n.chapterId,
    chapterTitle: n.chapterTitle || '',
    content: n.content || '',
    timePoint: n.position ?? n.timePoint ?? 0,
    time: n.time || ''
  }
}

export const useNotesStore = defineStore('notes', () => {
  const notes = ref([])

  function loadFromStorage() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY)
      notes.value = raw ? JSON.parse(raw) : []
    } catch (e) {
      notes.value = []
    }
  }

  function saveToStorage() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(notes.value))
    } catch (e) {
      console.error('保存笔记失败', e)
    }
  }

  async function loadFromApi(params = {}) {
    try {
      const res = await getNotes(params)
      notes.value = (res.data || []).map(toNoteItem)
    } catch (e) {
      notes.value = []
    }
  }

  function getNotesByChapter(courseId, chapterId) {
    return notes.value.filter(
      n => String(n.courseId) === String(courseId) && String(n.chapterId) === String(chapterId)
    )
  }

  function getAllNotes() {
    if (USE_MOCK) {
      loadFromStorage()
      return notes.value
    }
    return notes.value
  }

  async function addNote(note) {
    const item = {
      id: note.id || Date.now() + Math.random(),
      courseId: note.courseId,
      courseName: note.courseName || '',
      chapterId: note.chapterId,
      chapterTitle: note.chapterTitle || '',
      content: note.content || '',
      timePoint: note.timePoint ?? 0,
      time: note.time || new Date().toLocaleString()
    }
    if (USE_MOCK) {
      notes.value.unshift(item)
      saveToStorage()
      return item
    }
    try {
      const res = await createNote({
        content: note.content,
        chapterId: note.chapterId,
        position: note.timePoint ?? 0
      })
      const created = toNoteItem(res.data)
      notes.value.unshift(created)
      return created
    } catch (e) {
      console.error('创建笔记失败', e)
      notes.value.unshift(item)
      return item
    }
  }

  async function deleteNote(id) {
    if (!USE_MOCK) {
      try {
        await apiDeleteNote(id)
      } catch (e) {
        console.error('删除笔记失败', e)
      }
    }
    notes.value = notes.value.filter(n => n.id !== id)
    saveToStorage()
  }

  return {
    notes,
    loadFromStorage,
    loadFromApi,
    getNotesByChapter,
    getAllNotes,
    addNote,
    deleteNote,
    saveToStorage
  }
})
