<template>
  <div class="app-container alarm-page">
    <div v-if="showAlert" class="page-tip">
      <i class="el-icon-info page-tip__icon" />
      <div class="page-tip__main">
        <div class="page-tip__item">
          <span class="page-tip__tag">{{ $t('alarm.list.tipTag') }}</span>
          <span class="page-tip__text">{{ $t('alarm.list.tipText') }}</span>
        </div>
      </div>
      <i class="el-icon-close page-tip__close" @click="closeAlert" />
    </div>

    <div class="search-section">
      <el-form ref="queryForm" :inline="true" :model="queryParams" size="small" class="search-form">
        <el-form-item prop="name">
          <el-input
            v-model="queryParams.name"
            :placeholder="$t('alarm.list.placeholderRuleName')"
            clearable
            style="width: 160px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item prop="ruleStatus">
          <el-select v-model="queryParams.ruleStatus" :placeholder="$t('alarm.list.placeholderRuleStatus')" clearable style="width: 160px">
            <el-option :label="$t('alarm.status.disabled')" :value="0" />
            <el-option :label="$t('alarm.status.enabled')" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('common.action.query') }}</el-button>
        </el-form-item>
      </el-form>
      <div class="search-actions">
        <el-button type="primary" size="mini" icon="el-icon-plus" @click="handleAdd" v-hasPermi="['alarm:rule:add']">{{ $t('common.action.add') }}</el-button>
        <el-button
          type="danger"
          plain
          size="mini"
          icon="el-icon-delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['alarm:rule:remove']"
        >{{ $t('common.action.delete') }}</el-button>
      </div>
    </div>

    <el-table
      v-loading="loading"
      :data="alarmRuleList"
      :class="{ 'is-empty-table': !alarmRuleList.length }"
      highlight-current-row
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="55" />
      <el-table-column :label="$t('alarm.list.colRuleName')" prop="name" min-width="140" show-overflow-tooltip />
      <el-table-column :label="$t('alarm.list.colDeptName')" prop="deptName" min-width="120" show-overflow-tooltip>
        <template slot-scope="scope">
          <span>{{ scope.row.deptName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('alarm.list.colDeviceNo')" prop="deviceNo" min-width="120" show-overflow-tooltip>
        <template slot-scope="scope">
          <span>{{ scope.row.deviceNo || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('alarm.list.colAlarmSwitch')" prop="alarmStatus" min-width="100">
        <template slot-scope="scope">
          <el-tag :type="scope.row.alarmStatus === 1 ? 'success' : 'info'">
            {{ scope.row.alarmStatus === 1 ? $t('alarm.status.on') : $t('alarm.status.off') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="$t('alarm.list.colAlarmLevel')" prop="alarmLevel" min-width="100">
        <template slot-scope="scope">
          <el-tag :type="alarmLevelType(scope.row.alarmLevel)">
            {{ alarmLevelLabel(scope.row.alarmLevel) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="$t('alarm.list.colRuleStatus')" prop="ruleStatus" min-width="120">
        <template slot-scope="scope">
          <el-switch
            v-model="scope.row.ruleStatus"
            :active-value="1"
            :inactive-value="0"
            @change="handleRuleStatusChange(scope.row)"
          />
        </template>
      </el-table-column>
      <el-table-column :label="$t('alarm.list.colCreateTime')" prop="createTime" width="160">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column
        v-if="checkPermi(['alarm:rule:edit', 'alarm:rule:remove'])"
        :label="$t('common.prop.action')"
        align="left"
        header-align="left"
        label-class-name="scada-action-column"
        class-name="scada-action-column"
        :width="$i18n.locale === 'en' ? 132 : 120"
        :fixed="alarmRuleList.length ? 'right' : false"
      >
        <template slot-scope="scope">
          <div class="action-cell">
            <el-button
              size="mini"
              type="text"
              icon="el-icon-edit"
              @click="handleUpdate(scope.row)"
              v-hasPermi="['alarm:rule:edit']"
            >{{ $t('common.action.edit') }}</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-delete"
              @click="handleDelete(scope.row)"
              v-hasPermi="['alarm:rule:remove']"
            >{{ $t('common.action.delete') }}</el-button>
          </div>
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
  </div>
</template>

<script>
import { listAlarmRule, delAlarmRule, updateAlarmRule } from '@/api/alarm/rule'

export default {
  name: 'ViewAlarmRules',
  data() {
    return {
      showAlert: true,
      loading: true,
      ids: [],
      multiple: true,
      total: 0,
      alarmRuleList: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        name: undefined,
        ruleStatus: undefined
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    closeAlert() {
      this.showAlert = false
    },
    getList() {
      this.loading = true
      listAlarmRule(this.queryParams).then(response => {
        this.alarmRuleList = response.rows || []
        this.total = Number(response.total) || 0
      }).catch(() => {
        this.alarmRuleList = []
        this.total = 0
      }).finally(() => {
        this.loading = false
      })
    },
    alarmLevelLabel(level) {
      const keys = { 0: 'alarm.level.normal', 1: 'alarm.level.important', 2: 'alarm.level.severe' }
      return this.$t(keys[Number(level)] || 'alarm.level.normal')
    },
    alarmLevelType(level) {
      const types = { 0: '', 1: 'warning', 2: 'danger' }
      return types[Number(level)] || ''
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm('queryForm')
      this.handleQuery()
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.multiple = !selection.length
    },
    handleAdd() {
      this.$router.push({ path: '/alarm/ViewAlarmConfig' })
    },
    handleUpdate(row) {
      const id = row && row.id != null ? String(row.id) : undefined
      this.$router.push({ path: '/alarm/ViewAlarmConfig', query: { id } })
    },
    handleRuleStatusChange(row) {
      this.$modal.confirm(this.$t('common.message.confirmExecute')).then(() => {
        return updateAlarmRule(row).then(() => {
          this.$modal.msgSuccess(this.$t('common.prop.success'))
        }).catch(() => {
          row.ruleStatus = row.ruleStatus === 1 ? 0 : 1
          this.$modal.msgError(this.$t('common.prop.fail'))
        })
      }).catch(() => {
        row.ruleStatus = row.ruleStatus === 1 ? 0 : 1
      })
    },
    handleDelete(row) {
      const ids = (row && row.id != null) ? row.id : this.ids
      this.$modal.confirm(this.$t('common.message.confirmExecute')).then(() => {
        return delAlarmRule(ids)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(this.$t('common.prop.success'))
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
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
