import request from './request'

// 分页查询消息
export function pageMessage(params) {
  return request.get('/message/page', { params })
}

// 标记已读
export function markRead(id) {
  return request.post(`/message/read/${id}`)
}
