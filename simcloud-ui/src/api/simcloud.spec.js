import { beforeEach, describe, expect, it, vi } from 'vitest'
import { authStorage, http, simApi } from './simcloud'

function setAdapter(handler) {
  http.defaults.adapter = async (config) => handler(config)
}

describe('authStorage', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('persists and clears login session', () => {
    authStorage.setSession({
      token: 'jwt-token',
      userId: 1,
      username: 'admin',
      displayName: '系统管理员',
      role: 'ADMIN'
    })

    expect(authStorage.getToken()).toBe('jwt-token')
    expect(authStorage.getUser()).toMatchObject({
      username: 'admin',
      role: 'ADMIN'
    })

    authStorage.clear()
    expect(authStorage.getToken()).toBe('')
    expect(authStorage.getUser()).toBeNull()
  })
})

describe('simcloud api http interceptors', () => {
  beforeEach(() => {
    localStorage.clear()
    authStorage.setSession({
      token: 'test-token',
      userId: 2,
      username: 'engineer',
      displayName: '仿真工程师',
      role: 'ENGINEER'
    })
  })

  it('attaches bearer token and unwraps ApiResponse data', async () => {
    let captured
    setAdapter(async (config) => {
      captured = config
      return {
        data: { code: 0, message: 'ok', data: [{ id: 1 }] },
        status: 200,
        statusText: 'OK',
        headers: {},
        config
      }
    })

    const data = await simApi.listNodes()

    expect(data).toEqual([{ id: 1 }])
    expect(captured.headers.Authorization).toBe('Bearer test-token')
    expect(captured.baseURL).toBe('/api/v1')
  })

  it('rejects business error codes', async () => {
    setAdapter(async (config) => ({
      data: { code: 500, message: '业务处理失败', data: null },
      status: 200,
      statusText: 'OK',
      headers: {},
      config
    }))

    await expect(simApi.getOverview()).rejects.toThrow('业务处理失败')
  })

  it('clears session and emits unauthorized event on 401', async () => {
    const handler = vi.fn()
    window.addEventListener('simcloud:unauthorized', handler)

    setAdapter(async (config) => {
      const err = new Error('Unauthorized')
      err.config = config
      err.response = { status: 401, data: { message: '登录已过期' }, headers: {} }
      throw err
    })

    await expect(simApi.listJobs()).rejects.toThrow('登录已过期')
    expect(authStorage.getToken()).toBe('')
    expect(handler).toHaveBeenCalledTimes(1)

    window.removeEventListener('simcloud:unauthorized', handler)
  })
})
