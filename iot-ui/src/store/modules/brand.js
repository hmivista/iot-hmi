import { getBrandConfig, updateBrandConfig } from '@/api/system/brand'
import { applyThemeScheme } from '@/views/system/theme/utils'

const DEFAULT_TITLE = process.env.VUE_APP_TITLE

const state = {
  // 控制台名称：侧边栏标题、浏览器标题都用它
  title: DEFAULT_TITLE,
  // 控制台 logo 图片地址；为空时回退到内置 logo
  logo: '',
  // 主题方案，取值见 views/system/theme/utils.js 的 THEME_SCHEMES
  theme: '',
  // 是否在侧边栏显示控制台 logo，'true' / 'false' 字符串，与配置表保持一致
  showLogo: 'true',
  // 是否已从后端拉取过，避免重复请求
  loaded: false
}

const mutations = {
  SET_BRAND: (state, payload) => {
    if (Object.prototype.hasOwnProperty.call(payload, 'title')) {
      state.title = payload.title || DEFAULT_TITLE
    }
    if (Object.prototype.hasOwnProperty.call(payload, 'logo')) {
      state.logo = payload.logo || ''
    }
    if (Object.prototype.hasOwnProperty.call(payload, 'theme')) {
      state.theme = payload.theme || ''
    }
    if (Object.prototype.hasOwnProperty.call(payload, 'showLogo')) {
      state.showLogo = String(payload.showLogo) === 'false' ? 'false' : 'true'
    }
  },
  SET_LOADED: (state, loaded) => {
    state.loaded = loaded
  }
}

const actions = {
  // 登录后加载一次：配置存在时立即应用主题，标题/logo 由组件响应式读取
  loadBrand({ state, commit }) {
    if (state.loaded) {
      return Promise.resolve(state)
    }
    return getBrandConfig().then(response => {
      const data = response.data || {}
      commit('SET_BRAND', {
        title: data.title,
        logo: data.logo,
        theme: data.theme,
        showLogo: data.showLogo
      })
      commit('SET_LOADED', true)
      if (data.theme) {
        applyThemeScheme(data.theme, true)
      }
      return data
    }).catch(() => {
      // 拉取失败不影响使用，沿用本地默认值
      commit('SET_LOADED', true)
      return state
    })
  },
  // 保存配置：先更新本地状态让界面立即生效，再落库
  saveBrand({ commit }, patch) {
    commit('SET_BRAND', patch)
    if (patch.theme) {
      applyThemeScheme(patch.theme, true)
    }
    return updateBrandConfig(patch)
  },
  // 退出登录时清掉，避免下一个账号沿用上一个组织的品牌
  resetBrand({ commit }) {
    commit('SET_BRAND', { title: DEFAULT_TITLE, logo: '', theme: '', showLogo: 'true' })
    commit('SET_LOADED', false)
  }
}

export default {
  namespaced: true,
  state,
  mutations,
  actions
}
