<template>
  <div class="app-container system-page">
         <div class="search-section">
      <el-form :model="queryParams" ref="queryForm" class="search-form" size="small" :inline="true">

      <el-form-item prop="userName">
        <el-input
          v-model="queryParams.userName"
          :placeholder="$t('common.form.placeholder') + $t('system.user.userName')"
          clearable
          style="width: 160px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item prop="phonenumber">
        <el-input
          v-model="queryParams.phonenumber"
          :placeholder="$t('common.form.placeholder') + $t('system.user.phonenumber')"
          clearable
          style="width: 160px"
          @keyup.enter.native="handleQuery"
        />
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
          @click="openSelectUser"
          v-hasPermi="['system:role:add']"
        >{{ $t('common.action.add') + $t('common.prop.role') }}</el-button>
        <el-button
          type="danger"
          plain
          icon="el-icon-circle-close"
          size="mini"
          :disabled="multiple"
          @click="cancelAuthUserAll"
          v-hasPermi="['system:role:remove']"
        >{{ $t('common.action.cancel') + $t('system.user.authRole') }}</el-button>
        <el-button
          type="warning"
          plain
          icon="el-icon-close"
          size="mini"
          @click="handleClose"
        >{{ $t('common.action.close') }}</el-button>
</div>



        </div>

    <el-table highlight-current-row v-loading="loading" :data="userList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" />
      <el-table-column :label="$t('system.user.userName')" prop="userName" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('common.prop.nickName')" prop="nickName" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('common.prop.email')" prop="email" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('system.user.phonenumber')" prop="phonenumber" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('common.prop.status')" prop="status">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column :label="$t('common.prop.createTime')" prop="createTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label-class-name="scada-action-column" header-align="left" v-if="checkPermi(['system:role:remove'])" :label="$t('common.prop.action')" align="left" class-name="scada-action-column" :width="$i18n.locale === 'en' ? 224 : 176" fixed="right">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-circle-close"
            @click="cancelAuthUser(scope.row)"
            v-hasPermi="['system:role:remove']"
          >{{ $t('common.action.cancel') + $t('system.user.authRole') }}</el-button>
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
    <select-user ref="select" :roleId="queryParams.roleId" @ok="handleQuery" />
  </div>
</template>

<script>
import { allocatedUserList, authUserCancel, authUserCancelAll } from "@/api/system/role"
import selectUser from "./selectUser"

export default {
  name: "AuthUser",
  dicts: ['sys_normal_disable'],
  components: { selectUser },
  data() {
    return {
      // 遮罩层
      loading: true,
      // 选中用户组
      userIds: [],
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      // 总条数
      total: 0,
      // 用户表格数据
      userList: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        roleId: undefined,
        userName: undefined,
        phonenumber: undefined
      }
    }
  },
  created() {
    const roleId = this.$route.params && this.$route.params.roleId
    if (roleId) {
      this.queryParams.roleId = roleId
      this.getList()
    }
  },
  methods: {
    /** 查询授权用户列表 */
    getList() {
      this.loading = true
      allocatedUserList(this.queryParams).then(response => {
          this.userList = response.rows
          this.total = response.total
          this.loading = false
        }
      )
    },
    // 返回按钮
    handleClose() {
      const obj = { path: "/system/role" }
      this.$tab.closeOpenPage(obj)
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.userIds = selection.map(item => item.userId)
      this.multiple = !selection.length
    },
    /** 打开授权用户表弹窗 */
    openSelectUser() {
      this.$refs.select.show()
    },
    /** 取消授权按钮操作 */
    cancelAuthUser(row) {
      const roleId = this.queryParams.roleId
      this.$modal.confirm(this.$t('system.user.confirmDisable').replace('停用', this.$t('common.action.cancel')).replace('{name}', row.userName)).then(function() {
        return authUserCancel({ userId: row.userId, roleId: roleId })
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(this.$t('common.prop.success'))
      }).catch(() => {})
    },
    /** 批量取消授权按钮操作 */
    cancelAuthUserAll() {
      const roleId = this.queryParams.roleId
      const userIds = this.userIds.join(",")
      this.$modal.confirm(this.$t('common.message.confirmExecute')).then(function() {
        return authUserCancelAll({ roleId: roleId, userIds: userIds })
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(this.$t('common.prop.success'))
      }).catch(() => {})
    }
  }
}
</script>