<template>
  <div class="app-container system-page">
        <div class="search-section">
      <el-form :model="queryParams" ref="queryForm" class="search-form" size="small" :inline="true">

      <el-form-item prop="noticeTitle">
        <el-input
          v-model="queryParams.noticeTitle"
          :placeholder="$t('common.form.placeholder') + $t('system.notice.noticeTitle')"
          clearable
          style="width: 160px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item prop="createBy">
        <el-input
          v-model="queryParams.createBy"
          :placeholder="$t('common.form.placeholder') + $t('system.notice.createBy')"
          clearable
          style="width: 160px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item prop="noticeType">
        <el-select v-model="queryParams.noticeType" :placeholder="$t('system.notice.noticeType')" clearable style="width: 160px">
          <el-option
            v-for="dict in dict.type.sys_notice_type"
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
          v-hasPermi="['system:notice:add']"
        >{{ $t('common.action.add') }}</el-button>
        <el-button
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:notice:edit']"
        >{{ $t('common.action.edit') }}</el-button>
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:notice:remove']"
        >{{ $t('common.action.delete') }}</el-button>
</div>



        </div>

    <el-table highlight-current-row v-loading="loading" :data="noticeList" :class="{ 'is-empty-table': !noticeList.length }" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" />
      <el-table-column :label="$t('common.prop.index')" prop="noticeId" width="72" />
      <el-table-column
        :label="$t('system.notice.noticeTitle')"
        prop="noticeTitle"
        :show-overflow-tooltip="true"
 />
      <el-table-column :label="$t('system.notice.noticeType')" prop="noticeType" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_notice_type" :value="scope.row.noticeType"/>
        </template>
      </el-table-column>
      <el-table-column :label="$t('system.notice.status')" prop="status" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_notice_status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column :label="$t('system.notice.createBy')" prop="createBy" width="100" />
      <el-table-column :label="$t('common.prop.createTime')" prop="createTime" width="100">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column
        v-if="checkPermi(['system:notice:edit', 'system:notice:remove'])"
        :label="$t('common.prop.action')"
        align="left"
        header-align="left"
        label-class-name="scada-action-column"
        class-name="scada-action-column"
        :width="$i18n.locale === 'en' ? 132 : 120"
        :fixed="noticeList.length ? 'right' : false"
      >
        <template slot-scope="scope">
          <div class="action-cell">
            <el-button
              size="mini"
              type="text"
              icon="el-icon-edit"
              @click="handleUpdate(scope.row)"
              v-hasPermi="['system:notice:edit']"
            >{{ $t('common.action.edit') }}</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-delete"
              @click="handleDelete(scope.row)"
              v-hasPermi="['system:notice:remove']"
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

    <!-- 添加或修改公告对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="780px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="auto">
        <el-row>
          <el-col :span="12">
            <el-form-item :label="$t('system.notice.noticeTitle')" prop="noticeTitle">
              <el-input v-model="form.noticeTitle" :placeholder="$t('common.form.placeholder') + $t('system.notice.noticeTitle')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('system.notice.noticeType')" prop="noticeType">
              <el-select v-model="form.noticeType" :placeholder="$t('common.form.placeholder') + $t('system.notice.noticeType')">
                <el-option
                  v-for="dict in dict.type.sys_notice_type"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="$t('system.notice.status')">
              <el-radio-group v-model="form.status">
                <el-radio
                  v-for="dict in dict.type.sys_notice_status"
                  :key="dict.value"
                  :label="dict.value"
                >{{dict.label}}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="$t('system.notice.noticeContent')">
              <editor v-model="form.noticeContent" :min-height="192"/>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">{{ $t('common.action.ok') }}</el-button>
        <el-button @click="cancel">{{ $t('common.action.cancel') }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listNotice, getNotice, delNotice, addNotice, updateNotice } from "@/api/system/notice"

export default {
  name: "Notice",
  dicts: ['sys_notice_status', 'sys_notice_type'],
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
      // 公告表格数据
      noticeList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        noticeTitle: undefined,
        createBy: undefined,
        status: undefined
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        noticeTitle: [
          { required: true, message: this.$t('system.notice.noticeTitle') + this.$t('common.form.notEmpty'), trigger: "blur" }
        ],
        noticeType: [
          { required: true, message: this.$t('system.notice.noticeType') + this.$t('common.form.notEmpty'), trigger: "change" }
        ]
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** 查询公告列表 */
    getList() {
      this.loading = true
      listNotice(this.queryParams).then(response => {
        this.noticeList = response.rows
        this.total = response.total
        this.loading = false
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
        noticeId: undefined,
        noticeTitle: undefined,
        noticeType: undefined,
        noticeContent: undefined,
        status: "0"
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
      this.resetForm("queryForm")
      this.handleQuery()
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.noticeId)
      this.single = selection.length!=1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      const isEn = this.$store.state.app.language === 'en'
      this.title = this.$t('common.action.add') + ' ' + (isEn ? 'Notice' : '通知公告')
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const noticeId = row.noticeId || this.ids
      getNotice(noticeId).then(response => {
        this.form = response.data
        this.open = true
        const isEn = this.$store.state.app.language === 'en'
        this.title = this.$t('common.action.edit') + ' ' + (isEn ? 'Notice' : '通知公告')
      })
    },
    /** 提交按钮 */
    submitForm: function() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.noticeId != undefined) {
            updateNotice(this.form).then(() => {
              this.$modal.msgSuccess(this.$t('system.user.profile.updateSuccess'))
              this.open = false
              this.getList()
            })
          } else {
            addNotice(this.form).then(() => {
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
      const noticeIds = row.noticeId || this.ids
      const isEn = this.$store.state.app.language === 'en'
      const noticeText = isEn ? 'Notice' : '通知公告'
      this.$modal.confirm(this.$t('common.message.confirmExecute')).then(function() {
        return delNotice(noticeIds)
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
