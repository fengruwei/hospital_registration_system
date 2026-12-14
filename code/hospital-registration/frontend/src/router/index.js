import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../store/user'

function defaultHome(roles) {
  if (roles.includes('DOCTOR')) return '/reception'
  return '/dashboard'
}

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { title: '登录', public: true, guestOnly: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/Register.vue'),
    meta: { title: '注册', public: true, guestOnly: true }
  },
  {
    path: '/forgot-password',
    name: 'ForgotPassword',
    component: () => import('../views/ForgotPassword.vue'),
    meta: { title: '找回密码', public: true, guestOnly: true }
  },
  {
    path: '/',
    component: () => import('../layout/Layout.vue'),
    redirect: () => defaultHome(useUserStore().roles),
    children: [
      // 患者端
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('../views/patient/SourceQuery.vue'),
        meta: { title: '挂号大厅', roles: ['PATIENT', 'ADMIN'] }
      },
      {
        path: 'my-registration',
        name: 'MyRegistration',
        component: () => import('../views/patient/MyRegistration.vue'),
        meta: { title: '我的挂号', roles: ['PATIENT'] }
      },
      {
        path: 'my-visit',
        name: 'MyVisit',
        component: () => import('../views/patient/MyVisit.vue'),
        meta: { title: '就诊记录', roles: ['PATIENT'] }
      },
      {
        path: 'message',
        name: 'Message',
        component: () => import('../views/patient/Message.vue'),
        meta: { title: '消息通知', roles: ['PATIENT', 'DOCTOR', 'ADMIN'] }
      },
      {
        path: 'message-manage',
        name: 'MessageManage',
        component: () => import('../views/admin/MessageManage.vue'),
        meta: { title: '公告管理', roles: ['ADMIN'] }
      },
      // 医生端
      {
        path: 'doctor-schedule',
        name: 'DoctorSchedule',
        component: () => import('../views/doctor/DoctorSchedule.vue'),
        meta: { title: '我的排班', roles: ['DOCTOR'] }
      },
      {
        path: 'reception',
        name: 'Reception',
        component: () => import('../views/doctor/Reception.vue'),
        meta: { title: '接诊', roles: ['DOCTOR'] }
      },
      {
        path: 'visit-history',
        name: 'VisitHistory',
        component: () => import('../views/doctor/VisitHistory.vue'),
        meta: { title: '就诊历史', roles: ['DOCTOR'] }
      },
      // 管理员端
      {
        path: 'doctor-manage',
        name: 'DoctorManage',
        component: () => import('../views/admin/DoctorManage.vue'),
        meta: { title: '医生管理', roles: ['ADMIN'] }
      },
      {
        path: 'dept-manage',
        name: 'DeptManage',
        component: () => import('../views/admin/DeptManage.vue'),
        meta: { title: '科室管理', roles: ['ADMIN'] }
      },
      {
        path: 'schedule-manage',
        name: 'ScheduleManage',
        component: () => import('../views/admin/ScheduleManage.vue'),
        meta: { title: '排班管理', roles: ['ADMIN'] }
      },
      {
        path: 'statistics',
        name: 'Statistics',
        component: () => import('../views/admin/Statistics.vue'),
        meta: { title: '统计看板', roles: ['ADMIN'] }
      },
      {
        path: 'system-config',
        name: 'SystemConfig',
        component: () => import('../views/admin/SystemConfig.vue'),
        meta: { title: '系统参数', roles: ['ADMIN'] }
      },
      {
        path: 'operation-log',
        name: 'OperationLog',
        component: () => import('../views/admin/OperationLog.vue'),
        meta: { title: '操作日志', roles: ['ADMIN'] }
      },
      {
        path: 'rbac-manage',
        name: 'RbacManage',
        component: () => import('../views/admin/RbacManage.vue'),
        meta: { title: '角色与权限', roles: ['ADMIN'] }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：登录校验 + 角色校验
router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  document.title = (to.meta.title ? to.meta.title + ' - ' : '') + '医院挂号管理系统'

  // 未登录访问受保护页面
  if (!to.meta.public && !userStore.isLogin) {
    next('/login')
    return
  }
  // 已登录访问登录/注册/找回密码页，跳首页
  if (to.meta.guestOnly && userStore.isLogin) {
    next('/')
    return
  }
  // 角色校验
  if (to.meta.roles && !to.meta.roles.some((r) => userStore.roles.includes(r))) {
    const home = defaultHome(userStore.roles)
    if (to.path === home) {
      userStore.logout()
      next('/login')
      return
    }
    next(home)
    return
  }
  next()
})

export default router
