<template>
  <el-popover
    v-model="visible"
    :width="popoverWidth"
    placement="bottom-start"
    trigger="manual"
    popper-class="parent-menu-popper"
  >
    <div class="pms-panel">
      <div class="pms-search">
        <el-input
          ref="searchInput"
          v-model="keyword"
          size="mini"
          clearable
          prefix-icon="el-icon-search"
          :placeholder="searchPlaceholder"
          @keyup.native.esc="visible = false"
        />
      </div>
      <el-tree
        v-if="visible"
        ref="tree"
        class="pms-tree"
        :data="treeData"
        :props="treeProps"
        node-key="menuId"
        :filter-node-method="filterNode"
        :expand-on-click-node="false"
        :default-expanded-keys="expandedKeys"
        :current-node-key="currentKey"
        highlight-current
        @node-click="handleNodeClick"
      >
        <span slot-scope="{ data }" class="pms-node">
          <span class="pms-node__label">{{ data.menuName }}</span>
        </span>
      </el-tree>
      <div v-if="!options.length" class="pms-empty">{{ emptyText }}</div>
    </div>
    <div
      slot="reference"
      class="pms-trigger"
      :class="{ 'is-focus': visible, 'is-disabled': disabled }"
      @click="toggle"
    >
      <span class="pms-trigger__text" :class="{ 'is-placeholder': !pathText }">{{ pathText || placeholder }}</span>
      <i v-if="pathText && !disabled && currentKey !== 0" class="el-icon-circle-close pms-trigger__clear" @click.stop="handleClear" />
      <i v-else class="el-icon-arrow-down pms-trigger__arrow" />
    </div>
  </el-popover>
</template>

<script>
export default {
  name: 'ParentMenuSelect',
  props: {
    // 当前父级菜单 id，0 表示挂在主类目（顶级）
    value: { type: [Number, String], default: 0 },
    // 树结构：[{ menuId, menuName, children, disabled }]
    options: { type: Array, default: () => [] },
    placeholder: { type: String, default: '' },
    searchPlaceholder: { type: String, default: '' },
    emptyText: { type: String, default: '' },
    blockedTip: { type: String, default: '' },
    topLevelText: { type: String, default: '' },
    disabled: { type: Boolean, default: false }
  },
  data() {
    return {
      visible: false,
      keyword: '',
      popoverWidth: 420,
      treeProps: { label: 'menuName', children: 'children' }
    }
  },
  computed: {
    currentKey() {
      return Number(this.value) || 0
    },
    // 顶层补一个「顶级」根节点，用户不用猜怎么清空上级，直接点它就能挂到顶级
    treeData() {
      const options = this.options || []
      if (options.some(node => Number(node.menuId) === 0)) return options
      if (!options.length) {
        return [{ menuId: 0, menuName: this.topLevelText || '顶级', children: [] }]
      }
      return [{ menuId: 0, menuName: this.topLevelText || '顶级', children: options }]
    },
    // 输入框回显：顶级 / 设备管理 / 设备列表
    pathText() {
      const path = this.findPath(this.treeData, this.currentKey)
      return path ? path.join(' / ') : ''
    },
    // 默认展开根节点和当前父级的祖先链，用户一眼看到自己在哪一层
    expandedKeys() {
      const ids = [0]
      const chain = this.findChain(this.treeData, this.currentKey)
      chain.forEach(node => {
        if (node.children && node.children.length) ids.push(node.menuId)
      })
      return ids
    }
  },
  mounted() {
    // popover 是手动触发，自己处理"点外面就收起来"
    document.addEventListener('click', this.handleOutsideClick, true)
  },
  beforeDestroy() {
    document.removeEventListener('click', this.handleOutsideClick, true)
  },
  watch: {
    keyword(val) {
      if (this.$refs.tree) this.$refs.tree.filter(val)
    }
  },
  methods: {
    findChain(nodes, id, acc) {
      const base = acc || []
      for (const node of nodes || []) {
        const next = base.concat(node)
        if (Number(node.menuId) === Number(id)) return next
        if (node.children && node.children.length) {
          const hit = this.findChain(node.children, id, next)
          if (hit) return hit
        }
      }
      return []
    },
    findPath(nodes, id, acc) {
      const base = acc || []
      for (const node of nodes || []) {
        const next = base.concat(node.menuName)
        if (Number(node.menuId) === Number(id)) return next
        if (node.children && node.children.length) {
          const hit = this.findPath(node.children, id, next)
          if (hit) return hit
        }
      }
      return null
    },
    handleOutsideClick(e) {
      if (!this.visible) return
      if (this.$el && this.$el.contains(e.target)) return
      const poppers = document.querySelectorAll('.parent-menu-popper')
      for (let i = 0; i < poppers.length; i++) {
        if (poppers[i].contains(e.target)) return
      }
      this.visible = false
    },
    toggle() {
      if (this.disabled) return
      if (!this.visible) {
        const rect = this.$el && this.$el.getBoundingClientRect()
        this.popoverWidth = Math.min(480, Math.max(320, Math.round((rect && rect.width) || 420)))
        this.keyword = ''
      }
      this.visible = !this.visible
    },
    handleShow() {
      this.$nextTick(() => {
        const search = this.$refs.searchInput
        if (search && search.focus) search.focus()
        const tree = this.$refs.tree
        if (!tree) return
        tree.setCurrentKey(this.currentKey)
        // 滚到当前选中项（只在树容器内滚，别把整页带跑）
        const wrap = this.$refs.tree && this.$refs.tree.$el
        const el = wrap && wrap.querySelector('.el-tree-node.is-current')
        if (wrap && el) {
          wrap.scrollTop = Math.max(0, el.offsetTop - (wrap.clientHeight - el.offsetHeight) / 2)
        }
      })
    },
    filterNode(value, data) {
      if (!value) return true
      // 顶级是固定入口，不参与搜索过滤，否则搜子菜单时整个树会被过滤掉
      if (Number(data.menuId) === 0) return true
      return String(data.menuName || '').toLowerCase().indexOf(String(value).toLowerCase()) > -1
    },
    handleNodeClick(data) {
      if (data.disabled) {
        // 不置灰也不加锁，点到了才说明原因，避免用户以为是点不动
        this.$message.warning(this.blockedTip)
        return
      }
      this.$emit('input', Number(data.menuId))
      this.visible = false
    },
    handleClear() {
      this.$emit('input', 0)
      this.visible = false
    }
  }
}
</script>

