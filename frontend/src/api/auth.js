import { request } from './http'

export const authApi = {
  me: () => request('/auth/me'),
  login: (credentials) => request('/auth/login', { method: 'POST', body: credentials }),
  register: (data) => request('/auth/register', { method: 'POST', body: data }),
  sendRegistrationCode: (email) =>
    request('/auth/register-code', { method: 'POST', body: { email } }),
  logout: () => request('/auth/logout', { method: 'POST' }),
}
