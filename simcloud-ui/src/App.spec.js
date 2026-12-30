import { beforeEach, describe, expect, it, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import App from './App.vue'
import router from './router'
import { authStorage, simApi } from './api/simcloud'
import { useOps } from './stores/ops'

const ops = useOps()

async function mountApp() {
  const wrapper = mount(App, {
    global: {
      plugins: [router, ElementPlus]
    }
  })
  await flushPromises()
  return wrapper
}

describe('App shell', () => {
  beforeEach(async () => {
    localStorage.clear()
    ops.currentUser.value = null
    ops.hasToken.value = false
    ops.lastError.value = ''
    vi.spyOn(simApi, 'getMe').mockResolvedValue({
      userId: 1,
      username: 'admin',
      displayName: '系统管理员',
      role: 'ADMIN'
    })
    vi.spyOn(simApi, 'getOverview').mockResolvedValue({})
    vi.spyOn(simApi, 'listNodes').mockResolvedValue([])
    vi.spyOn(simApi, 'listPlaybooks').mockResolvedValue([])
    vi.spyOn(simApi, 'listApps').mockResolvedValue([])
    vi.spyOn(simApi, 'listJobs').mockResolvedValue([])
    vi.spyOn(simApi, 'listDesktopSessions').mockResolvedValue([])
    vi.spyOn(simApi, 'listApprovals').mockResolvedValue([])
  })

  it('renders the login screen when unauthenticated', async () => {
    await router.push('/overview')
    const wrapper = await mountApp()

    expect(wrapper.text()).toContain('账号登录')
    expect(wrapper.text()).toContain('登录控制台')
    wrapper.unmount()
  })

  it('renders console navigation and lazy-loaded workspace for admin', async () => {
    authStorage.setSession({
      token: 'admin-token',
      userId: 1,
      username: 'admin',
      displayName: '系统管理员',
      role: 'ADMIN'
    })
    await router.push('/nodes')
    await router.isReady()
    const wrapper = await mountApp()

    expect(wrapper.text()).toContain('SimCloud-Ops')
    expect(wrapper.text()).toContain('集群节点')
    expect(wrapper.text()).toContain('仿真作业')
    expect(wrapper.text()).toContain('远程桌面')
    expect(wrapper.text()).toContain('系统管理员')
    // Lazy-loaded NodesView content rendered through router-view
    expect(wrapper.text()).toContain('节点列表')
    wrapper.unmount()
  })

  it('hides admin-only workspace actions for engineer role', async () => {
    simApi.getMe.mockResolvedValue({
      userId: 2,
      username: 'engineer',
      displayName: '仿真工程师（演示）',
      role: 'ENGINEER'
    })
    authStorage.setSession({
      token: 'engineer-token',
      userId: 2,
      username: 'engineer',
      displayName: '仿真工程师（演示）',
      role: 'ENGINEER'
    })
    await router.push('/nodes')
    await router.isReady()
    const wrapper = await mountApp()

    expect(wrapper.text()).toContain('工程师只读视图')
    expect(wrapper.text()).not.toContain('+ 新增节点')
    wrapper.unmount()
  })
})
