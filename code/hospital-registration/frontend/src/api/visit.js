import request from './request'

// 就诊登记
export function recordVisit(data) {
  return request.post('/visit/record', data)
}

// 分页查询就诊记录
export function pageVisit(params) {
  return request.get('/visit/page', { params })
}
