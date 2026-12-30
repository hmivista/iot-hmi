<template>
  <el-dialog
    :title="$t('system.issueReport.submit.title')"
    :visible.sync="dialogVisible"
    width="560px"
    append-to-body
    :close-on-click-modal="false"
    custom-class="issue-report-dialog"
    @closed="onClosed"
  >
    <div class="issue-report-body">
      <!-- 问题类型 -->
      <div class="issue-report-field issue-report-field--inline">
        <span class="issue-report-field__label">{{ $t('system.issueReport.submit.reportType') }}</span>
        <el-select v-model="form.reportType" size="small" class="issue-report-type">
          <el-option
            v-for="item in typeOptions"
            :key="item.value"
            :label="$t(item.label)"
            :value="item.value"
          />
        </el-select>
      </div>

      <!-- 问题描述 -->
      <div class="issue-report-field">
        <span class="issue-report-field__label">{{ $t('system.issueReport.submit.description') }}</span>
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="5"
          maxlength="2000"
          show-word-limit
          :placeholder="$t('system.issueReport.submit.descriptionPlaceholder')"
        />
      </div>

      <!-- 附件：最多 3 个，支持拖拽与 Ctrl+V 粘贴截图 -->
      <div class="issue-report-field">
        <span class="issue-report-field__label">{{ $t('system.issueReport.submit.attachments') }}</span>
        <div
          class="issue-report-attach"
          :class="{ 'issue-report-attach--empty': !form.attachments.length }"
          @dragover.prevent
          @drop.prevent="onFileDrop"
        >
          <div v-if="!form.attachments.length" class="issue-report-attach__empty" @click="pickFile">
            <i class="el-icon-upload2 issue-report-attach__empty-icon" />
            <div class="issue-report-attach__empty-title">{{ $t('system.issueReport.submit.dropTitle') }}</div>
            <div class="issue-report-attach__empty-desc">{{ $t('system.issueReport.submit.attachmentHint') }}</div>
          </div>
          <template v-else>
            <div v-for="(file, index) in form.attachments" :key="file.url" class="issue-report-attach__item">
              <div class="issue-report-attach__preview">
                <img
                  v-if="file.isImage && !file.previewFailed"
                  :src="resolvePreview(file.url)"
                  class="issue-report-attach__thumb"
                  alt=""
                  @error="file.previewFailed = true"
                >
                <i v-else class="el-icon-document issue-report-attach__icon" />
              </div>
              <div class="issue-report-attach__meta">
                <span class="issue-report-attach__name" :title="file.name">{{ file.name }}</span>
                <span class="issue-report-attach__size">{{ formatFileSize(file.size) }}</span>
              </div>
              <i
                class="el-icon-close issue-report-attach__remove"
                :title="$t('system.issueReport.submit.removeAttachment')"
                @click.stop="removeAttachment(index)"
              />
            </div>
            <button
              v-if="form.attachments.length < MAX_ATTACHMENT_COUNT"
              type="button"
              class="issue-report-attach__add"
              @click="pickFile"
            >
              <i class="el-icon-plus" />
              <span>{{ $t('system.issueReport.submit.addAttachment') }}</span>
            </button>
            <span v-if="uploading > 0" class="issue-report-attach__uploading">
              <i class="el-icon-loading" /> {{ $t('system.issueReport.submit.uploadingAttachment') }}
            </span>
          </template>
        </div>
        <div class="issue-report-field__hint">{{ $t('system.issueReport.submit.attachmentHint') }}</div>
        <input ref="fileInput" type="file" multiple class="issue-report-file-input" @change="onFilePicked">
      </div>

      <!-- 联系方式 -->
      <div class="issue-report-field issue-report-field--inline">
        <span class="issue-report-field__label">{{ $t('system.issueReport.submit.contact') }}</span>
        <el-input
          v-model="form.contact"
          size="small"
          maxlength="100"
          :placeholder="$t('system.issueReport.submit.contactPlaceholder')"
        />
      </div>

      <!-- 环境信息：只读，随提交自动附带 -->
      <div class="issue-report-env">
        <span class="issue-report-env__title">{{ $t('system.issueReport.detail.environment') }}</span>
        <span class="issue-report-env__text">{{ envSnapshot }}</span>
      </div>
    </div>

    <div slot="footer" class="dialog-footer">
      <el-button size="small" @click="dialogVisible = false">{{ $t('common.action.cancel') }}</el-button>
      <el-button type="primary" size="small" :loading="submitting" @click="submit">
        {{ $t('system.issueReport.submit.submitButton') }}
      </el-button>
    </div>
  </el-dialog>
</template>

<script>
import { addIssueReport, uploadIssueAttachment } from '@/api/system/issueReport'

