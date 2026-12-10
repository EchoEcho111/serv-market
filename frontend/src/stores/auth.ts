import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { loginApi, type SysUser } from '@/api/servMarket'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(localStorage.getItem('cqpb_token') || '')
  const saved = localStorage.getItem('cqpb_user')
  const user = ref<SysUser | null>(saved ? JSON.parse(saved) : null)

  const isAuthenticated = computed(() => Boolean(token.value))

  async function login(username: string, password: string) {
    const res = await loginApi(username, password)
    token.value = res.token
    user.value = res.user
    localStorage.setItem('cqpb_token', res.token)
    localStorage.setItem('cqpb_user', JSON.stringify(res.user))
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem('cqpb_token')
    localStorage.removeItem('cqpb_user')
  }

  return { token, user, isAuthenticated, login, logout }
})
