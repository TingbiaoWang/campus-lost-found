import { request } from './http'

export const dictionariesApi = {
  list: (type) => request('/dictionaries/' + type),
  adminList: (type) => request('/admin/dictionaries/' + type),
  create: (type, body) => request('/admin/dictionaries/' + type, { method: 'POST', body }),
  update: (type, id, body) =>
    request('/admin/dictionaries/' + type + '/' + id, { method: 'PUT', body }),
}
