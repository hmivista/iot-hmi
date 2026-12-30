<template>
  <div class="app-container system-page theme-page">
    <div v-if="showTip" class="page-tip">
      <i class="el-icon-info page-tip__icon" />
      <div class="page-tip__main">
        <div class="page-tip__item">
          <span class="page-tip__tag">主题设置</span>
          <span class="page-tip__text">选择主题方案，保存后将应用到整个系统界面。</span>
        </div>
      </div>
      <i class="el-icon-close page-tip__close" @click="showTip = false" />
    </div>

    <el-card shadow="never" class="theme-card">
      <div slot="header" class="theme-card__header">
        <span>{{ $t('settings.themeScheme') }}</span>
      </div>
      <theme-scheme-picker v-model="themeScheme" preview @change="handlePreviewChange" />
    </el-card>

    <form-footer>
      <el-button v-hasPermi="['system:theme:edit', 'system:brand:edit']" type="primary" size="small" @click="handleSave">{{ $t('common.action.save') }}</el-button>
    </form-footer>
  </div>
</template>

<script>
import ThemeSchemePicker from './components/ThemeSchemePicker'
import { applyThemeScheme, getStoredThemeScheme, saveLayoutSettings } from './utils'

export default {
  name: 'SystemTheme',
  components: {
    ThemeSchemePicker
  },
  data() {
    return {
      showTip: true,
      // 优先使用后端（当前组织）保存的主题，未配置时回退到本地缓存
      themeScheme: this.$store.state.brand.theme || getStoredThemeScheme(),
      savedThemeScheme: this.$store.state.brand.theme || getStoredThemeScheme()
    }
  },
  beforeRouteLeave(to, from, next) {
    if (this.themeScheme !== this.savedThemeScheme) {
      applyThemeScheme(this.savedThemeScheme, false)
    }
    next()
  },
  methods: {
    handlePreviewChange(value) {
      applyThemeScheme(value, false)
    },
    handleSave() {
      const scheme = this.themeScheme
      this.$modal.loading(this.$t('settings.saving'))
      // 主题写入当前组织的配置表（sys.theme.scheme），同时保留本地缓存作为兜底
      this.$store.dispatch('brand/saveBrand', { theme: scheme }).then(() => {
        saveLayoutSettings(this, scheme)
        this.savedThemeScheme = scheme
        this.$modal.closeLoading()
        this.$modal.msgSuccess(this.$t('common.prop.success'))
      }).catch(() => {
        this.$modal.closeLoading()
        this.$modal.msgError(this.$t('common.message.saveFailed'))
      })
    }
  }
}
</script>

<style scoped>
.theme-page {
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
}
.theme-card {
  margin-bottom: 16px;
  border-radius: 8px;
  border-color: #e8eef5;
}
.theme-card ::v-deep .el-card__header {
  display: flex;
  align-items: center;
  padding: 14px 20px;
  min-height: 48px;
  box-sizing: border-box;
}
.theme-card__header {
  font-size: 14px;
  font-weight: 600;
  line-height: 1.2;
  color: #303133;
}
</style>
