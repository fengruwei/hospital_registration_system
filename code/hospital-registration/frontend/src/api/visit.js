import request from './request'

// 就诊登记并完成
export function completeVisit(data) {
  return request.post('/visit/complete', data)
}

// 分页查询就诊记录
export function pageVisit(params) {
  return request.get('/visit/page', { params })
}
