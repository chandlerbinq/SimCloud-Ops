import { describe, expect, it } from 'vitest'
import router from './index'

describe('router configuration', () => {
  it('defines lazy-loaded components for all six workspaces', () => {
    const names = ['overview', 'nodes', 'jobs', 'desktop', 'ai', 'approvals']
    for (const name of names) {
      const record = router.getRoutes().find((r) => r.name === name)
      expect(record, `route ${name} should exist`).toBeTruthy()
      expect(typeof record.components.default).toBe('function')
    }
  })

  it('resolves paths and redirects unknown paths to overview', async () => {
    expect(router.resolve('/nodes').name).toBe('nodes')
    expect(router.resolve('/jobs').name).toBe('jobs')
    expect(router.resolve('/desktop').name).toBe('desktop')
    expect(router.resolve('/ai').name).toBe('ai')
    expect(router.resolve('/approvals').name).toBe('approvals')
    await router.push('/not-exist')
    expect(router.currentRoute.value.name).toBe('overview')
  })

  it('can dynamically import a view component', async () => {
    const record = router.getRoutes().find((r) => r.name === 'nodes')
    const loader = record.components.default
    expect(loader).toBeTypeOf('function')
    const imported = await loader()
    expect(imported.default).toBeTruthy()
  })
})
