import { computed, reactive, readonly, ref } from 'vue'
import { defaultPreferences, normalizePreferences } from '../config/preferences'

const state = reactive({ ...defaultPreferences })
const writable = ref(true)
let storageKey = null

export const preferences = readonly(state)
export const preferencesCanSave = readonly(writable)
export const tableSize = computed(() => (state.tableDensity === 'compact' ? 'small' : 'default'))

export function loadPreferences(userId) {
  storageKey = userId == null ? null : `campus.preferences.v1:${userId}`
  writable.value = true
  Object.assign(state, defaultPreferences)
  if (!storageKey) return
  let raw
  try {
    raw = localStorage.getItem(storageKey)
  } catch {
    writable.value = false
    return
  }
  if (!raw) return
  try {
    Object.assign(state, normalizePreferences(JSON.parse(raw)))
  } catch {
    // The current account can keep using defaults if stored settings are unreadable.
  }
}

export function updatePreferences(changes) {
  Object.assign(state, normalizePreferences({ ...state, ...changes }))
  if (!storageKey) return
  try {
    localStorage.setItem(storageKey, JSON.stringify(state))
    writable.value = true
  } catch {
    writable.value = false
  }
}

export function resetPreferences() {
  updatePreferences(defaultPreferences)
}
