import { defineStore } from 'pinia'

// 用户状态管理（token + 用户信息 + 角色）
export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    userInfo: JSON.parse(localStorage.getItem('userInfo') || 'null'),
    roles: JSON.parse(localStorage.getItem('roles') || '[]')
  }),
  getters: {
    isLogin: (state) => !!state.token,
    isAdmin: (state) => state.roles.includes('ADMIN'),
    isDoctor: (state) => state.roles.includes('DOCTOR'),
    isPatient: (state) => state.roles.includes('PATIENT'),
    roleName: (state) => {
      if (state.roles.includes('ADMIN')) return '管理员'
      if (state.roles.includes('DOCTOR')) return '医生'
      if (state.roles.includes('PATIENT')) return '患者'
      return '用户'
    }
  },
  actions: {
    setLogin(token, userInfo, roles) {
      this.token = token
      this.userInfo = userInfo
      this.roles = roles
      localStorage.setItem('token', token)
      localStorage.setItem('userInfo', JSON.stringify(userInfo))
      localStorage.setItem('roles', JSON.stringify(roles))
    },
    setUserInfo(userInfo) {
      this.userInfo = userInfo
      localStorage.setItem('userInfo', JSON.stringify(userInfo))
    },
    logout() {
      this.token = ''
      this.userInfo = null
      this.roles = []
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      localStorage.removeItem('roles')
    }
  }
})
