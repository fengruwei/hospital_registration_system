import request from './request'

// 登录
export function login(data) {
  return request.post('/auth/login', data)
}

// 注册
export function register(data) {
  return request.post('/auth/register', data)
}

// 当前用户信息
export function getMe() {
  return request.get('/auth/me')
}

// 当前用户个人信息
export function getProfile() {
  return request.get('/profile')
}

// 修改个人信息
export function updateProfile(data) {
  return request.put('/profile', data)
}

// 修改密码
export function updatePassword(data) {
  return request.put('/profile/password', data)
}

// 申请密码重置验证码
export function requestPasswordReset(data) {
  return request.post('/auth/password-reset/request', data)
}

// 使用一次性验证码重置密码
export function confirmPasswordReset(data) {
  return request.post('/auth/password-reset/confirm', data)
}
