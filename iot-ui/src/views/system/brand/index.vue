<template>
  <div class="app-container system-page brand-page">
    <div v-if="showTip" class="page-tip">
      <i class="el-icon-info page-tip__icon" />
      <div class="page-tip__main">
        <div class="page-tip__item">
          <span class="page-tip__tag">{{ $t('system.brand.title') }}</span>
          <span class="page-tip__text">{{ $t('system.brand.pageTip') }}</span>
        </div>
      </div>
      <i class="el-icon-close page-tip__close" @click="showTip = false" />
    </div>

    <!-- 与「主题设置」同一套卡片语言：8px 圆角 + #e8eef5 描边 + 14px 卡片标题 -->
    <el-card shadow="never" class="brand-card">
      <div slot="header" class="brand-card__header">{{ $t('system.brand.groupAppearance') }}</div>

      <div class="brand-row">
        <div class="brand-row__main">
          <div class="brand-row__label">{{ $t('system.brand.identity') }}</div>
          <div class="brand-row__desc">{{ $t('system.brand.identityDesc') }}</div>
        </div>
        <div class="brand-row__value">
          <img v-if="brandLogo" :src="brandLogo" class="brand-row__logo" :style="rowLogoStyle" alt="logo" />
          <i v-else class="el-icon-picture-outline brand-row__logo is-empty" />
          <span class="brand-row__text">{{ brandTitle }}</span>
        </div>
        <div class="brand-row__action">
          <el-button type="primary" plain size="mini" @click="openIdentity">{{ $t('system.brand.setting') }}</el-button>
        </div>
      </div>

      <div class="brand-row">
        <div class="brand-row__main">
          <div class="brand-row__label">{{ $t('system.brand.showLogo') }}</div>
          <div class="brand-row__desc">{{ $t('system.brand.showLogoDesc') }}</div>
        </div>
        <div class="brand-row__value"></div>
        <div class="brand-row__action">
          <el-switch v-model="showLogo" :loading="showLogoSaving" @change="handleShowLogoChange" />
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="brand-card">
      <div slot="header" class="brand-card__header">{{ $t('system.brand.groupTheme') }}</div>

      <div class="brand-row">
        <div class="brand-row__main">
          <div class="brand-row__label">{{ $t('system.brand.theme') }}</div>
          <div class="brand-row__desc">{{ $t('system.brand.themeDesc') }}</div>
        </div>
        <div class="brand-row__value">
          <span class="brand-row__text">{{ themeLabel }}</span>
        </div>
        <div class="brand-row__action">
          <el-button type="primary" plain size="mini" @click="goTheme">{{ $t('system.brand.setting') }}</el-button>
        </div>
      </div>
    </el-card>

    <!-- 控制台标识 -->
    <el-dialog :title="$t('system.brand.identity')" :visible.sync="identityOpen" width="600px" append-to-body>
      <el-form ref="identityForm" :model="form" :rules="rules" label-width="auto" size="small">
        <el-form-item :label="$t('system.brand.logo')">
          <div class="logo-uploader">
            <div class="logo-uploader__preview" :class="{ 'is-empty': !form.logo }">
              <img v-if="form.logo" :src="form.logo" alt="logo" />
              <i v-else class="el-icon-picture-outline" />
            </div>
            <div class="logo-uploader__actions">
              <el-upload
                :action="uploadUrl"
                :headers="uploadHeaders"
                :show-file-list="false"
                :before-upload="beforeUpload"
                :on-success="handleUploadSuccess"
                :on-error="handleUploadError"
                accept="image/png,image/jpeg,image/svg+xml"
              >
                <el-button size="mini" icon="el-icon-upload2">{{ $t('system.brand.uploadLogo') }}</el-button>
              </el-upload>
              <el-button v-if="form.logo" size="mini" type="text" icon="el-icon-delete" @click="form.logo = ''">
                {{ $t('common.action.delete') }}
              </el-button>
              <div class="logo-uploader__tip">{{ $t('system.brand.logoTip') }}</div>
              <div v-if="formLogoMeta" class="logo-uploader__meta">{{ formLogoMeta }}</div>
            </div>
          </div>
        </el-form-item>
        <el-form-item :label="$t('system.brand.consoleName')" prop="title">
          <el-input v-model="form.title" maxlength="20" show-word-limit :placeholder="$t('system.brand.consoleNamePlaceholder')" />
          <div class="form-tip">{{ $t('system.brand.consoleNameTip') }}</div>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="saving" @click="submitIdentity">{{ $t('common.action.ok') }}</el-button>
        <el-button @click="identityOpen = false">{{ $t('common.action.cancel') }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { getToken } from '@/utils/auth'
import { THEME_SCHEMES } from '@/views/system/theme/utils'
import { readImageSize, fitBox } from '@/utils/imageSize'

export default {
  name: 'SystemBrand',
  data() {
    return {
      showTip: true,
      identityOpen: false,
      saving: false,
      showLogoSaving: false,
      // 列表行 logo 的宽高比 / 弹窗里当前图片的实际尺寸，用于按原比例展示
      rowLogoRatio: 0,
      formLogoSize: null,
      form: {
        title: '',
        logo: ''
      },
      rules: {
        title: [
          { required: true, message: this.$t('system.brand.consoleNameRequired'), trigger: 'blur' }
        ]
      },
      uploadUrl: process.env.VUE_APP_BASE_API + '/common/upload'
    }
  },
  computed: {
    brandTitle() {
      return this.$store.state.brand.title
    },
    brandLogo() {
      return this.$store.state.brand.logo
    },
    // 显示控制台 logo：读 store，改的时候先更新本地让侧边栏立即响应
    showLogo: {
      get() {
        return (this.$store.state.brand.showLogo || 'true') !== 'false'
      },
      set(val) {
        this.$store.commit('brand/SET_BRAND', { showLogo: val ? 'true' : 'false' })
      }
    },
    uploadHeaders() {
      return { Authorization: 'Bearer ' + getToken() }
    },
    // 列表行：高固定 22px，宽度按原图比例展开，最宽 66px（横版 logo 不再被压成方块）
    rowLogoStyle() {
      const box = fitBox(this.rowLogoRatio, 66, 22, 15)
      return { width: box.width + 'px', height: box.height + 'px' }
    },
    // 弹窗里显示“实际像素 · 宽高比”，让用户知道这张图会被怎么摆
    formLogoMeta() {
      const size = this.formLogoSize
      if (!size || !size.ratio) return ''
      return size.width + ' × ' + size.height + ' px · ' + this.formatRatio(size.ratio)
    },
    themeLabel() {
      const current = this.$store.state.brand.theme || 'light'
      const scheme = THEME_SCHEMES.find(item => item.value === current)
      return scheme ? this.$t(scheme.labelKey) : current
    },
  },
  watch: {
    brandLogo: {
      immediate: true,
      handler(val) {
        this.loadRowLogoRatio(val)
      }
    },
    'form.logo'(val) {
      this.measureFormLogo(val)
    }
  },
  methods: {
    // 列表行 logo 的比例：换图后重新量，作为自适应宽度依据
    loadRowLogoRatio(src) {
      readImageSize(src).then(size => {
        this.rowLogoRatio = size && size.ratio > 0 ? size.ratio : 0
      })
    },
    measureFormLogo(src) {
      if (!src) {
        this.formLogoSize = null
        return
      }
      readImageSize(src).then(size => {
        this.formLogoSize = size
      })
    },
    // 宽高比取整数形式，如 4:1、1:1
    formatRatio(ratio) {
      if (!ratio) return ''
      if (Math.abs(ratio - 1) < 0.02) return '1:1'
      if (ratio >= 1) return Math.round(ratio * 10) / 10 + ':1'
      return '1:' + Math.round((1 / ratio) * 10) / 10
    },
    openIdentity() {
      this.form = {
        title: this.brandTitle || '',
        logo: this.brandLogo || ''
      }
      this.identityOpen = true
      this.measureFormLogo(this.form.logo)
      this.$nextTick(() => {
        this.$refs.identityForm && this.$refs.identityForm.clearValidate()
      })
    },
    handleShowLogoChange(val) {
      this.showLogoSaving = true
      this.$store.dispatch('brand/saveBrand', { showLogo: val ? 'true' : 'false' }).then(() => {
        this.showLogoSaving = false
        this.$modal.msgSuccess(this.$t('common.prop.success'))
      }).catch(() => {
        // 保存失败要把界面改回去，避免显示与配置表不一致
        this.showLogo = !val
        this.showLogoSaving = false
        this.$modal.msgError(this.$t('common.message.saveFailed'))
      })
    },
    goTheme() {
      // 主题统一在“主题设置”页配置，那里保存后会写回当前组织的配置表
      this.$router.push('/enterprise/theme')
    },
    beforeUpload(file) {
      const isImage = ['image/png', 'image/jpeg', 'image/svg+xml'].indexOf(file.type) !== -1
      if (!isImage) {
        this.$modal.msgError(this.$t('system.brand.logoTypeError'))
        return false
      }
      if (file.size / 1024 / 1024 > 2) {
        this.$modal.msgError(this.$t('system.brand.logoSizeError'))
        return false
      }
      return true
    },
    handleUploadSuccess(res) {
      if (res && res.code === 200 && res.url) {
        this.form.logo = res.url
      } else {
        this.$modal.msgError((res && res.msg) || this.$t('common.message.saveFailed'))
      }
    },
    handleUploadError() {
      this.$modal.msgError(this.$t('common.message.saveFailed'))
    },
    submitIdentity() {
      this.$refs.identityForm.validate(valid => {
        if (!valid) return
        this.saving = true
        this.$store.dispatch('brand/saveBrand', {
          title: this.form.title,
          logo: this.form.logo
        }).then(() => {
          this.saving = false
          this.identityOpen = false
          // 品牌名改完后同步刷新浏览器标题
          this.$store.dispatch('settings/setTitle', this.$route.meta && this.$route.meta.title)
          this.$modal.msgSuccess(this.$t('common.prop.success'))
        }).catch(() => {
          this.saving = false
          this.$modal.msgError(this.$t('common.message.saveFailed'))
        })
      })
    }
  }
}
</script>

<style scoped lang="scss">
.brand-page {
  // 卡片语言对齐「主题设置」：8px 圆角、#e8eef5 描边、14px 卡片标题
  .brand-card {
    margin-bottom: 16px;
    border-radius: 8px;
    border-color: #e8eef5;

    ::v-deep .el-card__header {
      display: flex;
      align-items: center;
      padding: 14px 20px;
      min-height: 48px;
      box-sizing: border-box;
      border-bottom: 1px solid #f0f2f5;
    }
  }

  .brand-card__header {
    font-size: 14px;
    font-weight: 600;
    line-height: 1.2;
    color: #303133;
  }

  /* 一行一项：说明占满剩余宽度；当前值列固定宽右对齐；操作列固定宽右对齐。
     三列定宽后各行的值和按钮都落在同一条竖线上，不会一段宽一段窄 */
  .brand-row {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 300px 96px;
    align-items: center;
    gap: 16px;
    min-height: 64px;
    padding: 12px 20px;
    box-sizing: border-box;

    & + .brand-row {
      border-top: 1px solid #f0f2f5;
    }

    &__main {
      min-width: 0;
    }

    &__label {
      font-size: 14px;
      font-weight: 500;
      color: #303133;
      line-height: 20px;
    }

    &__desc {
      margin-top: 4px;
      font-size: 12px;
      color: #909399;
      line-height: 17px;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    &__value {
      display: flex;
      align-items: center;
      justify-content: flex-end;
      gap: 8px;
      min-width: 0;
    }

    &__logo {
      flex: 0 0 auto;
      min-width: 16px;
      border-radius: 4px;
      object-fit: contain;
      background: #f5f7fa;
      box-sizing: border-box;

      &.is-empty {
        width: 24px;
        height: 24px;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 13px;
        color: #c0c4cc;
        border: 1px dashed #dcdfe6;
      }
    }

    &__text {
      font-size: 13px;
      color: #606266;
      text-align: right;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    &__action {
      display: flex;
      align-items: center;
      justify-content: flex-end;
    }
  }
}

/* 中等宽度：说明文字先让位，保证值 / 按钮仍有固定列 */
@media (max-width: 1180px) {
  .brand-page .brand-row {
    grid-template-columns: minmax(0, 1fr) auto 88px;
  }

  .brand-page .brand-row__desc {
    display: none;
  }
}

/* 手机：值列隐藏，只留标题 + 操作 */
@media (max-width: 768px) {
  .brand-page .brand-row {
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 12px;
    padding: 14px 16px;
  }

  .brand-page .brand-row__value {
    display: none;
  }
}

/* 弹窗内容：el-dialog append-to-body，元素不在 .brand-page 内，样式不能挂在该类下面 */
.logo-uploader {
  display: flex;
  align-items: flex-start;
  gap: 16px;

  &__preview {
    display: flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: center;
    // 方图就是 70×70；横版长图按比例横向撑开，最多 184px，不压缩变形
    height: 70px;
    min-width: 70px;
    max-width: 184px;
    padding: 8px;
    box-sizing: border-box;
    border: 1px dashed #dcdfe6;
    border-radius: 6px;
    background: #fafcff;
    overflow: hidden;
    transition: border-color 0.16s ease;

    &:hover {
      border-color: var(--color-primary, #0267d4);
    }

    img {
      display: block;
      width: auto;
      height: 100%;
      max-width: 100%;
      object-fit: contain;
    }

    i {
      font-size: 24px;
      color: #c0c4cc;
    }
  }

  &__actions {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 6px;
    min-width: 0;
    padding-top: 2px;
  }

  &__tip {
    font-size: 12px;
    color: #a8abb2;
    line-height: 1.5;
  }

  &__meta {
    font-size: 12px;
    color: #909399;
    line-height: 1.5;
  }
}

.form-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #a8abb2;
  line-height: 1.6;
}
</style>
