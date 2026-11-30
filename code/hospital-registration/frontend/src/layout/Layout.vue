<template>
  <el-container class="layout">
    <!-- 侧边栏 -->
    <el-aside width="220px" class="aside">
      <div class="logo">
        <span class="logo-icon">🏥</span>
        <span class="logo-text">医院挂号系统</span>
      </div>
      <el-menu
        :default-active="$route.path"
        router
        background-color="#001529"
        text-color="rgba(255,255,255,0.78)"
        active-text-color="#ffffff"
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <span>{{ item.icon }}</span>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <!-- 顶栏 -->
      <el-header class="header">
        <div class="header-title">{{ $route.meta.title }}</div>
        <div class="header-right">
          <el-tag size="small" type="success">{{ userStore.roleName }}</el-tag>
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              {{ userStore.userInfo?.realName || userStore.userInfo?.username }}
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon>
                  个人信息
                </el-dropdown-item>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 主内容 -->
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
    <ProfileDialog v-model="profileVisible" />
  </el-container>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { ArrowDown, User } from '@element-plus/icons-vue'
import ProfileDialog from '../components/ProfileDialog.vue'

const userStore = useUserStore()
const router = useRouter()
const profileVisible = ref(false)

// 按角色动态生成菜单
const menus = computed(() => {
  const all = [
    { path: '/dashboard', title: '挂号大厅', icon: '📋', roles: ['PATIENT', 'ADMIN'] },
    { path: '/my-registration', title: '我的挂号', icon: '🎫', roles: ['PATIENT'] },
    { path: '/my-visit', title: '就诊记录', icon: '📄', roles: ['PATIENT'] },
    { path: '/message', title: '消息通知', icon: '🔔', roles: ['PATIENT', 'DOCTOR', 'ADMIN'] },
    { path: '/message-manage', title: '公告管理', icon: '📢', roles: ['ADMIN'] },
    { path: '/doctor-schedule', title: '我的排班', icon: '📅', roles: ['DOCTOR'] },
    { path: '/reception', title: '接诊', icon: '🩺', roles: ['DOCTOR'] },
    { path: '/visit-history', title: '就诊历史', icon: '📚', roles: ['DOCTOR'] },
    { path: '/doctor-manage', title: '医生管理', icon: '👨‍⚕️', roles: ['ADMIN'] },
    { path: '/dept-manage', title: '科室管理', icon: '🏢', roles: ['ADMIN'] },
    { path: '/schedule-manage', title: '排班管理', icon: '🗓️', roles: ['ADMIN'] },
    { path: '/statistics', title: '统计看板', icon: '📊', roles: ['ADMIN'] },
    { path: '/system-config', title: '系统参数', icon: '⚙️', roles: ['ADMIN'] },
    { path: '/operation-log', title: '操作日志', icon: '📝', roles: ['ADMIN'] },
    { path: '/rbac-manage', title: '角色与权限', icon: '🔐', roles: ['ADMIN'] }
  ]
  return all.filter((m) => m.roles.some((r) => userStore.roles.includes(r)))
})

function handleCommand(command) {
  if (command === 'profile') {
    profileVisible.value = true
  } else if (command === 'logout') {
    userStore.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
.layout {
  height: 100%;
}
.aside {
  background-color: #001529;
}
.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #fff;
  font-size: 18px;
  font-weight: bold;
}
.logo-icon {
  font-size: 24px;
}
:deep(.el-menu) {
  border-right: none;
  background-color: #001529;
}
:deep(.el-menu-item) {
  color: rgba(255, 255, 255, 0.78);
}
:deep(.el-menu-item:hover) {
  background-color: #0b2a45;
  color: #ffffff;
}
:deep(.el-menu-item.is-active) {
  background-color: #1677ff;
  color: #ffffff;
}
.header {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #eee;
}
.header-title {
  font-size: 18px;
  font-weight: 600;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}
.user-info {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 14px;
}
.main {
  background-color: #f0f2f5;
  padding: 0;
}
</style>
