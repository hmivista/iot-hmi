<template>
  <div class="app-container system-page">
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

    <h4 class="form-header h4">分配项目</h4>
    <el-table highlight-current-row v-loading="loading" :row-key="getRowKey" @row-click="clickRow" ref="table" @selection-change="handleSelectionChange" :data="projects.slice((pageNum-1)*pageSize,pageNum*pageSize)">
      <el-table-column :label="$t('common.prop.index')" type="index" width="55">
        <template slot-scope="scope">
          <span>{{ (pageNum - 1) * pageSize + scope.$index + 1 }}</span>
        </template>
      </el-table-column>
      <el-table-column type="selection" :reserve-selection="true" width="55" />
      <el-table-column label="项目编号" prop="projectId" />
      <el-table-column label="项目名称" prop="projectName" />
      <el-table-column label="创建时间" prop="createTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" :page.sync="pageNum" :limit.sync="pageSize" />

    <el-form label-width="100px" class="auth-footer">
      <el-form-item>
        <el-button type="primary" @click="submitForm()">{{ $t('common.action.ok') }}</el-button>
        <el-button @click="close()">{{ $t('common.action.back') }}</el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script>
import { getAuthProject, updateAuthProject } from "@/api/system/user"

export default {
  name: "AuthProject",
  data() {
    return {
      // 遮罩层
      loading: true,
      // 分页信息
      total: 0,
      pageNum: 1,
      pageSize: 10,
      // 选中项目编号
      projectIds: [],
      // 项目信息
      projects: [],
      // 用户信息
      form: {}
    }
  },
  created() {
    const userId = this.$route.params && this.$route.params.userId
    if (userId) {
      this.loading = true
      getAuthProject(userId).then((response) => {
        this.form = response.user
        this.projects = response.projects
        this.total = this.projects.length
        const assignedProjectIds = response.projectIds
        this.$nextTick(() => {
          this.projects.forEach((row) => {
            if (assignedProjectIds.includes(row.projectId)) {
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
      this.$refs.table.toggleRowSelection(row)
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.projectIds = selection.map((item) => item.projectId)
    },
    // 保存选中的数据编号
    getRowKey(row) {
      return row.projectId
    },
    /** 提交按钮 */
    submitForm() {
      const userId = this.form.userId
      updateAuthProject({ userId: userId, projectIds: this.projectIds }).then(() => {
        this.$modal.msgSuccess("授权成功")
        this.close()
      })
    },
    /** 关闭按钮 */
    close() {
      const obj = { path: "/permission/user" }
      this.$tab.closeOpenPage(obj)
    }
  }
}
</script>
