import { request } from './http'

export const statisticsApi = {
  summary: (days) => request('/admin/statistics?' + new URLSearchParams({ days })),
}
