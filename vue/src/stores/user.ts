import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { userApi, type UserVO, type LoginDTO, type RegisterDTO } from '@/api/user'
import router from '@/router'

/**
 * 用户状态管理
 */
export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref<UserVO | null>(null)

  /** 是否已登录 */
  const isLoggedIn = computed(() => !!token.value)

  /** 登录 */
  async function login(data: LoginDTO) {
    const res = await userApi.login(data)
    token.value = res.data.token
    userInfo.value = res.data.user
    localStorage.setItem('token', res.data.token)
    router.push('/')
  }

  /** 注册 */
  async function register(data: RegisterDTO) {
    await userApi.register(data)
    router.push('/login')
  }

  /** 获取当前用户信息 */
  async function fetchUserInfo() {
    if (!token.value) return
    const res = await userApi.getCurrentUser()
    userInfo.value = res.data
  }

  /** 退出登录 */
  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    router.push('/login')
  }

  return {
    token,
    userInfo,
    isLoggedIn,
    login,
    register,
    fetchUserInfo,
    logout,
  }
})
