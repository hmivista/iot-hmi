<template>
  <div class="app-container system-page">
    <el-row :gutter="20">
      <splitpanes :horizontal="this.$store.getters.device === 'mobile'" class="default-theme">
        <!--{{ $t('system.user.deptData') }}-->
        <pane size="16">
          <div class="side-tree-panel">
            <div class="side-tree-panel__header">
              <span class="side-tree-panel__title">{{ $t('system.user.orgTree') }}</span>
            </div>
            <div class="side-tree-panel__search">
              <el-input v-model="deptName" :placeholder="$t('common.form.placeholder') + $t('system.dept.deptName')" clearable size="small" prefix-icon="el-icon-search" />
            </div>
            <div class="side-tree-panel__body">
              <el-tree :data="deptOptions" :props="defaultProps" :expand-on-click-node="false" :filter-node-method="filterNode" ref="tree" node-key="id" default-expand-all highlight-current @node-click="handleNodeClick">
                <span class="side-tree-node" slot-scope="{ node }">
                  <span class="side-tree-node__label">{{ node.label }}</span>
                </span>
              </el-tree>
            </div>
          </div>
        </pane>
        <pane size="84">
          <el-col>
                <div class="search-section">
      <el-form :model="queryParams" ref="queryForm" class="search-form" size="small" :inline="true">

              <el-form-item prop="userName">
                <el-input v-model="queryParams.userName" :placeholder="$t('common.form.placeholder') + $t('system.user.userName')" clearable style="width: 160px" @keyup.enter.native="handleQuery" />
              </el-form-item>
              <el-form-item prop="phonenumber">
                <el-input v-model="queryParams.phonenumber" :placeholder="$t('common.form.placeholder') + $t('common.prop.phoneNumber')" clearable style="width: 160px" @keyup.enter.native="handleQuery" />
              </el-form-item>
              <el-form-item prop="status">
                <el-select v-model="queryParams.status" :placeholder="$t('system.user.userStatus')" clearable style="width: 160px">
                  <el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value" />
                </el-select>
              </el-form-item>
              <el-form-item >
                <el-date-picker v-model="dateRange" style="width: 340px" value-format="yyyy-MM-dd" type="daterange" range-separator="-" :start-placeholder="$t('common.form.startDate')" :end-placeholder="$t('common.form.endDate')"></el-date-picker>
              </el-form-item>
              <el-form-item>
                <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('common.action.query') }}</el-button>
              </el-form-item>
                  </el-form>


                  <div class="search-actions">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['system:user:add']">{{ $t('common.action.add') }}</el-button>
        <el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['system:user:edit']">{{ $t('common.action.edit') }}</el-button>
        <el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['system:user:remove']">{{ $t('common.action.delete') }}</el-button>
        <el-button type="info" plain icon="el-icon-upload2" size="mini" @click="handleImport" v-hasPermi="['system:user:import']">{{ $t('common.action.import') }}</el-button>
        <el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['system:user:export']">{{ $t('common.action.export') }}</el-button>



                  <right-toolbar :search="false" @queryTable="getList" :columns="columns"></right-toolbar>



                  </div>



                </div>

            <el-table highlight-current-row v-loading="loading" :data="userList" @selection-change="handleSelectionChange">
              <el-table-column type="selection" width="50" />
              <el-table-column :label="$t('common.prop.index')" key="userId" prop="userId" v-if="columns.userId.visible" width="50" />
              <el-table-column :label="$t('system.user.userName')" key="userName" prop="userName" v-if="columns.userName.visible" :show-overflow-tooltip="true" width="140" />
              <el-table-column :label="$t('common.prop.nickName')" key="nickName" prop="nickName" v-if="columns.nickName.visible" :show-overflow-tooltip="true" width="140" />
              <el-table-column :label="$t('common.prop.dept')" key="deptName" prop="dept.deptName" v-if="columns.deptName.visible" :show-overflow-tooltip="true" width="140" />
              <el-table-column :label="$t('common.prop.phoneNumber')" key="phonenumber" prop="phonenumber" v-if="columns.phonenumber.visible" :width="$i18n.locale === 'en' ? 100 : 108" />
              <el-table-column :label="$t('common.prop.status')" key="status" v-if="columns.status.visible">
                <template slot-scope="scope">
                  <el-switch v-model="scope.row.status" active-value="0" inactive-value="1" :disabled="(scope.row.isOwner === '1' && !isPlatformAdmin) || scope.row.userId === $store.getters.id" @change="handleStatusChange(scope.row)"></el-switch>
                </template>
              </el-table-column>
              <el-table-column :label="$t('common.prop.createTime')" prop="createTime" v-if="columns.createTime.visible" :width="$i18n.locale === 'en' ? 150 : 155">
                <template slot-scope="scope">
                  <span>{{ parseTime(scope.row.createTime) }}</span>
                </template>
              </el-table-column>
              <el-table-column label-class-name="scada-action-column" header-align="left" v-if="checkPermi(['system:user:edit', 'system:user:remove', 'system:user:resetPwd'])" :label="$t('common.prop.action')" align="left" class-name="scada-action-column" :width="$i18n.locale === 'en' ? 265 : 244" fixed="right">
                <template slot-scope="scope">
                  <el-button v-if="scope.row.userId !== 1" size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:user:edit']">{{ $t('common.action.edit') }}</el-button>
                  <el-button v-if="scope.row.userId !== 1 && (scope.row.isOwner !== '1' || isPlatformAdmin) && scope.row.userId !== $store.getters.id" size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['system:user:remove']">{{ $t('common.action.delete') }}</el-button>
                  <!-- 修改密码：超管也可以改自己的密码，不再整行隐藏 -->
                  <el-button size="mini" type="text" icon="el-icon-key" @click="handleResetPwd(scope.row)" v-hasPermi="['system:user:resetPwd']">{{ $t('system.user.resetPwd') }}</el-button>
                  <el-button v-if="scope.row.userId !== 1" size="mini" type="text" icon="el-icon-circle-check" @click="handleAuthRole(scope.row)" v-hasPermi="['system:user:edit']">{{ $t('system.user.authRole') }}</el-button>
                </template>
              </el-table-column>
            </el-table>

            <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />
          </el-col>
        </pane>
      </splitpanes>
    </el-row>

    <!-- {{ title }} -->
    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="auto">
        <el-row>
          <el-col :span="12">
            <el-form-item :label="$t('common.prop.nickName')" prop="nickName">
              <el-input v-model="form.nickName" :placeholder="$t('common.form.placeholder') + $t('common.prop.nickName')" maxlength="30" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('system.user.deptName')" prop="deptId">
              <treeselect v-model="form.deptId" :options="enabledDeptOptions" :show-count="true" :placeholder="$t('common.form.placeholder') + $t('system.user.deptName')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="$t('common.prop.phoneNumber')" prop="phonenumber">
              <el-input v-model="form.phonenumber" :placeholder="$t('common.form.placeholder') + $t('common.prop.phoneNumber')" maxlength="11" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('common.prop.email')" prop="email">
              <el-input v-model="form.email" :placeholder="$t('common.form.placeholder') + $t('common.prop.email')" maxlength="50" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item v-if="form.userId == undefined" :label="$t('system.user.userName')" prop="userName">
              <el-input v-model="form.userName" :placeholder="$t('common.form.placeholder') + $t('system.user.userName')" maxlength="30" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item v-if="form.userId == undefined" :label="$t('login.password')" prop="password">
              <el-input v-model="form.password" :placeholder="$t('common.form.placeholder') + $t('login.password')" type="password" maxlength="20" show-password />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="$t('common.prop.sex')">
              <el-select v-model="form.sex" :placeholder="$t('common.form.placeholder') + $t('common.prop.sex')">
                <el-option v-for="dict in dict.type.sys_user_sex" :key="dict.value" :label="dict.label" :value="dict.value"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('common.prop.status')">
              <el-radio-group v-model="form.status">
                <el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="$t('system.post.postName')">
              <el-select v-model="form.postIds" multiple :placeholder="$t('common.form.placeholder') + $t('system.post.postName')">
                <el-option v-for="item in postOptions" :key="item.postId" :label="item.postName" :value="item.postId" :disabled="item.status == 1" ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('common.prop.role')">
              <el-select v-model="form.roleIds" multiple :placeholder="$t('common.form.placeholder') + $t('common.prop.role')">
                <el-option v-for="item in roleOptions" :key="item.roleId" :label="item.roleName" :value="item.roleId" :disabled="item.status == 1"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="$t('common.prop.remark')">
              <el-input v-model="form.remark" type="textarea" :placeholder="$t('common.form.placeholder') + $t('common.prop.remark')"></el-input>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">{{ $t('common.action.ok') }}</el-button>
        <el-button @click="cancel">{{ $t('common.action.cancel') }}</el-button>
      </div>
    </el-dialog>

    <!-- 用户导入对话框 -->
    <el-dialog :title="upload.title" :visible.sync="upload.open" width="400px" append-to-body>
      <el-upload ref="upload" :limit="1" accept=".xlsx, .xls" :headers="upload.headers" :action="upload.url + '?updateSupport=' + upload.updateSupport" :disabled="upload.isUploading" :on-progress="handleFileUploadProgress" :on-success="handleFileSuccess" :auto-upload="false" drag>
        <i class="el-icon-upload"></i>
        <div class="el-upload__text">{{ $t('system.user.importDragText') }}<em>{{ $t('system.user.importClickText') }}</em></div>
        <div class="el-upload__tip text-center" slot="tip">
          <div class="el-upload__tip" slot="tip">
            <el-checkbox v-model="upload.updateSupport" />{{ $t('system.user.importUpdateSupport') }}
          </div>
          <span>{{ $t('system.user.importTip') }}</span>
          <el-link type="primary" :underline="false" style="font-size: 12px; vertical-align: baseline" @click="importTemplate">{{ $t('system.user.importTemplate') }}</el-link>
        </div>
      </el-upload>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitFileForm">{{ $t('common.action.ok') }}</el-button>
        <el-button @click="upload.open = false">{{ $t('common.action.cancel') }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listUser, getUser, delUser, addUser, updateUser, resetUserPwd, changeUserStatus, deptTreeSelect, getAuthProject, updateAuthProject } from "@/api/system/user"
