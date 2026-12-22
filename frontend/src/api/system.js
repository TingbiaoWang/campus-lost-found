import { request } from './http'

export const systemApi = { health: () => request('/health') }
