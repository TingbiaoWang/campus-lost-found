import { request } from './http'

export const notificationsApi = {
  list: (params) => request('/notifications?' + new URLSearchParams(params)),
  count: () => request('/notifications/unread-count'),
  read: (id) => request('/notifications/' + id + '/read', { method: 'POST' }),
  readAll: () => request('/notifications/read-all', { method: 'POST' }),
}
