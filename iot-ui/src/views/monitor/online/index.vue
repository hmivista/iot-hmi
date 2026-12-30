<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" label-width="90px">
      <el-form-item :label="$t('monitor.logininfor.loginIp')" prop="ipaddr">
        <el-input
          v-model="queryParams.ipaddr"
          :placeholder="$t('common.form.placeholder') + $t('monitor.logininfor.loginIp')"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('system.user.userName')" prop="userName">
        <el-input
          v-model="queryParams.userName"
          :placeholder="$t('common.form.placeholder') + $t('system.user.userName')"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('common.action.search') }}</el-button>
      </el-form-item>

    </el-form>
    <el-table
      v-loading="loading"
      :data="list.slice((pageNum-1)*pageSize,pageNum*pageSize)"
      style="width: 100%;"
    >
      <el-table-column :label="$t('common.prop.index')" type="index">
        <template slot-scope="scope">
          <span>{{(pageNum - 1) * pageSize + scope.$index + 1}}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('monitor.online.tokenId')" prop="tokenId" width="150" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('monitor.online.userName')" prop="userName" width="160" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('monitor.online.deptName')" prop="deptName" width="180" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('monitor.online.ipaddr')" prop="ipaddr" width="160" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('monitor.online.loginLocation')" prop="loginLocation" width="150" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('monitor.online.browser')" prop="browser" width="150" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('monitor.online.os')" prop="os" min-width="140" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('monitor.online.loginTime')" prop="loginTime" min-width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.loginTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label-class-name="scada-action-column" header-align="left" v-if="checkPermi(['monitor:online:forceLogout'])" :label="$t('common.prop.action')" align="left" class-name="scada-action-column" :width="$i18n.locale === 'en' ? 140 : 96" fixed="right">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleForceLogout(scope.row)"
            v-hasPermi="['monitor:online:forceLogout']"
          >{{ $t('monitor.online.forceLogout') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" :page.sync="pageNum" :limit.sync="pageSize" />
  </div>
</template>

<script>
import { list, forceLogout } from "@/api/monitor/online"

export default {
  name: "Online",
  data() {
    return {
      // 遮罩层
      loading: true,
      // 总条数
      total: 0,
      // 表格数据
      list: [],
      pageNum: 1,
      pageSize: 10,
      // 查询参数
      queryParams: {
        ipaddr: undefined,
        userName: undefined
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** 查询登录日志列表 */
    getList() {
      this.loading = true
      list(this.queryParams).then(response => {
        this.list = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.pageNum = 1
      this.getList()
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    /** 强退按钮操作 */
    handleForceLogout(row) {
      this.$modal.confirm(this.$t('monitor.online.confirmForceLogout').replace('{name}', row.userName)).then(function() {
        return forceLogout(row.tokenId)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(this.$t('common.prop.success'))
      }).catch(() => {})
    }
  }
}
</script>

