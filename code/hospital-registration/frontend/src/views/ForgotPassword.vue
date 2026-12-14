<template>
  <div class="reset-page">
    <div class="reset-card">
      <div class="reset-header">
        <span class="logo">🏥</span>
        <h2>找回密码</h2>
      </div>

      <el-steps :active="step" align-center finish-status="success" class="steps">
        <el-step title="验证账号" />
        <el-step title="重置密码" />
      </el-steps>

      <el-form
        v-if="step === 0"
        ref="requestFormRef"
        :model="requestForm"
        :rules="requestRules"
        label-position="top"
      >
        <el-form-item label="账号" prop="username">
          <el-input
            v-model="requestForm.username"
            placeholder="请输入登录账号"
            size="large"
            @keyup.enter="handleRequest"
          />
        </el-form-item>
        <el-button
          type="primary"
          size="large"
          class="submit-button"
          :loading="submitting"
          @click="handleRequest"
        >
          下一步
        </el-button>
      </el-form>

      <el-form
        v-else
        ref="confirmFormRef"
        :model="confirmForm"
        :rules="confirmRules"
        label-position="top"
      >
        <el-form-item label="账号">
          <el-input v-model="confirmForm.username" disabled size="large" />
        </el-form-item>
        <el-form-item label="短信验证码" prop="code">
          <el-input
            v-model="confirmForm.code"
            maxlength="6"
            placeholder="请输入 6 位验证码"
            size="large"
          />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="confirmForm.newPassword"
            type="password"
            show-password
            placeholder="6-50 位新密码"
            size="large"
          />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input
            v-model="confirmForm.confirmPassword"
            type="password"
            show-password
            placeholder="请再次输入新密码"
            size="large"
          />
        </el-form-item>
        <div class="button-row">
          <el-button size="large" @click="backToRequest">上一步</el-button>
          <el-button
            type="primary"
            size="large"
            :loading="submitting"
            @click="handleConfirm"
          >
            重置密码
          </el-button>
        </div>
      </el-form>

      <div class="reset-footer">
        <el-link type="primary" @click="$router.push('/login')">返回登录</el-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { confirmPasswordReset, requestPasswordReset } from '../api/auth'

const router = useRouter()
const step = ref(0)
const submitting = ref(false)
const requestFormRef = ref()
const confirmFormRef = ref()

const requestForm = reactive({
  username: ''
})

const confirmForm = reactive({
  username: '',
  code: '',
  newPassword: '',
  confirmPassword: ''
})

const requestRules = {
  username: [{ required: true, message: '请输入登录账号', trigger: 'blur' }]
}

const confirmRules = {
  code: [
    { required: true, message: '请输入短信验证码', trigger: 'blur' },
    { pattern: /^\d{6}$/, message: '验证码为 6 位数字', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 50, message: '密码长度为 6-50 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== confirmForm.newPassword) callback(new Error('两次密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function handleRequest() {
  await requestFormRef.value.validate()
  submitting.value = true
  try {
    const username = requestForm.username.trim()
    await requestPasswordReset({ username })
    confirmForm.username = username
    step.value = 1
    ElMessage.success('如果账号存在，验证码已发送，有效期 5 分钟')
  } finally {
    submitting.value = false
  }
}

async function handleConfirm() {
  await confirmFormRef.value.validate()
  submitting.value = true
  try {
    await confirmPasswordReset({
      username: confirmForm.username,
      code: confirmForm.code.trim(),
      newPassword: confirmForm.newPassword,
      confirmPassword: confirmForm.confirmPassword
    })
    ElMessage.success('密码重置成功，请重新登录')
    router.push('/login')
  } finally {
    submitting.value = false
  }
}

function backToRequest() {
  confirmForm.code = ''
  confirmForm.newPassword = ''
  confirmForm.confirmPassword = ''
  step.value = 0
}
</script>

<style scoped>
.reset-page {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.reset-card {
  width: 440px;
  padding: 36px 40px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.2);
}
.reset-header {
  text-align: center;
  margin-bottom: 22px;
}
.reset-header .logo {
  font-size: 40px;
}
.reset-header h2 {
  margin-top: 8px;
  color: #333;
}
.steps {
  margin-bottom: 24px;
}
.submit-button {
  width: 100%;
}
.button-row {
  display: flex;
  gap: 12px;
}
.button-row .el-button {
  flex: 1;
}
.reset-footer {
  margin-top: 18px;
  text-align: center;
}
</style>
