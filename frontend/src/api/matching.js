import { request } from './http'

export const matchingApi = {
  list: (params) => request('/matches?' + new URLSearchParams(params)),
  refresh: () => request('/matches/refresh', { method: 'POST' }),
  rules: () => request('/admin/matching-rules'),
  saveRule: (id, body) => request('/admin/matching-rules/' + id, { method: 'PUT', body }),
}
