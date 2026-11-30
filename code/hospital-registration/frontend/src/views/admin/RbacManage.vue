<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <span class="card-title">角色与权限</span>
      </template>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="用户角色" name="users">
          <div class="toolbar">
            <el-input
              v-model="keyword"
              clearable
              placeholder="账号或姓名"
              style="width: 240px"
              @keyup.enter="loadUsers"
            />
            <el-button type="primary" @click="loadUsers">查询</el-button>
          </div>

          <el-table :data="users" border stripe v-loading="loadingUsers">
            <el-table-column prop="username" label="账号" width="160" />
            <el-table-column prop="realName" label="姓名" width="140" />
            <el-table-column label="用户类型" width="120">
              <template #default="{ row }">{{ userTypeText(row.userType) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'info'">
                  {{ row.status === 1 ? '正常' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作">
              <template #default="{ row }">
                <el-button type="primary" size="small" @click="openUserRoles(row)">
                  分配角色
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="角色权限" name="roles">
          <el-table :data="roles" border stripe>
            <el-table-column prop="roleCode" label="角色编码" width="140" />
            <el-table-column prop="roleName" label="角色名称" width="140" />
            <el-table-column prop="description" label="说明" min-width="220" />
            <el-table-column label="操作" width="140">
              <template #default="{ row }">
                <el-button type="primary" size="small" @click="openRolePermissions(row)">
                  配置权限
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="权限清单" name="permissions">
          <el-table :data="permissions" border stripe>
            <el-table-column prop="permCode" label="权限编码" width="200" />
            <el-table-column prop="permName" label="权限名称" width="180" />
            <el-table-column label="类型" width="100">
              <template #default="{ row }">{{ permissionTypeText(row.permType) }}</template>
            </el-table-column>
            <el-table-column prop="parentId" label="父权限 ID" width="120" />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="userDialogVisible" title="分配用户角色" width="560px">
      <div class="dialog-target">{{ currentUserLabel }}</div>
      <el-checkbox-group v-model="selectedRoleIds" class="choice-grid">
        <el-checkbox v-for="role in roles" :key="role.id" :value="role.id">
          {{ role.roleName }}（{{ role.roleCode }}）
        </el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveUserRoles">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="permissionDialogVisible" title="配置角色权限" width="620px">
      <div class="dialog-target">{{ currentRoleLabel }}</div>
      <el-checkbox-group v-model="selectedPermissionIds" class="choice-grid">
        <el-checkbox
          v-for="permission in permissions"
          :key="permission.id"
          :value="permission.id"
        >
          {{ permission.permName }}（{{ permission.permCode }}）
        </el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="permissionDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveRolePermissions">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  assignRolePermissions,
  assignUserRoles,
  listPermissions,
  listRbacUsers,
  listRolePermissions,
  listRoles,
  listUserRoles
} from '../../api/rbac'

const activeTab = ref('users')
const keyword = ref('')
const users = ref([])
const roles = ref([])
const permissions = ref([])
const loadingUsers = ref(false)
const saving = ref(false)

const userDialogVisible = ref(false)
const permissionDialogVisible = ref(false)
const currentUser = ref(null)
const currentRole = ref(null)
const selectedRoleIds = ref([])
const selectedPermissionIds = ref([])

const currentUserLabel = computed(() => currentUser.value
  ? `${currentUser.value.realName || currentUser.value.username}（${currentUser.value.username}）`
  : '')
const currentRoleLabel = computed(() => currentRole.value
  ? `${currentRole.value.roleName}（${currentRole.value.roleCode}）`
  : '')

function userTypeText(type) {
  return { 0: '患者', 1: '医生', 2: '管理员' }[type] || '未知'
}

function permissionTypeText(type) {
  return { 1: '菜单', 2: '按钮', 3: '接口' }[type] || '未知'
}

async function loadUsers() {
  loadingUsers.value = true
  try {
    users.value = await listRbacUsers({ keyword: keyword.value || undefined })
  } finally {
    loadingUsers.value = false
  }
}

async function openUserRoles(user) {
  currentUser.value = user
  selectedRoleIds.value = await listUserRoles(user.id)
  userDialogVisible.value = true
}

async function saveUserRoles() {
  if (selectedRoleIds.value.length === 0) {
    ElMessage.warning('至少选择一个角色')
    return
  }
  saving.value = true
  try {
    await assignUserRoles(currentUser.value.id, selectedRoleIds.value)
    ElMessage.success('用户角色已更新')
    userDialogVisible.value = false
  } finally {
    saving.value = false
  }
}

async function openRolePermissions(role) {
  currentRole.value = role
  selectedPermissionIds.value = await listRolePermissions(role.id)
  permissionDialogVisible.value = true
}

async function saveRolePermissions() {
  saving.value = true
  try {
    await assignRolePermissions(currentRole.value.id, selectedPermissionIds.value)
    ElMessage.success('角色权限已更新')
    permissionDialogVisible.value = false
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  const [roleList, permissionList] = await Promise.all([listRoles(), listPermissions()])
  roles.value = roleList
  permissions.value = permissionList
  await loadUsers()
})
</script>

<style scoped>
.card-title {
  font-weight: 600;
  font-size: 16px;
}

.dialog-target {
  margin-bottom: 16px;
  color: #606266;
}

.choice-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 18px;
}

@media (max-width: 760px) {
  .choice-grid {
    grid-template-columns: 1fr;
  }
}
</style>
