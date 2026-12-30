<template>
  <div
    ref="root"
    class="grouped-var-select"
    :class="{
      'is-disabled': disabled,
      'is-open': visible,
      'is-focus': visible,
      'is-multiple': multiple,
      'is-auto-width': autoWidth,
      'has-clear': clearable && hasSelection && !disabled
    }"
  >
    <div
      ref="trigger"
      class="grouped-var-select__trigger"
      :class="'grouped-var-select__trigger--' + size"
      @click="handleTriggerClick"
    >
      <template v-if="multiple">
        <div v-if="selectedItems.length" class="grouped-var-select__tags">
          <el-tag
            v-for="item in visibleTags"
            :key="item.dataIdentifier"
            size="mini"
            type="info"
            disable-transitions
            closable
            @close.stop="removeValue(item.dataIdentifier)"
          >{{ resolveOptionLabel(item) }}</el-tag>
          <el-tag
            v-if="hiddenTagCount > 0"
            size="mini"
            type="info"
            disable-transitions
          >+{{ hiddenTagCount }}</el-tag>
        </div>
        <span v-else class="grouped-var-select__placeholder">{{ placeholder }}</span>
      </template>
      <template v-else>
        <span v-if="selectedSingleItem" class="grouped-var-select__single-text" :title="resolveOptionLabel(selectedSingleItem)">
          {{ resolveOptionLabel(selectedSingleItem) }}
        </span>
        <span v-else class="grouped-var-select__placeholder">{{ placeholder }}</span>
      </template>
      <span class="grouped-var-select__suffix">
        <i
          v-if="clearable && hasSelection && !disabled"
          class="el-icon-circle-close grouped-var-select__clear"
          @click.stop="clearAll"
        />
        <i class="el-icon-arrow-up grouped-var-select__caret" :class="{ 'is-reverse': visible }" />
      </span>
    </div>

    <transition name="el-zoom-in-top">
      <div
        v-show="visible"
        ref="dropdown"
        class="grouped-var-select__dropdown"
        :class="{ 'has-groups': showGroupPanel }"
        :style="dropdownStyle"
        @click.stop
      >
        <div v-if="showGroupPanel" class="grouped-var-select__groups">
          <div
            v-for="group in groupNav"
            :key="group.key"
            class="grouped-var-select__group-item"
            :class="{ 'is-active': String(activeGroupKey) === String(group.key) }"
            @click="handleSelectGroup(group.key)"
          >
            <span class="grouped-var-select__group-name" :title="group.label">{{ group.label }}</span>
            <i class="el-icon-arrow-right" />
          </div>
        </div>

        <div class="grouped-var-select__panel">
          <div class="grouped-var-select__search">
            <el-input
              v-model="keyword"
              clearable
              size="small"
              :placeholder="resolvedSearchPlaceholder"
              prefix-icon="el-icon-search"
              @input="handleKeywordChange"
            />
          </div>

          <div v-loading="loading" class="grouped-var-select__list">
            <div v-if="!pagedOptions.length" class="grouped-var-select__empty">{{ resolvedEmptyText }}</div>
            <template v-else-if="multiple">
              <el-checkbox-group v-model="innerMultiple" class="grouped-var-select__checks" @change="emitMultipleChange">
                <div
                  v-for="item in pagedOptions"
                  :key="item.dataIdentifier"
                  class="grouped-var-select__option"
                  @click="toggleMultipleOption(item.dataIdentifier, $event)"
                >
                  <el-checkbox :label="item.dataIdentifier">{{ resolveOptionLabel(item) }}</el-checkbox>
                </div>
              </el-checkbox-group>
            </template>
            <div v-else class="grouped-var-select__checks">
              <div
                v-for="item in pagedOptions"
                :key="item.dataIdentifier"
                class="grouped-var-select__option"
                :class="{ 'is-selected': String(innerSingle) === String(item.dataIdentifier) }"
                @click="selectSingleOption(item.dataIdentifier)"
              >
                <span class="grouped-var-select__option-text">{{ resolveOptionLabel(item) }}</span>
                <i v-if="String(innerSingle) === String(item.dataIdentifier)" class="el-icon-check" />
              </div>
            </div>
          </div>

          <div v-if="filteredTotal > 0" class="grouped-var-select__footer">
            <el-pagination
              small
              layout="prev, pager, next"
              :current-page.sync="pageNum"
              :page-size="pageSize"
              :total="filteredTotal"
              :pager-count="5"
            />
            <span class="grouped-var-select__total">{{ totalText }}</span>
          </div>
        </div>
      </div>
    </transition>
  </div>
