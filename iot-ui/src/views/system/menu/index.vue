<template>
  <div class="app-container system-page menu-page" :class="{ 'has-footer': !canEditAll }">
    <!-- 页头：说明当前视角，主系统可切换预览租户视角 -->
    <div class="menu-head">
      <div class="menu-head__left">
        <span class="menu-head__title">{{ configTenant ? $t('system.menu.configTenant') : $t('system.menu.pageTitle') }}</span>
        <span v-if="configTenant" class="menu-head__scope is-tenant">
          {{ $t('system.menu.tenantDefaultTitle') }}
        </span>
        <span v-if="configTenant" class="menu-head__desc">
          {{ $t('system.menu.configTenantDesc') }}
        </span>
      </div>
      <div class="menu-head__right">
        <el-button
          v-if="canEditAll"
          type="primary"
          plain
          size="mini"
          icon="el-icon-plus"
          @click="handleAdd(0)"
        >{{ $t('system.menu.addMenu') }}</el-button>
        <el-button
          v-if="showConfigEntry"
          type="primary"
          plain
          size="mini"
          icon="el-icon-setting"
          @click="goConfig"
        >{{ $t('system.menu.configTenant') }}</el-button>
        <el-button
          v-if="configTenant"
          type="text"
          size="mini"
          icon="el-icon-back"
          @click="goBackToMenu"
        >{{ $t('common.action.back') }}</el-button>
      </div>
    </div>

    <!-- 租户视角：说明「企业专属配置」能做什么，来自品牌运营的定位 -->
    <div v-if="showTenantTip" class="page-tip">
      <i class="el-icon-info page-tip__icon" />
      <div class="page-tip__main">
        <div class="page-tip__item">
          <span class="page-tip__tag">{{ $t('system.menu.tipTag') }}</span>
          <span class="page-tip__text">{{ $t('system.menu.tenantPageTip') }}</span>
        </div>
      </div>
      <i class="el-icon-close page-tip__close" @click="tenantTipClosed = true" />
    </div>

    <div class="menu-body" :class="{ 'is-tenant': !canEditAll, 'is-editor-hidden': editorHidden }">
      <!-- 左卡：系统默认菜单（平台下发的原始结构，只读浏览 + 选择） -->
      <el-card
        shadow="never"
        class="menu-card menu-card--tree"
        :class="{ 'is-mode-active': modeSwitchable && menuMode === 'default' }"
        :body-style="{ padding: '0' }"
      >
        <div slot="header" class="card-head" :class="{ 'is-clickable': modeSwitchable }" @click="selectMode('default')">
          <div class="card-head__title">
            {{ configTenant ? $t('system.menu.platformPoolTitle') : $t('system.menu.defaultTitle') }}
            <span
              v-if="modeSwitchable && menuMode === 'default' && savedMode === 'default'"
              class="card-head__badge"
            >{{ $t('system.menu.inEffect') }}</span>
            <span
              v-else-if="modeSwitchable && menuMode === 'default'"
              class="card-head__selected"
            >{{ $t('system.menu.selected') }}</span>
            <el-button
              v-else-if="modeSwitchable"
              type="text"
              size="mini"
              class="card-head__use"
              @click.stop="selectMode('default')"
            >{{ $t('system.menu.useThis') }}</el-button>
          </div>
          <el-tooltip v-if="canEditAll" :content="$t('system.menu.showButtonsTip')" placement="top">
            <el-checkbox v-model="showButtons" class="card-head__check">{{ $t('system.menu.showButtons') }}</el-checkbox>
          </el-tooltip>
          <el-button
            v-if="isTenantView"
            type="text"
            size="mini"
            class="card-head__batch"
            :disabled="!pendingIds.length"
            @click.stop="importPending"
          >{{ $t('system.menu.batchImport') || '批量引用' }}<template v-if="pendingIds.length"> ({{ pendingIds.length }})</template></el-button>
        </div>
        <p v-if="isTenantView && !configTenant" class="tree-source">{{ $t('system.menu.defaultSourceTip') }}</p>
        <div class="tree-tools">
          <el-input
            v-model="keyword"
            size="mini"
            clearable
            prefix-icon="el-icon-search"
            :placeholder="$t('system.menu.searchMenu')"
          />
        </div>
        <div v-loading="loading" class="tree-list">
          <div
            v-for="row in treeRows"
            :key="row.menuId"
            class="tree-row"
            :class="{ 'is-active': form.menuId === row.menuId }"
            :style="{ paddingLeft: 10 + row.depth * 14 + 'px' }"
            @click="handleTreeRowClick(row)"
          >
            <i
              v-if="row.hasChildren"
              class="tree-row__caret"
              :class="row.expanded ? 'el-icon-arrow-down' : 'el-icon-arrow-right'"
              @click.stop="toggleExpand(row)"
            ></i>
            <span v-else class="tree-row__caret-gap"></span>
            <el-checkbox
              v-if="!canEditAll"
              class="tree-row__check"
              :value="isRowChecked(row)"
              :disabled="isOwned(row.menuId)"
              @click.native.stop
              @change="togglePending(row)"
            />
            <svg-icon :icon-class="row.icon || '#'" class="tree-row__icon" />
            <span class="tree-row__name" :class="{ 'is-required': !canEditAll && isRequired(row.menuId) }">{{ row.menuName }}</span>
            <span class="tree-row__en" :class="{ 'is-required': !canEditAll && isRequired(row.menuId) }">{{ row.menuNameEn }}</span>
            <span v-if="!canEditAll && isRequiredMark(row.menuId)" class="tree-row__tag tree-row__tag--required">{{ $t('system.menu.requiredTag') }}</span>
            <span v-if="row.status === '1'" class="tree-row__tag">{{ $t('system.menu.menuStatusDisabled') }}</span>
            <span
              v-if="!canEditAll"
              class="tree-row__move"
              :class="{ 'is-disabled': isOwned(row.menuId) }"
              :title="isOwned(row.menuId) ? $t('system.menu.movedTip') : $t('system.menu.moveIn')"
              @click.stop="!isOwned(row.menuId) && moveRowIn(row)"
            >
              <svg viewBox="0 0 16 16" width="19" height="19" aria-hidden="true">
                <circle cx="8" cy="8" r="6.2" fill="none" stroke="currentColor" stroke-width="1.2" />
                <path d="M6.9 5.2 9.7 8l-2.8 2.8" fill="none" stroke="currentColor" stroke-width="1.2" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </span>
          </div>
          <div v-if="!treeRows.length && !loading" class="tree-empty">{{ $t('system.menu.emptyMenu') }}</div>
        </div>
      </el-card>

      <!-- 右卡：自定义菜单（主系统全字段可改，租户只放开三项） -->
      <el-card
        v-if="!editorHidden"
        shadow="never"
        class="menu-card menu-card--editor"
        :class="{ 'is-mode-active': modeSwitchable && menuMode === 'custom' }"
        :body-style="{ padding: '0' }"
      >
        <div slot="header" class="card-head" :class="{ 'is-clickable': modeSwitchable }" @click="selectMode('custom')">
          <div class="card-head__title">
            {{ configTenant ? $t('system.menu.tenantDefaultTitle') : (canEditAll ? $t('system.menu.editMenuTitle') : $t('system.menu.customTitle')) }}
            <span v-if="form.menuId" class="card-head__current">{{ form.menuName }}</span>
            <span
              v-if="modeSwitchable && menuMode === 'custom' && savedMode === 'custom'"
              class="card-head__badge"
            >{{ $t('system.menu.inEffect') }}</span>
            <span
              v-else-if="modeSwitchable && menuMode === 'custom'"
              class="card-head__selected"
            >{{ $t('system.menu.selected') }}</span>
            <el-button
              v-else-if="modeSwitchable"
              type="text"
              size="mini"
              class="card-head__use"
              @click.stop="selectMode('custom')"
            >{{ $t('system.menu.useThis') }}</el-button>
          </div>
          <div v-if="canEditAll" class="card-head__tools">
            <el-button type="primary" plain size="mini" icon="el-icon-plus" @click="handleAdd(form.menuId)">{{ $t('system.menu.addChild') }}</el-button>
            <el-button
              v-if="form.menuId"
              type="danger"
              plain
              size="mini"
              icon="el-icon-delete"
              :title="$t('system.menu.deleteTip')"
              @click="handleDelete"
            >{{ $t('common.action.delete') }}</el-button>
          </div>
        </div>

        <!-- 租户视角 · 两种模式都列出这套菜单的内容；默认模式只读浏览，自定义模式可移出 -->
        <div v-if="isTenantView" class="custom-block">
          <div class="custom-block__head">
            <span class="custom-block__title">
              {{ configTenant ? $t('system.menu.tenantDefaultTitle') : $t('system.menu.selectedTitle') }}
            </span>
            <span class="custom-block__count">{{ draftOwned.length }} / {{ totalCount }}</span>
            <span class="custom-block__ops">
              <el-button
                v-if="!configTenant && menuMode === 'custom'"
                type="text"
                size="mini"
                icon="el-icon-plus"
                class="custom-block__add"
                @click.stop="openOwnAdd"
              >{{ $t('system.menu.ownAdd') }}</el-button>
              <el-button type="text" size="mini" @click.stop="selectAllOwned">{{ $t('system.menu.selectAll') }}</el-button>
              <el-button type="text" size="mini" @click.stop="clearOwned">{{ $t('system.menu.clearAll') }}</el-button>
            </span>
          </div>
          <p class="custom-block__tip">
            <template v-if="configTenant">{{ $t('system.menu.configTip') }}</template>
            <template v-else-if="menuMode === 'default'">
              {{ (selectionDirty || modeDirty) ? $t('system.menu.defaultDirtyTip') : $t('system.menu.defaultModeTip') }}
            </template>
            <template v-else>{{ customTip }}</template>
          </p>
          <div class="custom-block__list">
            <div
              v-for="row in customRows"
              :key="row.menuId"
              class="custom-row"
              :class="{ 'is-active': editForm.menuId === row.menuId, 'is-disabled': row.status === '1' }"
              :style="{ paddingLeft: 10 + row.depth * 14 + 'px' }"
              @click="handleCustomRowClick(row)"
            >
              <i
                v-if="row.hasChildren"
                class="custom-row__caret"
                :class="row.expanded ? 'el-icon-arrow-down' : 'el-icon-arrow-right'"
                @click.stop="toggleCustomExpand(row)"
              ></i>
              <span v-else class="custom-row__caret-gap"></span>
              <span class="custom-row__name" :class="{ 'is-required': isRequired(row.menuId) }">{{ row.menuName }}</span>
              <span class="custom-row__en" :class="{ 'is-required': isRequired(row.menuId) }">{{ row.menuNameEn }}</span>
              <span v-if="isRequiredMark(row.menuId)" class="custom-row__tag custom-row__tag--required">{{ $t('system.menu.requiredTag') }}</span>
              <span v-if="row.status === '1'" class="custom-row__tag">{{ $t('system.menu.menuStatusDisabled') }}</span>
              <span class="custom-row__ops" @click.stop>
                <template v-if="row.sortable">
                  <i
                    class="custom-row__move el-icon-top"
                    :class="{ 'is-off': !row.canMoveUp }"
                    :title="$t('system.menu.ownMoveUp')"
                    @click="moveCustomRow(row, -1)"
                  ></i>
                  <i
                    class="custom-row__move el-icon-bottom"
                    :class="{ 'is-off': !row.canMoveDown }"
                    :title="$t('system.menu.ownMoveDown')"
                    @click="moveCustomRow(row, 1)"
                  ></i>
                </template>
                <template v-if="row.custom">
                  <el-button type="text" size="mini" @click="openOwnEdit(row)">{{ $t('common.action.edit') }}</el-button>
                  <el-button
                    type="text"
                    size="mini"
                    class="is-danger"
                    @click="removeOwnRow(row)"
                  >{{ $t('common.action.delete') }}</el-button>
                </template>
                <template v-else>
                  <el-button type="text" size="mini" @click="openEdit(row)">{{ $t('common.action.edit') }}</el-button>
                  <el-button
                    v-if="!isRequired(row.menuId)"
                    type="text"
                    size="mini"
                    class="is-danger"
                    @click="removeRow(row)"
                  >{{ $t('system.menu.removeMenu') }}</el-button>
                </template>
              </span>
            </div>
            <div v-if="!customRows.length" class="tree-empty">{{ $t('system.menu.emptySelected') }}</div>
          </div>
        </div>

        <div v-if="canEditAll && form.menuId" class="editor-body">
          <!-- 基础信息：中文名 / 英文名 / 图标 —— 主系统和租户都可改 -->
          <div class="section">
            <div class="section__title">{{ $t('system.menu.basicSection') }}</div>
            <el-form ref="form" :model="form" :rules="rules" :label-width="formLabelWidth" :label-position="formLabelPosition" size="small" class="section__form">
              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item :label="$t('system.menu.menuName')" prop="menuName">
                    <el-input v-model="form.menuName" maxlength="50" :placeholder="$t('common.form.placeholder') + $t('system.menu.menuName')" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item :label="$t('system.menu.menuNameEn')" prop="menuNameEn">
                    <el-input v-model="form.menuNameEn" maxlength="50" :placeholder="$t('common.form.placeholder') + $t('system.menu.menuNameEn')" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="16">
                <el-col v-if="showIconEditor" :span="12">
                  <el-form-item :label="$t('system.menu.icon')" prop="icon">
                    <el-popover placement="bottom-start" width="520" trigger="click" @show="$refs['iconSelectForm'].reset()">
                      <IconSelect ref="iconSelectForm" :active-icon="form.icon" @selected="selected" />
                      <el-input slot="reference" v-model="form.icon" readonly :placeholder="$t('common.form.placeholder') + $t('system.menu.icon')">
                        <svg-icon v-if="form.icon" slot="prefix" :icon-class="form.icon" class="icon-preview" />
                        <i v-else slot="prefix" class="el-icon-search el-input__icon" />
                      </el-input>
                    </el-popover>
                  </el-form-item>
                </el-col>
                <el-col :span="showIconEditor ? 12 : 24">
                  <el-form-item v-if="canEditAll" :label="$t('system.menu.parentMenu')" prop="parentId">
                    <parent-menu-select
                      v-model="form.parentId"
                      :options="parentOptions"
                      :placeholder="$t('common.form.placeholder') + $t('system.menu.parentMenu')"
                      :search-placeholder="$t('system.menu.searchMenu')"
                      :empty-text="$t('system.menu.emptyMenu')"
                      :blocked-tip="$t('system.menu.blockedTip')"
                      :top-level-text="$t('system.menu.topLevel')"
                    />
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>
          </div>

          <!-- 路由与权限：只给主系统看，租户完全不下发这段结构 -->
          <div v-if="canEditAll" class="section">
            <div class="section__title">{{ $t('system.menu.routeSection') }}</div>
            <el-form ref="formRoute" :model="form" :rules="rules" :label-width="formLabelWidth" :label-position="formLabelPosition" size="small" class="section__form">
              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item :label="$t('system.menu.menuType')" prop="menuType">
                    <el-radio-group v-model="form.menuType">
                      <el-radio label="M">{{ $t('system.menu.dir') }}</el-radio>
                      <el-radio label="C">{{ $t('system.menu.menu') }}</el-radio>
                      <el-radio label="F">{{ $t('system.menu.button') }}</el-radio>
                    </el-radio-group>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item :label="$t('system.menu.orderNum')" prop="orderNum">
                    <el-input-number v-model="form.orderNum" controls-position="right" :min="0" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row v-if="form.menuType !== 'F'" :gutter="16">
                <el-col :span="12">
                  <el-form-item :label="$t('system.menu.path')" prop="path">
                    <el-input v-model="form.path" maxlength="200" :placeholder="$t('common.form.placeholder') + $t('system.menu.path')" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item :label="$t('system.menu.isFrame')" prop="isFrame">
                    <el-radio-group v-model="form.isFrame">
                      <el-radio label="0">{{ $t('system.menu.yes') }}</el-radio>
                      <el-radio label="1">{{ $t('system.menu.no') }}</el-radio>
                    </el-radio-group>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="16">
                <el-col v-if="form.menuType === 'C'" :span="12">
                  <el-form-item :label="$t('system.menu.component')" prop="component">
                    <el-input v-model="form.component" maxlength="255" :placeholder="$t('common.form.placeholder') + $t('system.menu.component')" />
                  </el-form-item>
                </el-col>
                <el-col v-if="form.menuType === 'C' || form.menuType === 'F'" :span="form.menuType === 'F' ? 24 : 12">
                  <el-form-item :label="$t('system.menu.perms')" prop="perms">
                    <el-input v-model="form.perms" maxlength="100" :placeholder="$t('common.form.placeholder') + $t('system.menu.perms')" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row v-if="form.menuType === 'C'" :gutter="16">
                <el-col :span="12">
                  <el-form-item :label="$t('system.menu.routeName')" prop="routeName">
                    <el-input v-model="form.routeName" maxlength="50" :placeholder="$t('common.form.placeholder') + $t('system.menu.routeName')" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item :label="$t('system.menu.isCache')" prop="isCache">
                    <el-radio-group v-model="form.isCache">
                      <el-radio label="0">{{ $t('system.menu.cache') }}</el-radio>
                      <el-radio label="1">{{ $t('system.menu.noCache') }}</el-radio>
                    </el-radio-group>
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>
          </div>

          <!-- 显示与状态：主系统可改；租户只看到类型与状态这类业务信息，技术字段不出现 -->
          <div class="section">
            <div class="section__title">{{ canEditAll ? $t('system.menu.stateSection') : $t('system.menu.tenantSection') }}</div>
            <el-form v-if="canEditAll" ref="formState" :model="form" :rules="rules" :label-width="formLabelWidth" :label-position="formLabelPosition" size="small" class="section__form">
              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item :label="$t('system.menu.visible')" prop="visible">
                    <el-radio-group v-model="form.visible">
                      <el-radio v-for="dict in dict.type.sys_show_hide" :key="dict.value" :label="dict.value">{{ dict.label }}</el-radio>
                    </el-radio-group>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item :label="$t('system.menu.menuStatus')" prop="status">
                    <el-radio-group v-model="form.status">
                      <el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.value">{{ dict.label }}</el-radio>
                    </el-radio-group>
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>
            <div v-else class="field-grid">
              <div v-for="item in tenantInfoFields" :key="item.label" class="field">
                <span class="field__label">{{ item.label }}</span>
                <span class="field__value">{{ item.value }}</span>
              </div>
            </div>
          </div>
        </div>

        <div v-if="canEditAll && (form.menuId || selectionDirty)" class="editor-footer">
          <div class="editor-footer__actions">
            <el-button type="primary" size="mini" :disabled="!footerDirty" :loading="saving" @click="handleSave">{{ $t('common.action.save') }}</el-button>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 编辑菜单：租户从右侧清单点「修改」弹出，只能改中文名 / 英文名 / 一级菜单图标 -->
    <el-dialog :title="$t('system.menu.editTitle')" :visible.sync="editOpen" width="600px" append-to-body>
      <el-form ref="editForm" :model="editForm" :rules="tenantRules" label-width="auto" size="small">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.menuName')" prop="menuName">
              <el-input v-model="editForm.menuName" maxlength="50" :placeholder="$t('common.form.placeholder') + $t('system.menu.menuName')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.menuNameEn')" prop="menuNameEn">
              <el-input v-model="editForm.menuNameEn" maxlength="50" :placeholder="$t('common.form.placeholder') + $t('system.menu.menuNameEn')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="editIconVisible" :label="$t('system.menu.icon')" prop="icon" :required="editIconRequired">
          <el-popover placement="bottom-start" width="520" trigger="click" @show="$refs['iconSelectEdit'].reset()">
            <IconSelect ref="iconSelectEdit" :active-icon="editForm.icon" @selected="selectedEdit" />
            <el-input slot="reference" v-model="editForm.icon" readonly :placeholder="$t('common.form.placeholder') + $t('system.menu.icon')">
              <svg-icon v-if="editForm.icon" slot="prefix" :icon-class="editForm.icon" class="icon-preview" />
              <i v-else slot="prefix" class="el-icon-search el-input__icon" />
            </el-input>
          </el-popover>
        </el-form-item>
        <!-- 主系统配置租户默认菜单：目录/菜单路径可改；租户视角只放开外链菜单 -->
        <el-form-item v-if="editShowPath" :label="$t('system.menu.path')" prop="path" :required="editShowPath">
          <el-input v-model="editForm.path" maxlength="255" :placeholder="(configTenant || canEditAll) ? $t('system.menu.path') : 'http:// 或 https://'" />
        </el-form-item>
        <!-- 上级菜单：把自己的菜单挪到别的目录下（即时生效，不用保存） -->
        <el-form-item v-if="!canEditAll" :label="$t('system.menu.parentMenu')" prop="parentId">
          <parent-menu-select
            v-model="editForm.parentId"
            :options="editParentOptions"
            :placeholder="$t('common.form.placeholder') + $t('system.menu.parentMenu')"
            :search-placeholder="$t('system.menu.searchMenu')"
            :empty-text="$t('system.menu.emptyMenu')"
            :blocked-tip="$t('system.menu.blockedTip')"
            :top-level-text="$t('system.menu.topLevel')"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="editSaving" @click="submitEdit">{{ $t('common.action.ok') }}</el-button>
        <el-button @click="editOpen = false">{{ $t('common.action.cancel') }}</el-button>
      </div>
    </el-dialog>

    <!-- 新增子菜单：只有主系统能建菜单本身 -->
    <el-dialog :title="addTitle" :visible.sync="addOpen" width="680px" append-to-body>
      <el-form ref="addForm" :model="addForm" :rules="addRules" label-width="auto" size="small">
        <!-- 基础信息：与「修改菜单」保持同一套字段、同一套分组 -->
        <div class="section__title add-group">{{ $t('system.menu.basicSection') }}</div>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.menuName')" prop="menuName">
              <el-input v-model="addForm.menuName" maxlength="50" :placeholder="$t('common.form.placeholder') + $t('system.menu.menuName')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.menuNameEn')" prop="menuNameEn">
              <el-input v-model="addForm.menuNameEn" maxlength="50" :placeholder="$t('common.form.placeholder') + $t('system.menu.menuNameEn')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col v-if="addIconVisible" :span="12">
            <el-form-item :label="$t('system.menu.icon')" prop="icon" :required="addIconVisible">
              <el-popover placement="bottom-start" width="520" trigger="click" @show="$refs['iconSelectAdd'].reset()">
                <IconSelect ref="iconSelectAdd" :active-icon="addForm.icon" @selected="selectedAdd" />
                <el-input slot="reference" v-model="addForm.icon" readonly :placeholder="$t('common.form.placeholder') + $t('system.menu.icon')">
                  <svg-icon v-if="addForm.icon" slot="prefix" :icon-class="addForm.icon" class="icon-preview" />
                  <i v-else slot="prefix" class="el-icon-search el-input__icon" />
                </el-input>
              </el-popover>
            </el-form-item>
          </el-col>
          <el-col :span="addIconVisible ? 12 : 24">
            <el-form-item :label="$t('system.menu.parentMenu')" prop="parentId">
              <parent-menu-select
                v-model="addForm.parentId"
                :options="addParentOptions"
                :placeholder="$t('common.form.placeholder') + $t('system.menu.parentMenu')"
                :search-placeholder="$t('system.menu.searchMenu')"
                :empty-text="$t('system.menu.emptyMenu')"
                :blocked-tip="$t('system.menu.blockedTip')"
                :top-level-text="$t('system.menu.topLevel')"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 路由与权限 -->
        <div class="section__title add-group">{{ $t('system.menu.routeSection') }}</div>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.menuType')" prop="menuType">
              <el-radio-group v-model="addForm.menuType">
                <el-radio label="M">{{ $t('system.menu.dir') }}</el-radio>
                <el-radio label="C">{{ $t('system.menu.menu') }}</el-radio>
                <el-radio label="F">{{ $t('system.menu.button') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.orderNum')" prop="orderNum">
              <el-input-number v-model="addForm.orderNum" controls-position="right" :min="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row v-if="addForm.menuType !== 'F'" :gutter="16">
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.path')" prop="path" :required="addForm.menuType !== 'F'">
              <el-input v-model="addForm.path" maxlength="200" :placeholder="$t('common.form.placeholder') + $t('system.menu.path')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.isFrame')" prop="isFrame">
              <el-radio-group v-model="addForm.isFrame">
                <el-radio label="0">{{ $t('system.menu.yes') }}</el-radio>
                <el-radio label="1">{{ $t('system.menu.no') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col v-if="addForm.menuType === 'C'" :span="12">
            <el-form-item :label="$t('system.menu.component')" prop="component">
              <el-input v-model="addForm.component" maxlength="255" :placeholder="$t('common.form.placeholder') + $t('system.menu.component')" />
            </el-form-item>
          </el-col>
          <el-col v-if="addForm.menuType === 'C' || addForm.menuType === 'F'" :span="addForm.menuType === 'F' ? 24 : 12">
            <el-form-item :label="$t('system.menu.perms')" prop="perms">
              <el-input v-model="addForm.perms" maxlength="100" :placeholder="$t('common.form.placeholder') + $t('system.menu.perms')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row v-if="addForm.menuType === 'C'" :gutter="16">
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.routeName')" prop="routeName">
              <el-input v-model="addForm.routeName" maxlength="50" :placeholder="$t('common.form.placeholder') + $t('system.menu.routeName')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.isCache')" prop="isCache">
              <el-radio-group v-model="addForm.isCache">
                <el-radio label="0">{{ $t('system.menu.cache') }}</el-radio>
                <el-radio label="1">{{ $t('system.menu.noCache') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 显示与状态 -->
        <div class="section__title add-group">{{ $t('system.menu.stateSection') }}</div>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.visible')" prop="visible">
              <el-radio-group v-model="addForm.visible">
                <el-radio v-for="dict in dict.type.sys_show_hide" :key="dict.value" :label="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('system.menu.menuStatus')" prop="status">
              <el-radio-group v-model="addForm.status">
                <el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="addSaving" @click="submitAdd">{{ $t('common.action.ok') }}</el-button>
        <el-button @click="addOpen = false">{{ $t('common.action.cancel') }}</el-button>
      </div>
    </el-dialog>

    <!-- 租户底部保存条：只有「自定义菜单」模式下保存才会落到该组织自己的库 -->
    <tenant-menu-dialog
      :visible.sync="ownDialog.visible"
      :dept-no="tenantDeptNo"
      :parent-options="ownParentOptions"
      :row="ownDialog.row"
      @success="handleOwnSuccess"
    />

    <form-footer v-if="!canEditAll">
      <div class="menu-footer">
        <div class="menu-footer__actions">
          <el-button
            type="primary"
            size="small"
            :disabled="!footerDirty"
            :loading="saving"
            @click="handleSave"
          >{{ $t('common.action.save') }}</el-button>
        </div>
      </div>
    </form-footer>
  </div>
</template>

<script>
import { listMenu, addMenu, updateMenu, delMenu, menuPoolOverview, menuPoolSync, menuPoolCustom, tenantDefaultOverview, tenantDefaultSync, reorderTenantDefaultMenus, menuPoolMode, removeOwnMenu, reorderMenus } from '@/api/system/menu'
import Treeselect from '@riophae/vue-treeselect'
import '@riophae/vue-treeselect/dist/vue-treeselect.css'
import IconSelect from '@/components/IconSelect'
import ParentMenuSelect from './components/ParentMenuSelect'
import TenantMenuDialog from './components/TenantMenuDialog'

// 租户可改的只有这三项，保存和"有没有改"的判断都以它为准
const TENANT_FIELDS = ['menuName', 'menuNameEn', 'icon']
// 主系统比对的字段更多
const PLATFORM_FIELDS = [
  'menuName', 'menuNameEn', 'icon', 'parentId', 'menuType', 'orderNum', 'path', 'component',
  'perms', 'routeName', 'isFrame', 'isCache', 'visible', 'status'
]

export default {
  name: 'Menu',
  dicts: ['sys_show_hide', 'sys_normal_disable'],
  components: { Treeselect, IconSelect, ParentMenuSelect, TenantMenuDialog },
  data() {
    return {
      loading: false,
      saving: false,
      addSaving: false,
      menuList: [],
      // 当前模式下的展示字段（改名/图标/状态）
      tenantMeta: {},
      // 「自定义菜单」的落库快照：切到系统默认再切回来要还原成这一套
      customIds: [],
      customMeta: {},
      // 组织菜单来源：default=系统默认菜单 custom=自定义菜单（落库，可保存）
      menuMode: 'default',
      savedMode: 'default',
      tenantTipClosed: false,
      menuOptions: [],
      keyword: '',
      // 默认隐藏按钮级菜单，只列目录和页面
      showButtons: false,
      // 记录被折叠的节点 id，默认全部展开
      collapsed: [],
      // 右侧正在编辑的菜单（草稿），snapshot 用来判断有没有改
      form: {},
      snapshot: {},
      // 「配置租户菜单」是独立页面（/enterprise/tenant-menu），由路由 meta 标记，不再是本页开关
      configTenant: !!(this.$route && this.$route.meta && this.$route.meta.configTenant),
      // 租户视角：草稿中"已启用"的菜单集合，快照用来判断有没有动过
      draftOwned: [],
      ownedSnapshot: [],
      // 租户视角用哪套菜单：default = 平台下发的全部菜单，custom = 自己挑的子集
      // 左侧勾选待批量引用到自定义菜单的节点（点「批量引用」才真正加入）
      pendingIds: [],
      // 租户必选菜单：菜单管理，不能被移出、不能被取消勾选
      requiredIds: [84],
      // 右侧「自定义菜单」清单里被折叠起来的节点
      customCollapsed: [],
      addOpen: false,
      addForm: {},
      // 租户改菜单用的弹窗：只能动中文名 / 英文名 / 一级菜单图标
      editOpen: false,
      editSaving: false,
      editForm: { parentId: 0 },
      // 自定义菜单里「添加菜单」弹窗：add 新建 / edit 修改自建菜单
      ownDialog: { visible: false, row: null },
      // 调过顺序的层级：key=这一层 id 集合，value=新顺序，点保存才落库
      orderDraft: {},
      // 清单里点了删除的自建菜单：点保存才真正删，刷新页面可还原
      ownDeletes: [],
      tenantRules: {
        menuName: [{ required: true, message: this.$t('system.menu.menuName') + this.$t('common.form.notEmpty'), trigger: 'blur' }],
        path: [{
          validator: (rule, value, callback) => {
            if (!this.editShowPath) return callback()
            if (!value) return callback(new Error(this.$t('system.menu.path') + this.$t('common.form.notEmpty')))
            // 平台视角允许普通路由；只有租户侧外链菜单才强制 http(s)
            if (!this.configTenant && !this.canEditAll && !/^https?:\/\//i.test(String(value).trim())) {
              return callback(new Error(this.$t('system.menu.path') + '必须以 http:// 或 https:// 开头'))
            }
            callback()
          },
          trigger: 'blur'
        }],
        icon: [{
          validator: (rule, value, callback) => {
            if (this.editIconRequired && this.editIconVisible && !String(value || '').trim()) {
              return callback(new Error(this.$t('system.menu.icon') + this.$t('common.form.notEmpty')))
            }
            callback()
          },
          trigger: 'change'
        }]
      },
      rules: {
        menuName: [{ required: true, message: this.$t('system.menu.menuName') + this.$t('common.form.notEmpty'), trigger: 'blur' }],
        orderNum: [{ required: true, message: this.$t('system.menu.orderNum') + this.$t('common.form.notEmpty'), trigger: 'blur' }],
        path: [{ required: true, message: this.$t('system.menu.path') + this.$t('common.form.notEmpty'), trigger: 'blur' }]
      }
    }
  },
  computed: {
    isSuperAdmin() {
      return this.$auth.hasRole('admin')
    },
    // 当前组织挂在租户库上就是租户系统（登录时由 getInfo 写入）
    isTenantOrg() {
      return !!this.$store.state.user.dbName
    },
    deptNo() {
      return this.$store.state.user.deptNo
    },
    // 主系统视角：平台自己的管理员，且没有打开"预览租户视角"
    canEditAll() {
      return this.isSuperAdmin && !this.isTenantOrg && !this.configTenant
    },
    /** 租户视角（真实租户或平台预览） */
    /** 只有真实租户页才有「系统默认菜单 / 自定义菜单」二选一；平台配置页是「左取右存」 */
    modeSwitchable() {
      return this.isTenantView && !this.configTenant
    },
    /** 模式本身也是一项要保存的设置 */
    modeDirty() {
      return this.modeSwitchable && this.menuMode !== this.savedMode
    },
    /** 只有真实租户页展示「企业专属配置」说明条 */
    showTenantTip() {
      return !this.canEditAll && !this.configTenant && !this.tenantTipClosed
    },
    isTenantView() {
      return !this.canEditAll
    },
    /**
     * 编辑卡里的标签宽度：中文 96px 够用，英文标签（Menu Name (English)）要 160px。
     * 用同一个值给三个分区，保证左右两列的输入框起点对齐（auto 会按每个 form 单独算，跨分区会错位）。
     */
    formLabelWidth() {
      return this.$i18n.locale === 'en' ? '160px' : '96px'
    },
    /** 窄屏（手机）把标签放到输入框上方，英文标签再长也不会挤压输入框 */
    formLabelPosition() {
      return this.$store.state.app.device === 'mobile' ? 'top' : 'right'
    },
    /** 平台菜单池的全部 id，用来判断"是否还在用系统默认的全量菜单" */
    /** 必选菜单连同它的父级一起锁定：父级被移除会把必选菜单一起带走 */
    requiredLockIds() {
      const ids = [].concat(this.requiredIds)
      this.requiredIds.forEach(id => {
        this.collectAncestors(id).forEach(ancestor => {
          if (ids.indexOf(ancestor) < 0) {
            ids.push(ancestor)
          }
        })
      })
      return ids
    },
    allPoolIds() {
      const ids = []
      const walk = nodes => nodes.forEach(node => {
        ids.push(node.menuId)
        walk(node.children || [])
      })
      walk(this.menuList)
      return ids
    },
    // 图标只对一级菜单有意义（侧栏二级项不展示图标），租户视角下子菜单直接不给编辑
    /** 弹窗里是否给图标项：只有一级菜单的图标会显示在侧栏 */
    editIconVisible() {
      // 平台视角（主系统 / 配置租户菜单）所有目录都能配图标；租户视角仍只给一级菜单
      if (this.editForm.menuType !== 'M') return false
      if (this.configTenant || this.canEditAll) return true
      return Number(this.editForm.parentId) === 0
    },
    editIconRequired() {
      return this.editForm.menuType === 'M'
    },
    /** 只有目录/菜单且是外链类型，才需要让租户单独改路由地址 */
    editShowPath() {
      if (!['M', 'C'].includes(this.editForm.menuType)) return false
      // 主系统 / 配置租户菜单：目录/菜单都要能改路径
      if (this.configTenant || this.canEditAll) return true
      // 租户视角只给外链菜单单独改地址
      return String(this.editForm.isFrame) === '0' || /^https?:\/\//i.test(String(this.editForm.path || ''))
    },
    /** 新增弹窗：只有顶级目录/菜单才需要图标，按钮和子菜单不显示 */
    /** 编辑态的父级树：自己和自己下级置灰，不允许挂成环 */
    parentOptions() {
      return this.buildParentOptions(this.blockedParentIds)
    },
    /** 新增子菜单时父级就是当前菜单，不能把它自己禁掉 */
    addParentOptions() {
      return this.buildParentOptions(new Set())
    },
    /** 编辑时禁止把菜单挂到自己或自己的后代下面，否则侧栏和路由会成环 */
    blockedParentIds() {
      const set = new Set()
      const rootId = this.form && this.form.menuId
      if (!rootId) return set
      const walk = nodes => (nodes || []).forEach(node => {
        if (Number(node.menuId) === Number(rootId)) {
          const collect = list => (list || []).forEach(child => {
            set.add(Number(child.menuId))
            collect(child.children)
          })
          collect(node.children)
          set.add(Number(node.menuId))
        } else if (node.children && node.children.length) {
          walk(node.children)
        }
      })
      walk(this.menuOptions)
      return set
    },
    addIconVisible() {
      // 目录都要有图标；菜单/按钮不显示图标项
      return this.addForm.menuType === 'M'
    },
    // 新增弹窗的校验：目录必须选图标；普通菜单保持原规则
    addRules() {
      return {
        ...this.rules,
        icon: [{
          required: true,
          validator: (rule, value, callback) => {
            if (this.addIconVisible && !String(value || '').trim()) {
              return callback(new Error(this.$t('system.menu.icon') + this.$t('common.form.notEmpty')))
            }
            callback()
          },
          trigger: 'change'
        }]
      }
    },
    showIconEditor() {
      // 图标只属于「目录」，且侧栏只渲染一级图标，所以只有一级目录才给这个字段
      return Number(this.form.parentId) === 0 && this.form.menuType === 'M'
    },
    // 平台视角：没选中菜单时不显示「编辑菜单」卡片，左树占满整行
    editorHidden() {
      return this.canEditAll && !this.form.menuId
    },
    // 平台管理员：进入独立的「配置租户菜单」页面
    showConfigEntry() {
      return this.isSuperAdmin && !this.isTenantOrg && !this.configTenant
    },
    // 本组织自建菜单的 id 集合（它们只能通过「删除」移除）
    ownMenuIds() {
      const ids = []
      const walk = nodes => (nodes || []).forEach(node => {
        if (node.custom) ids.push(node.menuId)
        walk(node.children)
      })
      walk(this.menuList)
      return ids
    },
    // 添加/编辑自建菜单时可选的上级：只列已在本组织自定义清单里的目录，避免出现孤儿
    /** 「修改菜单」弹窗里的上级候选：只能是集合里的目录，且不能选自己或自己的后代 */
    editParentOptions() {
      const owned = new Set(this.draftOwned)
      const selfId = Number(this.editForm.menuId) || 0
      const blocked = new Set([selfId])
      const walkBlock = nodes => (nodes || []).forEach(node => {
        if (Number(node.menuId) === selfId) {
          const collect = list => (list || []).forEach(child => {
            blocked.add(Number(child.menuId))
            collect(child.children)
          })
          collect(node.children)
        } else if (node.children && node.children.length) {
          walkBlock(node.children)
        }
      })
      walkBlock(this.menuList)
      const clone = nodes => (nodes || [])
        .filter(node => node.menuType === 'M' && owned.has(node.menuId))
        .map(node => {
          const item = { menuId: node.menuId, menuName: node.menuName }
          if (blocked.has(Number(node.menuId))) item.disabled = true
          if (node.children && node.children.length) {
            const children = clone(node.children)
            if (children.length) item.children = children
          }
          return item
        })
      return clone(this.menuList)
    },
    ownParentOptions() {
      const owned = new Set(this.draftOwned)
      const selfId = this.ownDialog && this.ownDialog.row ? Number(this.ownDialog.row.menuId) : 0
      const clone = nodes => (nodes || [])
        .filter(node => node.menuType === 'M' && owned.has(node.menuId) && Number(node.menuId) !== selfId)
        .map(node => {
          const item = { menuId: node.menuId, menuName: node.menuName }
          if (node.children && node.children.length) {
            const children = clone(node.children)
            if (children.length) item.children = children
          }
          return item
        })
      return clone(this.menuList)
    },
    // 菜单池接口要操作哪个组织：只有真实租户才有组织维度，平台的「配置租户菜单」是全局默认池
    tenantDeptNo() {
      return this.deptNo
    },
    // 右侧已选清单：按平台默认菜单的层级顺序，只列选中的
    selectedRows() {
      const owned = new Set(this.draftOwned)
      const rows = []
      const walk = (nodes, depth) => {
        nodes.forEach(node => {
          if (!owned.has(node.menuId)) return
          if (!this.showButtons && node.menuType === 'F') return
          rows.push({ ...node, depth })
          walk(node.children || [], depth + 1)
        })
      }
      walk(this.menuList, 0)
      return rows
    },
    // 右侧清单按层级铺开，父级可折叠，只列已勾选的；同层按自定义顺序号排
    customRows() {
      const owned = new Set(this.draftOwned)
      const rows = []
      // 组织自己的自定义菜单、平台配置租户默认菜单都能排序（后者写平台菜单顺序）
      const sortable = this.configTenant || this.menuMode === 'custom'
      const walk = (nodes, depth) => {
        // 后端 overview 已把用户排过的顺序写进 orderNum，这里按它排，和侧栏保持一致
        const list = nodes.slice().sort((a, b) => (Number(a.orderNum) || 0) - (Number(b.orderNum) || 0))
        const siblingIds = list
          .filter(node => owned.has(node.menuId) && (this.showButtons || node.menuType !== 'F'))
          .map(node => node.menuId)
        list.forEach(node => {
          if (!owned.has(node.menuId)) {
            // 父级不在集合里也不能中断：自建菜单可能挂在没被选中的平台目录下
            walk(node.children || [], depth)
            return
          }
          if (!this.showButtons && node.menuType === 'F') return
          const children = (node.children || []).filter(child => owned.has(child.menuId) && (this.showButtons || child.menuType !== 'F'))
          const hasChildren = children.length > 0
          const expanded = !this.customCollapsed.includes(node.menuId)
          // 清单展示当前模式对应的名称/图标/状态（默认模式取平台值，自定义模式取快照）
          const at = siblingIds.indexOf(node.menuId)
          rows.push({
            ...this.customView(node),
            depth,
            hasChildren,
            expanded,
            siblingIds,
            sortable,
            canMoveUp: sortable && at > 0,
            canMoveDown: sortable && at >= 0 && at < siblingIds.length - 1
          })
          if (hasChildren && expanded) walk(node.children || [], depth + 1)
        })
      }
      walk(this.menuList, 0)
      return rows
    },
    // 顺序改过但还没点保存
    orderDirty() {
      return Object.keys(this.orderDraft).length > 0
    },
    // 自定义模式右卡的提示条：删了待保存 > 顺序待保存 > 默认提示
    customTip() {
      if (this.ownDeletes.length) return this.$t('system.menu.ownDeleteDirtyTip')
      if (this.orderDirty) return this.$t('system.menu.orderDirtyTip')
      return this.$t('system.menu.pickTip')
    },
    // 勾选变化也算未保存
    selectionDirty() {
      if (this.canEditAll) return false
      // 默认模式下右卡展示的是自定义方案，基线就用快照集合（还没存过方案时就是当前生效集合）；
      // 自定义模式下跟组织当前生效集合比
      const baseline = this.menuMode === 'default'
        ? (this.customIds.length ? this.customIds : this.ownedSnapshot)
        : this.ownedSnapshot
      const a = this.draftOwned.slice().sort().join(',')
      const b = baseline.slice().sort().join(',')
      return a !== b
    },
    footerDirty() {
      return this.dirty || this.selectionDirty || this.modeDirty || this.orderDirty || this.ownDeletes.length > 0
    },
    // 左树拍平成带层级的行，按折叠状态过滤
    treeRows() {
      const kw = this.keyword.trim().toLowerCase()
      const matchIds = kw ? this.collectMatchIds(this.menuList, kw) : null
      const rows = []
      const walk = (nodes, depth) => {
        nodes.forEach(node => {
          // 组织自建菜单只属于右卡「自定义菜单」，不混进左侧平台菜单池
          if (node.custom) return
          if (matchIds && !matchIds.has(node.menuId)) return
          // 按钮级权限默认不展示，避免左树被"查询/新增/修改"刷屏
          if (!this.showButtons && node.menuType === 'F' && !kw) return
          const children = node.children || []
          // 只有按钮子级的行不该出现下箭头：按钮关掉时那一行其实没有可见子级
          const poolChildren = children.filter(child => !child.custom)
          const visibleChildren = this.showButtons || kw ? poolChildren : poolChildren.filter(child => child.menuType !== 'F')
          const hasChildren = visibleChildren.length > 0
          const expanded = !!kw || !this.collapsed.includes(node.menuId)
          rows.push({ ...node, depth, hasChildren, expanded })
          if (hasChildren && expanded) walk(children, depth + 1)
        })
      }
      walk(this.menuList, 0)
      return rows
    },
    totalCount() {
      const count = nodes => nodes.reduce((sum, n) => sum + 1 + count(n.children || []), 0)
      return count(this.menuList)
    },
    parentLabel() {
      if (!this.form.parentId) return this.$t('system.menu.mainMenu')
      const found = this.findById(this.menuList, this.form.parentId)
      return found ? found.menuName : '—'
    },
    // 租户视角只展示这三项业务信息；路由、组件、权限标识、排序等一律不下发到界面
    tenantInfoFields() {
      const f = this.form
      return [
        { label: this.$t('system.menu.menuType'), value: this.menuTypeLabel(f.menuType) },
        { label: this.$t('system.menu.visible'), value: this.dictLabel('sys_show_hide', f.visible) },
        { label: this.$t('system.menu.menuStatus'), value: this.dictLabel('sys_normal_disable', f.status) }
      ]
    },
    dirty() {
      if (!this.form.menuId) return false
      const fields = this.canEditAll ? PLATFORM_FIELDS : TENANT_FIELDS
      const normalize = value => String(value === undefined || value === null ? '' : value)
      return fields.some(key => normalize(this.form[key]) !== normalize(this.snapshot[key]))
    },
    addTitle() {
      // 顶级新增与子级新增区分文案
      return Number(this.addForm.parentId) === 0 || this.addForm.parentId === undefined
        ? this.$t('system.menu.addMenu')
        : this.$t('system.menu.addChild')
    }
  },
  watch: {
    // 切换菜单类型时，路由地址/组件路径/权限字符这些会整块显示或隐藏；
    // 前后两组先清一遍校验，避免隐藏后还挂着一行红字，或切回来立刻报"不能为空"
    'addForm.menuType'() {
      this.$nextTick(() => this.clearRouteValidate('addForm'))
    },
    'form.menuType'() {
      this.$nextTick(() => this.clearRouteValidate())
    }
  },
  created() {
    // getList 内部按「配置租户菜单 / 平台管理 / 租户视角」分流
    this.getList()
  },
  methods: {
    /**
     * 清掉「路由与权限」这一段里随菜单类型显隐的字段错误提示。
     * refName 传了就只清那一个表单，不传则三个分区都清一遍（右侧编辑是分区布局）。
     */
    clearRouteValidate(refName) {
      const fields = ['path', 'component', 'perms', 'routeName', 'query']
      const refs = refName ? [refName] : ['form', 'formRoute', 'formState']
      refs.forEach(name => {
        const form = this.$refs[name]
        if (form) form.clearValidate(fields)
      })
    },
    goConfig() {
      this.$router.push('/enterprise/tenant-menu')
    },
    goBackToMenu() {
      this.$router.push('/enterprise/menu')
    },
    /** 查询菜单列表：主系统读本库，租户视角改读菜单池 */
    getList(keepId) {
      if (this.configTenant) {
        return this.loadConfig(keepId)
      }
      if (!this.canEditAll) {
        return this.loadPool(keepId)
      }
      this.loading = true
      const targetId = keepId || this.form.menuId
      listMenu().then(response => {
        this.menuList = this.handleTree(response.data, 'menuId')
        this.loading = false
        if (targetId) {
          const found = this.findById(this.menuList, targetId)
          if (found) {
            this.selectMenu(found)
          } else {
            this.form = {}
            this.snapshot = {}
          }
        }
      }).catch(() => {
        this.loading = false
      })
    },
    /** 递归找节点 */
    findById(nodes, id) {
      for (const node of nodes) {
        if (String(node.menuId) === String(id)) return node
        const found = this.findById(node.children || [], id)
        if (found) return found
      }
      return null
    },
    /** 平台「配置租户菜单」：全量平台菜单 + 当前租户通用默认菜单 */
    loadConfig(keepId) {
      this.loading = true
      tenantDefaultOverview().then(res => {
        const data = res.data || {}
        this.menuList = this.handleTree(data.pool || [], 'menuId')
        const ids = (data.defaultIds || []).map(id => Number(id))
        this.draftOwned = ids.slice()
        this.ensureRequiredOwned()
        this.ownedSnapshot = ids.slice()
        this.loading = false
        const targetId = keepId || this.form.menuId
        if (targetId) {
          const found = this.findById(this.menuList, targetId)
          if (found) {
            this.focusRow(found)
            return
          }
          this.form = {}
          this.snapshot = {}
        }
      }).catch(() => {
        this.loading = false
        this.$message.error(this.$t('system.menu.poolLoadFail'))
      })
    },
    /** 租户视角：拉平台菜单池 + 该组织已启用的菜单 */
    loadPool(keepId, opts) {
      const opt = opts || {}
      const deptNo = this.tenantDeptNo
      if (!deptNo) {
        this.menuList = []
        this.draftOwned = []
        this.ownedSnapshot = []
        // 缺组织编号时给一句明确提示，别让页面只剩一张空树
        this.$message.warning(this.$t('system.menu.missingOrg'))
        return
      }
      this.loading = true
      menuPoolOverview(deptNo).then(res => {
        const data = res.data || {}
        // 左卡就是主系统配置好的「租户默认菜单」原始数据，名称/图标/状态都不做组织侧覆盖；
        // 组织改过的名字只体现在右卡和修改弹窗（tenantMeta）
        // 右卡名称统一取"自定义快照"，而不是组织当前生效值：
        // 系统默认模式下组织库已经被刷成平台值，只有快照还留着租户改过的名字
        const custom = data.custom || {}
        this.customIds = custom.ids || []
        this.customMeta = custom.items || {}
        this.tenantMeta = Object.keys(this.customMeta).length ? { ...this.customMeta } : (data.customized || {})
        this.menuList = this.handleTree(data.pool || [], 'menuId')
        const serverOwned = (data.owned || []).slice()
        // 模式以库里存的为准：登录时后端已按保存的模式把组织库套回来，这里不再猜
        const mode = data.mode === 'custom' ? 'custom' : 'default'
        if (opt.preserveDraft && mode === 'custom') {
          // 弹窗里的改动已经直接落库，但页面上其它还没保存的草稿（勾选/排序/删除标记）不能被这次刷新抹掉
          const drop = new Set(this.ownDeletes)
          const merged = new Set(this.draftOwned.filter(id => !drop.has(id)))
          serverOwned.forEach(id => {
            if (!drop.has(id)) merged.add(id)
          })
          this.draftOwned = Array.from(merged)
        } else if (opt.preserveDraft && mode === 'default' && this.customIds.length) {
          // 默认模式下右卡是"自定义方案"而不是组织库：弹窗保存已经落到快照，按快照重置，
          // 别把组织库那套并进来，否则方案会突然膨胀成"默认全量"
          this.draftOwned = this.customIds.slice()
        } else {
          this.draftOwned = serverOwned.slice()
        }
        this.ensureRequiredOwned()
        this.ownedSnapshot = serverOwned.slice()
        this.loading = false
        this.menuMode = mode
        // 系统默认模式下，右卡仍展示"你保存过的自定义方案"（集合 + 名称），不跟着平台全量走
        if (!opt.preserveDraft && mode === 'default' && this.customIds.length) {
          this.draftOwned = this.customIds.slice()
          this.ensureRequiredOwned()
        }
        this.savedMode = mode
        // 已经标记删除但还没保存的自建菜单，重新拉数据后也不要再出现
        if (this.ownDeletes.length) {
          const drop = new Set(this.ownDeletes)
          this.draftOwned = this.draftOwned.filter(id => !drop.has(id))
        }
        const targetId = opt.keepSelection === false ? null : (keepId || this.form.menuId)
        if (targetId) {
          const found = this.findById(this.menuList, targetId)
          if (found) {
            this.selectMenu(found)
            return
          }
          this.form = {}
          this.snapshot = {}
        }
      }).catch(() => {
        this.loading = false
        this.$message.error(this.$t('system.menu.poolLoadFail'))
      })
    },
    isOwned(menuId) {
      return this.draftOwned.indexOf(menuId) >= 0
    },
    /** 两张卡片二选一：系统默认（平台全量）或自定义（自己挑） */
    selectMode(mode) {
      if (!this.modeSwitchable || this.menuMode === mode) return
      // 默认模式下改过右卡方案但还没保存：切到自定义时保留这份草稿，
      // 否则会被 loadPool 时的旧快照 customIds 盖回去，看起来就是"又还原了"
      const keepEditedPlan = this.menuMode === 'default' && this.selectionDirty
      this.menuMode = mode
      if (mode === 'default') {
        // 系统默认只改变"生效来源"：右卡仍是你保存过的自定义方案，名称/集合都不动，
        // 保存时后端按平台默认菜单全量覆盖，快照原样留着，切回自定义就能还原
        this.draftOwned = (this.customIds.length ? this.customIds : this.allPoolIds).slice()
        this.tenantMeta = { ...this.customMeta }
        this.ensureRequiredOwned()
      } else if (!keepEditedPlan && this.customIds.length) {
        // 自定义 = 上次保存的那一套（集合 + 改过的名称），不是当前默认数据
        this.draftOwned = this.customIds.slice()
        this.tenantMeta = { ...this.customMeta }
        this.ensureRequiredOwned()
      } else {
        this.ensureRequiredOwned()
      }
    },
    /** 必选菜单（菜单管理）及其父级：永远在草稿里、不能移除、名称标红 */
    isRequired(menuId) {
      return this.requiredLockIds.indexOf(Number(menuId)) >= 0
    },
    /** 只有必选菜单本身挂「必选」标签，父级只染色 */
    isRequiredMark(menuId) {
      return this.requiredIds.indexOf(Number(menuId)) >= 0
    },
    ensureRequiredOwned() {
      this.requiredLockIds.forEach(id => {
        if (this.allPoolIds.indexOf(id) >= 0 && this.draftOwned.indexOf(id) < 0) {
          this.draftOwned.push(id)
        }
      })
    },
    /** 自己 + 所有子孙的 id：勾选父级要带上子级，取消父级也要一起取消 */
    collectSubtree(node) {
      const ids = [node.menuId]
      const walk = list => {
        (list || []).forEach(child => {
          ids.push(child.menuId)
          walk(child.children)
        })
      }
      walk(node.children)
      return ids
    },
    /** 从根到该节点的所有祖先 id：勾选子级必须自动带上父级 */
    collectAncestors(menuId) {
      const path = []
      const walk = nodes => {
        for (const node of nodes) {
          if (String(node.menuId) === String(menuId)) return true
          path.push(node.menuId)
          if (walk(node.children || [])) return true
          path.pop()
        }
        return false
      }
      walk(this.menuList)
      return path
    },
    toggleCustomExpand(row) {
      const at = this.customCollapsed.indexOf(row.menuId)
      if (at >= 0) {
        this.customCollapsed.splice(at, 1)
      } else {
        this.customCollapsed.push(row.menuId)
      }
    },
    selectAllOwned() {
      const all = this.allPoolIds.slice()
      this.ownMenuIds.forEach(id => {
        if (all.indexOf(id) < 0) all.push(id)
      })
      this.draftOwned = all
      this.pendingIds = []
    },
    clearOwned() {
      // 自建菜单不能被"清空"掉：它只能在自己的行上「删除」
      // 必选菜单（菜单管理 + 它所在的目录）也不能清：清掉之后这个页面就再也进不来了
      // 必选菜单的按钮权限（查询/新增/修改/删除）同样要留着，否则连保存的权限都没了
      const keep = new Set(this.ownMenuIds.concat(this.requiredLockIds))
      this.requiredIds.forEach(id => {
        const node = this.findById(this.menuList, id)
        if (!node) return
        this.collectSubtree(node).forEach(childId => keep.add(childId))
      })
      const next = this.draftOwned.filter(id => keep.has(id))
      if (next.length === this.draftOwned.length) return
      this.$confirm(this.$t('system.menu.clearConfirmTip'), this.$t('system.menu.clearConfirmTitle'), {
        type: 'warning',
        confirmButtonText: this.$t('common.action.ok'),
        cancelButtonText: this.$t('common.action.cancel')
      }).then(() => {
        this.draftOwned = next
        this.ensureRequiredOwned()
        this.pendingIds = []
        this.form = {}
        this.snapshot = {}
      }).catch(() => {})
    },
    /** 复选框：已在自定义菜单里的勾上并禁用；其余的是「待批量引用」的临时选中 */
    isRowChecked(row) {
      return this.isOwned(row.menuId) || this.pendingIds.indexOf(row.menuId) >= 0
    },
    /** 勾选父级＝整棵子树一起勾上 / 一起取消 */
    togglePending(row) {
      const ids = this.collectSubtree(row)
      if (this.isRowChecked(row)) {
        ids.forEach(id => {
          const at = this.pendingIds.indexOf(id)
          if (at >= 0) {
            this.pendingIds.splice(at, 1)
          }
        })
      } else {
        ids.forEach(id => {
          if (!this.isOwned(id) && this.pendingIds.indexOf(id) < 0) {
            this.pendingIds.push(id)
          }
        })
      }
    },
    /** 把一句菜单（含子孙、补父级）并入草稿 */
    addToDraft(node) {
      const next = new Set(this.draftOwned)
      this.collectSubtree(node).concat(this.collectAncestors(node.menuId)).forEach(id => next.add(Number(id)))
      this.draftOwned = Array.from(next)
    },
    /** 行尾箭头：单独把这条菜单移到自定义菜单；已在自定义菜单里的不响应 */
    moveRowIn(row) {
      if (this.isOwned(row.menuId)) return
      const node = this.findById(this.menuList, row.menuId) || row
      this.addToDraft(node)
      const at = this.pendingIds.indexOf(node.menuId)
      if (at >= 0) this.pendingIds.splice(at, 1)
    },
    /** 批量引用：把左侧勾着的菜单一次性移到自定义菜单 */
    importPending() {
      if (!this.pendingIds.length) return
      const ids = this.pendingIds.slice()
      ids.forEach(id => {
        const node = this.findById(this.menuList, id)
        if (node) this.addToDraft(node)
      })
      this.pendingIds = []
    },
    /** 勾选 / 取消勾选一个菜单（不改库，等保存时一起提交） */
    toggleOwned(row) {
      const node = this.findById(this.menuList, row.menuId) || row
      if (this.isOwned(node.menuId)) {
        const ids = this.collectSubtree(node)
        this.draftOwned = this.draftOwned.filter(id => ids.indexOf(id) < 0)
        if (this.form.menuId && ids.indexOf(this.form.menuId) >= 0) {
          this.form = {}
          this.snapshot = {}
        }
      } else {
        const next = new Set(this.draftOwned)
        this.collectSubtree(node).concat(this.collectAncestors(node.menuId)).forEach(id => next.add(id))
        this.draftOwned = Array.from(next)
      }
    },
    /** 保存：主系统走菜单编辑，租户视角走菜单池同步 */
    handleSave() {
      return this.canEditAll ? this.submitSave() : this.submitTenantSave()
    },
    handleReset() {
      if (this.canEditAll) {
        this.resetForm()
        return
      }
      // 顺序改过 / 标记了删除：没有单独的"旧状态"可还原，直接按库里重拉一次
      if (Object.keys(this.orderDraft).length || this.ownDeletes.length) {
        this.orderDraft = {}
        this.ownDeletes = []
        this.loadPool(this.form.menuId)
        return
      }
      this.draftOwned = (this.savedMode === 'default' ? this.customIds : this.ownedSnapshot).slice()
      this.pendingIds = []
      this.tenantMeta = { ...this.customMeta }
      this.menuMode = this.savedMode
      const found = this.form.menuId ? this.findById(this.menuList, this.form.menuId) : null
      if (found) {
        if (this.canEditAll) {
          this.selectMenu(found)
        } else {
          this.focusRow(found)
        }
      } else {
        this.form = {}
        this.snapshot = {}
      }
    },
    submitTenantSave() {
      const tasks = []
      // 切到「系统默认菜单」只补集合（缺的补回、多的删掉），不会改写组织自己改过的
      // 名称/英文名/图标/启用状态——那些属于自定义数据，切模式不该把它们初始化掉
      const needSync = this.selectionDirty || this.modeDirty
      if (needSync) {
        // 系统默认：后端按主系统配置的租户默认菜单全量覆盖并刷回平台名称；
        // 自定义：按当前草稿集合增删，名称以自定义快照为准
        // 三种落库方式：
        // custom = 自定义菜单生效，按集合增删组织库
        // default = 刚切回系统默认，按平台默认集合全量覆盖
        // plan    = 默认菜单正在生效，右卡改动只是"自定义方案"，只存快照、不动组织库
        const poolSyncMode = this.menuMode === 'custom' ? 'custom' : (this.modeDirty ? 'default' : 'plan')
        tasks.push(this.configTenant
          ? tenantDefaultSync(this.draftOwned)
          : menuPoolSync(this.tenantDeptNo, this.draftOwned, poolSyncMode))
      }
      if (this.canEditAll && this.dirty) {
        tasks.push(updateMenu(this.form))
      }
      if (this.modeDirty) {
        tasks.push(menuPoolMode(this.tenantDeptNo, this.menuMode))
      }
      // 调过顺序的每一层各提交一次，按新顺序重写 order_num：
      // 配置租户菜单页写平台菜单顺序，组织页写组织库顺序
      const orderGroups = Object.keys(this.orderDraft).map(key => this.orderDraft[key])
      orderGroups.forEach(ids => tasks.push(this.configTenant
        ? reorderTenantDefaultMenus(ids)
        : reorderMenus(this.tenantDeptNo, ids)))
      // 标记删除的自建菜单，点保存时才真的删（一次一条，后端会连子级一起删）
      const ownDeletes = this.ownDeletes.slice()
      ownDeletes.forEach(id => tasks.push(removeOwnMenu(id, this.tenantDeptNo)))
      if (!tasks.length) return
      const setChanged = this.selectionDirty
      const modeChanged = this.modeDirty
      const orderChanged = orderGroups.length > 0
      const ownDeleteChanged = ownDeletes.length > 0
      this.saving = true
      Promise.all(tasks).then(() => {
        this.saving = false
        this.orderDraft = {}
        this.ownDeletes = []
        if (this.configTenant) {
          this.$modal.msgSuccess(this.$t('common.prop.success'))
        } else if (ownDeleteChanged) {
          this.$modal.msgSuccess(this.$t('system.menu.ownDeleted'))
        } else if (setChanged && !modeChanged && this.menuMode === 'default') {
          // 只更新了自定义方案，系统默认菜单仍在使用中
          this.$modal.msgSuccess(this.$t('system.menu.planSaved'))
        } else if (setChanged) {
          this.$modal.msgSuccess(this.$t('system.menu.syncSaved'))
        } else if (orderChanged) {
          this.$modal.msgSuccess(this.$t('system.menu.ownOrderSaved'))
        } else {
          this.$modal.msgSuccess(this.$t('common.prop.success'))
        }
        this.getList(this.form.menuId)
        // 只有组织库真的变了才重建侧栏；默认菜单生效时保存的只是"方案"，侧栏不该动
        const liveChanged = modeChanged || ownDeleteChanged
          || ((setChanged || orderChanged) && this.menuMode === 'custom')
        if (!this.configTenant && liveChanged) {
          this.refreshSidebar()
        }
      }).catch(() => {
        this.saving = false
      })
    },
    /** 关键词过滤：命中自己或命中子节点都保留 */
    collectMatchIds(nodes, kw) {
      const ids = new Set()
      const walk = list => {
        let matched = false
        list.forEach(node => {
          const self = String(node.menuName || '').toLowerCase().includes(kw) ||
            String(node.menuNameEn || '').toLowerCase().includes(kw) ||
            String(node.path || '').toLowerCase().includes(kw)
          const childMatched = walk(node.children || [])
          if (self || childMatched) {
            ids.add(node.menuId)
            matched = true
          }
        })
        return matched
      }
      walk(nodes)
      return ids
    },
    /** 选中一个菜单：租户点未勾选的行等于把它加进自定义菜单；已勾选的行只做高亮 */
    selectMenu(row) {
      if (!this.canEditAll) {
        this.focusRow(row)
        if (!this.isOwned(row.menuId)) {
          this.toggleOwned(row)
        }
        return
      }
      const source = this.findById(this.menuList, row.menuId) || row
      const copy = { ...source }
      delete copy.children
      // 后端用 '#' 表示"没选图标"，转成空值，输入框才不会显示一个 #
      if (copy.icon === '#') copy.icon = ''
      this.form = copy
      this.snapshot = { ...copy }
      this.getTreeselect()
    },
    /** 左树点整行：主系统选中编辑父级时同时展开/收起子菜单；租户视角勾选只认复选框 */
    handleTreeRowClick(row) {
      if (!this.isTenantView) {
        this.selectMenu(row)
        if (row.hasChildren) this.toggleExpand(row)
        return
      }
      this.focusRow(row)
      if (row.hasChildren) this.toggleExpand(row)
    },
    /** 右清单点整行：父级同样整行即可展开/收起 */
    /** 自定义清单里的「添加菜单」 */
    openOwnAdd() {
      this.ownDialog = { visible: true, row: null }
    },
    /** 编辑自建菜单 */
    openOwnEdit(row) {
      this.ownDialog = { visible: true, row }
    },
    /** 侧栏/路由按新库重建，但不整页刷新：菜单即时变、页面和滚动位置不动 */
    refreshSidebar() {
      const store = this.$store
      if (!store || !store._actions || !store._actions.GenerateRoutes) return Promise.resolve()
      const router = this.$router
      return store.dispatch('GenerateRoutes').then(routes => {
        if (!routes || !routes.length || !router || !router.addRoutes) return
        // 只补还没注册过的 path：保存本来就有的菜单不必重复往 router 里塞
        if (!this.registeredPaths) this.registeredPaths = []
        const fresh = routes.filter(route => {
          const path = route.path
          if (!path || path === '*') return false
          if (this.registeredPaths.indexOf(path) >= 0) return false
          this.registeredPaths.push(path)
          return true
        })
        if (fresh.length) {
          try {
            router.addRoutes(fresh)
          } catch (e) {
            // 路由已存在时 addRoutes 会报重复，忽略即可
          }
        }
      }).catch(() => {})
    },
    /** 自建菜单保存成功：重新拉一次菜单池，侧栏和清单同时刷新 */
    handleOwnSuccess(data) {
      if (data && data.modeChanged) {
        this.$message.info(this.$t('system.menu.ownModeSwitched'))
      }
      // 自建菜单是即时落库的，这里只刷新展示，页面上其它未保存草稿原样保留
      this.loadPool(null, { preserveDraft: true, keepSelection: false })
      this.refreshSidebar()
    },
    /** 调整自定义菜单顺序：和同层相邻的一条互换（只改草稿，点保存才落库） */
    moveCustomRow(row, step) {
      const ids = row.siblingIds || []
      const from = ids.indexOf(row.menuId)
      const to = from + step
      if (from < 0 || to < 0 || to >= ids.length) return
      const next = ids.slice()
      next[from] = ids[to]
      next[to] = ids[from]
      // 本地先按新顺序改 orderNum，清单立刻重排
      const order = new Map(next.map((id, index) => [id, (index + 1) * 10]))
      if (this.configTenant) {
        // 默认菜单只勾选了同层的一部分，这里按整层（含未勾选）重新给号，
        // 免得没勾选的兄弟还占着 10/20/30，撞号后排出来的位置看起来没变
        const parent = row.parentId ? this.findById(this.menuList, row.parentId) : null
        const all = ((parent && parent.children) || this.menuList).slice()
          .sort((a, b) => (Number(a.orderNum) || 0) - (Number(b.orderNum) || 0))
        const full = all.map(item => item.menuId)
        const slots = all.filter(item => ids.indexOf(item.menuId) >= 0).map(item => item.menuId)
        slots.forEach((slotId, index) => {
          full[full.indexOf(slotId)] = next[index]
        })
        full.forEach((id, index) => {
          const node = this.findById(this.menuList, id)
          if (node) node.orderNum = (index + 1) * 10
        })
      } else {
        next.forEach(id => {
          const node = this.findById(this.menuList, id)
          if (node) node.orderNum = order.get(id)
        })
      }
      // 同一层重复调整只保留最后结果（key 用这一层的 id 集合，交换不改变集合）
      const key = ids.slice().sort((a, b) => a - b).join('-')
      this.orderDraft = { ...this.orderDraft, [key]: next }
    },
    /** 删除自建菜单：先记草稿，点「保存」才真的删（刷新页面可还原） */
    removeOwnRow(row) {
      this.$confirm(this.$t('system.menu.ownDeleteConfirm', { name: row.menuName }), this.$t('system.menu.ownDeleteTitle'), {
        type: 'warning',
        confirmButtonText: this.$t('common.action.ok'),
        cancelButtonText: this.$t('common.action.cancel')
      }).then(() => {
        // 连同它下面的自建子级一起挂上删除标记（后端删除时也会递归，这里只为让清单立刻消失）
        const node = this.findById(this.menuList, row.menuId)
        const ids = (node ? this.collectSubtree(node) : [row.menuId])
          .filter(id => this.ownMenuIds.indexOf(id) >= 0)
        const drop = new Set(ids.length ? ids : [row.menuId])
        this.ownDeletes = Array.from(new Set(this.ownDeletes.concat(Array.from(drop))))
        this.draftOwned = this.draftOwned.filter(id => !drop.has(id))
        this.pendingIds = this.pendingIds.filter(id => !drop.has(id))
        if (this.form.menuId && drop.has(this.form.menuId)) {
          this.form = {}
          this.snapshot = {}
        }
        this.$message.success(this.$t('system.menu.ownDeletePending'))
      }).catch(() => {})
    },
    handleCustomRowClick(row) {
      // 自建菜单点行直接打开编辑弹窗，名称/状态不走"只改三项"的那套
      if (row.custom) {
        this.openOwnEdit(row)
        return
      }
      this.focusRow(row)
      if (row.hasChildren) this.toggleCustomExpand(row)
    },
    toggleExpand(row) {
      if (!row.hasChildren) return
      const index = this.collapsed.indexOf(row.menuId)
      if (index >= 0) {
        this.collapsed.splice(index, 1)
      } else {
        this.collapsed.push(row.menuId)
      }
    },
    /** 上级菜单下拉树 */
    getTreeselect() {
      listMenu().then(response => {
        const menu = { menuId: 0, menuName: this.$t('system.menu.mainMenu'), children: this.handleTree(response.data, 'menuId') }
        this.menuOptions = [menu]
      })
    },
    /** 把菜单树裁剪成父级选项：只保留 id/名称/子级，空 children 直接丢掉，按钮不能当父级 */
    buildParentOptions(blocked) {
      const clone = nodes => (nodes || []).filter(node => node.menuType !== 'F').map(node => {
        const item = { menuId: node.menuId, menuName: node.menuName }
        if (blocked && blocked.has(Number(node.menuId))) {
          item.disabled = true
        }
        if (node.children && node.children.length) {
          item.children = clone(node.children)
        }
        return item
      })
      return clone(this.menuOptions)
    },
    menuTypeLabel(type) {
      const map = { M: 'dir', C: 'menu', F: 'button' }
      return map[type] ? this.$t('system.menu.' + map[type]) : type
    },
    dictLabel(dictType, value) {
      const list = this.dict.type[dictType] || []
      const found = list.find(item => String(item.value) === String(value))
      return found ? found.label : value
    },
    selected(name) {
      this.form.icon = name
    },
    selectedEdit(name) {
      this.editForm.icon = name
      this.$nextTick(() => {
        if (this.$refs.editForm) this.$refs.editForm.validateField('icon')
      })
    },
    /** 选中页面时把它下面的按钮一并带上，避免租户丢按钮权限 */
    expandButtonsWithChildren(ids) {
      const set = new Set(ids.map(id => Number(id)))
      const walk = nodes => nodes.forEach(node => {
        if (set.has(Number(node.menuId))) {
          (node.children || []).forEach(child => {
            if (child.menuType === 'F') set.add(Number(child.menuId))
          })
        }
        walk(node.children || [])
      })
      walk(this.menuList)
      return Array.from(set)
    },
    /** 点行只做高亮，真正改信息仍要点行尾的「修改」 */
    focusRow(row) {
      const node = this.customView(this.findById(this.menuList, row.menuId) || row)
      if (this.editForm.menuId === node.menuId) return
      this.editForm = {
        menuId: node.menuId,
        parentId: node.parentId,
        menuName: node.menuName,
        menuNameEn: node.menuNameEn,
        icon: node.icon,
        menuType: node.menuType,
        isFrame: node.isFrame,
        path: node.path
      }
    },
    /** 展示值：右卡永远叠自定义快照（名称/图标/状态），切模式不会把名字变回平台值 */
    customView(node) {
      if (!node) return node
      return { ...node, ...(this.tenantMeta[node.menuId] || {}) }
    },
    /** 打开编辑弹窗：带出这条菜单的当前值 */
    openEdit(row) {
      const node = this.customView(this.findById(this.menuList, row.menuId) || row)
      this.editForm = {
        menuId: node.menuId,
        parentId: Number(node.parentId) || 0,
        menuName: node.menuName,
        menuNameEn: node.menuNameEn,
        icon: node.icon,
        menuType: node.menuType,
        isFrame: node.isFrame,
        path: node.path
      }
      this.editOpen = true
      this.$nextTick(() => {
        if (this.$refs.editForm) this.$refs.editForm.clearValidate()
      })
    },
    /** 从右侧清单移除：整棵子树一起移出，父级仍在就保留 */
    removeRow(row) {
      if (this.isRequired(row.menuId)) {
        this.$message.warning(this.$t('system.menu.requiredTip'))
        return
      }
      this.toggleOwned(row)
    },
    /** 保存弹窗里的改动：只提交这三项，其余字段沿用原菜单 */
    submitEdit() {
      const formRef = this.$refs.editForm
      if (!formRef) return
      formRef.validate(valid => {
        if (!valid) return
        const node = this.findById(this.menuList, this.editForm.menuId)
        if (!node) return
        // 平台菜单（主系统菜单管理 / 配置租户菜单）直接改平台 sys_menu：
        // 「配置租户菜单」页里没有组织编号，不能走租户快照接口，否则必报「缺少组织编号或菜单ID」。
        // 没有组织编号时一律按平台菜单处理，避免路由 meta 丢了又走错接口
        if (!this.canEditAll && !this.configTenant && this.tenantDeptNo) {
          // 租户改名只写「自定义快照」，点保存时才统一落组织库
          const icon = this.editIconVisible ? this.editForm.icon : this.customView(node).icon
          const params = {
            menuId: node.menuId,
            menuName: this.editForm.menuName,
            menuNameEn: this.editForm.menuNameEn,
            icon: icon,
            parentId: Number(this.editForm.parentId) || 0
          }
          // 外链菜单（目录/菜单且 isFrame=0）才提交地址，普通菜单不碰 path
          if (this.editShowPath) {
            params.path = String(this.editForm.path || '').trim()
          }
          this.editSaving = true
          // 系统默认菜单正在生效时，改名只是改"自定义方案"：先把方案按当前草稿整份存下
          // （否则快照里只会有这一条，之后切到自定义菜单其它菜单就全丢了），再写这条的名称
          const seedPlan = this.menuMode === 'default'
            ? menuPoolSync(this.tenantDeptNo, this.draftOwned, 'plan')
            : Promise.resolve()
          seedPlan.then(() => menuPoolCustom(this.tenantDeptNo, params)).then(res => {
            const value = res.data || {}
            const patch = {
              menuName: value.menuName,
              menuNameEn: value.menuNameEn,
              icon: value.icon,
              status: value.status,
              visible: value.visible
            }
            if (this.editShowPath) patch.path = value.path
            this.$set(this.customMeta, node.menuId, { ...(this.customMeta[node.menuId] || {}), ...patch })
            this.$set(this.tenantMeta, node.menuId, { ...(this.tenantMeta[node.menuId] || {}), ...patch })
            this.editSaving = false
            this.editOpen = false
            this.$modal.msgSuccess(this.$t('common.prop.success'))
            // 层级可能变了：重拉清单（保留其它草稿），位置当场跟着动
            this.loadPool(null, { preserveDraft: true, keepSelection: false })
            // 只有自定义菜单正在生效时侧栏才需要跟着改；默认模式下这只是一份方案
            if (this.menuMode === 'custom') this.refreshSidebar()
          }).catch(() => {
            this.editSaving = false
          })
          return
        }
        // 以组织库的当前值打底（状态/可见性/图标），只把这次改的名称覆盖上去，
        // 否则会把平台默认状态写回租户库，导致已停用的菜单被悄悄启用
        const current = this.customView(node)
        const payload = {
          ...current,
          menuName: this.editForm.menuName,
          menuNameEn: this.editForm.menuNameEn,
          icon: this.editIconVisible ? this.editForm.icon : current.icon
        }
        if (this.editShowPath) {
          payload.path = String(this.editForm.path || '').trim()
        }
        delete payload.children
        delete payload.parentName
        this.editSaving = true
        updateMenu(payload).then(() => {
          // 左卡「系统默认菜单」保持平台原始名称，组织改后的名称只回写到清单展示值
          this.$set(this.tenantMeta, node.menuId, {
            ...(this.tenantMeta[node.menuId] || {}),
            menuName: payload.menuName,
            menuNameEn: payload.menuNameEn,
            icon: payload.icon,
            ...(this.editShowPath ? { path: payload.path } : {})
          })
          this.editSaving = false
          this.editOpen = false
          this.$modal.msgSuccess(this.$t('common.prop.success'))
          // 配置租户菜单页改的是平台菜单本身：重拉清单，左卡/右卡/侧栏名称一起更新
          if (this.configTenant) {
            this.getList(node.menuId)
          }
        }).catch(() => {
          this.editSaving = false
        })
      })
    },
    /** 保存当前菜单：三个分区是三份 el-form，必须逐个校验，否则路由地址/排序这类字段会被绕过 */
    submitSave() {
      const refs = ['form', 'formRoute', 'formState'].map(key => this.$refs[key]).filter(Boolean)
      const submit = () => {
        this.saving = true
        updateMenu(this.form).then(() => {
          this.saving = false
          this.$modal.msgSuccess(this.$t('common.prop.success'))
          this.getList(this.form.menuId)
        }).catch(() => {
          this.saving = false
        })
      }
      if (!refs.length) {
        submit()
        return
      }
      Promise.all(refs.map(ref => new Promise(resolve => ref.validate(valid => resolve(!!valid))))).then(results => {
        if (results.every(Boolean)) {
          submit()
          return
        }
        // 报错字段可能在滚动区外，手动把第一个出错的项滚进视野
        this.$nextTick(() => {
          const el = document.querySelector('.menu-card--editor .el-form-item.is-error')
          if (el && el.scrollIntoView) el.scrollIntoView({ block: 'center', behavior: 'smooth' })
        })
      })
    },
    /** 还原成选中时的值 */
    resetForm() {
      this.form = { ...this.snapshot }
    },
    /** 新增子菜单 */
    selectedAdd(name) {
      this.addForm.icon = name
      this.$nextTick(() => {
        if (this.$refs.addForm) this.$refs.addForm.validateField('icon')
      })
    },
    handleAdd(parentId) {
      this.getTreeselect()
      this.addForm = {
        menuId: undefined,
        parentId: parentId || 0,
        menuName: '',
        menuNameEn: '',
        icon: '',
        menuType: 'C',
        orderNum: 1,
        path: '',
        component: '',
        perms: '',
        routeName: '',
        isFrame: '1',
        isCache: '0',
        visible: '0',
        status: '0'
      }
      this.addOpen = true
      this.$nextTick(() => {
        this.$refs.addForm && this.$refs.addForm.clearValidate()
      })
    },
    submitAdd() {
      this.$refs.addForm.validate(valid => {
        if (!valid) return
        this.addSaving = true
        addMenu(this.addForm).then(() => {
          this.addSaving = false
          this.addOpen = false
          this.$modal.msgSuccess(this.$t('common.prop.success'))
          this.getList()
        }).catch(() => {
          this.addSaving = false
        })
      })
    },
    /** 收集某个菜单的全部下级（含按钮），自底向上，最后是它自己 */
    collectDeleteIds(menuId) {
      const id = Number(menuId)
      const ids = []
      const walk = nodes => nodes.some(node => {
        if (Number(node.menuId) === id) {
          const collect = list => (list || []).forEach(child => {
            collect(child.children)
            ids.push(child.menuId)
          })
          collect(node.children)
          return true
        }
        return walk(node.children || [])
      })
      walk(this.menuList)
      ids.push(id)
      return ids
    },
    /** 删除菜单（平台侧）：带子菜单时一并删除下级，自底向上逐个调用，避免后端“存在子菜单”拦截 */
    handleDelete() {
      const id = this.form.menuId
      const ids = this.collectDeleteIds(id)
      const childCount = ids.length - 1
      const message = childCount
        ? this.$t('system.menu.deleteWithChildren', { n: childCount })
        : this.$t('common.message.confirmExecute')
      this.$modal.confirm(message).then(() => {
        return ids.reduce((p, menuId) => p.then(() => delMenu(menuId)), Promise.resolve())
      }).then(() => {
        this.form = {}
        this.snapshot = {}
        this.getList()
        this.$modal.msgSuccess(this.$t('common.prop.success'))
      }).catch(() => {})
    }
  }
}
</script>

<style scoped lang="scss">
.menu-page {
  display: flex;
  flex-direction: column;
  /* 两栏卡片铺满可视区，内部各自滚动，页面本身不滚 */
  height: calc(100vh - 140px);
  min-height: 520px;
}

/* 页头：一行说清当前是哪种视角，右侧放预览开关 */
.menu-head {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;

  &__left {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  &__title {
    font-size: 16px;
    font-weight: 600;
    color: #303133;
  }

  &__scope {
    flex: 0 0 auto;
    padding: 1px 8px;
    border-radius: 10px;
    font-size: 12px;
    line-height: 18px;

    &.is-platform {
      color: var(--color-primary, #0267d4);
      background: var(--color-primary-light-9, #ecf5ff);
    }

    &.is-tenant {
      color: #b88230;
      background: #fdf6ec;
    }
  }

  &__desc {
    font-size: 12px;
    color: #909399;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__right {
    flex: 0 0 auto;
  }
}

.menu-body {
  display: flex;
  flex: 1 1 auto;
  gap: 16px;
  min-height: 0;
}

.menu-card {
  // 与「主题设置」里的主题卡片同一套描边：2px + 8px 圆角；未选中的走中性灰，选中的走主题主色
  border: 2px solid #dcdfe6;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: border-color 0.3s ease;

  ::v-deep .el-card__header {
    display: flex;
    align-items: center;
    padding: 0;
    border-bottom: 1px solid #f0f2f5;
  }

  ::v-deep .el-card__body {
    flex: 1 1 auto;
    min-height: 0;
    display: flex;
    flex-direction: column;
  }

  &--tree {
    flex: 0 0 320px;
    width: 320px;
  }

  // 编辑卡不可见时（平台视角未选菜单），左树独占整行
  .menu-body.is-editor-hidden &--tree {
    flex: 1 1 auto;
    width: auto;
  }

  &--editor {
    flex: 1 1 auto;
    min-width: 0;
  }
}

.card-head {
  flex: 1 1 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  min-height: 48px;
  padding: 12px 20px;
  box-sizing: border-box;

  &.is-clickable {
    cursor: pointer;
  }

  &__title {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
    font-size: 14px;
    font-weight: 600;
    color: #303133;
  }

  &__count {
    font-size: 12px;
    font-weight: 400;
    color: #909399;
  }

  &__current {
    max-width: 200px;
    padding: 0 6px;
    border-radius: 4px;
    font-size: 12px;
    font-weight: 400;
    color: #606266;
    background: #f5f7fa;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__check {
    ::v-deep .el-checkbox__label {
      font-size: 12px;
      color: #909399;
    }
  }

  // 「当前生效」小标签
  &__badge {
    flex: 0 0 auto;
    padding: 0 8px;
    border-radius: 10px;
    font-size: 12px;
    font-weight: 500;
    line-height: 20px;
    color: var(--color-primary, #0267d4);
    background: var(--color-primary-light-8, #d2e7ff);
  }

  /* 已选中但还没保存：实心主色，提示"要保存才生效" */
  &__selected {
    flex: 0 0 auto;
    padding: 0 8px;
    border-radius: 10px;
    font-size: 12px;
    font-weight: 500;
    line-height: 20px;
    color: #fff;
    background: var(--color-primary, #0267d4);
  }

  // 租户视角：勾选后批量引用到自定义菜单
  &__batch {
    flex: 0 0 auto;
    padding: 0;
    font-size: 12px;
    color: var(--color-primary, #0267d4);

    &.is-disabled {
      color: #c0c4cc;
    }
  }

  &__tools {
    display: flex;
    gap: 8px;
  }
}

/* 当前生效的那张卡：主题主色描边 + 头部浅底 + 标题主色 + 「当前生效」标签 */
.menu-card.is-mode-active {
  border-color: var(--color-primary, #0267d4);

  ::v-deep .el-card__header {
    background: var(--color-primary-light-9, #ecf5ff);
  }

  .card-head__title {
    color: var(--color-primary, #0267d4);
  }
}

/* 未生效那张卡：给一个明确的「设为生效」按钮，尺寸和徽标对齐 */
.card-head__use {
  flex: 0 0 auto;
  height: 20px;
  margin-left: 2px;
  padding: 0 8px;
  border: 1px solid var(--color-primary-light-7, #a0cfff);
  border-radius: 10px;
  font-size: 12px;
  font-weight: 500;
  line-height: 18px;
  color: var(--color-primary, #0267d4);
  background: transparent;

  &:hover,
  &:focus {
    color: #fff;
    border-color: var(--color-primary, #0267d4);
    background: var(--color-primary, #0267d4);
  }
}

/* 搜索固定在树上方，滚动时不动 */
.tree-tools {
  flex: 0 0 auto;
  padding: 8px 16px 6px;
  border-bottom: 1px solid #f5f7fa;
}

/* 左卡顶部：说明这批数据来自主系统下发的租户默认菜单 */
.tree-source {
  flex: 0 0 auto;
  margin: 0;
  padding: 10px 16px 0;
  font-size: 12px;
  line-height: 1.6;
  color: #909399;
}

/* 左卡：树形列表，行高 30，缩进表示层级 */
.tree-list {
  flex: 1 1 auto;
  min-height: 0;
  padding: 6px 0;
  overflow-y: auto;
}

.tree-row {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding-right: 10px;
  border-radius: 0;
  font-size: 13px;
  color: #606266;
  cursor: pointer;
  transition: background-color 0.15s ease;

  // 悬浮用中性浅灰，和「正在编辑」的浅蓝底区分开，避免两者同色分不清
  &:hover {
    background: #eef1f5;
  }

  &.is-active {
    color: var(--color-primary, #0267d4);
    background: var(--color-primary-light-9, #ecf5ff);

    &:hover {
      background: var(--color-primary-light-9, #ecf5ff);
    }

    .tree-row__name {
      font-weight: 500;
    }
  }

  &__check {
    flex: 0 0 auto;
    margin-right: 2px;

    ::v-deep .el-checkbox__label {
      display: none;
    }

    // 对号换成居中的对勾图形：Element 自带的旋转边框勾在小尺寸下会偏右上
    ::v-deep .el-checkbox__inner::after {
      content: '';
      left: 50%;
      top: 50%;
      width: 9px;
      height: 9px;
      border: 0;
      margin: 0;
      background-color: #fff;
      -webkit-mask: url("data:image/svg+xml;charset=utf-8,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 12 12'%3E%3Cpath d='M2.5 6L4.8 8.8L9.5 3.2' fill='none' stroke='%23000' stroke-width='1.8' stroke-linecap='round' stroke-linejoin='round'/%3E%3C/svg%3E") center / 9px 9px no-repeat;
      mask: url("data:image/svg+xml;charset=utf-8,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 12 12'%3E%3Cpath d='M2.5 6L4.8 8.8L9.5 3.2' fill='none' stroke='%23000' stroke-width='1.8' stroke-linecap='round' stroke-linejoin='round'/%3E%3C/svg%3E") center / 9px 9px no-repeat;
      transform: translate(-50%, -50%) scale(0);
      transition: transform 0.15s ease;
    }

    ::v-deep .el-checkbox__input.is-checked .el-checkbox__inner::after {
      transform: translate(-50%, -50%) scale(1);
    }

    ::v-deep .el-checkbox__input.is-disabled.is-checked .el-checkbox__inner::after {
      background-color: #c0c4cc;
    }
  }

  &__caret {
    flex: 0 0 12px;
    width: 12px;
    font-size: 12px;
    color: #c0c4cc;
    text-align: center;
  }

  &__icon {
    flex: 0 0 auto;
    font-size: 14px;
    color: #909399;
  }

  &__name {
    flex: 0 1 auto;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__en {
    flex: 0 1 auto;
    min-width: 0;
    font-size: 12px;
    color: #c0c4cc;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__tag {
    flex: 0 0 auto;
    padding: 0 4px;
    border-radius: 3px;
    font-size: 11px;
    line-height: 16px;
    color: var(--color-danger, #ff0080);
    background: #fff0f6;

    // 必选菜单标记：实心 ff0080，和「停用」的浅底粉区分开
    &--required {
      color: #fff;
      background: var(--color-danger, #ff0080);
    }
  }

  // 行尾「移到自定义菜单」箭头：所有行都常显；已在自定义菜单里的显示为禁用态
  // 行尾「移到自定义菜单」：圆形箭头图标，所有行常显；已在自定义菜单里的为灰态不可点
  &__move {
    flex: 0 0 auto;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 19px;
    height: 19px;
    margin-left: auto;
    padding-left: 12px;
    box-sizing: content-box;
    color: #c0c4cc;
    cursor: pointer;
    transition: color 0.15s ease, opacity 0.15s ease;

    svg {
      display: block;
      flex: 0 0 auto;
    }

    &:hover {
      color: var(--color-primary-dark-2, #014c9a);
    }

    &.is-disabled {
      color: #c0c4cc;
      cursor: default;

      &:hover {
        color: #c0c4cc;
      }
    }
  }

  // 悬浮该行时未加入的箭头点亮为主色，已加入的保持灰态
  &:hover &__move:not(.is-disabled) {
    color: var(--color-primary, #0267d4);
  }
}

.tree-empty {
  padding: 40px 0;
  font-size: 12px;
  color: #c0c4cc;
  text-align: center;
}

/* 右卡：分区表单 */
.editor-empty {
  flex: 1 1 auto;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: #c0c4cc;

  i {
    font-size: 28px;
  }

  p {
    margin: 0;
    font-size: 13px;
  }
}

.editor-body {
  flex: 1 1 auto;
  min-height: 0;
  padding: 4px 20px 0;
  overflow-y: auto;
}

/* 新增弹窗里的分组标题：与右侧编辑面板的分区标题同样式 */
.add-group {
  margin: 18px 0 14px;
  padding-bottom: 8px;
  font-size: 13px;
  font-weight: 500;
  color: #303133;
  border-bottom: 1px solid #f0f2f5;

  &:first-child {
    margin-top: 0;
  }
}

.section {
  padding: 14px 0;
  border-bottom: 1px solid #f0f2f5;

  &:last-child {
    border-bottom: none;
  }

  &__title {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 10px;
    font-size: 13px;
    font-weight: 500;
    color: #303133;
  }

  &__readonly {
    padding: 0 6px;
    border-radius: 3px;
    font-size: 11px;
    font-weight: 400;
    line-height: 16px;
    color: #909399;
    background: #f4f4f5;
  }

  &__hint {
    margin: 8px 0 0;
    font-size: 12px;
    line-height: 1.6;
    color: #c0c4cc;
  }

  &__form {
    ::v-deep .el-form-item {
      margin-bottom: 12px;
    }
  }
}

/* 只读字段：两列排布 */
.field-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 24px;
}

.field {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 32px;
  padding: 0 10px;
  border-radius: 4px;
  font-size: 13px;
  background: #fafafa;

  &--inline {
    margin-bottom: 12px;
  }

  &__label {
    flex: 0 0 auto;
    color: #909399;
  }

  &__value {
    flex: 1 1 auto;
    min-width: 0;
    color: #606266;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;

    &.is-empty {
      color: #c0c4cc;
    }
  }
}

.icon-preview {
  width: 18px;
  font-size: 16px;
}

/* 右卡底部：未保存提示 + 重置/保存（按钮居中，与租户页底部条一致） */
.editor-footer {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 10px 20px;
  border-top: 1px solid #f0f2f5;

  &__tip {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    color: #67c23a;

    &.is-dirty {
      color: #e6a23c;
    }
  }

  &__note {
    margin-left: 4px;
    font-size: 12px;
    font-style: normal;
    color: #909399;
  }

  &__actions {
    display: flex;
    gap: 8px;
  }
}

.custom-block__count {
  font-size: 12px;
  font-weight: 400;
  color: #909399;
}

/* 预览组织下拉 */
.menu-head__org {
  width: 180px;
  margin-right: 8px;
}

/* 租户右卡上方的已选菜单清单 */
.custom-block {
  // 租户视角下面没有编辑器了，清单直接撑满整张卡，不再留半截空白
  flex: 1 1 auto;
  min-height: 0;
  display: flex;
  flex-direction: column;

  &__head {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 20px 6px;
  }

  &__title {
    font-size: 13px;
    font-weight: 500;
    color: #303133;
  }

  &__count {
    font-size: 12px;
    color: var(--color-primary, #0267d4);
  }

  &__tip {
    flex: 0 0 auto;
    margin: 0;
    padding: 0 20px 8px;
    font-size: 12px;
    line-height: 1.6;
    color: #909399;
  }

  &__list {
    flex: 1 1 auto;
    min-height: 60px;
    padding: 6px 10px 10px;
    overflow-y: auto;
  }
}

.custom-row {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  margin-bottom: 1px;
  padding-right: 10px;
  border-radius: 0;
  font-size: 13px;
  color: #606266;
  cursor: pointer;
  transition: background 0.15s ease;

  &:hover {
    background: #eef1f5;
  }

  &.is-active {
    color: var(--color-primary, #0267d4);
    background: var(--color-primary-light-9, #ecf5ff);

    &:hover {
      background: var(--color-primary-light-9, #ecf5ff);
    }
  }

  // 平台侧已停用的菜单：整行灰掉表示禁用态，但「修改 / 移除」照常可点
  &.is-disabled {
    color: #b6babf;

    .custom-row__caret {
      color: #dcdfe6;
    }

    .custom-row__name {
      color: #b6babf;
    }

    .custom-row__en {
      color: #d4d7de;
    }

    &:hover {
      background: #fafafa;
    }

    &.is-active {
      color: #9ea2a8;
      background: #f4f4f5;

      .custom-row__name {
        color: #9ea2a8;
      }
    }
  }

  &__tag {
    flex: 0 0 auto;
    padding: 0 4px;
    border-radius: 3px;
    font-size: 11px;
    line-height: 16px;
    color: #9ea2a8;
    background: #f2f2f3;

    &--required {
      color: #fff;
      background: var(--color-danger, #ff0080);
    }
  }

  &__caret {
    flex: 0 0 12px;
    width: 12px;
    margin-right: -2px;
    font-size: 12px;
    color: #c0c4cc;
    text-align: center;
  }

  &__caret-gap {
    flex: 0 0 12px;
    width: 12px;
    margin-right: -2px;
  }

  &__name {
    flex: 0 1 auto;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__en {
    flex: 1 1 auto;
    min-width: 0;
    overflow: hidden;
    font-size: 12px;
    color: #a8abb2;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  // 行尾「修改 / 移除」：固定一列、右对齐，默认灰、hover 变主题色
  &__ops {
    flex: 0 0 auto;
    display: flex;
    align-items: center;
    justify-content: flex-end;
    min-width: 112px;
    margin-left: 8px;

    // 上移 / 下移：同层重排，到头了淡出不可点
    .custom-row__move {
      margin-right: 6px;
      padding: 0 2px;
      font-size: 12px;
      color: #b5b9c0;
      cursor: pointer;

      &:hover {
        color: var(--color-primary, #0267d4);
      }

      // 和下箭头拉开一点，别和「修改」挤在一起
      &:last-of-type {
        margin-right: 14px;
      }

      &.is-off {
        opacity: 0.28;
        cursor: default;

        &:hover {
          color: #b5b9c0;
        }
      }
    }

    .el-button--text {
      padding: 0 0 0 12px;
      font-size: 12px;
      // 「修改」直接用系统主色
      color: var(--color-primary, #0267d4);
    }

    .el-button--text:hover {
      color: var(--color-primary-dark-2, #014c9a);
    }

    // 「移除」是危险操作，固定系统红
    .el-button--text.is-danger {
      color: var(--color-danger, #ff0080);
    }

    .el-button--text.is-danger:hover {
      color: var(--color-danger, #ff0080);
      opacity: 0.75;
    }
  }
}

/* 弹窗里的租户提示 */
.edit-hint {
  margin: 0;
  font-size: 12px;
  line-height: 1.6;
  color: #909399;
}

// 租户底部保存条（form-footer 是 fixed 在窗口底部的，这里只管内容排布）
.menu-footer {
  display: flex;
  align-items: center;
  // 与其它表单页一致：底部条里的操作按钮左右居中
  justify-content: center;
  width: 100%;
  padding: 0 26px;
  box-sizing: border-box;

  &__tip {
    display: flex;
    align-items: center;
    font-size: 13px;
    color: #909399;

    i {
      margin-right: 6px;
      font-size: 15px;
    }

    &.is-dirty {
      color: #e6a23c;
    }
  }

  &__actions {
    display: flex;
    align-items: center;

    ::v-deep .el-button {
      margin: 0 0 0 12px;
      padding: 0 22px;
      height: 34px;
      line-height: 34px;
    }
  }
}

.menu-page.has-footer {
  padding-bottom: 78px;
  box-sizing: border-box;
}

/* 窄屏：两栏改为上下排，左树限高 */
@media (max-width: 1200px) {
  .menu-body {
    flex-direction: column;
  }

  .menu-card--tree {
    flex: 0 0 auto;
    width: 100%;
    max-height: 280px;
  }

  // 没有选中菜单、只剩左树时，卡片吃满可视区剩余高度（不再固定在 280px）
  .menu-body.is-editor-hidden .menu-card--tree {
    flex: 1 1 auto;
    width: 100%;
    max-height: none;
  }
}

/* 手机尺寸：页头换行，标题不竖排，说明文案让位给操作按钮 */
@media (max-width: 768px) {
  .menu-head {
    flex-wrap: wrap;
    align-items: flex-start;
  }

  .menu-head__left {
    flex-wrap: wrap;
  }

  .menu-head__title {
    flex: 0 0 auto;
    white-space: nowrap;
  }

  .menu-head__desc {
    display: none;
  }

  .menu-head__right {
    display: flex;
    flex: 0 0 auto;
    gap: 8px;
    margin-left: auto;
  }

  // 编辑表单在手机上一律单列，避免两列被压到只显示两三个字
  .editor-body ::v-deep .el-col-12 {
    flex: 0 0 100%;
    width: 100%;
    max-width: 100%;
  }
}

// 租户视角没有右侧编辑区，两栏按等宽平分
.menu-body.is-tenant {
  .menu-card--tree,
  .menu-card--editor {
    flex: 1 1 0;
    width: auto;
    min-width: 0;
  }
}

// 左树叶子节点不再占位，只保留缩进后的空隙
.tree-row__caret-gap {
  flex: 0 0 12px;
  width: 12px;
}


/* 必选菜单（菜单管理）与其父级：名称、英文名都标红 */
.tree-row .tree-row__name.is-required,
.tree-row .tree-row__en.is-required,
.custom-row .custom-row__name.is-required,
.custom-row .custom-row__en.is-required {
  color: var(--color-danger, #ff0080);
  font-weight: 600;
}

</style>
