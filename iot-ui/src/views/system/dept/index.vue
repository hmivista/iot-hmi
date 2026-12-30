<template>
  <div class="app-container system-page dept-page">
    <el-row :gutter="20">
      <splitpanes :horizontal="this.$store.getters.device === 'mobile'" class="default-theme">
        <!-- 左栏：地区树，点击即按地区过滤组织 -->
        <pane size="16">
          <div class="side-tree-panel">
            <div class="side-tree-panel__header">
              <span class="side-tree-panel__title">{{ $t('system.dept.regionTitle') }}</span>
            </div>
            <div class="side-tree-panel__search">
              <el-input
                v-model="regionKeyword"
                :placeholder="$t('system.dept.regionFilterPlaceholder')"
                clearable
                size="small"
                prefix-icon="el-icon-search"
              />
            </div>
            <div class="side-tree-panel__body">
              <el-tree
                ref="regionTree"
                :data="regionOptions"
                :props="regionProps"
                :expand-on-click-node="false"
                :filter-node-method="filterRegionNode"
                node-key="id"
                default-expand-all
                highlight-current
                @node-click="handleRegionClick"
              >
                <span class="side-tree-node" slot-scope="{ node, data }">
                  <i v-if="data.icon" class="side-tree-node__icon" :class="data.icon"></i>
                  <span class="side-tree-node__label">{{ node.label }}</span>
                </span>
              </el-tree>
            </div>
          </div>
        </pane>
        <!-- 右栏：组织列表 -->
        <pane size="84">
          <el-col>
        <div class="search-section">
      <el-form :model="queryParams" ref="queryForm" class="search-form" size="small" :inline="true">

      <el-form-item prop="deptName">
        <el-input
          v-model="queryParams.deptName"
          :placeholder="$t('common.form.placeholder') + $t('system.dept.deptName')"
          clearable
          @keyup.enter.native="handleQuery"
         style="width: 160px" />
      </el-form-item>
      <el-form-item prop="status">
        <el-select v-model="queryParams.status" :placeholder="$t('system.dept.deptStatus')" clearable style="width: 160px">
          <el-option
            v-for="dict in dict.type.sys_normal_disable"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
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
          v-hasPermi="['system:dept:add']"
        >{{ $t('common.action.add') }}</el-button>
        <el-button
          icon="el-icon-check"
          size="mini"
          @click="handleSaveSort"
          v-hasPermi="['system:dept:edit']"
        >{{ $t('system.menu.saveSort') }}</el-button>
        <el-button
          type="info"
          plain
          icon="el-icon-sort"
          size="mini"
          @click="toggleExpandAll"
        >{{ $t('system.role.expandCollapse') }}</el-button>
