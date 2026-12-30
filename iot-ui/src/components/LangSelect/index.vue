<template>
  <el-tooltip :disabled="!isSmallScreen" :content="currentLangText" placement="bottom">
    <el-dropdown
      trigger="hover"
      :show-timeout="120"
      :hide-timeout="120"
      ref="langDropdown"
      class="international"
      @visible-change="markNavbarPopper"
      @command="handleSetLanguage"
    >
      <div class="lang-display">
        <svg-icon class-name="international-icon" icon-class="language" />
        <span class="lang-text">{{ currentLangText }}</span>
      </div>
      <el-dropdown-menu slot="dropdown">
        <el-dropdown-item :disabled="language==='zh'" command="zh">
          简体中文
        </el-dropdown-item>
        <el-dropdown-item :disabled="language==='zh-TW'" command="zh-TW">
          繁體中文
        </el-dropdown-item>
        <el-dropdown-item :disabled="language==='en'" command="en">
          English
        </el-dropdown-item>
      </el-dropdown-menu>
    </el-dropdown>
  </el-tooltip>
</template>

<script>
import Cookies from 'js-cookie'

export default {
  data() {
    return {
      isSmallScreen: false
    }
  },
  mounted() {
    this.checkScreenSize()
    window.addEventListener('resize', this.checkScreenSize)
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.checkScreenSize)
  },
  computed: {
    language() {
      return this.$store.getters.language || 'zh'
    },
    currentLangText() {
      // 语言名各自用本语言写法（与主流产品惯例一致）：简体中文 / 繁體中文 / English
      const labels = { zh: '简体中文', 'zh-TW': '繁體中文', en: 'English' }
      return labels[this.language] || '简体中文'
    }
  },
  methods: {
    // 弹层挂到 body 上，scoped 样式管不到；展开时补一个标识类，供全局样式上收间距
    markNavbarPopper(visible) {
      if (!visible) return
      const dd = this.$refs.langDropdown
      const el = dd && dd.popperElm
      if (el) el.classList.add('navbar-dropdown')
    },
    checkScreenSize() {
      this.isSmallScreen = window.innerWidth <= 768
    },
    handleSetLanguage(lang) {
      if (lang === this.language) return
      this.$confirm(this.$t('navbar.langSwitchTip'), this.$t('navbar.langSwitchTitle'), {
        confirmButtonText: this.$t('common.action.ok'),
        cancelButtonText: this.$t('common.action.cancel'),
        type: 'warning',
        closeOnClickModal: false
      }).then(() => {
        this.$store.dispatch('app/setLanguage', lang)
        this.$message({
          message: this.$t('navbar.langSwitchSuccess'),
          type: 'success'
        })
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
.international {
  display: flex;
  align-items: center;
}

.lang-display {
  display: flex;
  align-items: center;
  gap: 6px;
}

.international-icon {
  /* 与相邻的主题/锁屏/帮助图标同尺寸（right-menu-item 的 18px），
     地球是实心图形，18px 下与这些描边图标看着齐平，不会偏小 */
  font-size: 18px;
  cursor: pointer;
}

.lang-text {
  font-size: 13px;
  color: var(--base-navbar-text-color);
  white-space: nowrap;
  transition: color .2s ease;
}

/* 悬浮只换前景色，与顶栏其它菜单项一致 */
.international:hover .lang-text {
  color: var(--color-primary);
}

@media screen and (max-width: 768px) {
  .lang-text {
    display: none;
  }
}
</style>
