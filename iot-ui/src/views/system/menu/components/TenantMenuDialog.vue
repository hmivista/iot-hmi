<template>
  <el-dialog
    :title="isEdit ? $t('system.menu.ownEditTitle') : $t('system.menu.ownAddTitle')"
    :visible.sync="innerVisible"
    width="620px"
    append-to-body
    custom-class="tenant-menu-dialog"
    @closed="handleClosed"
  >
    <el-form ref="form" :model="form" :rules="rules" label-width="110px" size="small" class="own-form">
      <el-form-item :label="$t('system.menu.menuName')" prop="menuName">
        <el-input v-model="form.menuName" maxlength="50" :placeholder="$t('common.form.placeholder') + $t('system.menu.menuName')" />
      </el-form-item>
      <el-form-item :label="$t('system.menu.menuNameEn')" prop="menuNameEn">
        <el-input v-model="form.menuNameEn" maxlength="50" :placeholder="$t('common.form.placeholder') + $t('system.menu.menuNameEn')" />
      </el-form-item>
      <el-form-item :label="$t('system.menu.ownType')" prop="type">
        <el-radio-group v-model="form.type">
          <el-radio label="external">{{ $t('system.menu.ownTypeExternal') }}</el-radio>
          <el-radio label="group">{{ $t('system.menu.ownTypeGroup') }}</el-radio>
          <el-radio label="embed">{{ $t('system.menu.ownTypeEmbed') }}</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item :label="$t('system.menu.parentMenu')" prop="parentId">
        <parent-menu-select
          v-model="form.parentId"
          :options="parentOptions"
          :placeholder="$t('system.menu.topLevel')"
          :search-placeholder="$t('system.menu.searchMenu')"
          :empty-text="$t('system.menu.emptyMenu')"
          :blocked-tip="$t('system.menu.blockedTip')"
          :top-level-text="$t('system.menu.topLevel')"
        />
      </el-form-item>
      <!-- 两个分支要给不同 key：同位置同类型组件会被 Vue 复用，路径项的校验红字会跟到「菜单组」上 -->
      <el-form-item v-if="form.type !== 'group'" key="ownPath" :label="$t('system.menu.ownPath')" prop="path" :required="form.type !== 'group'">
        <el-input v-model="form.path" maxlength="200" :placeholder="form.type === 'external' ? 'https://example.com' : 'https://example.com'" />
        <div class="own-tip">
          {{ form.type === 'external' ? $t('system.menu.ownPathExternalTip') : $t('system.menu.ownPathEmbedTip') }}
        </div>
      </el-form-item>
      <el-form-item v-else key="ownGroupTip">
        <div class="own-tip own-tip--inline">{{ $t('system.menu.ownGroupTip') }}</div>
      </el-form-item>
      <el-form-item v-if="iconRequired" :label="$t('system.menu.icon')" prop="icon" :required="iconRequired">
        <el-popover placement="bottom-start" width="520" trigger="click" @show="$refs.iconSelect.reset()">
          <icon-select ref="iconSelect" :active-icon="form.icon" @selected="handleIconSelected" />
          <el-input slot="reference" v-model="form.icon" readonly :placeholder="$t('common.form.placeholder') + $t('system.menu.icon')">
            <svg-icon v-if="form.icon" slot="prefix" :icon-class="form.icon" class="own-icon-preview" />
            <i v-else slot="prefix" class="el-icon-search el-input__icon" />
          </el-input>
        </el-popover>
        <div class="own-tip">{{ $t('system.menu.ownIconTip') }}</div>
      </el-form-item>
    </el-form>
    <div slot="footer" class="own-footer">
      <el-button size="small" @click="innerVisible = false">{{ $t('common.action.cancel') }}</el-button>
      <el-button size="small" type="primary" :loading="saving" @click="submit">{{ $t('common.action.ok') }}</el-button>
    </div>
  </el-dialog>
</template>

<script>
import IconSelect from '@/components/IconSelect'
import ParentMenuSelect from './ParentMenuSelect'
import { createOwnMenu, updateOwnMenu } from '@/api/system/menu'

