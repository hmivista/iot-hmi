<template>
  <div class="app-container var-template-page">
    <div v-if="showAlert" class="page-tip">
      <i class="el-icon-info page-tip__icon" />
      <div class="page-tip__main">
        <div class="page-tip__item">
          <span class="page-tip__tag">{{ $t('varTemplate.tip.tag') }}</span>
          <span class="page-tip__text">{{ $t('varTemplate.tip.desc') }}</span>
        </div>
      </div>
      <i class="el-icon-close page-tip__close" @click="closeAlert" />
    </div>

    <div class="search-section">
      <el-form ref="queryForm" :inline="true" :model="queryParams" size="small" class="search-form">
        <el-form-item>
          <el-input
            v-model="queryParams.varTplNo"
            :placeholder="$t('varTemplate.search.templateNo')"
            clearable
            style="width: 160px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item>
          <el-input
            v-model="queryParams.varTplName"
            :placeholder="$t('varTemplate.search.templateName')"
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
        <el-button type="primary" size="mini" icon="el-icon-plus" @click="handleAdd" v-hasPermi="['iot:vartpl:add']">{{ $t('common.action.add') }}</el-button>
        <el-button
          size="mini"
          :icon="sortEditing ? 'el-icon-check' : 'el-icon-sort'"
          @click="handleSortAction"
          v-hasPermi="['iot:vartpl:edit']"
        >{{ sortEditing ? $t('varTemplate.search.saveSort') : $t('varTemplate.search.sort') }}</el-button>
      </div>
    </div>

    <el-table ref="varTplTable" v-loading="loading" :data="varTemplateList" highlight-current-row>
      <el-table-column :label="$t('varTemplate.table.templateNo')" prop="varTplNo" min-width="140" show-overflow-tooltip />
      <el-table-column :label="$t('varTemplate.table.templateName')" prop="varTplName" min-width="160" show-overflow-tooltip />
      <el-table-column :label="$t('varTemplate.table.deptName')" prop="deptName" min-width="140" show-overflow-tooltip>
        <template slot-scope="scope">
          <span>{{ scope.row.deptName || scope.row.deptId || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('varTemplate.table.varItemCount')" prop="varItemCount" min-width="140">
        <template slot-scope="scope">
          <span :class="['var-count-badge', varItemCountClass(scope.row.varItemCount)]">
            {{ varItemCountValue(scope.row.varItemCount) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('varTemplate.table.createTime')" prop="createTime" min-width="150">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('varTemplate.table.remark')" prop="remark" min-width="160" show-overflow-tooltip>
        <template slot-scope="scope">
          <span>{{ scope.row.remark || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label-class-name="scada-action-column" header-align="left"
 v-if="sortEditing || checkPermi(['vartpl:variable:list', 'iot:vartpl:remove'])"
 :label="sortEditing ? $t('varTemplate.search.sort') : $t('common.prop.action')"
 align="left"
 class-name="scada-action-column"
 :width="$i18n.locale === 'en' ? 224 : 176" fixed="right"
 >
        <template slot-scope="scope">
          <div class="action-cell">
            <el-input-number
              v-if="sortEditing"
              v-model="scope.row.sort"
              controls-position="right"
              :min="0"
              size="mini"
              class="sort-input"
            />
            <template v-else>
              <el-button size="mini" type="text" icon="el-icon-setting" @click="handleUpdate(scope.row)" v-hasPermi="['vartpl:variable:list']">{{ $t('varTemplate.table.configure') }}</el-button>
              <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['iot:vartpl:remove']">{{ $t('common.action.delete') }}</el-button>
              <!-- 「更多」下拉：目前只放"复制"，以后再有低频操作也往这里加，
                   避免行内按钮越堆越多。写法照抄 monitor/job/index.vue。 -->
              <el-dropdown size="mini" @command="(command) => handleCommand(command, scope.row)"
                           v-hasPermi="['iot:vartpl:copy']">
                <el-button size="mini" type="text" icon="el-icon-d-arrow-right">{{ $t('common.prop.more') }}</el-button>
                <el-dropdown-menu slot="dropdown">
                  <el-dropdown-item command="handleCopy" icon="el-icon-copy-document"
                                    v-hasPermi="['iot:vartpl:copy']">{{ $t('varTemplate.copy') }}</el-dropdown-item>
                </el-dropdown-menu>
              </el-dropdown>
            </template>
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

    <el-dialog :title="title" :visible.sync="open" width="620px" append-to-body :close-on-click-modal="false" class="iot-form-dialog">
      <el-form ref="form" :model="form" :rules="rules" label-width="auto" size="small" class="dialog-form">
        <el-form-item :label="$t('varTemplate.form.labelTemplateName')" prop="varTplName">
          <el-input v-model="form.varTplName" :placeholder="$t('varTemplate.form.placeholderTemplateName')" />
        </el-form-item>
        <el-form-item :label="$t('varTemplate.form.labelDept')" prop="deptId">
          <el-cascader
            v-model="form.deptId"
            :options="deptOptions"
            :props="deptCascaderProps"
            :placeholder="$t('varTemplate.form.placeholderDept')"
            clearable
            filterable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="$t('varTemplate.form.labelRemark')">
          <el-input v-model="form.remark" type="textarea" :rows="3" :placeholder="$t('varTemplate.form.placeholderRemark')" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">{{ $t('common.action.ok') }}</el-button>
        <el-button @click="cancel">{{ $t('common.action.cancel') }}</el-button>
      </div>
    </el-dialog>

    <!-- 复制变量模板：只需要用户填一个新名称 -->
    <el-dialog title="复制变量模板" :visible.sync="copyOpen" width="440px" append-to-body
               :close-on-click-modal="false" @closed="handleCopyClosed">
      <el-form ref="copyForm" :model="copyForm" :rules="copyRules" label-width="auto">
        <el-form-item :label="$t('varTemplate.sourceTemplate')">
          <span class="copy-source-name">{{ copyForm.sourceName }}</span>
        </el-form-item>
        <el-form-item :label="$t('varTemplate.newTemplateName')" prop="newName">
          <el-input v-model="copyForm.newName" maxlength="50" show-word-limit
                    :placeholder="$t('varTemplate.placeholderNewName')"
                    @keyup.enter.native="submitCopy" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="copyOpen = false">{{ $t('common.action.cancel') }}</el-button>
        <el-button type="primary" :loading="copyLoading" @click="submitCopy">{{ $t('common.action.ok') }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listVarTemplate, getVarTemplate, addVarTemplate, updateVarTemplate, delVarTemplate, updateVarTemplateSort, copyVarTemplate } from '@/api/iot/varTemplate'
import { deptTreeSelect } from '@/api/system/user'

export default {
  name: 'ViewVariableTemplate',
  data() {
    return {
      // ── 复制模板弹框 ──
      copyOpen: false,
      copyLoading: false,
      copyForm: {
        sourceVarTplId: null,
        sourceName: '',
        newName: ''
      },
      copyRules: {
        newName: [
          { required: true, message: '请输入新模板名称', trigger: 'blur' },
          { min: 1, max: 50, message: '长度在 1 到 50 个字符', trigger: 'blur' },
          { validator: (rule, value, callback) => {
              if (value && !value.trim()) {
                callback(new Error('名称不能全是空格'))
              } else {
                callback()
              }
            }, trigger: 'blur' }
        ]
      },

      showAlert: true,
      loading: false,
      open: false,
      title: '',
      total: 0,
      varTemplateList: [],
      originalSorts: {},
      sortEditing: false,
      deptOptions: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        varTplNo: null,
        varTplName: null
      },
      form: {},

      deptCascaderProps: {
        value: 'id',
        label: 'label',
        children: 'children',
        emitPath: false,
        checkStrictly: true
      }
    }
  },
  computed: {
    rules() {
      return {
        varTplName: [{ required: true, message: this.$t('varTemplate.message.templateNameRequired'), trigger: 'blur' }],
        deptId: [{ required: true, message: this.$t('varTemplate.message.deptRequired'), trigger: 'change' }]
      }
    }
  },
  created() {
    this.getList()
    this.getDeptOptions()
  },
  methods: {
    closeAlert() {
      this.showAlert = false
    },
    getList() {
      this.loading = true
      listVarTemplate(this.queryParams).then(response => {
        this.varTemplateList = (response.rows || []).map(item => ({
          ...item,
          sort: item.sort != null ? Number(item.sort) : 0
        }))
        this.total = response.total
        if (this.sortEditing) {
          this.recordOriginalSorts(this.varTemplateList)
        }
        this.loading = false
        this.refreshTableLayout()
      })
    },
    getDeptOptions() {
      deptTreeSelect().then(response => {
        const deptTree = JSON.parse(JSON.stringify(response.data || []))
        this.deptOptions = this.filterDisabledDept(deptTree)
      })
    },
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
    reset() {
      this.form = {
        varTplId: null,
        varTplName: null,
        deptId: null,
        remark: null
      }
      this.resetForm('form')
    },
    handleQuery() {
      this.sortEditing = false
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm('queryForm')
      this.handleQuery()
    },
    handleAdd() {
      this.reset()
      this.open = true
      this.title = this.$t('varTemplate.form.addTitle')
    },
    handleUpdate(row) {
      this.$router.push('/device/ViewVariableTemplateItems/' + row.varTplId)
    },
    handleSettings(row) {
      this.reset()
      getVarTemplate(row.varTplId).then(response => {
        this.form = response.data
        this.open = true
        this.title = this.$t('varTemplate.form.editTitle')
      })
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (valid) {
          const request = this.form.varTplId != null ? updateVarTemplate(this.form) : addVarTemplate(this.form)
          request.then(() => {
            this.$modal.msgSuccess(this.form.varTplId != null ? this.$t('varTemplate.message.editSuccess') : this.$t('varTemplate.message.addSuccess'))
            this.open = false
            this.getList()
          })
        }
      })
    },
    /** 「更多」下拉的命令分发（照抄 monitor/job 的写法） */
    handleCommand(command, row) {
      if (command === 'handleCopy') {
        this.handleCopy(row)
      }
    },

    /** 打开复制弹框：默认名称 = 原名 + "-副本"，用户可以改 */
    handleCopy(row) {
      this.copyForm = {
        sourceVarTplId: row.varTplId,
        sourceName: row.varTplName,
        newName: (row.varTplName || '') + '-副本'
      }
      this.copyLoading = false
      this.copyOpen = true
      // 打开时清掉上一次的红字校验提示。
      // 注意只调 clearValidate()，不要用 resetFields() —— 后者的语义是
      // "恢复到 el-form-item 首次渲染时的快照"，会把上面刚设好的默认值覆盖掉。
      this.$nextTick(() => {
        if (this.$refs.copyForm) this.$refs.copyForm.clearValidate()
      })
    },

    /** 弹框关闭后清一下，避免下次打开还留着上次的输入 */
    handleCopyClosed() {
      this.copyForm = { sourceVarTplId: null, sourceName: '', newName: '' }
      this.copyLoading = false
    },

    /** 提交复制 */
    submitCopy() {
      this.$refs.copyForm.validate(valid => {
        if (!valid) return
        this.copyLoading = true
        copyVarTemplate({
          sourceVarTplId: this.copyForm.sourceVarTplId,
          newName: this.copyForm.newName.trim()
        }).then(() => {
          this.$modal.msgSuccess(this.$t('varTemplate.copySuccess'))
          this.copyOpen = false
          this.getList()
        }).finally(() => {
          this.copyLoading = false
        })
      })
    },

    handleDelete(row) {
      this.$modal.confirm(this.$t('common.message.confirmExecute')).then(() => {
        if (Number(row.deviceBindCount) > 0) {
          this.$modal.msgWarning(this.$t('varTemplate.message.deleteBoundError'))
          return Promise.reject('bound')
        }
        return delVarTemplate(row.varTplId)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(this.$t('varTemplate.message.deleteSuccess'))
      }).catch(() => {})
    },
    recordOriginalSorts(list) {
      const sorts = {}
      list.forEach(item => {
        sorts[item.varTplId] = item.sort
      })
      this.originalSorts = sorts
    },
    refreshTableLayout() {
      this.$nextTick(() => {
        if (this.$refs.varTplTable) {
          this.$refs.varTplTable.doLayout()
        }
      })
    },
    exitSortMode(reload) {
      this.sortEditing = false
      if (reload) {
        this.getList()
        return
      }
      this.varTemplateList.forEach(item => {
        if (Object.prototype.hasOwnProperty.call(this.originalSorts, item.varTplId)) {
          item.sort = this.originalSorts[item.varTplId]
        }
      })
      this.refreshTableLayout()
    },
    handleSortAction() {
      if (!this.sortEditing) {
        this.sortEditing = true
        this.recordOriginalSorts(this.varTemplateList)
        this.refreshTableLayout()
        return
      }
      // 【修】保存时先按当前 sort 排好序，再统一回写成连续的 1..N，然后全量提交。
      //
      // 原来的写法只收集"值发生了变化"的那几条，会出两个问题：
      //   ① 重复值：原顺序 A=1,B=2,C=3，把 C 改成 1 后只提交 {C:1}，
      //      落库后 A 和 C 的 sort 都是 1 —— 排序立刻错乱。
      //   ② 断号/重号：用户可能把两行改成同一个数字或留出空号，
      //      直接落库后顺序依然不可预期。
      // 现在改成：先用当前 sort 排一次，重新编号 1..N，再全量提交。
      // 这样落库的永远是干净的连续序号。
      const finalList = [...this.varTemplateList].sort((a, b) => {
        const sa = Number(a.sort) || 0
        const sb = Number(b.sort) || 0
        return sa - sb
      })
      finalList.forEach((item, index) => {
        item.sort = index + 1
      })

      let changed = false
      finalList.forEach(item => {
        if (String(this.originalSorts[item.varTplId]) !== String(item.sort)) {
          changed = true
        }
      })
      if (!changed) {
        this.$modal.msgWarning(this.$t('varTemplate.message.sortUnchanged'))
        this.exitSortMode(false)
        return
      }
      updateVarTemplateSort({
        varTplIds: finalList.map(item => item.varTplId).join(','),
        sorts: finalList.map(item => item.sort).join(',')
      }).then(() => {
        this.$modal.msgSuccess(this.$t('varTemplate.message.sortSuccess'))
        this.exitSortMode(true)
      })
    },
    cancel() {
      this.open = false
      this.reset()
    },
    varItemCountValue(count) {
      return count != null ? count : 0
    },
    varItemCountClass(count) {
      return this.varItemCountValue(count) > 0 ? 'var-count-badge--active' : 'var-count-badge--empty'
    }
  }
}
</script>

<style scoped>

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
.action-cell .sort-input {
  width: 88px;
}
.action-cell ::v-deep .el-button {
  margin-left: 0;
  white-space: nowrap;
}
.action-cell ::v-deep .el-button + .el-button {
  margin-left: 0;
}
.action-cell ::v-deep .el-dropdown {
  display: inline-flex;
  flex: 0 0 auto;
}

.iot-form-dialog :deep(.el-dialog) {
  border-radius: 12px;
  overflow: hidden;
}
.iot-form-dialog :deep(.el-dialog__header) {
  padding: 18px 24px 14px;
  border-bottom: 1px solid #eef1f5;
}
.iot-form-dialog :deep(.el-dialog__body) {
  padding: 22px 24px 10px;
}
.iot-form-dialog :deep(.el-dialog__footer) {
  padding: 14px 24px 20px;
  border-top: 1px solid #eef1f5;
}
.var-count-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
  min-width: 36px;
  height: 24px;
  padding: 0 10px;
  border-radius: 12px;
  font-size: 13px;
  font-weight: 600;
  line-height: 1;
  font-variant-numeric: tabular-nums;
}
.var-count-badge--active {
  color: var(--color-primary);
  background: var(--color-primary-light-9);
  border: 1px solid var(--color-primary-light-7);
}
.var-count-badge--empty {
  color: #909399;
  background: #f4f4f5;
  border: 1px solid transparent;
}
</style>
