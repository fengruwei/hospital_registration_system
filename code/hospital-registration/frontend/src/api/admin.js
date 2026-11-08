import request from './request'

// 科室管理
export function listAdminDepts(keyword) {
  return request.get('/admin/depts', { params: { keyword } })
}

export function createDept(data) {
  return request.post('/admin/depts', data)
}

export function updateDept(id, data) {
  return request.put(`/admin/depts/${id}`, data)
}

export function disableDept(id) {
  return request.delete(`/admin/depts/${id}`)
}

// 医生管理
export function listAdminDoctors(params) {
  return request.get('/admin/doctors', { params })
}

export function createDoctor(data) {
  return request.post('/admin/doctors', data)
}

export function updateDoctor(id, data) {
  return request.put(`/admin/doctors/${id}`, data)
}

export function disableDoctor(id) {
  return request.delete(`/admin/doctors/${id}`)
}

// 管理员公告
export function listAdminMessages() {
  return request.get('/admin/messages')
}

export function listMessagePatients() {
  return request.get('/admin/messages/patients')
}

export function createMessageCampaign(data) {
  return request.post('/admin/messages', data)
}

export function updateMessageCampaign(id, data) {
  return request.put(`/admin/messages/${id}`, data)
}

export function publishMessageCampaign(id) {
  return request.post(`/admin/messages/${id}/publish`)
}

export function withdrawMessageCampaign(id) {
  return request.post(`/admin/messages/${id}/withdraw`)
}
