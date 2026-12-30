<template>
  <el-drawer size="280px" :visible="showSettings" :with-header="false" :append-to-body="true" :before-close="closeSetting" :lock-scroll="false">
    <div class="drawer-container">
      <div>
        <div class="setting-drawer-content">
          <div class="setting-drawer-title">
            <h3 class="drawer-title">{{ $t('settings.themeScheme') }}</h3>
          </div>
          <theme-scheme-picker v-model="themeScheme" preview class="drawer-theme-picker" />
        </div>

        <el-divider/>

        <h3 class="drawer-title">{{ $t('settings.title') }}</h3>

        <div class="drawer-item">
          <span>{{ $t('settings.sidebarLogo') }}</span>
          <el-switch v-model="sidebarLogo" class="drawer-switch" />
        </div>
        <el-divider/>
        <el-button size="small" type="primary" plain icon="el-icon-document-add" @click="saveSetting">{{ $t('common.action.saveConfig') }}</el-button>
        <el-button size="small" plain icon="el-icon-right" @click="openThemePage">{{ $t('settings.openThemePage') }}</el-button>
      </div>
    </div>
  </el-drawer>
</template>

<script>
import ThemeSchemePicker from '@/views/system/theme/components/ThemeSchemePicker'
import { applyThemeScheme, getStoredThemeScheme, saveLayoutSettings } from '@/views/system/theme/utils'

export default {
  components: {
    ThemeSchemePicker
  },
  expose: ['openSetting'],
  data() {
    return {
      themeScheme: getStoredThemeScheme(),
      originalThemeScheme: getStoredThemeScheme(),
      showSettings: false
    }
  },
  computed: {
    sidebarLogo: {
      get() {
        return this.$store.state.settings.sidebarLogo
      },
      set(val) {
        this.$store.dispatch('settings/changeSetting', {
          key: 'sidebarLogo',
          value: val
        })
      }
    }
  },
  methods: {
    openSetting() {
      this.themeScheme = getStoredThemeScheme()
      this.originalThemeScheme = this.themeScheme
      this.showSettings = true
    },
    closeSetting() {
      this.showSettings = false
      if (this.themeScheme !== this.originalThemeScheme) {
        applyThemeScheme(this.originalThemeScheme, false)
        this.themeScheme = this.originalThemeScheme
      }
    },
    saveSetting() {
      this.$modal.loading(this.$t('settings.saving'))
      saveLayoutSettings(this, this.themeScheme)
      this.originalThemeScheme = this.themeScheme
      setTimeout(this.$modal.closeLoading, 1000)
    },
    openThemePage() {
      this.showSettings = false
      this.$router.push('/enterprise/theme')
    }
  }
}
</script>

<style lang="scss" scoped>
.setting-drawer-content {
  .setting-drawer-title {
    margin-bottom: 12px;
    color: rgba(0, 0, 0, .85);
    font-size: 14px;
    line-height: 22px;
    font-weight: bold;
  }
}

.drawer-container {
  padding: 20px;
  font-size: 14px;
  line-height: 1.5;
  word-wrap: break-word;

  .drawer-title {
    margin-bottom: 12px;
    color: rgba(0, 0, 0, .85);
    font-size: 14px;
    line-height: 22px;
  }

  .drawer-item {
    color: rgba(0, 0, 0, .65);
    font-size: 14px;
    padding: 12px 0;
  }

  .drawer-switch {
    float: right
  }
}

.drawer-theme-picker ::v-deep .theme-scheme-wrap {
  grid-template-columns: 1fr;
}
</style>
