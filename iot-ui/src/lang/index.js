import Vue from 'vue'
import VueI18n from 'vue-i18n'
import Cookies from 'js-cookie'
import elementEnLocale from 'element-ui/lib/locale/lang/en' // element-ui lang
import elementZhLocale from 'element-ui/lib/locale/lang/zh-CN'// element-ui lang
import elementZhTWLocale from 'element-ui/lib/locale/lang/zh-TW'// element-ui lang
import enLocale from './en'
import zhLocale from './zh'
import zhTWLocale from './zh-TW'

Vue.use(VueI18n)

const messages = {
  en: {
    ...enLocale,
    ...elementEnLocale
  },
  zh: {
    ...zhLocale,
    ...elementZhLocale
  },
  // 繁體中文：词库由 zh.js 经 OpenCC(s2t) 转换生成，Element 用官方 zh-TW 语言包
  'zh-TW': {
    ...zhTWLocale,
    ...elementZhTWLocale
  }
}

export function getLanguage() {
  const chooseLanguage = Cookies.get('language')
  // 组态编辑器与本模块共用 language cookie，三档同为 zh / zh-TW / en
  if (chooseLanguage) return messages[chooseLanguage] ? chooseLanguage : 'zh'

  // if has no choose language
  const language = (navigator.language || navigator.browserLanguage).toLowerCase()
  // 长的 locale 先匹配：zh-tw 必须先命中 'zh-TW'，否则会被 'zh' 抢先判成简体
  const locales = Object.keys(messages).sort((a, b) => b.length - a.length)
  for (const locale of locales) {
    if (language.indexOf(locale.toLowerCase()) > -1) {
      return locale
    }
  }
  return 'zh'
}

const i18n = new VueI18n({
  // set locale
  // options: zh | zh-TW | en
  locale: getLanguage(),
  // 繁体词库缺键时回落简体中文，避免回落到英文
  fallbackLocale: 'zh',
  // set locale messages
  messages
})

// 同步 <html lang>：浏览器据此挑简体/繁体字形（PingFang SC / PingFang TC 等）
const HTML_LANG_MAP = { zh: 'zh-CN', 'zh-TW': 'zh-Hant', en: 'en' }
export function applyHtmlLang(locale) {
  if (typeof document === 'undefined') return
  document.documentElement.setAttribute('lang', HTML_LANG_MAP[locale] || 'zh-CN')
}
applyHtmlLang(i18n.locale)

export default i18n
