import { request } from './http'

function send(path, body) {
  return request(path, { method: 'POST', body })
}

export const claimsApi = {
  list: (params) => request('/claims?' + new URLSearchParams(params)),
  disputes: (params) => request('/admin/claims?' + new URLSearchParams(params)),
  create: (body) => send('/claims', body),
  detail: (id, admin = false) => request((admin ? '/admin' : '') + '/claims/' + id),
  messages: (id, admin = false) => request((admin ? '/admin' : '') + '/claims/' + id + '/messages'),
  message: (id, content) => send('/claims/' + id + '/messages', { content }),
  decide: (id, body) => send('/claims/' + id + '/decision', body),
  cancel: (id, reason) => send('/claims/' + id + '/cancel', { reason }),
  confirm: (id) => send('/claims/' + id + '/confirm'),
  dispute: (id, reason) => send('/claims/' + id + '/dispute', { reason }),
  resolve: (id, completed, reason) =>
    send('/admin/claims/' + id + '/resolve?completed=' + completed, { reason }),
}
