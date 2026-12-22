import { request } from './http'

function queryString(params) {
  const search = new URLSearchParams()
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== '') search.set(key, value)
  }
  return search.toString()
}

function reportForm(report, files) {
  const body = new FormData()
  body.append('report', new Blob([JSON.stringify(report)], { type: 'application/json' }))
  files.forEach((file) => body.append('photos', file))
  return body
}

export const reportsApi = {
  list: (params) => request('/reports?' + queryString(params)),
  mine: (params) => request('/reports/mine?' + queryString(params)),
  detail: (id) => request('/reports/' + id),
  summary: () => request('/reports/summary'),
  create: (report, files) =>
    request('/reports', { method: 'POST', body: reportForm(report, files) }),
  update: (id, report, files) =>
    request('/reports/' + id, { method: 'PUT', body: reportForm(report, files) }),
  withdraw: (id) => request('/reports/' + id + '/withdraw', { method: 'POST' }),
  adminList: (params) => request('/admin/reports?' + queryString(params)),
  logs: (params) => request('/admin/reports/logs?' + queryString(params)),
  review: (id, status, reason) =>
    request('/admin/reports/' + id + '/review', { method: 'POST', body: { status, reason } }),
}

export const photoUrl = (id) => '/api/reports/photos/' + id
