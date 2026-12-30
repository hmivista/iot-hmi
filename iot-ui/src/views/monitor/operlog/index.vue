<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="100px">
      <el-form-item :label="$t('monitor.operlog.operIp')" prop="operIp">
        <el-input
          v-model="queryParams.operIp"
          :placeholder="$t('common.form.placeholder') + $t('monitor.operlog.operIp')"
          clearable
          style="width: 280px;"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('monitor.operlog.sysModule')" prop="title">
        <el-input
          v-model="queryParams.title"
          :placeholder="$t('common.form.placeholder') + $t('monitor.operlog.sysModule')"
          clearable
          style="width: 280px;"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('monitor.operlog.operName')" prop="operName">
        <el-input
          v-model="queryParams.operName"
          :placeholder="$t('common.form.placeholder') + $t('monitor.operlog.operName')"
          clearable
          style="width: 280px;"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('monitor.operlog.operType')" prop="businessType">
        <el-select
          v-model="queryParams.businessType"
          :placeholder="$t('monitor.operlog.operType')"
          clearable
          style="width: 280px"
        >
          <el-option
            v-for="dict in dict.type.sys_oper_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="$t('common.prop.status')" prop="status">
        <el-select
          v-model="queryParams.status"
          :placeholder="$t('monitor.operlog.operStatus')"
          clearable
          style="width: 280px"
        >
          <el-option
            v-for="dict in dict.type.sys_common_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="$t('monitor.operlog.operDate')">
        <el-date-picker
          v-model="dateRange"
          style="width: 280px"
          value-format="yyyy-MM-dd HH:mm:ss"
          type="daterange"
          range-separator="-"
          :start-placeholder="$t('common.form.startDate')"
          :end-placeholder="$t('common.form.endDate')"
          :default-time="['00:00:00', '23:59:59']"
        ></el-date-picker>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('common.action.search') }}</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['monitor:operlog:remove']"
        >{{ $t('common.action.delete') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          @click="handleClean"
          v-hasPermi="['monitor:operlog:remove']"
        >{{ $t('common.action.clean') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['monitor:operlog:export']"
        >{{ $t('common.action.export') }}</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table ref="tables" v-loading="loading" :data="list" :class="{ 'is-empty-table': !list.length }" @selection-change="handleSelectionChange" :default-sort="defaultSort" @sort-change="handleSortChange">
      <el-table-column type="selection" width="50" />
      <el-table-column :label="$t('common.prop.index')" prop="operId" width="72" />
      <el-table-column :label="$t('monitor.operlog.sysModule')" prop="title" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('monitor.operlog.operType')" prop="businessType">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_oper_type" :value="scope.row.businessType"/>
        </template>
      </el-table-column>
      <el-table-column :label="$t('monitor.operlog.operName')" prop="operName" width="110" :show-overflow-tooltip="true" sortable="custom" :sort-orders="['descending', 'ascending']" />
      <el-table-column :label="$t('monitor.operlog.operIp')" prop="operIp" width="130" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('monitor.operlog.operLocation')" prop="operLocation" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('monitor.operlog.operStatus')" prop="status">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_common_status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column :label="$t('monitor.operlog.operDate')" prop="operTime" width="160" sortable="custom" :sort-orders="['descending', 'ascending']">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.operTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('monitor.operlog.costTime')" prop="costTime" width="110" :show-overflow-tooltip="true" sortable="custom" :sort-orders="['descending', 'ascending']">
        <template slot-scope="scope">
          <span>{{ scope.row.costTime }}{{ $t('common.form.ms') }}</span>
        </template>
      </el-table-column>
      <el-table-column
        v-if="checkPermi(['monitor:operlog:query'])"
        :label="$t('common.prop.action')"
        align="left"
        header-align="left"
        label-class-name="scada-action-column"
        class-name="scada-action-column"
        :width="$i18n.locale === 'en' ? 96 : 80"
        :fixed="list.length ? 'right' : false"
      >
        <template slot-scope="scope">
          <div class="action-cell">
            <el-button
              size="mini"
              type="text"
              icon="el-icon-view"
              @click="handleDetail(scope.row,scope.index)"
              v-hasPermi="['monitor:operlog:query']"
            >{{ $t('common.prop.detail') }}</el-button>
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

    <operlog-detail :visible.sync="detailVisible" :row="detailRow" />
  </div>
</template>

<script>
import OperlogDetail from './detail'
import { list, delOperlog, cleanOperlog } from "@/api/monitor/operlog"

export default {
  name: "Operlog",
  components: { OperlogDetail },
  dicts: ['sys_oper_type', 'sys_common_status'],
  data() {
    return {
      // 遮罩层
      loading: true,
      // 选中数组
      ids: [],
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // 总条数
      total: 0,
      // 表格数据
      list: [],
      // 是否显示弹出层
      detailVisible: false,
      detailRow: {},
      // 日期范围
      dateRange: [],
      // 默认排序
      defaultSort: { prop: "operTime", order: "descending" },
      // 表单参数
      form: {},
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        operIp: undefined,
        title: undefined,
        operName: undefined,
        businessType: undefined,
        status: undefined
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** 查询登录日志 */
    getList() {
      this.loading = true
      list(this.addDateRange(this.queryParams, this.dateRange)).then( response => {
          this.list = response.rows
          this.total = response.total
          this.loading = false
        }
      )
    },
    // 详细按钮操作
    handleDetail(row) {
      this.detailRow = row
      this.detailVisible = true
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
      this.queryParams.pageNum = 1
      this.$refs.tables.sort(this.defaultSort.prop, this.defaultSort.order)
    },
    /** 多选框选中数据 */
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.operId)
      this.multiple = !selection.length
    },
    /** 排序触发事件 */
    handleSortChange(column, prop, order) {
      this.queryParams.orderByColumn = column.prop
      this.queryParams.isAsc = column.order
      this.getList()
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const operIds = row.operId || this.ids
      this.$modal.confirm(this.$t('common.message.confirmExecute')).then(function() {
        return delOperlog(operIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(this.$t('common.prop.success'))
      }).catch(() => {})
    },
    /** 清空按钮操作 */
    handleClean() {
      this.$modal.confirm(this.$t('common.action.clean') + ' ?').then(function() {
        return cleanOperlog()
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(this.$t('common.prop.success'))
      }).catch(() => {})
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('monitor/operlog/export', {
        ...this.queryParams
      }, `operlog_${new Date().getTime()}.xlsx`)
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
