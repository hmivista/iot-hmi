<template>
  <div class="app-container system-page">
        <div class="search-section">
      <el-form :model="queryParams" ref="queryForm" class="search-form" size="small" :inline="true">

      <el-form-item prop="configName">
        <el-input
          v-model="queryParams.configName"
          :placeholder="$t('common.form.placeholder') + $t('system.config.configName')"
          clearable
          style="width: 160px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item prop="configKey">
        <el-input
          v-model="queryParams.configKey"
          :placeholder="$t('common.form.placeholder') + $t('system.config.configKey')"
          clearable
          style="width: 160px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item prop="configType">
        <el-select v-model="queryParams.configType" :placeholder="$t('system.config.configType')" clearable style="width: 160px">
          <el-option
            v-for="dict in dict.type.sys_yes_no"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item >
        <el-date-picker
          v-model="dateRange"
          style="width: 340px"
          value-format="yyyy-MM-dd"
          type="daterange"
          range-separator="-"
          :start-placeholder="$t('common.form.startDate')"
          :end-placeholder="$t('common.form.endDate')"
        ></el-date-picker>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('common.action.query') }}</el-button>
      </el-form-item>
          </el-form>


          <div class="search-actions">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['system:config:add']"
        >{{ $t('common.action.add') }}</el-button>
        <el-button
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:config:edit']"
        >{{ $t('common.action.edit') }}</el-button>
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:config:remove']"
        >{{ $t('common.action.delete') }}</el-button>
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['system:config:export']"
        >{{ $t('common.action.export') }}</el-button>
        <el-button
          type="danger"
          plain
          icon="el-icon-refresh"
          size="mini"
          @click="handleRefreshCache"
          v-hasPermi="['system:config:remove']"
        >{{ $t('system.dict.refreshCache') }}</el-button>
</div>



        </div>

    <el-table highlight-current-row v-loading="loading" :data="configList" :class="{ 'is-empty-table': !configList.length }" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" />
      <el-table-column :label="$t('common.prop.index')" prop="configId" width="72" />
      <el-table-column :label="$t('system.config.configName')" prop="configName" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('system.config.configKey')" prop="configKey" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('system.config.configValue')" prop="configValue" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('system.config.configType')" prop="configType">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_yes_no" :value="scope.row.configType"/>
        </template>
      </el-table-column>
      <el-table-column :label="$t('common.prop.remark')" prop="remark" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('common.prop.createTime')" prop="createTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column
        v-if="checkPermi(['system:config:edit', 'system:config:remove'])"
        :label="$t('common.prop.action')"
        align="left"
        header-align="left"
        label-class-name="scada-action-column"
        class-name="scada-action-column"
        :width="$i18n.locale === 'en' ? 132 : 120"
        :fixed="configList.length ? 'right' : false"
      >
        <template slot-scope="scope">
          <div class="action-cell">
            <el-button
              size="mini"
              type="text"
              icon="el-icon-edit"
              @click="handleUpdate(scope.row)"
              v-hasPermi="['system:config:edit']"
            >{{ $t('common.action.edit') }}</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-delete"
              @click="handleDelete(scope.row)"
              v-hasPermi="['system:config:remove']"
            >{{ $t('common.action.delete') }}</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改参数配置对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="auto">
        <el-form-item :label="$t('system.config.configName')" prop="configName">
          <el-input v-model="form.configName" :placeholder="$t('common.form.placeholder') + $t('system.config.configName')" />
        </el-form-item>
        <el-form-item :label="$t('system.config.configKey')" prop="configKey">
          <el-input v-model="form.configKey" :placeholder="$t('common.form.placeholder') + $t('system.config.configKey')" />
        </el-form-item>
        <el-form-item :label="$t('system.config.configValue')" prop="configValue">
          <el-input v-model="form.configValue" type="textarea" :placeholder="$t('common.form.placeholder') + $t('system.config.configValue')" />
        </el-form-item>
        <el-form-item :label="$t('system.config.configType')" prop="configType">
          <el-radio-group v-model="form.configType">
            <el-radio
              v-for="dict in dict.type.sys_yes_no"
              :key="dict.value"
              :label="dict.value"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="$t('common.prop.remark')" prop="remark">
          <el-input v-model="form.remark" type="textarea" :placeholder="$t('common.form.placeholder')" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">{{ $t('common.action.ok') }}</el-button>
        <el-button @click="cancel">{{ $t('common.action.cancel') }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listConfig, getConfig, delConfig, addConfig, updateConfig, refreshCache } from "@/api/system/config"