<style lang="scss" scoped>
.pms-trigger {
  position: relative;
  display: flex;
  align-items: center;
  height: 32px;
  padding: 0 30px 0 15px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fff;
  font-size: 13px;
  color: #606266;
  cursor: pointer;
  transition: border-color 0.2s;

  &:hover {
    border-color: #c0c4cc;
  }

  &.is-focus {
    border-color: #409eff;
  }

  &.is-disabled {
    background: #f5f7fa;
    cursor: not-allowed;
  }

  &__text {
    flex: 1;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;

    &.is-placeholder {
      color: #c0c4cc;
    }
  }

  &__arrow,
  &__clear {
    position: absolute;
    right: 10px;
    top: 50%;
    transform: translateY(-50%);
    font-size: 13px;
    color: #c0c4cc;
    transition: color 0.2s;
  }

  &__clear:hover {
    color: #909399;
  }
}

.pms-panel {
  margin: -12px;
}

.pms-search {
  padding: 8px 10px;
  border-bottom: 1px solid #f0f2f5;
}

.pms-tree {
  max-height: 334px;
  overflow-y: auto;
  padding: 4px 0;
  font-size: 13px;

  // 悬浮态用中性浅灰；当前选中的父级用浅蓝 + 主色文字，点过的行不留底色
  ::v-deep .el-tree-node__content {
    height: 30px;
    line-height: 30px;
    border-radius: 0;

    &:hover {
      background: #eef1f5;
    }
  }

  ::v-deep .el-tree-node.is-current > .el-tree-node__content {
    color: var(--color-primary, #0267d4);
    background: var(--color-primary-light-9, #ecf5ff);

    &:hover {
      background: var(--color-primary-light-9, #ecf5ff);
    }
  }

  ::v-deep .el-tree-node:focus > .el-tree-node__content {
    background: transparent;
  }

  ::v-deep .el-tree-node:focus-visible > .el-tree-node__content {
    box-shadow: inset 0 0 0 1px #a0cfff;
  }

  ::v-deep .el-tree-node__expand-icon {
    padding: 6px 4px 6px 0;
  }
}

.pms-node {
  display: flex;
  align-items: center;
  min-width: 0;

  &__label {
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__tag {
    flex: none;
    margin-left: 6px;
    padding: 0 4px;
    border-radius: 2px;
    font-size: 11px;
    line-height: 15px;
    color: #909399;
    background: #f4f4f5;
  }

}

.pms-empty {
  padding: 16px 0;
  text-align: center;
  font-size: 13px;
  color: #909399;
}

</style>
