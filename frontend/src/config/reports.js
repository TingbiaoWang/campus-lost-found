export const reportTypes = {
  LOST: '寻物',
  FOUND: '拾物',
}

export const reportStatuses = {
  PENDING: { label: '待审核', color: 'warning' },
  PUBLISHED: { label: '已发布', color: 'success' },
  REJECTED: { label: '审核驳回', color: 'danger' },
  WITHDRAWN: { label: '已撤回', color: 'info' },
  HANDOVER: { label: '待交接', color: 'warning' },
  COMPLETED: { label: '认领完成', color: 'success' },
  ARCHIVED: { label: '已归档', color: 'info' },
}

export function dateText(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : '—'
}

export function reportTimeText(report) {
  const end = dateText(report.occurredAt)
  return report.occurredAtStart ? `${dateText(report.occurredAtStart)} 至 ${end}（估计）` : end
}

export function locationOptions(entries) {
  const byId = new Map(entries.map((entry) => [entry.id, entry]))
  return entries.map((entry) => {
    const names = [entry.name]
    let parent = byId.get(entry.parentId)
    const visited = new Set([entry.id])
    while (parent && !visited.has(parent.id)) {
      visited.add(parent.id)
      names.unshift(parent.name)
      parent = byId.get(parent.parentId)
    }
    return { ...entry, label: names.join(' / ') }
  })
}
