<template>
  <el-dialog
    v-model="visible"
    title="个人信息"
    width="min(620px, 92vw)"
    destroy-on-close
    @closed="reset"
  >
    <el-tabs v-model="activeTab">
      <el-tab-pane label="基本信息" name="profile">
        <el-form
          ref="profileFormRef"
          :model="profileForm"
          :rules="profileRules"
          label-width="100px"
          v-loading="loading"
        >
          <el-form-item label="登录账号">
            <el-input :model-value="profile.username" disabled />
          </el-form-item>
          <el-form-item label="姓名" prop="realName">
            <el-input v-model="profileForm.realName" maxlength="50" />
          </el-form-item>

          <el-descriptions :column="1" border class="current-values">
            <el-descriptions-item label="当前手机号">
              {{ profile.maskedPhone || '未设置' }}
            </el-descriptions-item>
            <el-descriptions-item label="当前身份证号">
              {{ profile.maskedIdCard || '未设置' }}
            </el-descriptions-item>
          </el-descriptions>

          <el-form-item label="新手机号" prop="phone">
            <el-input
              v-model="profileForm.phone"
              maxlength="11"
              placeholder="不修改请留空"
            />
          </el-form-item>
          <el-form-item label="新身份证号" prop="idCard">
            <el-input
              v-model="profileForm.idCard"
              maxlength="18"
              placeholder="不修改请留空"
            />
          </el-form-item>

          <template v-if="profile.doctor">
            <el-divider content-position="left">医生档案</el-divider>
            <el-form-item label="所属科室">
              <el-input :model-value="profile.doctor.deptName" disabled />
            </el-form-item>
            <el-form-item label="职称" prop="title">
              <el-input v-model="profileForm.title" maxlength="50" />
            </el-form-item>
            <el-form-item label="擅长领域" prop="specialty">
              <el-input v-model="profileForm.specialty" maxlength="200" />
            </el-form-item>
            <el-form-item label="医生简介" prop="introduction">
              <el-input
                v-model="profileForm.introduction"
                type="textarea"
                :rows="3"
                maxlength="500"
                show-word-limit
              />
            </el-form-item>
          </template>
        </el-form>
      </el-tab-pane>

      <el-tab-pane label="修改密码" name="password">
        <el-form
          ref="passwordFormRef"
          :model="passwordForm"
          :rules="passwordRules"
          label-width="100px"
        >
          <el-form-item label="原密码" prop="oldPassword">
            <el-input v-model="passwordForm.oldPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="新密码" prop="newPassword">
            <el-input v-model="passwordForm.newPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
          </el-form-item>
        </el-form>
      </el-tab-pane>
    </el-tabs>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button
        v-if="activeTab === 'profile'"
        type="primary"
        :loading="submitting"
        @click="submitProfile"
      >
        保存
      </el-button>
      <el-button
        v-else
        type="primary"
        :loading="submitting"
        @click="submitPassword"
      >
        修改密码
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getProfile, updatePassword, updateProfile } from '../api/auth'
import { useUserStore } from '../store/user'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'saved'])
const router = useRouter()
const userStore = useUserStore()

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const activeTab = ref('profile')
const loading = ref(false)
const submitting = ref(false)
const profileFormRef = ref()
const passwordFormRef = ref()

const profile = reactive({
  userId: null,
  username: '',
  realName: '',
  maskedPhone: '',
  maskedIdCard: '',
  doctor: null
})

const profileForm = reactive({
  realName: '',
  phone: '',
  idCard: '',
  title: '',
  specialty: '',
  introduction: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const profileRules = {
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ pattern: /^$|^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }],
  idCard: [
    {
      pattern: /^$|^\d{15}$|^\d{17}[\dXx]$/,
      message: '身份证号格式不正确',
      trigger: 'blur'
    }
  ]
}

const passwordRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 50, message: '新密码长度应为 6-50 个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error('两次输入的新密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

watch(
  () => props.modelValue,
  (open) => {
    if (open) {
      activeTab.value = 'profile'
      loadProfile()
    }
  }
)

async function loadProfile() {
  loading.value = true
  try {
    const data = await getProfile()
    Object.assign(profile, data)
    profileForm.realName = data.realName || ''
    profileForm.phone = ''
    profileForm.idCard = ''
    profileForm.title = data.doctor?.title || ''
    profileForm.specialty = data.doctor?.specialty || ''
    profileForm.introduction = data.doctor?.introduction || ''
  } finally {
    loading.value = false
  }
}

async function submitProfile() {
  await profileFormRef.value.validate()
  submitting.value = true
  try {
    const payload = {
      realName: profileForm.realName,
      phone: profileForm.phone || null,
      idCard: profileForm.idCard || null
    }
    if (profile.doctor) {
      payload.title = profileForm.title
      payload.specialty = profileForm.specialty
      payload.introduction = profileForm.introduction
    }
    await updateProfile(payload)
    userStore.setUserInfo({ ...userStore.userInfo, realName: profileForm.realName })
    ElMessage.success('个人信息修改成功')
    emit('saved')
    visible.value = false
  } finally {
    submitting.value = false
  }
}

async function submitPassword() {
  await passwordFormRef.value.validate()
  submitting.value = true
  try {
    await updatePassword(passwordForm)
    ElMessage.success('密码修改成功，请重新登录')
    userStore.logout()
    visible.value = false
    router.push('/login')
  } finally {
    submitting.value = false
  }
}

function reset() {
  activeTab.value = 'profile'
  profileForm.realName = ''
  profileForm.phone = ''
  profileForm.idCard = ''
  profileForm.title = ''
  profileForm.specialty = ''
  profileForm.introduction = ''
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  profileFormRef.value?.clearValidate()
  passwordFormRef.value?.clearValidate()
}
</script>

<style scoped>
.current-values {
  margin: 0 0 18px 100px;
  width: calc(100% - 100px);
}
</style>
