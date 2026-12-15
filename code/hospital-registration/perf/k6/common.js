import http from 'k6/http'
import { check } from 'k6'

export const BASE_URL = __ENV.BASE_URL || 'http://localhost'

export function login(username, password) {
  const response = http.post(
    `${BASE_URL}/api/auth/login`,
    JSON.stringify({ username, password }),
    {
      headers: { 'Content-Type': 'application/json' },
      tags: { endpoint: 'login' }
    }
  )
  const body = response.json()
  const ok = check(response, {
    'login succeeded': (res) => res.status === 200 && body.code === 0
  })
  if (!ok || !body.data?.token) {
    throw new Error(`login failed: status=${response.status}, body=${response.body}`)
  }
  return body.data.token
}

export function createRequestNonce() {
  const random = Math.random().toString(36).slice(2, 12)
  return `lt-${__VU}-${__ITER}-${Date.now()}-${random}`
}

export function createIdempotencyKey() {
  const random = Math.random().toString(36).slice(2, 12)
  return `idem-${__VU}-${__ITER}-${Date.now()}-${random}`
}
