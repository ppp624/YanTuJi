export const DEFAULT_THEME_COLOR = '#4F46E5'

const MODE_KEY = 'yantuji_theme_mode'
const COLOR_KEY = 'yantuji_theme_color'

function normalizeColor(value) {
  return typeof value === 'string' && /^#[0-9a-f]{6}$/i.test(value.trim())
    ? value.trim().toUpperCase()
    : DEFAULT_THEME_COLOR
}

function channels(hex) {
  const value = normalizeColor(hex).slice(1)
  return [0, 2, 4].map((i) => parseInt(value.slice(i, i + 2), 16))
}

function mix(hex, target, ratio) {
  const from = channels(hex)
  const to = channels(target)
  return '#' + from.map((v, i) =>
    Math.round(v + (to[i] - v) * ratio).toString(16).padStart(2, '0')
  ).join('').toUpperCase()
}

/** 主题以服务端资料为准；本地缓存只用于首屏渲染前避免闪白。 */
export function applyTheme(profile = {}) {
  const mode = profile.themeMode === 'dark' ? 'dark' : 'light'
  const color = normalizeColor(profile.themeColor || localStorage.getItem(COLOR_KEY))
  const root = document.documentElement
  const softTarget = mode === 'dark' ? '#111827' : '#FFFFFF'

  root.classList.toggle('dark', mode === 'dark')
  localStorage.setItem(MODE_KEY, mode)
  localStorage.setItem(COLOR_KEY, color)

  const style = root.style
  style.setProperty('--brand', color)
  style.setProperty('--brand-deep', mix(color, '#000000', 0.2))
  style.setProperty('--brand-soft', mix(color, softTarget, 0.9))
  style.setProperty('--el-color-primary', color)
  style.setProperty('--el-color-primary-light-3', mix(color, softTarget, 0.3))
  style.setProperty('--el-color-primary-light-5', mix(color, softTarget, 0.5))
  style.setProperty('--el-color-primary-light-7', mix(color, softTarget, 0.7))
  style.setProperty('--el-color-primary-light-9', mix(color, softTarget, 0.9))
  style.setProperty('--el-color-primary-dark-2', mix(color, '#000000', 0.2))
  return { mode, color }
}

export function initTheme() {
  return applyTheme({
    themeMode: localStorage.getItem(MODE_KEY),
    themeColor: localStorage.getItem(COLOR_KEY)
  })
}

export function currentTheme() {
  return {
    mode: document.documentElement.classList.contains('dark') ? 'dark' : 'light',
    color: normalizeColor(localStorage.getItem(COLOR_KEY))
  }
}
