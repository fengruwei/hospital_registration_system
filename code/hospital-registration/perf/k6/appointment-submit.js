import http from 'k6/http'
import { check } from 'k6'
import { Counter, Rate } from 'k6/metrics'
import { BASE_URL, createRequestNonce, login } from './common.js'

const SCHEDULE_ID = Number(__ENV.SCHEDULE_ID || 0)
const RATE = Number(__ENV.RATE || 80)
const DURATION = __ENV.DURATION || '20s'
const appointmentSuccess = new Rate('appointment_success_rate')
const appointmentBusinessFailures = new Counter('appointment_business_failures')

export const options = {
  scenarios: {
    appointment_submit: {
      executor: 'constant-arrival-rate',
      rate: RATE,
      timeUnit: '1s',
      duration: DURATION,
      preAllocatedVUs: Number(__ENV.PRE_VUS || 30),
      maxVUs: Number(__ENV.MAX_VUS || 80)
    }
  },
  thresholds: {
    'http_req_failed{endpoint:appointment_submit}': ['rate<0.01'],
    'http_req_duration{endpoint:appointment_submit}': ['p(95)<300'],
    'appointment_success_rate{endpoint:appointment_submit}': ['rate>0.99']
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(90)', 'p(95)', 'p(99)', 'max']
}

export function setup() {
  if (!SCHEDULE_ID) {
    throw new Error('SCHEDULE_ID environment variable is required')
  }
  const token = login(
    __ENV.PATIENT_USERNAME || 'patient_zhang',
    __ENV.PATIENT_PASSWORD || '123456'
  )
  return { token }
}

export default function (data) {
  const response = http.post(
    `${BASE_URL}/api/registration/create`,
    JSON.stringify({ scheduleId: SCHEDULE_ID }),
    {
      headers: {
        Authorization: `Bearer ${data.token}`,
        'Content-Type': 'application/json',
        'X-Request-Nonce': createRequestNonce()
      },
      tags: { endpoint: 'appointment_submit' }
    }
  )
  const succeeded = response.status === 200 && response.json('code') === 0
  appointmentSuccess.add(succeeded, { endpoint: 'appointment_submit' })
  if (!succeeded) {
    appointmentBusinessFailures.add(1)
  }
  check(response, {
    'appointment submitted': () => succeeded
  })
}
