import request from './request'

// 科室列表
export function listDepts() {
  return request.get('/master/depts')
}

// 医生列表（可按科室筛选）
export function listDoctors(deptId) {
  return request.get('/master/doctors', { params: { deptId } })
}
