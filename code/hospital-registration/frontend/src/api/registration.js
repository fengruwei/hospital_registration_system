import request from './request'

// 创建挂号
export function createRegistration(data) {
  return request.post('/registration/create', data)
}

// 模拟支付
export function pay(outTradeNo) {
  return request.post('/registration/pay', null, { params: { outTradeNo } })
}

// 取消挂号
export function cancelRegistration(id) {
  return request.post(`/registration/cancel/${id}`)
}

// 报到
export function checkIn(id) {
  return request.post(`/registration/checkin/${id}`)
}

// 就诊完成
export function completeRegistration(id) {
  return request.post(`/registration/complete/${id}`)
}

// 分页查询挂号单
export function pageRegistration(params) {
  return request.get('/registration/page', { params })
}