/** 附件数量上限，与后端 SysIssueReportServiceImpl.MAX_ATTACHMENTS 保持一致 */
const MAX_ATTACHMENT_COUNT = 3

/** 单个附件大小上限：/file/upload 接口限制 5MB，这里必须按接口口径提示 */
const MAX_ATTACHMENT_SIZE = 5 * 1024 * 1024

/** 允许的扩展名，与后端 FileInfoController.ALLOWED_EXTENSIONS 完全一致 */
const ALLOWED_EXTENSIONS = ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'svg', 'pdf']

/** 可作为图片缩略图展示的扩展名 */
const IMAGE_EXTENSIONS = ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'svg']

/** 问题描述长度限制，与后端校验保持一致 */
const MIN_DESCRIPTION_LENGTH = 5
const MAX_DESCRIPTION_LENGTH = 2000

/** 浏览器 UA 入库长度上限，与库表 user_agent varchar(500) 对齐 */
const MAX_USER_AGENT_LENGTH = 500

/** 附件归档分类，仅决定后端落盘目录，后端不校验该值 */
const UPLOAD_CATEGORY = 'feedback'

/** 后端静态资源映射前缀，见 ResourcesConfig：/profile/** -> 上传根目录 */
const RESOURCE_PREFIX = '/profile'

/** 取文件扩展名（小写）；没有扩展名返回空串 */
function getExtension(fileName) {
  const matched = /\.([^.]+)$/.exec(fileName || '')
  return matched ? matched[1].toLowerCase() : ''
}

