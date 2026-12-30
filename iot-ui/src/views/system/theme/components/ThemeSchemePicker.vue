<template>
  <div class="theme-scheme-groups">
    <section
      v-for="group in groups"
      :key="group.key"
      class="theme-scheme-group"
    >
      <div class="theme-scheme-group__title">{{ $t(group.titleKey) }}</div>
      <div class="theme-scheme-wrap">
        <el-tooltip
          v-for="item in group.items"
          :key="item.value"
          :content="$t(item.labelKey)"
          placement="top"
        >
          <div
            class="theme-scheme-card"
            :class="[item.itemClass, { 'is-active': value === item.value }]"
            @click="handleSelect(item.value)"
          >
            <div class="theme-scheme-card__preview">
              <div class="theme-scheme-card__navbar" :class="item.navbarClass"></div>
              <div class="theme-scheme-card__sidebar" :class="item.sidebarClass">
                <div class="theme-scheme-card__active" :class="item.activeClass"></div>
              </div>
              <div class="theme-scheme-card__content"></div>
            </div>
            <div v-if="value === item.value" class="theme-scheme-card__check">
              <i class="el-icon-check"></i>
            </div>
          </div>
        </el-tooltip>
      </div>
    </section>
  </div>
</template>

<script>
import { THEME_SCHEMES, THEME_GROUPS } from '../utils'

export default {
  name: 'ThemeSchemePicker',
  props: {
    value: {
      type: String,
      default: 'light'
    },
    preview: {
      type: Boolean,
      default: false
    }
  },
  data() {
    return {
      schemes: THEME_SCHEMES
    }
  },
  computed: {
    // 按 浅色 → 深色 → 渐变 分组，每组一行卡片（组内顺序沿用 THEME_SCHEMES）
    groups() {
      return THEME_GROUPS.map(group => ({
        ...group,
        items: this.schemes.filter(item => item.group === group.key)
      }))
    }
  },
  methods: {
    handleSelect(value) {
      if (this.value === value) {
        return
      }
      this.$emit('input', value)
      this.$emit('change', value)
      if (this.preview) {
        document.documentElement.setAttribute('theme', value)
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.theme-scheme-group {
  & + .theme-scheme-group {
    margin-top: 22px;
  }

  &__title {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 12px;
    font-size: 13px;
    font-weight: 600;
    color: #303133;
    line-height: 18px;

    // 小竖条，和系统里其它分组标题保持同一套视觉
    &::before {
      content: '';
      width: 3px;
      height: 12px;
      border-radius: 2px;
      background: var(--color-primary, #0267d4);
    }
  }
}

.theme-scheme-wrap {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  align-items: stretch;

  ::v-deep .el-tooltip {
    display: block;
    min-width: 0;
  }
}

@media (max-width: 1200px) {
  .theme-scheme-wrap {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 992px) {
  .theme-scheme-wrap {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 576px) {
  .theme-scheme-wrap {
    grid-template-columns: 1fr;
  }
}

.theme-scheme-card {
  position: relative;
  width: 100%;
  aspect-ratio: 5 / 3;
  cursor: pointer;
  border-radius: 8px;
  overflow: hidden;
  border: 2px solid #e6e6e6;
  box-sizing: border-box;
  transition: box-shadow 0.3s, border-color 0.3s;
  background: #fff;
  isolation: isolate;

  &:hover {
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  }

  &.is-active {
    border-color: #1890ff;
  }

  &__preview {
    position: relative;
    width: 100%;
    height: 100%;
    background: #fff;
  }

  &__navbar {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 14%;
    min-height: 10px;
    z-index: 2;
    border-bottom: 1px solid #f0f0f0;

    &.light {
      background: #fff !important;
    }

    &.dark {
      background: #1d1d1d !important;
      border-bottom: none;
    }

    &.dark-purple {
      background: #12012b !important;
      border-bottom: none;
    }

    &.blue-gradient {
      background: #fff !important;
    }
  }

  &__sidebar {
    position: absolute;
    top: 0;
    left: 0;
    width: 22%;
    height: 100%;
    z-index: 1;
    padding-top: 7%;
    border-right: 1px solid #f0f0f0;

    &.light {
      background: #fff !important;
    }

    &.dark {
      background: #1d1d1d !important;
      border-right: none;
    }

    &.dark-purple {
      background: #12012b !important;
      border-right: none;
    }

    &.blue-gradient {
      background: linear-gradient(180deg, #163b91 0%, #4b86e8 100%) !important;
      border-right: none;
    }

    &.green-gradient {
      background: linear-gradient(180deg, #247907 0%, #30a209 100%) !important;
      border-right: none;
    }

    &.purple-gradient {
      background: linear-gradient(180deg, #531eb3 0%, #722ed1 100%) !important;
      border-right: none;
    }

    &.orange-gradient {
      background: linear-gradient(180deg, #e8942c 0%, #fa8c16 100%) !important;
      border-right: none;
    }
  }

  &__active {
    width: 80%;
    height: 11%;
    min-height: 6px;
    margin: 0 auto;
    transform: translateY(45%);
    border-radius: 2px;

    &.blue {
      background: #0267d4 !important;
    }

    &.green {
      background: #30a209 !important;
    }

    &.purple {
      background: #2b0274 !important;
    }

    &.orange {
      background: #fa8c16 !important;
    }
  }

  &__content {
    position: absolute;
    top: 14%;
    left: 22%;
    width: 78%;
    height: 86%;
    background: #f5f7f9 !important;
  }

  &__check {
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    color: #1890ff;
    font-size: 18px;
    font-weight: bold;
    z-index: 3;
    background: rgba(255, 255, 255, 0.92);
    border-radius: 50%;
    width: 24px;
    height: 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 2px 6px rgba(0, 0, 0, 0.15);
  }
}
</style>
