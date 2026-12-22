import { request } from './http'

export const usersApi = {
  list: (params) => request('/admin/users?' + new URLSearchParams(params)),
  create: (data) => request('/admin/users', { method: 'POST', body: data }),
  update: (id, data) => request('/admin/users/' + id, { method: 'PUT', body: data }),
  updateProfile: (data) => request('/profile', { method: 'PUT', body: data }),
  changePassword: (data) => request('/profile/password', { method: 'PUT', body: data }),
}
