import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getPendingCount } from '../api/feedback'

export const useAdminStore = defineStore('admin', () => {
  const username = ref(localStorage.getItem('admin_username') || '')
  // 是否必须修改初始账号密码（来自后端登录响应；持久化避免刷新后丢失遮罩态）
  const forceChange = ref(localStorage.getItem('admin_force_change') === 'true')

  // 待处理反馈数，用于左侧菜单角标。不持久化：跨会话的数据可能早已过期，
  // 每次进后台都重新拉一次才准。
  const pendingCount = ref(0)

  // ponytail: 失败静默 —— 角标是锦上添花，拉不到就显示 0，不能让 401/网络错误弹 toast 打扰后台操作
  const refreshPendingCount = async () => {
    try {
      const res = await getPendingCount()
      pendingCount.value = Number(res.data) || 0
    } catch {
      pendingCount.value = 0
    }
  }

  const setUsername = (name) => {
    username.value = name
    localStorage.setItem('admin_username', name)
  }

  const setForceChange = (val) => {
    forceChange.value = !!val
    localStorage.setItem('admin_force_change', forceChange.value ? 'true' : 'false')
  }

  const clear = () => {
    username.value = ''
    forceChange.value = false
    pendingCount.value = 0
    localStorage.removeItem('admin_username')
    localStorage.removeItem('admin_force_change')
  }

  return { username, forceChange, pendingCount, refreshPendingCount, setUsername, setForceChange, clear }
})
