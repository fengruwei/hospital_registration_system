import { test, expect } from '@playwright/test'

async function uiLogin(page, username, password) {
  await page.goto('/login')
  await page.getByPlaceholder('用户名').fill(username)
  await page.getByPlaceholder('密码').fill(password)
  const loginResponse = page.waitForResponse(
    (response) =>
      response.url().includes('/api/auth/login') &&
      response.request().method() === 'POST'
  )
  await page.getByRole('button', { name: '登 录' }).click()
  expect((await loginResponse).ok()).toBeTruthy()
  await page.waitForURL((url) => !url.pathname.startsWith('/login'))
}

function requestNonce() {
  return `e2e-nonce-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
}

function futureDate(days) {
  const date = new Date(Date.now() + days * 86400000)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

async function apiLogin(request, username, password) {
  const response = await request.post('/api/auth/login', {
    data: { username, password }
  })
  expect(response.ok()).toBeTruthy()
  const body = await response.json()
  expect(body.code).toBe(0)
  return body.data.token
}

async function registerPatient(request, username, password) {
  const response = await request.post('/api/auth/register', {
    data: {
      username,
      password,
      realName: 'E2E 患者',
      phone: '13912345678'
    }
  })
  expect(response.ok()).toBeTruthy()
  expect((await response.json()).code).toBe(0)
}

async function publishSchedule(request, token, workDate, totalNum = 5) {
  const response = await request.post('/api/schedule/publish', {
    headers: {
      Authorization: `Bearer ${token}`,
      'X-Request-Nonce': requestNonce()
    },
    data: {
      deptId: 1,
      doctorId: 1,
      workDate,
      period: 0,
      totalNum,
      regFee: 20
    }
  })
  expect(response.ok()).toBeTruthy()
  const body = await response.json()
  expect(body.code).toBe(0)
  return body.data
}

async function stopSchedule(request, token, scheduleId) {
  const response = await request.post(`/api/schedule/stop/${scheduleId}`, {
    headers: {
      Authorization: `Bearer ${token}`,
      'X-Request-Nonce': requestNonce()
    }
  })
  expect(response.ok()).toBeTruthy()
  expect((await response.json()).code).toBe(0)
}

async function createRegistration(request, token, scheduleId, idempotencyKey) {
  const response = await request.post('/api/registration/create', {
    headers: {
      Authorization: `Bearer ${token}`,
      'X-Request-Nonce': requestNonce(),
      'Idempotency-Key': idempotencyKey
    },
    data: { scheduleId }
  })
  expect(response.ok()).toBeTruthy()
  const body = await response.json()
  expect(body.code).toBe(0)
  return body.data
}

async function payRegistration(request, token, orderNo) {
  const response = await request.post(
    `/api/registration/pay?orderNo=${encodeURIComponent(orderNo)}`,
    {
      headers: {
        Authorization: `Bearer ${token}`,
        'X-Request-Nonce': requestNonce()
      }
    }
  )
  expect(response.ok()).toBeTruthy()
  expect((await response.json()).code).toBe(0)
}

async function waitForMessage(request, token, predicate) {
  await expect.poll(async () => {
    const response = await request.get('/api/message/page?pageNum=1&pageSize=20', {
      headers: { Authorization: `Bearer ${token}` }
    })
    if (!response.ok()) {
      return false
    }
    const body = await response.json()
    return body.code === 0 && body.data.records.some(predicate)
  }, { timeout: 15000 }).toBe(true)
}

test('管理员可进入 RBAC 与系统参数页面', async ({ page }) => {
  await uiLogin(page, 'admin', '123456')

  await page.goto('/rbac-manage')
  await expect(page.getByText('角色与权限').first()).toBeVisible()
  await expect(page.locator('.el-table').first()).toBeVisible()

  await page.goto('/system-config')
  await expect(page.getByText('系统参数').first()).toBeVisible()
  await expect(page.locator('.el-table').first()).toBeVisible()
})

test('医生登录后进入接诊工作台', async ({ page }) => {
  await uiLogin(page, 'doctor_li', '123456')

  await expect(page).toHaveURL(/\/reception$/)
  await expect(page.getByText('接诊').first()).toBeVisible()
})

test('忘记密码页支持申请与确认两个步骤', async ({ page }) => {
  await page.goto('/forgot-password')
  await page.getByPlaceholder('请输入登录账号').fill('patient_zhang')
  await page.getByRole('button', { name: '下一步' }).click()

  await expect(page.getByText('重置密码').first()).toBeVisible()
  await expect(page.getByPlaceholder('请输入 6 位验证码')).toBeVisible()
})

test('患者可完成挂号并取消预约', async ({ page, request }) => {
  const suffix = `${Date.now()}`
  const username = `e2e_patient_${suffix}`
  const password = 'E2ePass123!'
  const workDate = '2031-06-18'

  const register = await request.post('/api/auth/register', {
    data: {
      username,
      password,
      realName: 'E2E 患者',
      phone: '13912345678'
    }
  })
  expect(register.ok()).toBeTruthy()
  expect((await register.json()).code).toBe(0)

  const adminLogin = await request.post('/api/auth/login', {
    data: { username: 'admin', password: '123456' }
  })
  const adminToken = (await adminLogin.json()).data.token
  const publish = await request.post('/api/schedule/publish', {
    headers: {
      Authorization: `Bearer ${adminToken}`,
      'X-Request-Nonce': `e2e-publish-${suffix}-nonce`
    },
    data: {
      deptId: 1,
      doctorId: 1,
      workDate,
      period: 0,
      totalNum: 5,
      regFee: 20
    }
  })
  const publishBody = await publish.json()
  expect(publishBody.code).toBe(0)
  const scheduleId = publishBody.data

  try {
    await uiLogin(page, username, password)

    await page.locator('.el-select').first().click()
    await page.getByRole('option', { name: '内科' }).click()
    const dateInput = page.locator('.el-date-editor input').first()
    await dateInput.fill(workDate)
    await dateInput.press('Enter')
    await page.getByRole('button', { name: '查询排班' }).click()

    const row = page.locator('.el-table__row').filter({ hasText: '内科' }).first()
    await expect(row).toBeVisible()
    await row.getByRole('button', { name: '挂号' }).click()
    await page.getByRole('button', { name: '确认挂号' }).click()

    await expect(page.getByText('挂号成功，请尽快支付')).toBeVisible()
    await page.getByRole('button', { name: '稍后支付' }).click()

    await page.goto('/my-registration')
    const firstRow = page.locator('.el-table__row').first()
    await expect(firstRow).toBeVisible()
    await firstRow.getByRole('button', { name: '取消' }).click()
    await page.getByRole('button', { name: '确定' }).click()
    await expect(firstRow.getByText('已取消')).toBeVisible()
  } finally {
    await request.post(`/api/schedule/stop/${scheduleId}`, {
      headers: {
        Authorization: `Bearer ${adminToken}`,
        'X-Request-Nonce': `e2e-stop-${suffix}-nonce`
      }
    })
  }
})

test('患者取消已支付预约后收到退款通知并展示完整状态筛选项', async ({ page, request }) => {
  const suffix = `${Date.now()}-${Math.floor(Math.random() * 1000)}`
  const username = `e2e_refund_${suffix}`
  const password = 'E2ePass123!'
  await registerPatient(request, username, password)
  const adminToken = await apiLogin(request, 'admin', '123456')
  const patientToken = await apiLogin(request, username, password)
  const scheduleId = await publishSchedule(request, adminToken, futureDate(31), 2)
  await createRegistration(
    request,
    patientToken,
    scheduleId,
    `e2e-idempotency-${suffix}`
  )

  try {
    await uiLogin(page, username, password)
    await page.goto('/my-registration')
    const pendingRow = page.locator('.el-table__row').filter({ hasText: '待支付' }).first()
    await expect(pendingRow).toBeVisible()

    await pendingRow.getByRole('button', { name: '支付' }).click()
    await page.getByRole('button', { name: '确定' }).click()
    const paidRow = page.locator('.el-table__row').filter({ hasText: '待就诊' }).first()
    await expect(paidRow).toBeVisible()

    await paidRow.getByRole('button', { name: '取消' }).click()
    await page.getByRole('button', { name: '确定' }).click()
    await expect(
      page.locator('.el-table__row').filter({ hasText: '已取消' }).first()
    ).toBeVisible()

    await expect(
      page.locator('.el-radio-button').filter({ hasText: '停诊取消' })
    ).toBeVisible()
    await expect(
      page.locator('.el-radio-button').filter({ hasText: '爽约' })
    ).toBeVisible()

    await waitForMessage(request, patientToken, (message) => message.bizType === 6)
    await page.goto('/message')
    await expect(page.getByText('退款通知').first()).toBeVisible()
  } finally {
    await stopSchedule(request, adminToken, scheduleId)
  }
})

test('管理员停诊后患者收到停诊通知并可按停诊取消筛选', async ({ page, request }) => {
  const suffix = `${Date.now()}-${Math.floor(Math.random() * 1000)}`
  const username = `e2e_stop_${suffix}`
  const password = 'E2ePass123!'
  await registerPatient(request, username, password)
  const adminToken = await apiLogin(request, 'admin', '123456')
  const patientToken = await apiLogin(request, username, password)
  const scheduleId = await publishSchedule(request, adminToken, futureDate(32), 2)
  const registration = await createRegistration(
    request,
    patientToken,
    scheduleId,
    `e2e-idempotency-${suffix}`
  )
  await payRegistration(request, patientToken, registration.orderNo)
  await stopSchedule(request, adminToken, scheduleId)

  await waitForMessage(
    request,
    patientToken,
    (message) => message.bizType === 1 && message.title === '停诊通知'
  )

  await uiLogin(page, username, password)
  await page.goto('/my-registration')
  await page.locator('.el-radio-button').filter({ hasText: '停诊取消' }).click()
  await expect(
    page.locator('.el-table__row').filter({ hasText: '停诊取消' }).first()
  ).toBeVisible()

  await page.goto('/message')
  await expect(page.getByText('停诊通知').first()).toBeVisible()
  await page.getByRole('button', { name: '标为已读' }).first().click()
  await expect(page.getByText('已读').first()).toBeVisible()
})

test('管理员统计看板展示四类统计指标与图表', async ({ page }) => {
  await uiLogin(page, 'admin', '123456')
  await page.goto('/statistics')

  await expect(page.getByText('挂号总量', { exact: true })).toBeVisible()
  await expect(page.getByText('挂号收入(元)', { exact: true })).toBeVisible()
  await expect(page.getByText('爽约量', { exact: true })).toBeVisible()
  await expect(page.getByText('爽约率', { exact: true })).toBeVisible()
  await expect(page.locator('canvas').first()).toBeVisible()
  await expect(page.locator('canvas').nth(1)).toBeVisible()
})
