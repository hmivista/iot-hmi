<template>
  <!-- 不用 a / router-link：浏览器会对 <a href> 在左下角绘制链接预览状态栏，CSS/JS 都无法隐藏 -->
  <div class="app-link" @click="handleClick" @auxclick="handleAuxClick">
    <slot />
  </div>
</template>

<script>
import { isExternal } from '@/utils/validate'
import { getToken } from '@/utils/auth'
import { getConfigKey } from '@/api/system/config'

// Shared across all Link instances: fetch sys.screen.url only once.
let sysScreenUrlCache = ''
let sysScreenUrlPromise = null

function loadSysScreenUrl() {
  if (sysScreenUrlPromise) {
    return sysScreenUrlPromise
  }
  sysScreenUrlPromise = getConfigKey('sys.screen.url').then(response => {
    sysScreenUrlCache = (response && response.msg) || ''
    return sysScreenUrlCache
  }).catch(() => {
    sysScreenUrlCache = ''
    console.log('sysScreenUrl load failed')
    return sysScreenUrlCache
  })
  return sysScreenUrlPromise
}

export default {
  props: {
    to: {
      type: [String, Object],
      required: true
    },
    meta: {
      type: Object,
      default: null
    }
  },
  data() {
    return {
      sysScreenUrl: sysScreenUrlCache
    }
  },
  computed: {
    isExternal() {
      return isExternal(this.to)
    }
  },
  created() {
    this.loadScreenUrl()
  },
  methods: {
    loadScreenUrl() {
      loadSysScreenUrl().then(url => {
        this.sysScreenUrl = url
      })
    },
    normalizeUrl(url) {
      return String(url || '').trim().replace(/\/$/, '')
    },
    appendToken(url) {
      const token = getToken()
      if (!token || !url) {
        return url
      }
      if (/[?&]t=/.test(url)) {
        return url
      }
      return url + (url.includes('?') ? '&' : '?') + 't=' + encodeURIComponent(token)
    },
    isScreenExternal(url) {
      const href = this.normalizeUrl(url)
      const screenUrl = this.normalizeUrl(this.sysScreenUrl)
      if (screenUrl && (href === screenUrl || href.startsWith(screenUrl + '/') || href.startsWith(screenUrl + '?'))) {
        return true
      }
      // meta.link 存的是外链地址时，同样视为驾驶舱入口
      const metaLink = this.normalizeUrl(this.meta && this.meta.link)
      if (metaLink && (href === metaLink || href.startsWith(metaLink + '/') || href.startsWith(metaLink + '?'))) {
        return isExternal(metaLink)
      }
      return false
    },
    /** 计算用于新标签打开的地址（外链带 token，内部路由走 router.resolve） */
    resolveHref() {
      if (this.isExternal) {
        let href = String(this.to)
        if (this.isScreenExternal(href) || (this.meta && this.meta.link && isExternal(this.meta.link))) {
          href = this.appendToken(href)
        }
        return href
      }
      return this.$router.resolve(this.to).href
    },
    openBlank() {
      const href = this.resolveHref()
      if (href) {
        window.open(href, '_blank', 'noopener')
      }
    },
    handleClick(event) {
      // Ctrl/Cmd/Shift + 点击：保持浏览器原生「新标签打开」的习惯
      if (event.metaKey || event.ctrlKey || event.shiftKey) {
        this.openBlank()
        return
      }
      if (this.isExternal || (this.meta && this.meta.target === '_blank')) {
        this.openBlank()
        return
      }
      this.$router.push(this.to).catch(() => {})
    },
    handleAuxClick(event) {
      // 鼠标中键：新标签打开
      if (event.button === 1) {
        event.preventDefault()
        this.openBlank()
      }
    }
  }
}
</script>

<style lang="scss">
/* 与原先 sidebar.scss 中 a 的布局规则等价；非 scoped 以便折叠弹层内的菜单项同样生效 */
.app-link {
  display: inline-block;
  width: 100%;
  overflow: hidden;
  cursor: pointer;
  text-decoration: none;
  color: inherit;
}
</style>
