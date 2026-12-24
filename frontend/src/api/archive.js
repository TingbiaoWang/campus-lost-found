import { request } from './http'

export const archiveApi = {
  list: (parameters) => request('/admin/archive?' + new URLSearchParams(parameters)),
  archive: (id, reason) => request('/admin/archive/' + id, { method: 'POST', body: { reason } }),
  restore: (id, reason) =>
    request('/admin/archive/' + id + '/restore', { method: 'POST', body: { reason } }),
}
