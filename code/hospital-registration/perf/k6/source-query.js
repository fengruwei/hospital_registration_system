import http from 'k6/http'
import { check } from 'k6'
import { Rate } from 'k6/metrics'
import { BASE_URL, login } from './common.js'

const DEPT_ID = Number(__ENV.DEPT_ID || 1)
const WORK_DATE = __ENV.WORK_DATE
const RATE = Number(__ENV.RATE || 80)
const DURATION = __ENV.DURATION || '20s'
const sourceListSuccess = new Rate('source_list_success_rate')
const availabilitySuccess = new Rate('availability_success_rate')

export const options = {
  scenarios: {
    source_query: {
      executor: 'constant-arrival-rate',
      rate: RATE,
      timeUnit: '1s',
      duration: DURATION,
      preAllocatedVUs: Number(__ENV.PRE_VUS || 30),
      maxVUs: Number(__ENV.MAX_VUS || 80)
    }
  },
  thresholds: {
    'http_req_failed{endpoint:source_list}': ['rate<0.01'],
    'http_req_duration{endpoint:source_list}': ['p(95)<200'],
    'source_list_success_rate{endpoint:source_list}': ['rate>0.99'],
    'http_req_failed{endpoint:availability}': ['rate<0.01'],
    'http_req_duration{endpoint:availability}': ['p(95)<200'],
    'availability_success_rate{endpoint:availability}': ['rate>0.99']
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(90)', 'p(95)', 'p(99)', 'max']
}

export function setup() {
  if (!WORK_DATE) {
    throw new Error('WORK_DATE environment variable is required')
  }
  const token = login(
    __ENV.PATIENT_USERNAME || 'patient_zhang',
    __ENV.PATIENT_PASSWORD || '123456'
  )
  const listUrl =
    `${BASE_URL}/api/schedule/list?deptId=${DEPT_ID}&workDate=${WORK_DATE}`
  const response = http.get(listUrl, {
    headers: { Authorization: `Bearer ${token}` },
    tags: { endpoint: 'setup_source_list' }
  })
  const body = response.json()
  const scheduleId = Number(__ENV.SCHEDULE_ID || body?.data?.[0]?.id || 0)
  if (!scheduleId) {
    throw new Error(`no schedule found for deptId=${DEPT_ID}, workDate=${WORK_DATE}`)
  }
  return { token, scheduleId }
}

export default function (data) {
  const headers = { Authorization: `Bearer ${data.token}` }
  const list = http.get(
    `${BASE_URL}/api/schedule/list?deptId=${DEPT_ID}&workDate=${WORK_DATE}`,
    { headers, tags: { endpoint: 'source_list' } }
  )
  const listSucceeded = list.status === 200 && list.json('code') === 0
  sourceListSuccess.add(listSucceeded, { endpoint: 'source_list' })
  check(list, {
    'source list succeeded': () => listSucceeded
  })

  const availability = http.get(
    `${BASE_URL}/api/schedule/${data.scheduleId}/availability`,
    { headers, tags: { endpoint: 'availability' } }
  )
  const availabilitySucceeded =
    availability.status === 200 && availability.json('code') === 0
  availabilitySuccess.add(availabilitySucceeded, { endpoint: 'availability' })
  check(availability, {
    'availability succeeded': () => availabilitySucceeded
  })
}