import { getToken } from "@/utils/auth"
import Treeselect from "@riophae/vue-treeselect"
import "@riophae/vue-treeselect/dist/vue-treeselect.css"
import { Splitpanes, Pane } from "splitpanes"
import "splitpanes/dist/splitpanes.css"

export default {
  name: "User",
  dicts: ['sys_normal_disable', 'sys_user_sex'],
  components: { Treeselect, Splitpanes, Pane },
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
      // 用户表格数据
      userList: null,
      // 弹出层标题
      title: "",
      // 所有部门树选项
      deptOptions: undefined,
      // 过滤掉已禁用部门树选项
      enabledDeptOptions: undefined,
      // 是否显示弹出层
      open: false,
      // 部门名称
      deptName: undefined,
      // 默认密码
      initPassword: undefined,
      // 日期范围
      dateRange: [],
      // 岗位选项
      postOptions: [],
      // 角色选项
      roleOptions: [],
      // 表单参数
      form: {},
      defaultProps: {
        children: "children",
        label: "label"
      },
      // 用户导入参数
      upload: {
        // 是否显示弹出层（用户导入）
        open: false,
        // 弹出层标题（用户导入）
        title: this.$t('system.user.importTitle'),
        // 是否禁用上传
        isUploading: false,
        // 是否更新已经存在的用户数据
        updateSupport: 0,
        // 设置上传的请求头部
        headers: { Authorization: "Bearer " + getToken() },
        // 上传的地址
        url: process.env.VUE_APP_BASE_API + "/system/user/importData"
      },
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        userName: undefined,
        phonenumber: undefined,
        status: undefined,
        deptId: undefined
      },
      // 列信息
      columns: {
        userId: { label: this.$t('common.prop.index'), visible: true },
        userName: { label: this.$t('system.user.userName'), visible: true },
        nickName: { label: this.$t('common.prop.nickName'), visible: true },
        deptName: { label: this.$t('common.prop.dept'), visible: true },
        phonenumber: { label: this.$t('common.prop.phoneNumber'), visible: true },
        status: { label: this.$t('common.prop.status'), visible: true },
        createTime: { label: this.$t('common.prop.createTime'), visible: true }
      },
      // 表单校验
      rules: {
        userName: [
          { required: true, message: this.$t('system.user.userName') + this.$t('common.form.notEmpty'), trigger: "blur" },
          { min: 2, max: 20, message: this.$t('system.user.nameLength'), trigger: 'blur' }
        ],
        nickName: [
          { required: true, message: this.$t('common.prop.nickName') + this.$t('common.form.notEmpty'), trigger: "blur" }
        ],
        password: [
          { required: true, message: this.$t('login.password') + this.$t('common.form.notEmpty'), trigger: "blur" },
          { min: 5, max: 20, message: this.$t('system.user.pwdLengthRange'), trigger: 'blur' },
          { pattern: /^[^<>"'|\\]+$/, message: this.$t('system.user.profile.pwdIllegal'), trigger: "blur" }
        ],
        email: [
          {
            type: "email",
            message: this.$t('system.user.profile.validEmail'),
            trigger: ["blur", "change"]
          }
        ],
        phonenumber: [
          {
            pattern: /^1[3|4|5|6|7|8|9][0-9]\d{8}$/,
            message: this.$t('system.user.profile.validPhone'),
            trigger: "blur"
          }
        ]
      }
    }
  },
  computed: {
    // 平台超管可以管理组织创建者（删除/停用），组织内管理员不行
    isPlatformAdmin() {
      return (this.$store.getters.roles || []).includes("admin")
    }
  },
  watch: {
    // 根据名称筛选部门树
    deptName(val) {
      this.$refs.tree.filter(val)
    }
  },
  created() {
    this.getList()
    this.getDeptTree()
    this.getConfigKey("sys.user.initPassword").then(response => {
      this.initPassword = response.msg
    })
  },
  methods: {
    /** 查询用户列表 */
    getList() {
      this.loading = true
      listUser(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
          this.userList = response.rows
          this.total = response.total
          this.loading = false
        }
      )
    },
    /** 查询部门下拉树结构 */
    getDeptTree() {
      deptTreeSelect().then(response => {
        this.deptOptions = response.data
        this.enabledDeptOptions = this.filterDisabledDept(JSON.parse(JSON.stringify(response.data)))
      })
    },
    // 过滤禁用的部门
    filterDisabledDept(deptList) {
      return deptList.filter(dept => {
        if (dept.disabled) {
          return false
        }
        if (dept.children && dept.children.length) {
          dept.children = this.filterDisabledDept(dept.children)
        }
        return true
      })
    },
    // 筛选节点
    filterNode(value, data) {
      if (!value) return true
      return data.label.indexOf(value) !== -1
    },
    // 节点单击事件
    handleNodeClick(data) {
      this.queryParams.deptId = data.id
      this.handleQuery()
    },
    // 用户状态修改
    handleStatusChange(row) {
      let text = row.status === "0" ? this.$t('system.user.enable') : this.$t('system.user.disable')
      let confirmMsg = row.status === "0" ? this.$t('system.user.confirmEnable', { name: row.userName }) : this.$t('system.user.confirmDisable', { name: row.userName })
      this.$modal.confirm(confirmMsg).then(function() {
        return changeUserStatus(row.userId, row.status)
      }).then(() => {
        this.$modal.msgSuccess(text + this.$t('common.prop.success'))
      }).catch(function() {
        row.status = row.status === "0" ? "1" : "0"
      })
    },
    // 取消按钮
    cancel() {
      this.open = false
      this.reset()
    },
    // 表单重置
    reset() {
      this.form = {
        userId: undefined,
        deptId: undefined,
        userName: undefined,
        nickName: undefined,
        password: undefined,
        phonenumber: undefined,
        email: undefined,
        sex: undefined,
        status: "0",
        remark: undefined,
        postIds: [],
        roleIds: []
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
      this.queryParams.deptId = undefined
      this.$refs.tree.setCurrentKey(null)
      this.handleQuery()
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.userId)
      this.single = selection.length != 1
      this.multiple = !selection.length
    },
    // 更多操作触发
    handleCommand(command, row) {
      switch (command) {
        case "handleResetPwd":
          this.handleResetPwd(row)
          break
        case "handleAuthRole":
          this.handleAuthRole(row)
          break
        case "handleAuthProject":
          this.handleAuthProject(row)
          break
        default:
          break
      }
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      getUser().then(response => {
        this.postOptions = response.posts
        this.roleOptions = response.roles
        // 默认带上普通角色，否则新用户没有数据范围，各列表都会是空的
        const commonRole = (response.roles || []).find(role => role.roleKey === "common")
        this.form.roleIds = commonRole ? [commonRole.roleId] : []
        this.open = true
        this.title = "添加用户"
        this.form.password = this.initPassword
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const userId = row.userId || this.ids
      getUser(userId).then(response => {
        this.form = response.data
        this.postOptions = response.posts
        this.roleOptions = response.roles
        this.$set(this.form, "postIds", response.postIds)
        this.$set(this.form, "roleIds", response.roleIds)
        this.open = true
        this.title = "修改用户"
        this.form.password = ""
      })
    },
    /** 重置密码按钮操作 */
    handleResetPwd(row) {
      this.$prompt('请输入"' + row.userName + '"的新密码', "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        closeOnClickModal: false,
        inputPattern: /^.{5,20}$/,
        inputErrorMessage: "用户密码长度必须介于 5 和 20 之间",
        inputValidator: (value) => {
          if (/<|>|"|'|\||\\/.test(value)) {
            return "不能包含非法字符：< > \" ' \\\ |"
          }
        },
      }).then(({ value }) => {
          resetUserPwd(row.userId, value).then(() => {
            this.$modal.msgSuccess("修改成功，新密码是：" + value)
          })
        }).catch(() => {})
    },
    /** 分配角色操作 */
    handleAuthRole: function(row) {
      const userId = row.userId
      this.$router.push("/system/user-auth/role/" + userId)
    },
    /** 分配项目操作 */
    handleAuthProject: function(row) {
      const userId = row.userId
      this.$router.push("/system/user-auth/project/" + userId)
    },
    /** 提交按钮 */
    submitForm: function() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.userId != undefined) {
            updateUser(this.form).then(() => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addUser(this.form).then(() => {
              this.$modal.msgSuccess("新增成功")
              this.open = false
              this.getList()
            })
          }
        }
      })
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      let userIds = row.userId || this.ids
      // 当前登录账号不允许删除，批量删除时直接剔除，避免整批请求被后端驳回
      const selfId = String(this.$store.getters.id)
      if (Array.isArray(userIds)) {
        const targets = userIds.filter(id => String(id) !== selfId)
        if (!targets.length) {
          this.$modal.msgWarning("当前登录账号不能删除")
          return
        }
        if (targets.length !== userIds.length) {
          this.$modal.msgWarning("已跳过当前登录账号")
        }
        userIds = targets
      }
      this.$modal.confirm(this.$t('common.message.confirmExecute')).then(function() {
        return delUser(userIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('system/user/export', {
        ...this.queryParams
      }, `user_${new Date().getTime()}.xlsx`)
    },
    /** 导入按钮操作 */
    handleImport() {
      this.upload.title = "用户导入"
      this.upload.open = true
    },
    /** 下载模板操作 */
    importTemplate() {
      this.download('system/user/importTemplate', {
      }, `user_template_${new Date().getTime()}.xlsx`)
    },
    // 文件上传中处理
    handleFileUploadProgress(event, file, fileList) {
      this.upload.isUploading = true
    },
    // 文件上传成功处理
    handleFileSuccess(response, file, fileList) {
      this.upload.open = false
      this.upload.isUploading = false
      this.$refs.upload.clearFiles()
      this.$alert("<div style='overflow: auto;overflow-x: hidden;max-height: 70vh;padding: 10px 20px 0;'>" + response.msg + "</div>", "导入结果", { dangerouslyUseHTMLString: true })
      this.getList()
    },
    // 提交上传文件
    submitFileForm() {
      const file = this.$refs.upload.uploadFiles
      if (!file || file.length === 0 || !file[0].name.toLowerCase().endsWith('.xls') && !file[0].name.toLowerCase().endsWith('.xlsx')) {
        this.$modal.msgError("请选择后缀为 “xls”或“xlsx”的文件。")
        return
      }
      this.$refs.upload.submit()
    }
  }
}
</script>