export default {
  name: 'TenantMenuDialog',
  components: { IconSelect, ParentMenuSelect },
  props: {
    visible: { type: Boolean, default: false },
    deptNo: { type: String, default: '' },
    // 可选上级菜单树（只含当前自定义清单里的目录）
    parentOptions: { type: Array, default: () => [] },
    // 编辑时传入的行
    row: { type: Object, default: null }
  },
  data() {
    const validatePath = (rule, value, callback) => {
      if (this.form.type === 'group') {
        callback()
        return
      }
      if (!value) {
        callback(new Error(this.$t('system.menu.ownPath')))
        return
      }
      if (!/^https?:\/\//i.test(value)) {
        callback(new Error('http:// / https://'))
        return
      }
      callback()
    }
    return {
      innerVisible: false,
      saving: false,
      form: this.emptyForm(),
      rules: {
        menuName: [{ required: true, message: this.$t('system.menu.menuName'), trigger: 'blur' }],
        path: [{ required: true, validator: validatePath, trigger: 'blur' }],
        icon: [{
          required: true,
          validator: (rule, value, callback) => {
            // 目录（含子目录）和顶级菜单必须配置图标
            if (this.iconRequired && !String(value || '').trim()) {
              return callback(new Error(this.$t('system.menu.icon') + this.$t('common.form.notEmpty')))
            }
            callback()
          },
          trigger: 'change'
        }]
      }
    }
  },
  computed: {
    isEdit() {
      return !!(this.row && this.row.menuId)
    },
    // 目录无论是顶级还是子级都要配图标；顶级菜单也要有图标
    iconRequired() {
      return this.form.type === 'group' || !Number(this.form.parentId)
    }
  },
  watch: {
    // 切换菜单类型时「路径配置」会整块隐藏，之前触发的红字校验要一起清掉，
    // 否则选「菜单组」后底部还挂着一行"路径配置"
    'form.type'() {
      this.$nextTick(() => {
        if (this.$refs.form) this.$refs.form.clearValidate('path')
      })
    },
    visible(val) {
      this.innerVisible = val
      if (val) {
        this.form = this.row ? this.fromRow(this.row) : this.emptyForm()
        this.$nextTick(() => {
          this.$refs.form && this.$refs.form.clearValidate()
        })
      }
    }
  },
  methods: {
    emptyForm() {
      return { menuId: null, menuName: '', menuNameEn: '', type: 'external', parentId: 0, path: '', icon: '' }
    },
    fromRow(row) {
      let type = 'external'
      if (row.menuType === 'M') {
        type = 'group'
      } else if (String(row.isFrame) === '0') {
        type = 'embed'
      }
      return {
        menuId: row.menuId,
        menuName: row.menuName || '',
        menuNameEn: row.menuNameEn || '',
        type,
        parentId: Number(row.parentId) || 0,
        path: row.menuType === 'M' ? '' : row.path || '',
        icon: row.icon || ''
      }
    },
    handleIconSelected(name) {
      this.form.icon = name
      this.$nextTick(() => {
        if (this.$refs.form) this.$refs.form.validateField('icon')
      })
    },
    handleClosed() {
      this.$emit('update:visible', false)
    },
    submit() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        this.saving = true
        const payload = {
          deptNo: this.deptNo,
          menuId: this.form.menuId,
          menuName: this.form.menuName.trim(),
          menuNameEn: this.form.menuNameEn.trim(),
          type: this.form.type,
          parentId: Number(this.form.parentId) || 0,
          path: this.form.type === 'group' ? '' : this.form.path.trim(),
          icon: this.form.icon
        }
        const request = this.isEdit ? updateOwnMenu(payload) : createOwnMenu(payload)
        request.then(res => {
          this.saving = false
          this.innerVisible = false
          this.$message.success(this.isEdit ? this.$t('system.menu.ownUpdated') : this.$t('system.menu.ownAdded'))
          this.$emit('success', (res && res.data) || {})
        }).catch(() => {
          this.saving = false
        })
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.own-form {
  padding-right: 12px;
}

.own-tip {
  margin-top: 2px;
  font-size: 12px;
  line-height: 18px;
  color: #909399;

  &--inline {
    margin-top: 0;
  }
}

.own-icon-preview {
  width: 16px;
  height: 16px;
  font-size: 16px;
}

.own-footer {
  text-align: right;
}
</style>