</template>

<script>
const ALL_GROUP_KEY = '__all__'

export default {
  name: 'GroupedVariableSelect',
  props: {
    value: {
      type: [Array, String, Number],
      default: null
    },
    options: {
      type: Array,
      default: () => []
    },
    groups: {
      type: Array,
      default: () => []
    },
    groupEnabled: {
      type: Boolean,
      default: false
    },
    multiple: {
      type: Boolean,
      default: true
    },
    autoWidth: {
      type: Boolean,
      default: false
    },
    placeholder: {
      type: String,
      default: ''
    },
    searchPlaceholder: {
      type: String,
      default: ''
    },
    emptyText: {
      type: String,
      default: ''
    },
    allGroupLabel: {
      type: String,
      default: ''
    },
    optionLabel: {
      type: Function,
      default: null
    },
    disabled: {
      type: Boolean,
      default: false
    },
    clearable: {
      type: Boolean,
      default: true
    },
    size: {
      type: String,
      default: 'small'
    },
    pageSize: {
      type: Number,
      default: 8
    },
    maxCollapseTags: {
      type: Number,
      default: 1
    },
    loading: {
      type: Boolean,
      default: false
    }
  },
  data() {
    return {
      visible: false,
      keyword: '',
      pageNum: 1,
      activeGroupKey: ALL_GROUP_KEY,
      innerMultiple: [],
      innerSingle: '',
      dropdownStyle: {
        position: 'fixed',
        top: '0px',
        left: '0px',
        zIndex: 4000
      }
    }
  },
  computed: {
    showGroupPanel() {
      return this.groupEnabled && this.groups.length > 0
    },
    resolvedSearchPlaceholder() {
      return this.searchPlaceholder || this.$t('history.varSelectSearch')
    },
    resolvedEmptyText() {
      return this.emptyText || this.$t('history.varSelectEmpty')
    },
    groupNav() {
      const allLabel = this.allGroupLabel || this.$t('history.varSelectAll') || this.$t('device.variable.allVariables')
      const list = [{ key: ALL_GROUP_KEY, label: allLabel }]
      if (!this.showGroupPanel) {
        return list
      }
      this.groups.forEach(group => {
        if (group && group.varGroupId != null) {
          list.push({
            key: group.varGroupId,
            label: group.groupName || String(group.varGroupId)
          })
        }
      })
      return list
    },
    optionMap() {
      const map = {}
      ;(this.options || []).forEach(item => {
        if (item && item.dataIdentifier) {
          map[item.dataIdentifier] = item
        }
      })
      return map
    },
    selectedItems() {
      if (!this.multiple) {
        return this.selectedSingleItem ? [this.selectedSingleItem] : []
      }
      return (this.innerMultiple || [])
        .map(id => this.optionMap[id] || { dataIdentifier: id, varName: id })
        .filter(Boolean)
    },
    selectedSingleItem() {
      if (this.multiple || this.innerSingle === '' || this.innerSingle == null) {
        return null
      }
      return this.optionMap[this.innerSingle] || { dataIdentifier: this.innerSingle, varName: this.innerSingle }
    },
    hasSelection() {
      return this.multiple ? this.innerMultiple.length > 0 : !!(this.innerSingle !== '' && this.innerSingle != null)
    },
    visibleTags() {
      return this.selectedItems.slice(0, this.maxCollapseTags)
    },
    hiddenTagCount() {
      return Math.max(this.selectedItems.length - this.maxCollapseTags, 0)
    },
    filteredOptions() {
      const keyword = (this.keyword || '').trim().toLowerCase()
      return (this.options || []).filter(item => {
        if (!item || !item.dataIdentifier) {
          return false
        }
        if (this.showGroupPanel && this.activeGroupKey !== ALL_GROUP_KEY) {
          if (String(item.varGroupId) !== String(this.activeGroupKey)) {
            return false
          }
        }
        if (!keyword) {
          return true
        }
        const label = String(this.resolveOptionLabel(item) || '').toLowerCase()
        const name = String(item.varName || '').toLowerCase()
        const identifier = String(item.dataIdentifier || '').toLowerCase()
        return label.includes(keyword) || name.includes(keyword) || identifier.includes(keyword)
      })
    },
    filteredTotal() {
      return this.filteredOptions.length
    },
    pagedOptions() {
      const start = (this.pageNum - 1) * this.pageSize
      return this.filteredOptions.slice(start, start + this.pageSize)
    },
    totalText() {
      return this.$t('history.varSelectTotal', { count: this.filteredTotal })
    }
  },
  watch: {
    value: {
      immediate: true,
      handler(val) {
        this.syncFromValue(val)
      }
    },
    multiple() {
      this.syncFromValue(this.value)
    },
    options() {
      this.syncSelectionWithOptions()
      this.ensurePageInRange()
    },
    groupEnabled() {
      this.activeGroupKey = ALL_GROUP_KEY
      this.pageNum = 1
    },
    groups() {
      if (!this.showGroupPanel) {
        this.activeGroupKey = ALL_GROUP_KEY
      } else if (
        this.activeGroupKey !== ALL_GROUP_KEY &&
        !this.groups.some(item => String(item.varGroupId) === String(this.activeGroupKey))
      ) {
        this.activeGroupKey = ALL_GROUP_KEY
      }
      this.pageNum = 1
    },
    filteredTotal() {
      this.ensurePageInRange()
    },
    visible(val) {
      if (val) {
        this.$nextTick(() => {
          this.mountDropdownToBody()
          this.updateDropdownPosition()
          // Re-measure after layout settles (actual height may differ from first paint).
          window.requestAnimationFrame(() => this.updateDropdownPosition())
        })
        window.addEventListener('resize', this.updateDropdownPosition)
        window.addEventListener('scroll', this.updateDropdownPosition, true)
      } else {
        window.removeEventListener('resize', this.updateDropdownPosition)
        window.removeEventListener('scroll', this.updateDropdownPosition, true)
      }
    }
  },
  mounted() {
    document.addEventListener('mousedown', this.handleDocumentMouseDown, true)
  },
  beforeDestroy() {
    document.removeEventListener('mousedown', this.handleDocumentMouseDown, true)
    window.removeEventListener('resize', this.updateDropdownPosition)
    window.removeEventListener('scroll', this.updateDropdownPosition, true)
    this.unmountDropdownFromBody()
  },
  methods: {
    resolveOptionLabel(item) {
      if (!item) {
        return ''
      }
      if (typeof this.optionLabel === 'function') {
        return this.optionLabel(item)
      }
      return item.varName || item.dataIdentifier || ''
    },
    isSameArray(a, b) {
      if (!Array.isArray(a) || !Array.isArray(b) || a.length !== b.length) {
        return false
      }
      return a.every((item, index) => String(item) === String(b[index]))
    },
    syncFromValue(val) {
      if (this.multiple) {
        const next = Array.isArray(val) ? val.slice() : (val == null || val === '' ? [] : [val])
        if (!this.isSameArray(next, this.innerMultiple)) {
          this.innerMultiple = next
        }
        return
      }
      const next = val == null ? '' : val
      if (String(this.innerSingle) !== String(next)) {
        this.innerSingle = next
      }
    },
    syncSelectionWithOptions() {
      if (!this.options.length) {
        return
      }
      const available = new Set(this.options.map(item => item.dataIdentifier))
      if (this.multiple) {
        if (!this.innerMultiple.length) {
          return
        }
        const next = this.innerMultiple.filter(id => available.has(id))
        if (!this.isSameArray(next, this.innerMultiple)) {
          this.innerMultiple = next
          this.emitMultipleChange(next)
        }
        return
      }
      if (this.innerSingle !== '' && this.innerSingle != null && !available.has(this.innerSingle)) {
        this.innerSingle = ''
        this.emitSingleChange('')
      }
    },
    ensurePageInRange() {
      const maxPage = Math.max(1, Math.ceil(this.filteredTotal / this.pageSize) || 1)
      if (this.pageNum > maxPage) {
        this.pageNum = maxPage
      }
    },
    mountDropdownToBody() {
      const dropdown = this.$refs.dropdown
      if (dropdown && dropdown.parentNode !== document.body) {
        document.body.appendChild(dropdown)
      }
    },
    unmountDropdownFromBody() {
      const dropdown = this.$refs.dropdown
      if (dropdown && dropdown.parentNode === document.body) {
        document.body.removeChild(dropdown)
      }
    },
    updateDropdownPosition() {
      const trigger = this.$refs.trigger
      const dropdown = this.$refs.dropdown
      if (!trigger || !dropdown || !this.visible) {
        return
      }
      const rect = trigger.getBoundingClientRect()
      const panelWidth = this.showGroupPanel ? 520 : 420
      const gap = 4
      const viewportWidth = window.innerWidth || document.documentElement.clientWidth
      const viewportHeight = window.innerHeight || document.documentElement.clientHeight
      let left = rect.left
      if (left + panelWidth > viewportWidth - 8) {
        left = Math.max(8, viewportWidth - panelWidth - 8)
      }

      // Apply width first so measured height matches the final layout.
      dropdown.style.width = panelWidth + 'px'
      const height = dropdown.offsetHeight || 320
      let top = rect.bottom + gap
      const overflowBelow = top + height > viewportHeight - 8
      if (overflowBelow) {
        const aboveTop = rect.top - height - gap
        // Flip above when there is enough room, or when above has more space.
        if (aboveTop >= 8 || rect.top - 8 >= viewportHeight - rect.bottom - 8) {
          top = Math.max(8, aboveTop)
        }
      }

      this.dropdownStyle = {
        position: 'fixed',
        top: Math.round(top) + 'px',
        left: Math.round(left) + 'px',
        width: panelWidth + 'px',
        zIndex: 4000
      }
    },
    handleTriggerClick() {
      if (this.disabled) {
        return
      }
      this.visible = !this.visible
      if (this.visible) {
        this.keyword = ''
        this.pageNum = 1
      }
    },
    close() {
      this.visible = false
    },
    handleDocumentMouseDown(event) {
      if (!this.visible) {
        return
      }
      const root = this.$refs.root
      const dropdown = this.$refs.dropdown
      const target = event.target
      if ((root && root.contains(target)) || (dropdown && dropdown.contains(target))) {
        return
      }
      this.close()
    },
    handleSelectGroup(key) {
      if (String(this.activeGroupKey) === String(key)) {
        return
      }
      this.activeGroupKey = key
      this.pageNum = 1
      this.$nextTick(() => this.updateDropdownPosition())
    },
    handleKeywordChange() {
      this.pageNum = 1
    },
    emitMultipleChange(val) {
      const next = Array.isArray(val) ? val.slice() : []
      this.$emit('input', next)
      this.$emit('change', next)
    },
    emitSingleChange(val) {
      const next = val == null ? '' : val
      this.$emit('input', next)
      this.$emit('change', next)
    },
    removeValue(identifier) {
      if (this.disabled || !this.multiple) {
        return
      }
      const next = this.innerMultiple.filter(id => String(id) !== String(identifier))
      this.innerMultiple = next
      this.emitMultipleChange(next)
    },
    clearAll() {
      if (this.disabled) {
        return
      }
      if (this.multiple) {
        this.innerMultiple = []
        this.emitMultipleChange([])
        return
      }
      this.innerSingle = ''
      this.emitSingleChange('')
    },
    toggleMultipleOption(identifier, event) {
      if (event && event.target && event.target.closest && event.target.closest('.el-checkbox')) {
        return
      }
      const id = String(identifier)
      const exists = this.innerMultiple.some(item => String(item) === id)
      const next = exists
        ? this.innerMultiple.filter(item => String(item) !== id)
        : this.innerMultiple.concat([identifier])
      this.innerMultiple = next
      this.emitMultipleChange(next)
    },
    selectSingleOption(identifier) {
      if (this.disabled) {
        return
      }
      this.innerSingle = identifier
      this.emitSingleChange(identifier)
      this.close()
    }
  }
}
</script>