</div>



        </div>

    <el-table
      v-if="refreshTable"
      v-loading="loading"
      :data="deptList"
      row-key="deptId"
      :default-expand-all="isExpandAll"
      :tree-props="{children: 'children', hasChildren: 'hasChildren'}"
    >
      <!-- 组织名称是这一行最主要的信息，单独给到 220 并开单行省略：
           原来 150 和其他八列同权弹性分配，实际只分到 ~170px，
           名字长一点就被挤成两行（如“湖南宝光水性搅拌器”） -->
      <el-table-column prop="deptName" :label="$t('system.dept.deptName')" :min-width="220" show-overflow-tooltip></el-table-column>
      <el-table-column :label="$t('system.dept.regionName')" :min-width="140">
        <template slot-scope="scope">
          <span>{{ scope.row.regionName || $t('system.dept.regionUnknown') }}</span>
        </template>
      </el-table-column>
      <!-- 联系人、手机号来自注册时填写的联系人与联系电话 -->
      <el-table-column prop="leader" :label="$t('system.dept.leader')" :min-width="140">
        <template slot-scope="scope">
          <span :class="{ 'cell-empty': !scope.row.leader }">{{ scope.row.leader || $t('system.dept.contactEmpty') }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="phone" :label="$t('common.prop.phoneNumber')" :min-width="140">
        <template slot-scope="scope">
          <span v-if="scope.row.phone" class="copyable" v-clipboard:copy="scope.row.phone" v-clipboard:success="handleCopySuccess" :title="$t('system.dept.clickCopy')">{{ scope.row.phone }}</span>
          <span v-else class="cell-empty">{{ $t('system.dept.contactEmpty') }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="email" :label="$t('common.prop.email')" :min-width="140" show-overflow-tooltip>
        <template slot-scope="scope">
          <span v-if="scope.row.email" class="copyable" v-clipboard:copy="scope.row.email" v-clipboard:success="handleCopySuccess" :title="$t('system.dept.clickCopy')">{{ scope.row.email }}</span>
          <span v-else class="cell-empty">{{ $t('system.dept.contactEmpty') }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="deptNo" :label="$t('system.dept.deptNo')" :min-width="$i18n.locale === 'en' ? 145 : 130">
        <template slot-scope="scope">
          <span v-if="scope.row.deptNo" class="copyable" v-clipboard:copy="scope.row.deptNo" v-clipboard:success="handleCopySuccess" :title="$t('system.dept.clickCopy')">{{ scope.row.deptNo }}</span>
          <span v-else class="cell-empty">-</span>
        </template>
      </el-table-column>
      <el-table-column prop="orderNum" :label="$t('system.menu.orderNum')" :min-width="140">
        <template slot-scope="scope">
          <el-input-number v-model="scope.row.orderNum" controls-position="right" :min="0" size="mini" style="width: 110px" />
        </template>
      </el-table-column>
      <el-table-column prop="status" :label="$t('common.prop.status')" :min-width="140">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label-class-name="scada-action-column" header-align="left" v-if="checkPermi(['system:dept:edit', 'system:dept:add', 'system:dept:remove'])" :label="$t('common.prop.action')" align="left" class-name="scada-action-column" :width="canAssignRegion ? ($i18n.locale === 'en' ? 250 : 240) : ($i18n.locale === 'en' ? 168 : 164)" fixed="right">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['system:dept:edit']"
          >{{ $t('common.action.edit') }}</el-button>
          <el-button
            v-if="canAssignRegion"
            size="mini"
            type="text"
            icon="el-icon-user"
            @click="openDeptUsers(scope.row)"
          >{{ $t('system.dept.viewUsers') }}</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-plus"
            @click="handleAdd(scope.row)"
            v-hasPermi="['system:dept:add']"
          >{{ $t('common.action.add') }}</el-button>
          <el-button
            v-if="scope.row.parentId != 0"
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['system:dept:remove']"
          >{{ $t('common.action.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- {{ title }} -->
    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="auto">
        <el-row v-if="form.parentId !== 0 || canAssignRegion">
          <el-col :span="canAssignRegion && form.parentId !== 0 ? 12 : 24" v-if="form.parentId !== 0">
            <el-form-item :label="$t('system.dept.parentDept')" prop="parentId">
              <treeselect v-model="form.parentId" :options="deptOptions" :normalizer="normalizer" :placeholder="$t('common.form.placeholder') + $t('system.dept.parentDept')" />
            </el-form-item>
          </el-col>
          <el-col :span="canAssignRegion && form.parentId !== 0 ? 12 : 24" v-if="canAssignRegion">
            <el-form-item :label="$t('system.dept.regionName')" prop="regionCode">
              <el-select
                v-model="form.regionCode"
                :placeholder="$t('system.dept.regionPlaceholder')"
                clearable
                filterable
                style="width: 100%"
                @change="handleRegionChange"
              >
                <el-option v-for="item in provinceList" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="$t('system.dept.deptName')" prop="deptName">
              <el-input v-model="form.deptName" :placeholder="$t('common.form.placeholder') + $t('system.dept.deptName')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.orderNum')" prop="orderNum">
              <el-input-number v-model="form.orderNum" controls-position="right" :min="0" class="form-number" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="$t('system.dept.leader')" prop="leader">
              <el-input v-model="form.leader" :placeholder="$t('common.form.placeholder') + $t('system.dept.leader')" maxlength="20" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('common.prop.phoneNumber')" prop="phone">
              <el-input v-model="form.phone" :placeholder="$t('common.form.placeholder') + $t('common.prop.phoneNumber')" maxlength="11" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="$t('common.prop.email')" prop="email">
              <el-input v-model="form.email" :placeholder="$t('common.form.placeholder') + $t('common.prop.email')" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('common.prop.status')">
              <el-radio-group v-model="form.status">
                <el-radio
                  v-for="dict in dict.type.sys_normal_disable"
                  :key="dict.value"
                  :label="dict.value"
                >{{dict.label}}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">{{ $t('common.action.ok') }}</el-button>
        <el-button @click="cancel">{{ $t('common.action.cancel') }}</el-button>
      </div>
    </el-dialog>

    <!-- 组织下的用户（按组织树查看，含子组织） -->
    <el-dialog
      :title="userDialogTitle"
      :visible.sync="userDialogOpen"
      :width="$i18n.locale === 'en' ? '1080px' : '1040px'"
      append-to-body
      class="dept-user-dialog"
    >
      <div class="dept-user-layout">
        <div class="dept-user-tree">
          <div class="dept-user-tree__title">{{ $t('system.dept.userTreeTitle') }}</div>
          <el-tree
            ref="deptUserTree"
            v-loading="deptTreeLoading"
            :data="userDeptTree"
            node-key="deptId"
            :props="{ label: 'deptName', children: 'children' }"
            :expand-on-click-node="false"
            default-expand-all
            highlight-current
            @node-click="handleUserTreeClick"
          >
            <span slot-scope="{ data }" class="dept-user-tree__node">
              <span class="dept-user-tree__name">{{ data.deptName }}</span>
              <span class="dept-user-tree__count">{{ data.totalCount }}</span>
            </span>
          </el-tree>
        </div>
        <div class="dept-user-main">
          <div class="dept-user-bar">
            <span class="dept-user-bar__scope">{{ userScopeName }}<em class="dept-user-bar__tip">{{ $t('system.dept.userScopeTip') }}</em></span>
            <span class="dept-user-bar__total">{{ $t('system.dept.userTotal') }} {{ deptUserAllTotal }}</span>
          </div>
          <el-table v-loading="userLoading" :data="deptUserList" size="small" border>
            <el-table-column prop="nickName" :label="$t('system.user.userName')" min-width="120" show-overflow-tooltip />
            <el-table-column prop="userName" :label="$t('system.user.loginAccount')" min-width="110" show-overflow-tooltip />
            <el-table-column prop="phonenumber" :label="$t('system.user.phonenumber')" min-width="130" />
            <el-table-column :label="$t('system.dept.userDept')" min-width="140" show-overflow-tooltip>
              <template slot-scope="scope">
                {{ (scope.row.dept && scope.row.dept.deptName) || $t('system.dept.regionUnknown') }}
              </template>
            </el-table-column>
            <el-table-column prop="status" :label="$t('system.user.userStatus')" :width="$i18n.locale === 'en' ? 108 : 84" align="center">
              <template slot-scope="scope">
                <dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status" />
              </template>
            </el-table-column>
            <el-table-column prop="createTime" :label="$t('system.dept.createTime')" min-width="140" />
          </el-table>
          <pagination
            v-show="deptUserTotal > 0"
            :total="deptUserTotal"
            :page.sync="deptUserQuery.pageNum"
            :limit.sync="deptUserQuery.pageSize"
            @pagination="getDeptUsers"
          />
        </div>
      </div>
    </el-dialog>
          </el-col>
        </pane>
      </splitpanes>
    </el-row>
  </div>
</template>

<script>
import { listDept, getDept, delDept, addDept, updateDept, updateDeptSort, listDeptExcludeChild } from "@/api/system/dept"
import { listUser, countUserByDept } from "@/api/system/user"
import { getProvinces } from "@/api/login"
import Treeselect from "@riophae/vue-treeselect"
import "@riophae/vue-treeselect/dist/vue-treeselect.css"
import { Splitpanes, Pane } from "splitpanes"
import "splitpanes/dist/splitpanes.css"

export default {
  name: "Dept",
  dicts: ['sys_normal_disable'],
  components: { Treeselect, Splitpanes, Pane },
  data() {
    return {
      // 遮罩层
      loading: true,
      // 显示搜索条件
      // 表格树数据
      deptList: [],
      // 部门树选项
      deptOptions: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 是否展开，默认全部展开
      isExpandAll: true,
      // 重新渲染表格状态
      refreshTable: true,
      // 记录原始排序，用于对比变更
      originalOrders: {},
      // 地区树搜索关键字
      regionKeyword: "",
      // 当前选中的地区编码，空串表示全部地区
      currentRegionCode: "",
      // 地区树数据
      regionOptions: [],
      // 省级行政区（供组织表单选择地区）
      provinceList: [],
      // 组织用户弹窗
      userDialogOpen: false,
      userDialogTitle: "",
      userLoading: false,
      deptUserList: [],
      deptUserTotal: 0,
      deptUserQuery: {
        pageNum: 1,
        pageSize: 10,
        deptId: undefined
      },
      // 弹窗内的组织树
      deptTreeLoading: false,
      userDeptTree: [],
      userScopeName: "",
      deptUserAllTotal: 0,
      allDeptList: [],
      deptCountMap: {},
      // 地区树字段映射
      regionProps: { children: "children", label: "label" },
      // 查询参数
      queryParams: {
        deptName: undefined,
        status: undefined,
        regionCode: undefined
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        parentId: [
          { required: true, message: this.$t('system.dept.parentDept') + this.$t('common.form.notEmpty'), trigger: "blur" }
        ],
        deptName: [
          { required: true, message: this.$t('system.dept.deptName') + this.$t('common.form.notEmpty'), trigger: "blur" }
        ],
        orderNum: [
          { required: true, message: this.$t('system.menu.orderNum') + this.$t('common.form.notEmpty'), trigger: "blur" }
        ],
        email: [
          {
            type: "email",
            message: this.$t('system.user.profile.validEmail'),
            trigger: ["blur", "change"]
          }
        ],
        phone: [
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
    /** 仅主系统（平台管理员）可给组织指定地区 */
    canAssignRegion() {
      const roles = this.$store.getters.roles || []
      return roles.includes('admin')
    }
  },
  watch: {
    regionKeyword(val) {
      this.$refs.regionTree && this.$refs.regionTree.filter(val)
    }
  },
  created() {
    this.getRegionOptions()
    this.getList()
  },
  methods: {
    /** 查询部门列表 */
    getList() {
      this.loading = true
      this.queryParams.regionCode = this.currentRegionCode || undefined
      listDept(this.queryParams).then(response => {
        this.deptList = this.handleTree(response.data, "deptId")
        // 记录原始排序值
        this.recordOriginalOrders(this.deptList)
        this.loading = false
      })
    },
    /** 加载地区树（全部 / 未分配 / 省级行政区） */
    getRegionOptions() {
      getProvinces().then(response => {
        const provinces = (response.data || []).map(item => ({
          id: item.regionCode,
          label: item.regionName
        }))
        this.provinceList = provinces
        this.regionOptions = [
          { id: "all", label: this.$t('system.dept.regionAll'), icon: "el-icon-map-location" },
          { id: "none", label: this.$t('system.dept.regionNone'), icon: "el-icon-warning-outline" },
          ...provinces
        ]
        this.$nextTick(() => {
          this.$refs.regionTree && this.$refs.regionTree.setCurrentKey("all")
        })
      }).catch(() => {
        this.$modal.msgError(this.$t('system.dept.regionLoadFail'))
      })
    },
    /** 地区树节点过滤 */
    filterRegionNode(value, data) {
      if (!value) return true
      return data.label.indexOf(value) !== -1
    },
    /** 点击地区节点 */
    handleRegionClick(data) {
      const code = data.id === "all" ? "" : data.id
      if (code === this.currentRegionCode) return
      this.currentRegionCode = code
      this.handleQuery()
    },
    /** 转换部门数据结构 */
    normalizer(node) {
      if (node.children && !node.children.length) {
        delete node.children
      }
      return {
        id: node.deptId,
        label: node.deptName,
        children: node.children
      }
    },
    // 取消按钮
    cancel() {
      this.open = false
      this.reset()
    },
    // 表单重置
    reset() {
      this.form = {
        deptId: undefined,
        parentId: undefined,
        deptName: undefined,
        orderNum: undefined,
        leader: undefined,
        phone: undefined,
        email: undefined,
        status: "0",
        regionCode: undefined,
        regionName: undefined
      }
      this.resetForm("form")
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.getList()
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    /** 新增按钮操作 */
    handleAdd(row) {
      this.reset()
      // 左侧地区树选中了某个省份时，新组织默认归入该地区
      if (this.currentRegionCode && this.currentRegionCode !== 'all' && this.currentRegionCode !== 'none') {
        this.form.regionCode = this.currentRegionCode
        const hit = this.provinceList.find(item => item.id === this.currentRegionCode)
        this.form.regionName = hit ? hit.label : undefined
      }
      if (row != undefined) {
        this.form.parentId = row.deptId
      }
      this.open = true
      this.title = this.$t('system.dept.addTitle')
      listDept().then(response => {
        this.deptOptions = this.handleTree(response.data, "deptId")
      })
    },
    /** 展开/折叠操作 */
    toggleExpandAll() {
      this.refreshTable = false
      this.isExpandAll = !this.isExpandAll
      this.$nextTick(() => {
        this.refreshTable = true
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      getDept(row.deptId).then(response => {
        this.form = response.data
        this.open = true
        this.title = this.$t('system.dept.editTitle')
        listDeptExcludeChild(row.deptId).then(response => {
          this.deptOptions = this.handleTree(response.data, "deptId")
          if (this.deptOptions.length == 0) {
            const noResultsOptions = { deptId: this.form.parentId, deptName: this.form.parentName, children: [] }
            this.deptOptions.push(noResultsOptions)
          }
        })
      })
    },
    /** 打开组织下的用户列表（组织树 + 人员，含所有子组织） */
    openDeptUsers(row) {
      this.deptUserQuery.deptId = row.deptId
      this.deptUserQuery.pageNum = 1
      this.userScopeName = row.deptName
      this.userDialogTitle = this.$t('system.dept.usersTitle') + ' · ' + row.deptName
      this.userDialogOpen = true
      this.loadUserDialogData(row.deptId)
    },
    /** 拉取组织树与各组织人数，再建树 */
    loadUserDialogData(rootDeptId) {
      this.deptTreeLoading = true
      Promise.all([listDept({}), countUserByDept()]).then(([deptRes, countRes]) => {
        this.allDeptList = (deptRes && deptRes.data) || []
        this.deptCountMap = {}
        ;((countRes && countRes.data) || []).forEach(item => {
          this.deptCountMap[item.deptId] = Number(item.userCount) || 0
        })
        this.userDeptTree = this.buildUserDeptTree(rootDeptId)
        this.deptUserAllTotal = this.userDeptTree.length ? this.userDeptTree[0].totalCount : 0
        this.deptTreeLoading = false
        this.$nextTick(() => {
          if (this.$refs.deptUserTree) {
            this.$refs.deptUserTree.setCurrentKey(rootDeptId)
          }
        })
        this.getDeptUsers()
      }).catch(() => {
        this.deptTreeLoading = false
        this.getDeptUsers()
      })
    },
    /** 以当前组织为根，构建含子组织的树；节点人数 = 自身 + 所有子孙 */
    buildUserDeptTree(rootDeptId) {
      const map = {}
      this.allDeptList.forEach(d => {
        map[d.deptId] = {
          deptId: d.deptId,
          parentId: d.parentId,
          deptName: d.deptName,
          children: [],
          directCount: this.deptCountMap[d.deptId] || 0
        }
      })
      const root = map[rootDeptId]
      if (!root) {
        return []
      }
      const fill = node => {
        node.children = this.allDeptList
          .filter(d => d.parentId === node.deptId)
          .map(d => map[d.deptId])
          .filter(Boolean)
        node.children.forEach(fill)
        node.totalCount = node.directCount + node.children.reduce((sum, c) => sum + c.totalCount, 0)
        return node
      }
      return [fill(root)]
    },
    /** 点击组织树节点：只看该组织（含其子组织）的人员 */
    handleUserTreeClick(data) {
      this.deptUserQuery.deptId = data.deptId
      this.deptUserQuery.pageNum = 1
      this.userScopeName = data.deptName
      this.deptUserAllTotal = data.totalCount || 0
      this.getDeptUsers()
    },
    /** 查询组织下的用户 */
    getDeptUsers() {
      this.userLoading = true
      listUser(this.deptUserQuery).then(response => {
        this.deptUserList = response.rows || []
        this.deptUserTotal = response.total || 0
        this.userLoading = false
      }).catch(() => {
        this.userLoading = false
      })
    },
    /** 选择地区后同步地区名称，随组织一起保存 */
    handleRegionChange(code) {
      if (!code) {
        this.form.regionName = undefined
        return
      }
      const hit = this.provinceList.find(item => item.id === code)
      this.form.regionName = hit ? hit.label : undefined
    },
    /** 提交按钮 */
    submitForm: function() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.deptId != undefined) {
            updateDept(this.form).then(() => {
              this.$modal.msgSuccess(this.$t('common.prop.success'))
              this.open = false
              this.getList()
            })
          } else {
            addDept(this.form).then(() => {
              this.$modal.msgSuccess(this.$t('common.prop.success'))
              this.open = false
              this.getList()
            })
          }
        }
      })
    },
    /** 递归记录原始排序 */
    recordOriginalOrders(list) {
      list.forEach(item => {
        this.originalOrders[item.deptId] = item.orderNum
        if (item.children && item.children.length) {
          this.recordOriginalOrders(item.children)
        }
      })
    },
    /** 保存排序 */
    handleSaveSort() {
      const changedDeptIds = []
      const changedOrderNums = []
      const collectChanged = (list) => {
        list.forEach(item => {
          if (String(this.originalOrders[item.deptId]) !== String(item.orderNum)) {
            changedDeptIds.push(item.deptId)
            changedOrderNums.push(item.orderNum)
          }
          if (item.children && item.children.length) {
            collectChanged(item.children)
          }
        })
      }
      collectChanged(this.deptList)
      if (changedDeptIds.length === 0) {
        this.$modal.msgWarning(this.$t('system.dept.noSortChange'))
        return
      }
      updateDeptSort({ deptIds: changedDeptIds.join(","), orderNums: changedOrderNums.join(",") }).then(() => {
        this.$modal.msgSuccess(this.$t('system.dept.sortSuccess'))
        this.recordOriginalOrders(this.deptList)
      })
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      this.$modal.confirm(this.$t('common.message.confirmExecute')).then(function() {
        return delDept(row.deptId)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(this.$t('common.prop.success'))
      }).catch(() => {})
    },
    /** 联系电话 / 邮箱 / 组织编号一键复制 */
    handleCopySuccess() {
      this.$modal.msgSuccess(this.$t('system.dept.copySuccess'))
    }
  }
}
</script>
<style scoped>
/* 排序数字框与同排输入框等宽，不再残留右侧空白 */
.form-number {
  width: 100%;
}

.form-number ::v-deep .el-input__inner {
  text-align: left;
}
</style>


<style scoped lang="scss">
/* 组织用户弹窗：左组织树 + 右人员表 */
.dept-user-layout {
  display: flex;
  align-items: stretch;
  gap: 14px;
}

.dept-user-tree {
  flex: 0 0 216px;
  align-self: flex-start;
  width: 216px;
  max-height: 460px;
  overflow: auto;
  padding: 6px 4px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafbfc;

  &__title {
    padding: 2px 8px 8px;
    font-size: 13px;
    color: #909399;
  }

  &__node {
    display: flex;
    align-items: center;
    justify-content: space-between;
    width: 100%;
    padding-right: 8px;
    font-size: 13px;
  }

  &__name {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__count {
    margin-left: 8px;
    color: #909399;
    font-size: 12px;
    flex: 0 0 auto;
  }

  ::v-deep .el-tree-node__content {
    height: 32px;
    border-radius: 4px;
    margin-bottom: 1px;
  }

  ::v-deep .el-tree-node.is-current > .el-tree-node__content {
    background: var(--color-primary-light-9);
    color: var(--color-primary);
  }
}

.dept-user-main {
  flex: 1;
  min-width: 0;
}

.dept-user-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 13px;
  color: #606266;

  &__scope {
    font-weight: 500;
    color: #303133;
  }

  &__tip {
    margin-left: 6px;
    font-style: normal;
    font-weight: 400;
    color: #909399;
  }

  &__total {
    color: #909399;
  }
}
</style>

<style scoped lang="scss">
/* 公共卡片样式见 assets/styles/side-tree-panel.scss，这里只保留地区树独有的分隔线 */
.dept-page ::v-deep .side-tree-panel__body .el-tree > .el-tree-node:nth-child(2)::after {
  content: '';
  display: block;
  height: 1px;
  margin: 6px 4px 0;
  background: #ebeef5;
}
</style>
