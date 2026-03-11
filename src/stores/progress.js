import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '@/api'
import { saveProgress as apiSaveProgress, getProgress as apiGetProgress } from '@/api/course'

const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'

export const useProgressStore = defineStore('progress', () => {
  const progressData = ref({}) // { courseId: { chapterId: { time, percentage } } }
  
  // 保存学习进度
  const saveProgress = async (courseId, chapterId, time, duration) => {
    const percentage = duration > 0 ? Math.round((time / duration) * 100) : 0
    const value = {
      time,
      percentage,
      duration,
      updatedAt: Date.now()
    }
    const key = `progress_${courseId}_${chapterId}`
    localStorage.setItem(key, JSON.stringify(value))
    if (!progressData.value[courseId]) progressData.value[courseId] = {}
    progressData.value[courseId][chapterId] = value

    if (!USE_MOCK) {
      try {
        await apiSaveProgress({ courseId, chapterId, time, duration })
      } catch (error) {
        console.error('保存进度失败:', error)
      }
    }
  }
  
  // 获取章节进度（优先从内存/本地取，非 Mock 时也可从接口拉取后得到）
  const getChapterProgress = (courseId, chapterId) => {
    if (progressData.value[courseId]?.[chapterId]) return progressData.value[courseId][chapterId]
    const key = `progress_${courseId}_${chapterId}`
    const stored = localStorage.getItem(key)
    if (stored) return JSON.parse(stored)
    return null
  }
  
  // 获取课程总进度
  // - 兼容两种用法：
  //   1) 传 totalChapters 数字（旧逻辑：chapterId=1..N）
  //   2) 传 chapterIds 数组（推荐：真实章节 id 列表）
  const getCourseProgress = (courseId, totalChaptersOrChapterIds) => {
    const chapterIds = Array.isArray(totalChaptersOrChapterIds)
      ? totalChaptersOrChapterIds
      : Array.from({ length: Number(totalChaptersOrChapterIds || 0) }, (_, i) => i + 1)

    let totalProgress = 0
    let completedCount = 0
    for (const chapterId of chapterIds) {
      const progress = getChapterProgress(courseId, chapterId)
      if (progress) {
        totalProgress += progress.percentage
        if (progress.percentage >= 100) completedCount++
      }
    }

    const totalChapters = chapterIds.length
    return {
      percentage: totalChapters > 0 ? Math.round(totalProgress / totalChapters) : 0,
      completedCount,
      totalChapters
    }
  }
  
  // 获取所有课程进度（非 Mock 时从接口拉取并同步到 progressData / 本地）
  const getAllProgress = async () => {
    if (USE_MOCK) {
      const allProgress = {}
      Object.keys(localStorage).forEach(key => {
        if (!key.startsWith('progress_')) return
        const parts = key.split('_')
        const cid = parts[1]
        const chid = parts[2]
        if (!allProgress[cid]) allProgress[cid] = {}
        const stored = localStorage.getItem(key)
        if (stored) allProgress[cid][chid] = JSON.parse(stored)
      })
      progressData.value = allProgress
      return allProgress
    }
    try {
      const res = await api.get('/progress')
      const data = res.data || {}
      progressData.value = data
      Object.keys(data).forEach(cid => {
        Object.keys(data[cid] || {}).forEach(chid => {
          const v = data[cid][chid]
          localStorage.setItem(`progress_${cid}_${chid}`, JSON.stringify({
            time: v.time,
            percentage: v.percentage,
            duration: v.duration,
            updatedAt: v.updatedAt
          }))
        })
      })
      return data
    } catch (e) {
      const fallback = {}
      Object.keys(localStorage).forEach(key => {
        if (!key.startsWith('progress_')) return
        const [, cid, chid] = key.split('_')
        if (!fallback[cid]) fallback[cid] = {}
        const stored = localStorage.getItem(key)
        if (stored) fallback[cid][chid] = JSON.parse(stored)
      })
      return fallback
    }
  }

  // 按课程拉取进度并更新本地（非 Mock 时用于学习页同步）
  const fetchCourseProgress = async (courseId) => {
    if (USE_MOCK) return
    try {
      const res = await apiGetProgress(courseId)
      const data = res.data || {}
      const chapters = data.chapters || {}
      if (!progressData.value[courseId]) progressData.value[courseId] = {}
      Object.keys(chapters).forEach(chid => {
        const v = chapters[chid]
        const value = {
          time: v.time,
          percentage: v.percentage,
          duration: v.duration,
          updatedAt: v.updatedAt
        }
        progressData.value[courseId][chid] = value
        localStorage.setItem(`progress_${courseId}_${chid}`, JSON.stringify(value))
      })
    } catch (e) {
      console.error('拉取课程进度失败', e)
    }
  }
  
  return {
    progressData,
    saveProgress,
    getChapterProgress,
    getCourseProgress,
    getAllProgress,
    fetchCourseProgress
  }
})

