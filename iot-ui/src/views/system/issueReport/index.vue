<template>
  <div class="app-container system-page issue-report-page">
    <div class="search-section">
      <el-form :inline="true" :model="queryParams" size="small" class="search-form" @submit.native.prevent>
        <el-form-item>
          <el-select v-model="queryParams.reportType" :placeholder="$t('system.issueReport.type.label')" clearable style="width: 130px">
            <el-option
              v-for="item in typeOptions"
              :key="item.value"
              :label="$t(item.label)"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-select v-model="queryParams.status" :placeholder="$t('system.issueReport.status.label')" clearable style="width: 120px">
            <el-option :label="$t('system.issueReport.status.pending')" value="0" />
            <el-option :label="$t('system.issueReport.status.handled')" value="1" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-input
            v-model="queryParams.description"
            :placeholder="$t('system.issueReport.search.keyword')"
            clearable
            style="width: 180px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item>
          <el-input
            v-model="queryParams.createBy"
            :placeholder="$t('system.issueReport.search.submitter')"
            clearable
            style="width: 140px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item>
          <el-date-picker
            v-model="dateRange"
            :start-placeholder="$t('common.form.startDate')"
            :end-placeholder="$t('common.form.endDate')"
            type="daterange"
            value-format="yyyy-MM-dd"
            style="width: 240px"
            unlink-panels
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('common.action.query') }}</el-button>
          <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">{{ $t('common.action.reset') }}</el-button>
        </el-form-item>
      </el-form>
      <div class="search-actions">
        <el-button
          type="danger"
          plain
          size="mini"
          icon="el-icon-delete"
          :disabled="!multipleSelection.length"
          v-hasPermi="['system:issueReport:remove']"
          @click="handleDelete()"
        >{{ $t('common.action.delete') }}</el-button>
      </div>
    </div>

    <el-table
      v-loading="loading"
      :data="reportList"
      row-key="id"
      @selection-change="handleSelectionChange"
      @row-dblclick="openDetail"
    >
      <el-table-column type="selection" width="46" align="center" />
      <el-table-column :label="$t('system.issueReport.table.type')" prop="reportType" width="110">
        <template slot-scope="scope">
          <el-tag :type="typeTagType(scope.row.reportType)" size="mini" effect="plain">
            {{ typeLabel(scope.row.reportType) }}
          </el-tag>
        </template>
      </el-table-column>
      <!-- 问题描述：内容通常一两句话，给固定 320 就够；不再当弹性列吃掉整行剩余空间 -->
      <el-table-column :label="$t('system.issueReport.table.description')" prop="description" width="320" show-overflow-tooltip />
      <!-- 所在页面：页面名偏长（如“BKH生产系统-原料罐区”），改由它吸收表格剩余宽度 -->
      <el-table-column :label="$t('system.issueReport.table.pageName')" prop="pageName" min-width="200" show-overflow-tooltip>
        <template slot-scope="scope">
          <span>{{ scope.row.pageName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('system.issueReport.table.submitter')" prop="createBy" width="130" show-overflow-tooltip>
        <template slot-scope="scope">
          <span>{{ scope.row.createBy || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('system.issueReport.table.createTime')" prop="createTime" width="160">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('system.issueReport.table.status')" prop="status" width="100">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status === '1' ? 'success' : 'warning'" size="mini" effect="plain">
            {{ scope.row.status === '1' ? $t('system.issueReport.status.handled') : $t('system.issueReport.status.pending') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="$t('common.prop.action')" align="left" width="190" fixed="right">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-view" @click.stop="openDetail(scope.row)">{{ $t('common.prop.detail') }}</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            v-hasPermi="['system:issueReport:edit']"
            @click.stop="openHandle(scope.row)"
          >{{ $t('system.issueReport.action.handle') }}</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            class="danger-text-btn"
            v-hasPermi="['system:issueReport:remove']"
            @click.stop="handleDelete(scope.row)"
          >{{ $t('common.action.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 反馈详情 -->
    <el-dialog
      :title="$t('system.issueReport.detail.title')"
      :visible.sync="detailOpen"
      width="640px"
      append-to-body
      class="iot-form-dialog"
    >
      <div v-if="detail" class="issue-detail">
        <div class="issue-detail__row">
          <span class="issue-detail__label">{{ $t('system.issueReport.table.type') }}</span>
          <el-tag :type="typeTagType(detail.reportType)" size="mini" effect="plain">{{ typeLabel(detail.reportType) }}</el-tag>
        </div>
        <div class="issue-detail__row issue-detail__row--block">
          <span class="issue-detail__label">{{ $t('system.issueReport.table.description') }}</span>
          <div class="issue-detail__text">{{ detail.description }}</div>
        </div>
        <div v-if="detailAttachments.length" class="issue-detail__row issue-detail__row--block">
          <span class="issue-detail__label">{{ $t('system.issueReport.detail.attachments') }}</span>
          <div class="issue-detail__attachments">
            <template v-for="(file, index) in detailAttachments">
              <el-image
                v-if="isImage(file)"
                :key="'image-' + index"
                class="issue-attachment issue-attachment--image"
                :src="resolveAssetUrl(file)"
                :preview-src-list="detailImageUrls"
                fit="cover"
                :title="fileName(file)"
              >
                <div slot="error" class="issue-attachment__placeholder">
                  <i class="el-icon-picture-outline" />
                </div>
              </el-image>
              <a
                v-else
                :key="'file-' + index"
                class="issue-attachment issue-attachment--file"
                :href="resolveAssetUrl(file)"
                :title="fileName(file)"
                target="_blank"
                rel="noopener noreferrer"
              >
                <i class="el-icon-document" />
                <span class="issue-attachment__name">{{ fileName(file) }}</span>
              </a>
            </template>
          </div>
        </div>
        <div class="issue-detail__row">
          <span class="issue-detail__label">{{ $t('system.issueReport.detail.contact') }}</span>
          <span class="issue-detail__value">{{ detail.contact || '-' }}</span>
        </div>
        <div class="issue-detail__row">
          <span class="issue-detail__label">{{ $t('system.issueReport.table.pageName') }}</span>
          <span class="issue-detail__value">{{ pageLabel(detail) }}</span>
        </div>
        <div class="issue-detail__row">
          <span class="issue-detail__label">{{ $t('system.issueReport.detail.environment') }}</span>
          <span class="issue-detail__value">{{ environmentLabel(detail) }}</span>
        </div>
        <div class="issue-detail__row">
          <span class="issue-detail__label">{{ $t('system.issueReport.table.submitter') }}</span>
          <span class="issue-detail__value">{{ detail.createBy || '-' }} · {{ parseTime(detail.createTime) }}</span>
        </div>
        <div class="issue-detail__row">
          <span class="issue-detail__label">{{ $t('system.issueReport.table.status') }}</span>
          <el-tag :type="detail.status === '1' ? 'success' : 'warning'" size="mini" effect="plain">
            {{ detail.status === '1' ? $t('system.issueReport.status.handled') : $t('system.issueReport.status.pending') }}
          </el-tag>
        </div>
        <div v-if="detail.handleRemark" class="issue-detail__row issue-detail__row--block">
          <span class="issue-detail__label">{{ $t('system.issueReport.form.handleRemark') }}</span>
          <div class="issue-detail__text">{{ detail.handleRemark }}</div>
        </div>
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button size="small" @click="detailOpen = false">{{ $t('common.action.close') }}</el-button>
      </div>
    </el-dialog>

    <!-- 处理反馈 -->
    <el-dialog
      :title="$t('system.issueReport.handle.title')"
      :visible.sync="handleOpen"
      width="520px"
      append-to-body
      :close-on-click-modal="false"
      class="iot-form-dialog"
    >
      <el-form ref="handleForm" :model="handleForm" :rules="handleRules" label-width="auto" size="small" class="dialog-form">
        <el-form-item :label="$t('system.issueReport.form.status')" prop="status">
          <el-radio-group v-model="handleForm.status">
            <el-radio label="0">{{ $t('system.issueReport.status.pending') }}</el-radio>
            <el-radio label="1">{{ $t('system.issueReport.status.handled') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="$t('system.issueReport.form.handleRemark')" prop="handleRemark">
          <el-input
            v-model="handleForm.handleRemark"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            :placeholder="$t('system.issueReport.form.handleRemarkPlaceholder')"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button size="small" @click="handleOpen = false">{{ $t('common.action.cancel') }}</el-button>
        <el-button type="primary" size="small" :loading="handleLoading" @click="submitHandle">{{ $t('common.action.ok') }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listIssueReport, getIssueReport, updateIssueReport, delIssueReport } from '@/api/system/issueReport'

/**
 * 附件地址由后端上传接口返回，形如 /res/feedback/2026...png（数据库只存相对路径）。
 * 浏览器访问需按「接口前缀 + /profile + 相对路径」拼接；带协议的地址原样返回。
 */
const ASSET_BASE = process.env.VUE_APP_BASE_API || ''
/** 后端静态资源映射前缀，见 ResourcesConfig：/profile/** -> 上传根目录 */
const RESOURCE_PREFIX = '/profile'

export default {
  name: 'IssueReport',
  data() {
    return {
      loading: false,
      reportList: [],
      total: 0,
      dateRange: [],
      multipleSelection: [],
      detailOpen: false,
      detail: null,
      handleOpen: false,
      handleLoading: false,
      handleForm: {
        id: null,
        status: '0',
        handleRemark: ''
      },
      handleRules: {
        status: [{ required: true, message: '请选择处理状态', trigger: 'change' }]
      },
      typeOptions: [
        { value: 'bug', label: 'system.issueReport.type.bug' },
        { value: 'display', label: 'system.issueReport.type.display' },
        { value: 'data', label: 'system.issueReport.type.data' },
        { value: 'perf', label: 'system.issueReport.type.perf' },
        { value: 'other', label: 'system.issueReport.type.other' }
      ],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        reportType: null,
        status: null,
        description: null,
        createBy: null
      }
    }
  },
  computed: {
    detailAttachments() {
      if (!this.detail || !this.detail.attachments) {
        return []
      }
      return this.detail.attachments
        .split(',')
        .map(item => item.trim())
        .filter(item => !!item)
    },
    /** 图片附件的大图预览列表，顺序与附件展示一致 */
    detailImageUrls() {
      return this.detailAttachments.filter(item => this.isImage(item)).map(item => this.resolveAssetUrl(item))
    }
  },
  created() {
    this.getList()
  },
  methods: {
    getList() {
      this.loading = true
      listIssueReport(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.reportList = response.rows || []
        this.total = response.total || 0
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.dateRange = []
      this.queryParams.reportType = null
      this.queryParams.status = null
      this.queryParams.description = null
      this.queryParams.createBy = null
      this.handleQuery()
    },
    handleSelectionChange(selection) {
      this.multipleSelection = selection
    },
    openDetail(row) {
      getIssueReport(row.id).then(response => {
        this.detail = response.data
        this.detailOpen = true
      })
    },
    openHandle(row) {
      this.handleForm = {
        id: row.id,
        status: row.status === '1' ? '1' : '0',
        handleRemark: row.handleRemark || ''
      }
      this.handleOpen = true
      this.$nextTick(() => {
        this.$refs.handleForm && this.$refs.handleForm.clearValidate()
      })
    },
    submitHandle() {
      const form = this.$refs.handleForm
      /* 弹窗刚打开、表单还没渲染时不取校验，避免 refs 为空时报错 */
      if (!form) {
        return
      }
      form.validate(valid => {
        if (!valid) {
          return
        }
        this.handleLoading = true
        updateIssueReport(this.handleForm).then(() => {
          this.handleLoading = false
          this.handleOpen = false
          this.$modal.msgSuccess(this.$t('system.issueReport.msg.handleSuccess'))
          this.getList()
        }).catch(() => {
          this.handleLoading = false
        })
      })
    },
    handleDelete(row) {
      const ids = row ? [row.id] : this.multipleSelection.map(item => item.id)
      if (!ids.length) {
        return
      }
      this.$modal.confirm(this.$t('system.issueReport.msg.deleteConfirm')).then(() => {
        return delIssueReport(ids.join(','))
      }).then(() => {
        this.$modal.msgSuccess(this.$t('common.prop.success'))
        this.getList()
      }).catch(() => {})
    },
    typeLabel(value) {
      const matched = this.typeOptions.find(item => item.value === value)
      return matched ? this.$t(matched.label) : value || '-'
    },
    typeTagType(value) {
      const map = { bug: 'danger', display: 'warning', data: 'warning', perf: 'info', other: 'info' }
      return map[value] || 'info'
    },
    resolveAssetUrl(path) {
      if (!path) {
        return ''
      }
      if (/^https?:\/\//i.test(path)) {
        return path
      }
      /* 已带 /profile 前缀的地址不再重复拼接 */
      if (path.indexOf(RESOURCE_PREFIX + '/') === 0) {
        return ASSET_BASE + path
      }
      return ASSET_BASE + RESOURCE_PREFIX + path
    },
    isImage(path) {
      return /\.(png|jpe?g|gif|bmp|webp)$/i.test(path)
    },
    fileName(path) {
      const clean = path.split('?')[0]
      const segments = clean.split('/')
      return segments[segments.length - 1] || path
    },
    pageLabel(item) {
      if (!item.pageName) {
        return '-'
      }
      return item.pageId ? `${item.pageName}（ID ${item.pageId}）` : item.pageName
    },
    environmentLabel(item) {
      const parts = []
      if (item.clientVersion) {
        parts.push(`v${item.clientVersion}`)
      }
      if (item.screen) {
        parts.push(item.screen)
      }
      if (item.lang) {
        parts.push(item.lang)
      }
      if (item.userAgent) {
        parts.push(item.userAgent)
      }
      return parts.join(' · ') || '-'
    }
  }
}
</script>

<style scoped lang="scss">
.issue-detail__row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px dashed #eef2f7;
  font-size: 13px;

  &:last-child {
    border-bottom: none;
  }
}

.issue-detail__row--block {
  align-items: flex-start;
}

.issue-detail__label {
  flex: 0 0 76px;
  color: #8a94a6;
}

.issue-detail__value {
  flex: 1;
  color: #1f2733;
  word-break: break-all;
}

.issue-detail__text {
  flex: 1;
  color: #1f2733;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.7;
}

.issue-detail__attachments {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.issue-attachment {
  width: 96px;
  height: 72px;
  border: 1px solid #e4ebf3;
  border-radius: 8px;
  background-color: #f7f9fc;
  overflow: hidden;
  cursor: pointer;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.issue-attachment:hover {
  border-color: #1f6feb;
  box-shadow: 0 2px 8px rgba(31, 111, 235, 0.16);
}

.issue-attachment--image ::v-deep .el-image__inner {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.2s ease;
}

.issue-attachment--image:hover ::v-deep .el-image__inner {
  transform: scale(1.04);
}

.issue-attachment--file {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 5px;
  padding: 6px;
  text-decoration: none;
}

.issue-attachment--file i {
  font-size: 22px;
  color: #93a1b0;
  transition: color 0.15s ease;
}

.issue-attachment__name {
  max-width: 100%;
  font-size: 11px;
  line-height: 1.3;
  color: #5a6b7d;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.15s ease;
}

.issue-attachment--file:hover i,
.issue-attachment--file:hover .issue-attachment__name {
  color: #1f6feb;
}

.issue-attachment__placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  font-size: 20px;
  color: #b6c2cf;
}

.danger-text-btn {
  color: #f56c6c;
}
</style>
