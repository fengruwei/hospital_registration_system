import request from './request'

export function listRoles() {
  return request.get('/admin/roles')
}

export function listPermissions() {
  return request.get('/admin/permissions')
}

export function listRbacUsers(params) {
  return request.get('/admin/users', { params })
}

export function listUserRoles(userId) {
  return request.get(`/admin/users/${userId}/roles`)
}

export function assignUserRoles(userId, roleIds) {
  return request.put(`/admin/users/${userId}/roles`, { roleIds })
}

export function listRolePermissions(roleId) {
  return request.get(`/admin/roles/${roleId}/permissions`)
}

export function assignRolePermissions(roleId, permissionIds) {
  return request.put(`/admin/roles/${roleId}/permissions`, { permissionIds })
}
