let csrf = null

export async function request(path, options = {}) {
  const method = options.method || 'GET'
  const headers = { Accept: 'application/json' }
  if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
    if (!csrf) {
      const response = await fetch('/api/auth/csrf', { credentials: 'same-origin' })
      if (!response.ok) throw new Error('无法获取会话，请确认后端已启动')
      csrf = await response.json()
    }
    headers[csrf.headerName] = csrf.token
  }
  if (options.body !== undefined) headers['Content-Type'] = 'application/json'
  const response = await fetch('/api' + path, {
    method,
    headers,
    credentials: 'same-origin',
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  })
  const content = response.headers.get('content-type') || ''
  const data = content.includes('application/json') ? await response.json() : null
  if (!response.ok) {
    if (response.status === 401 || response.status === 403) csrf = null
    const error = new Error(data?.message || '请求失败（' + response.status + '）')
    error.status = response.status
    throw error
  }
  if (path === '/auth/login' || path === '/auth/logout') csrf = null
  return data
}
