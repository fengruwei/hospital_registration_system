import request from './request'

function createIdempotencyKey() {
  if (globalThis.crypto?.randomUUID) {
    return globalThis.crypto.randomUUID()
  }
  return `${Date.now()}-${Math.random().toString(36).slice(2)}-${Math.random().toString(36).slice(2)}`
}

// 创建挂号
export function createRegistration(data, idempotencyKey = createIdempotencyKey()) {
  return request.post('/registration/create', data, {
    headers: { 'Idempotency-Key': idempotencyKey }
  })
}

// 模拟支付
export function pay(orderNo) {
  return request.post('/registration/pay', null, { params: { orderNo } })
}

// 取消挂号
export function cancelRegistration(id) {
  return request.post(`/registration/cancel/${id}`)
}

// 报到
export function checkIn(id) {
  return request.post(`/registration/checkin/${id}`)
}

// 分页查询挂号单
export function pageRegistration(params) {
  return request.get('/registration/page', { params })
}
