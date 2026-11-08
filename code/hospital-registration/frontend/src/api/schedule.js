import request from './request'

// 查询排班（按科室+日期）
export function listSchedule(deptId, workDate) {
  return request.get('/schedule/list', { params: { deptId, workDate } })
}

// 管理员查询全部排班
export function listAdminSchedules(params) {
  return request.get('/admin/schedules', { params })
}

// 发布排班
export function publishSchedule(data) {
  return request.post('/schedule/publish', data)
}

// 停诊
export function stopSchedule(scheduleId) {
  return request.post(`/schedule/stop/${scheduleId}`)
}
