import { beforeEach, describe, expect, it } from 'vitest'
import { useOps } from './ops'
import router from '../router'

const ops = useOps()

function resetState() {
  ops.nodes.value = []
  ops.approvals.value = []
  ops.desktopSessions.value = []
  ops.overview.value = {}
  ops.lastError.value = ''
  ops.lastRefreshedAt.value = null
  localStorage.clear()
  ops.currentUser.value = null
  ops.hasToken.value = false
}

describe('ops store derived state', () => {
  beforeEach(resetState)

  it('computes alert nodes from abnormal status or high disk usage', () => {
    ops.nodes.value = [
      { id: 1, name: 'ok-node', status: 'ONLINE', diskUsage: 20, authMode: 'MOCK' },
      { id: 2, name: 'disk-full', status: 'ONLINE', diskUsage: 90, authMode: 'MOCK' },
      { id: 3, name: 'offline', status: 'OFFLINE', diskUsage: 10, authMode: 'MOCK' }
    ]

    expect(ops.alertNodes.value.map((n) => n.name)).toEqual(['disk-full', 'offline'])
    expect(ops.dataSourceInfo.value.label).toBe('演示数据')

    ops.nodes.value.push({ id: 4, name: 'real-node', status: 'ONLINE', diskUsage: 30, authMode: 'PRIVATE_KEY' })
    expect(ops.dataSourceInfo.value.label).toBe('混合环境')
  })

  it('derives pending approvals and desktop session counts', () => {
    ops.approvals.value = [
      { id: 1, status: 'PENDING' },
      { id: 2, status: 'EXECUTED' },
      { id: 3, status: 'PENDING' }
    ]
    ops.desktopSessions.value = [
      { sessionKey: 'a', status: 'ACTIVE' },
      { sessionKey: 'b', status: 'EXPIRED' },
      { sessionKey: 'c', status: 'REVOKED' }
    ]

    expect(ops.pendingApprovalCount.value).toBe(2)
    expect(ops.pendingApprovals.value).toHaveLength(2)
    expect(ops.activeDesktopCount.value).toBe(1)
    expect(ops.historyDesktopCount.value).toBe(2)
  })

  it('formats relative time and node detail fallbacks', () => {
    expect(ops.formatRelativeTime(new Date())).toBe('刚刚')
    expect(ops.formatRelativeTime(null)).toBe('-')

    const detail = ops.getNodeDetail({
      diskUsage: 88,
      desktopPort: 3389,
      lastInspectJson: null
    })
    expect(detail.alerts.length).toBeGreaterThan(0)
    expect(detail.desktopStatus).toContain('3389')
  })

  it('navigates to a workspace route', async () => {
    await router.push('/overview')
    await ops.navigateTo('jobs')
    expect(router.currentRoute.value.path).toBe('/jobs')
    expect(router.currentRoute.value.name).toBe('jobs')
  })
})
