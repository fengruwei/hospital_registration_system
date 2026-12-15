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
