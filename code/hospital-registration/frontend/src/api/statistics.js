import request from './request'

// 统计看板
export function dashboard(start, end) {
  return request.get('/statistics/dashboard', { params: { start, end } })
}
