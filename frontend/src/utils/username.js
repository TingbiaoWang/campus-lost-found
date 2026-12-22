export const USERNAME_MAX_LENGTH = 50

export function validateUsername(value) {
  const username = value.trim()
  if (username.length > USERNAME_MAX_LENGTH) return '用户名不能超过50个字符'
  if (Array.from(username).length < 2 || !/\p{L}/u.test(username)) {
    return '用户名至少2个字符，且须包含文字或字母'
  }
  return ''
}