export default {
  name: 'IssueReportDialog',
  props: {
    visible: {
      type: Boolean,
      default: false
    }
  },
  data() {
    return {
      MAX_ATTACHMENT_COUNT,
      form: {
        reportType: 'bug',
        description: '',
        contact: '',
        attachments: []
      },
      uploading: 0,
      submitting: false,
      envSnapshot: '',
      typeOptions: [
        { value: 'bug', label: 'system.issueReport.type.bug' },
        { value: 'display', label: 'system.issueReport.type.display' },
        { value: 'data', label: 'system.issueReport.type.data' },
        { value: 'perf', label: 'system.issueReport.type.perf' },
        { value: 'other', label: 'system.issueReport.type.other' }
      ]
    }
  },
  computed: {
    dialogVisible: {
      get() {
        return this.visible
      },
      set(val) {
        this.$emit('update:visible', val)
      }
    }
  },
  watch: {
    visible(val) {
      if (val) {
        this.resetForm()
        this.envSnapshot = this.collectEnvSummary()
        /* 现场报错时截图通常已在剪贴板，打开弹窗即可 Ctrl+V；
           先移除再添加，避免重复打开弹窗时挂上多个监听 */
        document.removeEventListener('paste', this.handlePaste)
        document.addEventListener('paste', this.handlePaste)
      }
    }
  },
  beforeDestroy() {
    document.removeEventListener('paste', this.handlePaste)
  },
  methods: {
    /** 弹窗关闭：解除粘贴监听并清空表单 */
    onClosed() {
      document.removeEventListener('paste', this.handlePaste)
      this.resetForm()
      this.envSnapshot = ''
    },

    resetForm() {
      this.form = {
        reportType: 'bug',
        description: '',
        contact: '',
        attachments: []
      }
      this.uploading = 0
      this.submitting = false
      if (this.$refs.fileInput) {
        this.$refs.fileInput.value = ''
      }
    },

    /** 当前页面标题：英文环境优先取菜单英文名，与标签页展示口径一致 */
    currentPageName() {
      const meta = (this.$route && this.$route.meta) || {}
      const isEn = this.$i18n && this.$i18n.locale === 'en'
      return (isEn && meta.menuNameEn) ? meta.menuNameEn : (meta.title || '')
    },

    /** 客户端版本号：环境变量里带 "V" 前缀，入库只留数字部分，列表页统一补 v */
    clientVersion() {
      const raw = process.env.VUE_APP_VERSION || ''
      return raw.replace(/^v/i, '')
    },

    /** 弹窗里展示的环境信息摘要：页面 + 版本 + 分辨率 + 语言 */
    collectEnvSummary() {
      const parts = []
      const pageName = this.currentPageName()
      if (pageName) {
        parts.push(this.$t(pageName))
      }
      const version = this.clientVersion()
      if (version) {
        parts.push('v' + version)
      }
      parts.push(window.screen.width + '×' + window.screen.height)
      if (this.$i18n && this.$i18n.locale) {
        parts.push(this.$i18n.locale)
      }
      return parts.join(' · ')
    },

    /** 附件缩略图地址：入库是 /res/... 相对路径，展示时补上资源前缀 */
    resolvePreview(url) {
      if (!url) {
        return ''
      }
      if (/^https?:\/\//i.test(url)) {
        return url
      }
      if (url.indexOf(RESOURCE_PREFIX + '/') === 0) {
        return (process.env.VUE_APP_BASE_API || '') + url
      }
      return (process.env.VUE_APP_BASE_API || '') + RESOURCE_PREFIX + url
    },

    formatFileSize(size) {
      if (!size || size < 1024) {
        return (size || 0) + ' B'
      }
      if (size < 1024 * 1024) {
        return (size / 1024).toFixed(1) + ' KB'
      }
      return (size / 1024 / 1024).toFixed(1) + ' MB'
    },

    pickFile() {
      if (this.$refs.fileInput) {
        this.$refs.fileInput.click()
      }
    },

    onFilePicked(event) {
      const files = event && event.target ? event.target.files : null
      this.addFiles(files)
      if (event && event.target) {
        event.target.value = ''
      }
    },

    onFileDrop(event) {
      const files = event && event.dataTransfer ? event.dataTransfer.files : null
      this.addFiles(files)
    },

    /** 弹窗打开期间监听粘贴：剪贴板里有文件（截图）才接管，纯文本照常粘进输入框 */
    handlePaste(event) {
      if (!this.visible) {
        return
      }
      const items = (event.clipboardData && event.clipboardData.items) || []
      const files = []
      for (let i = 0; i < items.length; i++) {
        if (items[i].kind === 'file') {
          const file = items[i].getAsFile()
          if (file) {
            files.push(file)
          }
        }
      }
      if (!files.length) {
        return
      }
      /* 阻止默认粘贴：否则截图会以 base64 形式塞进描述框 */
      event.preventDefault()
      this.addFiles(files)
    },

    /** 校验并上传一批文件：类型、体积、数量逐个把关 */
    addFiles(fileList) {
      const list = []
      for (let i = 0; i < (fileList ? fileList.length : 0); i++) {
        list.push(fileList[i])
      }
      if (!list.length) {
        return false
      }

      const accepted = []
      for (let j = 0; j < list.length; j++) {
        const file = list[j]
        const ext = getExtension(file.name)
        if (ALLOWED_EXTENSIONS.indexOf(ext) === -1) {
          this.$modal.msgWarning(this.$t('system.issueReport.submit.attachmentType', { name: file.name }))
          continue
        }
        if (file.size > MAX_ATTACHMENT_SIZE) {
          this.$modal.msgWarning(this.$t('system.issueReport.submit.attachmentSize', { name: file.name }))
          continue
        }
        if (this.form.attachments.length + accepted.length >= MAX_ATTACHMENT_COUNT) {
          this.$modal.msgWarning(this.$t('system.issueReport.submit.attachmentLimit', { max: MAX_ATTACHMENT_COUNT }))
          break
        }
        accepted.push(file)
      }
      if (!accepted.length) {
        return false
      }

      this.uploadFiles(accepted)
      return true
    },

    /** 串行上传：并发上传在弱网下更容易超时，且逐个出结果时列表更直观 */
    uploadFiles(files) {
      const queue = files.slice()

      const uploadNext = () => {
        if (!queue.length) {
          return
        }
        const file = queue.shift()
        const formData = new FormData()
        formData.append('file', file)
        formData.append('category', UPLOAD_CATEGORY)
        this.uploading += 1
        uploadIssueAttachment(formData).then(response => {
          this.uploading = Math.max(0, this.uploading - 1)
          /* 接口返回 data 是 /feedback/日期/文件名，附件统一存成 /res 开头的相对路径 */
          const path = '/res' + (response.data || '')
          this.form.attachments.push({
            url: path,
            name: file.name,
            size: file.size,
            isImage: IMAGE_EXTENSIONS.indexOf(getExtension(file.name)) !== -1,
            previewFailed: false
          })
          uploadNext()
        }).catch(() => {
          this.uploading = Math.max(0, this.uploading - 1)
          uploadNext()
        })
      }

      uploadNext()
    },

    removeAttachment(index) {
      if (index < 0 || index >= this.form.attachments.length) {
        return
      }
      this.form.attachments.splice(index, 1)
    },

    /** 组装提交报文：业务字段 + 环境信息（环境信息与弹窗里的摘要同源） */
    buildPayload() {
      const attachments = this.form.attachments.map(item => item.url)
      const pageName = this.currentPageName()
      const isEn = this.$i18n && this.$i18n.locale === 'en'
      return {
        reportType: this.form.reportType,
        description: (this.form.description || '').trim(),
        contact: (this.form.contact || '').trim() || null,
        attachments: attachments.length ? attachments.join(',') : null,
        pageName: pageName ? this.$t(pageName) : null,
        pageId: null,
        clientVersion: this.clientVersion() || null,
        userAgent: (navigator.userAgent || '').slice(0, MAX_USER_AGENT_LENGTH),
        screen: window.screen.width + '×' + window.screen.height,
        lang: isEn ? 'en' : (this.$i18n && this.$i18n.locale) || null
      }
    },

    /** 提交问题反馈：前端先做一次长度与上传状态校验，业务规则以后端为准 */
    submit() {
      if (this.submitting) {
        return
      }
      const description = (this.form.description || '').trim()
      if (description.length < MIN_DESCRIPTION_LENGTH) {
        this.$modal.msgWarning(this.$t('system.issueReport.submit.descTooShort', { min: MIN_DESCRIPTION_LENGTH }))
        return
      }
      if (description.length > MAX_DESCRIPTION_LENGTH) {
        this.$modal.msgWarning(this.$t('system.issueReport.submit.descTooLong', { max: MAX_DESCRIPTION_LENGTH }))
        return
      }
      if (this.uploading > 0) {
        this.$modal.msgWarning(this.$t('system.issueReport.submit.uploading'))
        return
      }

      this.submitting = true
      addIssueReport(this.buildPayload()).then(() => {
        this.submitting = false
        this.dialogVisible = false
        this.$modal.msgSuccess(this.$t('system.issueReport.submit.success'))
      }).catch(() => {
        this.submitting = false
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.issue-report-body {
  padding: 0 4px;
}

.issue-report-field {
  margin-bottom: 18px;

  &--inline {
    display: flex;
    align-items: center;
    gap: 12px;

    .issue-report-field__label {
      flex: 0 0 auto;
      margin-bottom: 0;
    }

    .issue-report-type {
      width: 180px;
      flex: 0 0 auto;
    }

    .el-input {
      flex: 1;
      min-width: 0;
    }
  }

  &__label {
    display: block;
    margin-bottom: 8px;
    font-size: 13px;
    line-height: 20px;
    color: #606266;
  }

  &__hint {
    margin-top: 6px;
    font-size: 12px;
    line-height: 18px;
    color: #909399;
  }
}

/* 附件区：空态是虚线框，有附件后变成卡片列表 + 添加按钮 */
.issue-report-attach {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  padding: 10px;
  border: 1px solid #dcdfe6;
  border-radius: 6px;
  background: #fafafa;

  &--empty {
    padding: 0;
    border-style: dashed;
    background: transparent;
  }

  &__empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    width: 100%;
    padding: 22px 0;
    cursor: pointer;
    color: #909399;
    transition: color .2s ease;

    &:hover {
      color: var(--color-primary);
    }
  }

  &__empty-icon {
    font-size: 26px;
    margin-bottom: 8px;
  }

  &__empty-title {
    font-size: 13px;
    line-height: 20px;
    margin-bottom: 4px;
  }

  &__empty-desc {
    font-size: 12px;
    line-height: 18px;
  }

  &__item {
    position: relative;
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
    padding: 6px 28px 6px 6px;
    box-sizing: border-box;
    border: 1px solid #ebeef5;
    border-radius: 6px;
    background: #fff;
  }

  &__preview {
    display: flex;
    align-items: center;
    justify-content: center;
    flex: 0 0 auto;
    width: 36px;
    height: 36px;
    overflow: hidden;
    border-radius: 4px;
    background: #f5f7fa;
  }

  &__thumb {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  &__icon {
    font-size: 18px;
    color: #909399;
  }

  &__meta {
    display: flex;
    flex-direction: column;
    flex: 1;
    min-width: 0;
  }

  &__name {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 13px;
    line-height: 18px;
    color: #606266;
  }

  &__size {
    font-size: 12px;
    line-height: 16px;
    color: #909399;
  }

  &__remove {
    position: absolute;
    top: 50%;
    right: 8px;
    transform: translateY(-50%);
    font-size: 14px;
    line-height: 1;
    color: #909399;
    cursor: pointer;
    transition: color .2s ease;

    &:hover {
      color: var(--color-danger);
    }
  }

  &__add {
    display: flex;
    align-items: center;
    gap: 4px;
    height: 30px;
    padding: 0 12px;
    border: 1px dashed #dcdfe6;
    border-radius: 4px;
    background: transparent;
    font-size: 12px;
    color: #606266;
    cursor: pointer;
    transition: all .2s ease;

    &:hover {
      border-color: var(--color-primary);
      color: var(--color-primary);
    }
  }

  &__uploading {
    font-size: 12px;
    color: #909399;
  }
}

.issue-report-file-input {
  display: none;
}

.issue-report-env {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 8px 10px;
  border-radius: 6px;
  background: #f5f7fa;
  font-size: 12px;
  line-height: 18px;

  &__title {
    flex: 0 0 auto;
    color: #909399;
  }

  &__text {
    color: #606266;
    word-break: break-all;
  }
}
</style>
