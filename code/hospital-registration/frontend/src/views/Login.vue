<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-header">
        <span class="logo">🏥</span>
        <h2>医院挂号管理系统</h2>
        <p>全流程线上挂号 · 让就医更便捷</p>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="0">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" size="large">
            <template #prefix><el-icon><User /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码"
            size="large"
            show-password
            @keyup.enter="handleLogin"
          >
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>
        </el-form-item>
        <div class="forgot-link">
          <el-link type="primary" @click="$router.push('/forgot-password')">忘记密码？</el-link>
        </div>
        <el-form-item>
          <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="handleLogin">
            登 录
          </el-button>
        </el-form-item>
      </el-form>
      <div class="login-footer">
        <span>还没有账号？</span>
        <el-link type="primary" @click="$router.push('/register')">立即注册</el-link>
      </div>
      <el-divider><span class="tip">测试账号</span></el-divider>
      <div class="test-accounts">
        <el-tag size="small">管理员 admin</el-tag>
        <el-tag size="small" type="success">医生 doctor_li</el-tag>
        <el-tag size="small" type="warning">患者 patient_zhang</el-tag>
        <span class="pwd">密码均为 123456</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { login } from '../api/auth'
import { useUserStore } from '../store/user'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  await formRef.value.validate()
  loading.value = true
  try {
    const data = await login(form)
    userStore.setLogin(data.token, { userId: data.userId, username: data.username, realName: data.realName }, data.roles)
    ElMessage.success('登录成功')
    router.push('/')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.login-card {
  width: 400px;
  padding: 40px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.2);
}
.login-header {
  text-align: center;
  margin-bottom: 28px;
}
.login-header .logo {
  font-size: 48px;
}
.login-header h2 {
  margin: 8px 0 4px;
  color: #333;
}
.login-header p {
  color: #999;
  font-size: 13px;
}
.login-footer {
  text-align: center;
  font-size: 14px;
  color: #666;
}
.forgot-link {
  margin: -8px 0 16px;
  text-align: right;
}
.tip {
  color: #999;
  font-size: 12px;
}
.test-accounts {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
}
.pwd {
  font-size: 12px;
  color: #999;
  width: 100%;
  text-align: center;
}
</style>
