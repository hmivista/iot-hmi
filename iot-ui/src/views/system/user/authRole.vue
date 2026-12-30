<template>
  <div class="app-container system-page auth-role-page">
    <h4 class="form-header h4">{{ $t('common.prop.basicInfo') }}</h4>
    <el-form ref="form" :model="form" label-width="120px">
      <el-row>
        <el-col :span="8" :offset="2">
          <el-form-item :label="$t('common.prop.nickName')" prop="nickName">
            <el-input v-model="form.nickName" disabled />
          </el-form-item>
        </el-col>
        <el-col :span="8" :offset="2">
          <el-form-item :label="$t('system.user.loginAccount')" prop="userName">
            <el-input v-model="form.userName" disabled />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <h4 class="form-header h4">{{ $t('system.user.authRoleTitle') }}</h4>
    <el-table highlight-current-row v-loading="loading" :row-key="getRowKey" @row-click="clickRow" ref="table" @selection-change="handleSelectionChange" :data="roles.slice((pageNum-1)*pageSize,pageNum*pageSize)">
    <el-table-column type="selection" :reserve-selection="true" :selectable="checkSelectable" width="55" />
      <el-table-column :label="$t('common.prop.index')" type="index" width="80">
        <template slot-scope="scope">
          <span>{{ (pageNum - 1) * pageSize + scope.$index + 1 }}</span>
        </template>
      </el-table-column>
      
      <el-table-column :label="$t('system.role.roleId')" prop="roleId" />
      <el-table-column :label="$t('system.role.roleName')" prop="roleName" />
      <el-table-column :label="$t('system.role.roleKey')" prop="roleKey" />
      <el-table-column :label="$t('common.prop.createTime')" prop="createTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" :page.sync="pageNum" :limit.sync="pageSize" />

    <form-footer>
      <el-button type="primary" size="small" @click="submitForm">{{ $t('common.action.ok') }}</el-button>
      <el-button size="small" @click="close">{{ $t('common.action.back') }}</el-button>
    </form-footer>
  </div>
</template>

<script>
import { getAuthRole, updateAuthRole } from "@/api/system/user"

export default {
  name: "AuthRole",
  data() {
    return {
      // 遮罩层
      loading: true,
      // 分页信息
      total: 0,
      pageNum: 1,
      pageSize: 10,
      // 选中角色编号
      roleIds: [],
      // 角色信息
      roles: [],
      // 用户信息
      form: {}
    }
  },
  created() {
    const userId = this.$route.params && this.$route.params.userId
    if (userId) {
      this.loading = true
      getAuthRole(userId).then((response) => {
        this.form = response.user
        this.roles = response.roles
        this.total = this.roles.length
        this.$nextTick(() => {
          this.roles.forEach((row) => {
            if (row.flag) {
              this.$refs.table.toggleRowSelection(row)
            }
          })
        })
        this.loading = false
      })
    }
  },
  methods: {
    /** 单击选中行数据 */
    clickRow(row) {
      if (this.checkSelectable(row)) {
        this.$refs.table.toggleRowSelection(row)
      }
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.roleIds = selection.map((item) => item.roleId)
    },
    // 保存选中的数据编号
    getRowKey(row) {
      return row.roleId
    },
    // 检查角色状态
    checkSelectable(row) {
      return row.status === "0" ? true : false
    },
    /** 提交按钮 */
    submitForm() {
      if (!this.form.userId) {
        return
      }
      const roleIds = this.roleIds.join(',')
      updateAuthRole({ userId: this.form.userId, roleIds }).then(() => {
        this.$modal.msgSuccess(this.$t('system.user.authSuccess'))
        this.close()
      }).catch(() => {})
    },
    /** 关闭按钮 */
    close() {
      this.$tab.closeOpenPage({ path: '/permission/user' }).catch(() => {})
    }
  }
}
</script>

<style lang="scss" scoped>
.auth-role-page {
  padding-bottom: 80px;
  box-sizing: border-box;
}
</style>