<style scoped lang="scss">
.grouped-var-select {
  position: relative;
  width: 100%;
}

.grouped-var-select.is-auto-width {
  width: fit-content;
  max-width: 100%;
  display: inline-block;
  vertical-align: top;

  .grouped-var-select__trigger {
    width: max-content;
    max-width: 100%;
    min-width: 128px;
    padding-right: 36px;
  }

  &.has-clear .grouped-var-select__trigger {
    padding-right: 50px;
  }

  .grouped-var-select__single-text,
  .grouped-var-select__placeholder {
    flex: 0 1 auto;
    max-width: 360px;
    padding-right: 4px;
  }

  .grouped-var-select__tags {
    flex: 0 1 auto;
    max-width: 360px;
    padding-right: 4px;
  }
}

.grouped-var-select__trigger {
  position: relative;
  display: flex;
  align-items: center;
  width: 100%;
  min-height: 32px;
  padding: 0 36px 0 8px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fff;
  box-sizing: border-box;
  cursor: pointer;
  transition: border-color .2s;

  &:hover {
    border-color: #c0c4cc;
  }

  &--mini {
    min-height: 28px;
  }

  &--medium {
    min-height: 36px;
  }
}

.grouped-var-select.is-focus .grouped-var-select__trigger,
.grouped-var-select.is-open .grouped-var-select__trigger {
  border-color: var(--color-primary, #409eff);
}

.grouped-var-select.is-disabled .grouped-var-select__trigger {
  background: #f5f7fa;
  border-color: #e4e7ed;
  color: #c0c4cc;
  cursor: not-allowed;
}

.grouped-var-select__tags {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
  flex: 1;
  min-width: 0;
  padding: 2px 0;
}

.grouped-var-select__single-text {
  flex: 1;
  min-width: 0;
  color: #606266;
  font-size: 13px;
  line-height: 28px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.grouped-var-select__placeholder {
  flex: 1;
  color: #c0c4cc;
  font-size: 13px;
  line-height: 28px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.grouped-var-select__suffix {
  position: absolute;
  right: 8px;
  top: 50%;
  transform: translateY(-50%);
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #c0c4cc;
  pointer-events: none;

  .grouped-var-select__clear {
    pointer-events: auto;
  }
}

.grouped-var-select__caret {
  transition: transform .2s;
  &.is-reverse {
    transform: rotate(180deg);
  }
}

.grouped-var-select__clear {
  color: #c0c4cc;
  &:hover {
    color: #909399;
  }
}
</style>

<style lang="scss">
.grouped-var-select__dropdown {
  display: flex;
  overflow: hidden;
  box-sizing: border-box;
}

.grouped-var-select__groups {
  width: 140px;
  flex-shrink: 0;
  border-right: 1px solid #ebeef5;
  background: #fafafa;
  max-height: 320px;
  overflow-y: auto;
}

.grouped-var-select__group-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  height: 36px;
  padding: 0 12px;
  color: #606266;
  font-size: 13px;
  cursor: pointer;
  user-select: none;

  &:hover {
    background: #f0f2f5;
  }

  &.is-active {
    color: var(--color-primary, #409eff);
    background: var(--color-primary-light-9, #ecf5ff);
    font-weight: 600;
  }

  .el-icon-arrow-right {
    font-size: 12px;
    color: #c0c4cc;
  }

  &.is-active .el-icon-arrow-right {
    color: var(--color-primary, #409eff);
  }
}

.grouped-var-select__group-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.grouped-var-select__panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  max-height: 320px;
}

.grouped-var-select__search {
  padding: 10px 12px 8px;
  border-bottom: 1px solid #ebeef5;
}

.grouped-var-select__list {
  flex: 1;
  min-height: 180px;
  max-height: 220px;
  overflow-y: auto;
  padding: 4px 0;
}

.grouped-var-select__empty {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 160px;
  color: #909399;
  font-size: 13px;
}

.grouped-var-select__checks {
  display: block;
  width: 100%;
}

.grouped-var-select__option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  width: 100%;
  min-height: 34px;
  padding: 0 14px;
  box-sizing: border-box;
  cursor: pointer;

  &:hover {
    background: var(--color-primary-light-9, #ecf5ff);
  }

  &.is-selected {
    color: var(--color-primary, #409eff);
    background: var(--color-primary-light-9, #ecf5ff);
  }

  .el-checkbox {
    display: flex;
    align-items: center;
    width: 100%;
    margin-right: 0;
  }

  .el-checkbox__input {
    flex-shrink: 0;
  }

  .el-checkbox__label {
    flex: 1;
    min-width: 0;
    padding-left: 8px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 13px;
    line-height: 1.4;
    color: #606266;
  }

  .el-checkbox.is-checked .el-checkbox__label {
    color: var(--color-primary, #409eff);
  }

  .el-icon-check {
    color: var(--color-primary, #409eff);
    font-size: 14px;
  }
}

.grouped-var-select__option-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  color: inherit;
}

.grouped-var-select__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 6px 10px;
  border-top: 1px solid #ebeef5;
  background: #fff;
}

.grouped-var-select__total {
  flex-shrink: 0;
  color: #909399;
  font-size: 12px;
  white-space: nowrap;
}

.grouped-var-select__footer .el-pagination {
  padding: 0;

  .btn-prev,
  .btn-next {
    color: #606266;

    &:hover:not(:disabled) {
      color: var(--color-primary, #409eff);
    }

    &:disabled {
      color: #c0c4cc;
    }
  }

  .el-pager li {
    color: #606266;
    font-weight: 500;

    &:not(.disabled):hover {
      color: var(--color-primary, #409eff);
    }

    &:not(.disabled).active {
      color: var(--color-primary, #409eff);
      cursor: default;
    }
  }
}
</style>
