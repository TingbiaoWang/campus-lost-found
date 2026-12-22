import { reactive } from 'vue'
import { authApi } from '../api/auth'

export const session = reactive({ user: null, loaded: false })

export async function loadSession() {
  try {
    session.user = await authApi.me()
  } catch (error) {
    if (error.status !== 401 && error.status !== 403) console.error(error)
    session.user = null
  } finally {
    session.loaded = true
  }
}
export async function signIn(credentials) {
  session.user = await authApi.login(credentials)
  session.loaded = true
}
export async function signOut() {
  await authApi.logout()
  session.user = null
  session.loaded = true
}
