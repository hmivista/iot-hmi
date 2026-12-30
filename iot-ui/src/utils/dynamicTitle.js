import store from '@/store'
import defaultSettings from '@/settings'

/**
 * 动态修改标题
 * 品牌标题优先取企业资料配置里的控制台名称，未配置时回退到打包默认标题
 */
export function useDynamicTitle() {
  const brandTitle = store.state.brand && store.state.brand.title
  const appTitle = brandTitle || defaultSettings.title
  if (store.state.settings.dynamicTitle) {
    document.title = store.state.settings.title + ' - ' + appTitle
  } else {
    document.title = appTitle
  }
}