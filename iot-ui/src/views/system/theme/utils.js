export const THEME_SCHEMES = [
  // ── 浅色主题 ──
  { value: 'light', group: 'light', labelKey: 'settings.defaultTheme', itemClass: 'light', navbarClass: 'light', sidebarClass: 'light', activeClass: 'blue' },
  { value: 'light-green', group: 'light', labelKey: 'settings.lightGreenTheme', itemClass: 'light-green', navbarClass: 'light', sidebarClass: 'light', activeClass: 'green' },
  { value: 'light-purple', group: 'light', labelKey: 'settings.lightPurpleTheme', itemClass: 'light-purple', navbarClass: 'light', sidebarClass: 'light', activeClass: 'purple' },
  { value: 'light-orange', group: 'light', labelKey: 'settings.lightOrangeTheme', itemClass: 'light-orange', navbarClass: 'light', sidebarClass: 'light', activeClass: 'orange' },
  // ── 深色主题 ──
  { value: 'dark', group: 'dark', labelKey: 'settings.darkBlueTheme', itemClass: 'dark', navbarClass: 'dark', sidebarClass: 'dark', activeClass: 'blue' },
  { value: 'dark-green', group: 'dark', labelKey: 'settings.darkGreenTheme', itemClass: 'dark-green', navbarClass: 'dark', sidebarClass: 'dark', activeClass: 'green' },
  { value: 'dark-purple', group: 'dark', labelKey: 'settings.darkPurpleTheme', itemClass: 'dark-purple', navbarClass: 'dark-purple', sidebarClass: 'dark-purple', activeClass: 'purple' },
  { value: 'dark-orange', group: 'dark', labelKey: 'settings.darkOrangeTheme', itemClass: 'dark-orange', navbarClass: 'dark', sidebarClass: 'dark', activeClass: 'orange' },
  // ── 渐变主题 ──
  { value: 'blue-gradient', group: 'gradient', labelKey: 'settings.blueGradientTheme', itemClass: 'blue-gradient', navbarClass: 'light', sidebarClass: 'blue-gradient', activeClass: 'blue' },
  { value: 'green-gradient', group: 'gradient', labelKey: 'settings.greenGradientTheme', itemClass: 'green-gradient', navbarClass: 'light', sidebarClass: 'green-gradient', activeClass: 'green' },
  { value: 'purple-gradient', group: 'gradient', labelKey: 'settings.purpleGradientTheme', itemClass: 'purple-gradient', navbarClass: 'light', sidebarClass: 'purple-gradient', activeClass: 'purple' },
  { value: 'orange-gradient', group: 'gradient', labelKey: 'settings.orangeGradientTheme', itemClass: 'orange-gradient', navbarClass: 'light', sidebarClass: 'orange-gradient', activeClass: 'orange' }
]

// 分组顺序：浅色 → 深色 → 渐变（picker 按这个顺序渲染分组标题）
export const THEME_GROUPS = [
  { key: 'light', titleKey: 'settings.themeGroupLight' },
  { key: 'dark', titleKey: 'settings.themeGroupDark' },
  { key: 'gradient', titleKey: 'settings.themeGroupGradient' }
]

export function getStoredThemeScheme() {
  return localStorage.getItem('theme') || 'light'
}

export function applyThemeScheme(themeScheme, persist = true) {
  if (!themeScheme) {
    return
  }
  document.documentElement.setAttribute('theme', themeScheme)
  if (persist) {
    localStorage.setItem('theme', themeScheme)
  }
}

export function buildLayoutSettingPayload(store, themeScheme) {
  const settings = store.state.settings
  return {
    navType: settings.navType,
    sidebarLogo: settings.sidebarLogo,
    sideTheme: settings.sideTheme,
    theme: settings.theme,
    themeScheme,
    language: store.getters.language
  }
}

export function saveLayoutSettings(vm, themeScheme) {
  const payload = buildLayoutSettingPayload(vm.$store, themeScheme)
  vm.$cache.local.set('layout-setting', JSON.stringify(payload))
  applyThemeScheme(themeScheme)
}
