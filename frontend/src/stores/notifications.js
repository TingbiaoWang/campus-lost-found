import { ref } from 'vue'
import { notificationsApi } from '../api/notifications'

export const unreadCount = ref(0)
let sequence = 0

export function setUnreadCount(count) {
  sequence += 1
  unreadCount.value = count
}

export async function refreshUnreadCount() {
  const requestId = ++sequence
  try {
    const result = await notificationsApi.count()
    if (requestId === sequence) unreadCount.value = result.count
  } catch {
    // The inbox reports request errors when opened.
  }
}
