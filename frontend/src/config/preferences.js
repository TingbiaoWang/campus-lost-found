export const themes = [
  { value: 'iris', label: '鸢尾紫' },
  { value: 'ocean', label: '晴海蓝' },
  { value: 'indigo', label: '暮云靛' },
  { value: 'jade', label: '青松绿' },
  { value: 'forest', label: '森林绿' },
  { value: 'sunset', label: '日落橙' },
  { value: 'mocha', label: '暖砂棕' },
  { value: 'rose', label: '玫瑰红' },
  { value: 'sakura', label: '樱花粉' },
  { value: 'midnight', label: '午夜灰' },
]

export const sidebarStyles = [
  { value: 'dark', label: '深色' },
  { value: 'light', label: '浅色' },
  { value: 'navy', label: '藏青' },
  { value: 'plum', label: '暮紫' },
  { value: 'theme', label: '跟随主题' },
]

export const startPages = [
  { value: '/home', label: '首页概览' },
  { value: '/found', label: '拾物信息' },
  { value: '/matches', label: '智能匹配' },
]

export const defaultPreferences = Object.freeze({
  theme: 'iris',
  sidebarStyle: 'dark',
  sidebarCollapsed: false,
  startPage: '/home',
  tableDensity: 'comfortable',
})

const allowedValues = {
  theme: themes.map(({ value }) => value),
  sidebarStyle: sidebarStyles.map(({ value }) => value),
  sidebarCollapsed: [false, true],
  startPage: startPages.map(({ value }) => value),
  tableDensity: ['comfortable', 'compact'],
}

export function normalizePreferences(input) {
  return Object.fromEntries(
    Object.entries(allowedValues).map(([key, allowed]) => [
      key,
      allowed.includes(input?.[key]) ? input[key] : defaultPreferences[key],
    ]),
  )
}