export default {
  name: "Config",
  dicts: ['sys_yes_no'],
  data() {
    return {
      // 遮罩层
      loading: true,
      // 选中数组
      ids: [],
      // 非单个禁用
      single: true,
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      // 总条数
      total: 0,
      // 参数表格数据
      configList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        configName: undefined,
        configKey: undefined,
        configType: undefined
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        configName: [
          { required: true, message: this.$t('system.config.configName') + this.$t('common.form.notEmpty'), trigger: "blur" }
        ],
        configKey: [
          { required: true, message: this.$t('system.config.configKey') + this.$t('common.form.notEmpty'), trigger: "blur" }
        ],
        configValue: [
          { required: true, message: this.$t('system.config.configValue') + this.$t('common.form.notEmpty'), trigger: "blur" }
        ]
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** 查询参数列表 */
    getList() {
      this.loading = true
      // 控制台标识、显示 logo、主题方案统一在“企业资料配置”页维护，参数设置里不再重复列出
      this.queryParams.params = Object.assign({}, this.queryParams.params, { excludeBrandKeys: 'Y' })
      listConfig(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
          this.configList = response.rows
          this.total = response.total
          this.loading = false
        }
      )
    },
    // 取消按钮
    cancel() {
      this.open = false
      this.reset()
    },
    // 表单重置
    reset() {
      this.form = {
        configId: undefined,
        configName: undefined,
        configKey: undefined,
        configValue: undefined,
        configType: "Y",
        remark: undefined
      }
      this.resetForm("form")
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.dateRange = []
      this.resetForm("queryForm")
      this.handleQuery()
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      const isEn = this.$store.state.app.language === 'en'
      this.title = this.$t('common.action.add') + ' ' + (isEn ? 'Parameter Settings' : '参数设置')
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.configId)
      this.single = selection.length!=1
      this.multiple = !selection.length
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const configId = row.configId || this.ids
      getConfig(configId).then(response => {
        this.form = response.data
        this.open = true
        const isEn = this.$store.state.app.language === 'en'
        this.title = this.$t('common.action.edit') + ' ' + (isEn ? 'Parameter Settings' : '参数设置')
      })
    },
    /** 提交按钮 */
    submitForm: function() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.configId != undefined) {
            updateConfig(this.form).then(() => {
              this.$modal.msgSuccess(this.$t('system.user.profile.updateSuccess'))
              this.open = false
              this.getList()
            })
          } else {
            addConfig(this.form).then(() => {
              this.$modal.msgSuccess(this.$t('common.prop.success'))
              this.open = false
              this.getList()
            })
          }
        }
      })
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const configIds = row.configId || this.ids
      const isEn = this.$store.state.app.language === 'en'
      const configText = isEn ? 'Parameter Settings' : '参数设置'
      this.$modal.confirm(this.$t('common.message.confirmExecute')).then(function() {
        return delConfig(configIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(this.$t('common.prop.success'))
      }).catch(() => {})
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('system/config/export', {
        ...this.queryParams
      }, `config_${new Date().getTime()}.xlsx`)
    },
    /** 刷新缓存按钮操作 */
    handleRefreshCache() {
      refreshCache().then(() => {
        this.$modal.msgSuccess(this.$t('common.prop.success'))
      })
    }
  }
}
</script>

<style lang="scss" scoped>
/* 操作列与设备列表页保持一致：左对齐、按钮等距横排、不换行 */
.action-cell {
  display: inline-flex;
  align-items: center;
  justify-content: flex-start;
  flex-wrap: nowrap;
  gap: 6px;
  min-height: 28px;
  width: 100%;
  box-sizing: border-box;
  white-space: nowrap;
}
.action-cell ::v-deep .el-button {
  margin-left: 0;
  white-space: nowrap;
}
.action-cell ::v-deep .el-button + .el-button {
  margin-left: 0;
}

/* 空表格时不出现右侧固定列的横向空白，和设备列表页一致 */
::v-deep .is-empty-table {
  .el-table__body-wrapper {
    overflow-x: hidden;
  }

  .el-table__empty-block {
    width: 100% !important;
  }
}
</style>
