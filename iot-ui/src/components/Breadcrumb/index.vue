<template>
  <el-breadcrumb class="app-breadcrumb" separator-class="el-icon-arrow-right" v-if="filteredLevelList.length != 0">
    <transition-group name="breadcrumb">
      <el-breadcrumb-item v-for="(item,index) in filteredLevelList" :key="item.path">
        <span
          v-if="!isBreadcrumbClickable(item, index)"
          :class="isCurrentBreadcrumb(index) ? 'breadcrumb-current' : 'no-redirect'"
        >{{ generateTitle(item.meta) }}</span>
        <a v-else @click.prevent="handleLink(item)">{{ generateTitle(item.meta) }}</a>
      </el-breadcrumb-item>
    </transition-group>
  </el-breadcrumb>
  
</template>

<script>
export default {
  computed: {
    // 过滤掉首页项
    filteredLevelList() {
      return this.levelList.filter(item => item.path !== '/index' && item.name !== 'Index')
    }
  },
  data() {
    return {
      levelList: null
    }
  },
  watch: {
    $route(route) {
      // if you go to the redirect page, do not update the breadcrumbs
      if (route.path.startsWith('/redirect/')) {
        return
      }
      this.getBreadcrumb()
    }
  },
  created() {
    this.getBreadcrumb()
  },
  methods: {
    getBreadcrumb() {
      // only show routes with meta.title
      let matched = []
      const router = this.$route
      const pathNum = this.findPathNum(router.path)
      const activeMenu = router.meta && router.meta.activeMenu
      // 优先使用后端动态菜单树，不再依赖路由里写死的三级面包屑
      const routeTree = this.$store.getters.defaultRoutes || []
      const sidebarTree = this.$store.getters.sidebarRouters || []

      if (activeMenu) {
        // 隐藏详情页：按 activeMenu 在动态菜单树中回溯完整链路
        matched = this.resolveMenuChain(activeMenu, routeTree, sidebarTree)
      } else if (pathNum > 2) {
        matched = this.resolveMenuChain(router.path, routeTree, sidebarTree)
      } else {
        matched = router.matched.filter(item => item.meta && item.meta.title)
      }
      // 追加当前路由自身标题（隐藏的多级页面，如新增/修改详情页，菜单树中不含其标题）
      const current = router.matched[router.matched.length - 1]
      if (current && current.meta && current.meta.title) {
        const last = matched[matched.length - 1]
        if (!last || !last.meta || last.meta.title !== current.meta.title) {
          matched.push({ path: router.path, meta: current.meta, redirect: 'noRedirect' })
        }
      }
      // 判断是否为首页
      if (!this.isDashboard(matched[0])) {
        const isEn = this.$store.state.app.language === 'en'
        const dashboardTitle = isEn ? 'Overview' : '概览'
        matched = [{ path: "/index", name: "Index", meta: { title: dashboardTitle } }].concat(matched)
      }
      this.levelList = matched.filter(item => item.meta && item.meta.title && item.meta.breadcrumb !== false)
    },
    findPathNum(str, char = "/") {
      let index = str.indexOf(char)
      let num = 0
      while (index !== -1) {
        num++
        index = str.indexOf(char, index + 1)
      }
      return num
    },
    normalizePath(path) {
      const value = String(path || '/')
      if (value === '/') {
        return '/'
      }
      return value.replace(/\/+$/, '')
    },
    resolveRoutePath(basePath, routePath) {
      const segment = String(routePath || '')
      if (!segment) {
        return this.normalizePath(basePath) || '/'
      }
      if (segment.indexOf('/') === 0) {
        return this.normalizePath(segment)
      }
      const base = this.normalizePath(basePath)
      return this.normalizePath((base === '/' ? '' : base) + '/' + segment.replace(/^\//, ''))
    },
    /**
     * 从动态菜单树解析面包屑链路。
     * 1) 先按完整 path 精确匹配 activeMenu
     * 2) 再按最后一段 path 后缀匹配（兼容菜单挂在不同一级目录下）
     */
    resolveMenuChain(targetPath, ...trees) {
      if (!targetPath) {
        return []
      }
      for (const tree of trees) {
        const exact = this.findRouteChainByPath(targetPath, tree)
        if (exact && exact.length) {
          return exact
        }
      }
      const leaf = this.getPathLeaf(targetPath)
      if (!leaf) {
        return []
      }
      for (const tree of trees) {
        const byLeaf = this.findRouteChainByLeaf(leaf, tree)
        if (byLeaf && byLeaf.length) {
          return byLeaf
        }
      }
      return []
    },
    getPathLeaf(path) {
      const normalized = this.normalizePath(path)
      if (!normalized || normalized === '/') {
        return ''
      }
      const parts = normalized.split('/').filter(Boolean)
      return parts.length ? parts[parts.length - 1] : ''
    },
    findRouteChainByPath(targetPath, routeList, basePath = '', chain = []) {
      if (!routeList || !routeList.length) {
        return null
      }
      const normalizedTarget = this.normalizePath(targetPath)
      for (const route of routeList) {
        if (!route) {
          continue
        }
        const fullPath = this.resolveRoutePath(basePath, route.path)
        const nextChain = chain.concat([Object.assign({}, route, { path: fullPath })])
        if (fullPath === normalizedTarget) {
          return nextChain
        }
        if (route.children && route.children.length) {
          const found = this.findRouteChainByPath(normalizedTarget, route.children, fullPath, nextChain)
          if (found) {
            return found
          }
        }
      }
      return null
    },
    findRouteChainByLeaf(leaf, routeList, basePath = '', chain = []) {
      if (!routeList || !routeList.length || !leaf) {
        return null
      }
      for (const route of routeList) {
        if (!route) {
          continue
        }
        const fullPath = this.resolveRoutePath(basePath, route.path)
        const nextChain = chain.concat([Object.assign({}, route, { path: fullPath })])
        if (this.getPathLeaf(fullPath) === leaf) {
          return nextChain
        }
        if (route.children && route.children.length) {
          const found = this.findRouteChainByLeaf(leaf, route.children, fullPath, nextChain)
          if (found) {
            return found
          }
        }
      }
      return null
    },
    isDashboard(route) {
      const name = route && route.name
      if (!name) {
        return false
      }
      return name.trim() === 'Index'
    },
    generateTitle(meta) {
      const isEn = this.$store.state.app.language === 'en'
      return isEn && meta.menuNameEn ? meta.menuNameEn : meta.title
    },
    isBreadcrumbClickable(item, index) {
      if (!item) {
        return false
      }
      if (item.redirect === 'noRedirect') {
        return false
      }
      if (item.meta && item.meta.breadcrumbLink === false) {
        return false
      }
      const list = this.filteredLevelList || []
      return index < list.length - 1
    },
    isCurrentBreadcrumb(index) {
      const list = this.filteredLevelList || []
      return index === list.length - 1
    },
    handleLink(item) {
      const { redirect, path } = item
      if (redirect) {
        this.$router.push(redirect)
        return
      }
      this.$router.push(path)
    }
  }
}
</script>

<style lang="scss" scoped>
.app-breadcrumb.el-breadcrumb {
  // 置顶吸附：随 .app-main 滚动容器固定在顶部
  position: sticky;
  top: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  flex-wrap: nowrap;
  width: 100%;
  height: 50px;
  line-height: 50px;
  margin: 0;
  padding: 0 20px;
  box-sizing: border-box;
  font-size: 12px;
  background: #fff;
  box-shadow: 0 1px 3px rgba(0, 0, 0, .06);
  overflow-x: auto;
  overflow-y: hidden;
  white-space: nowrap;
  scrollbar-width: none;

  &::-webkit-scrollbar {
    display: none;
  }

  ::v-deep .el-breadcrumb__separator {
    display: none;
  }

  ::v-deep .breadcrumb {
    display: flex;
    flex: 0 0 auto;
    align-items: center;
    flex-wrap: nowrap;
    min-width: max-content;
    white-space: nowrap;
  }

  ::v-deep > span {
    display: flex;
    flex: 0 0 auto;
    align-items: center;
    flex-wrap: nowrap;
    min-width: max-content;
    white-space: nowrap;
  }

  ::v-deep .el-breadcrumb__item {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    height: 26px;
    line-height: 26px;
    margin: 0 2px;
    color: #fff;
    white-space: nowrap;
    --bc-bg: var(--color-primary);
    // 顶层加一层竖向高光-暗角渐变，给纯色增加立体感；底层用主题色
    background:
      linear-gradient(180deg, rgba(255, 255, 255, .16) 0%, rgba(255, 255, 255, .04) 42%, rgba(0, 0, 0, .06) 100%),
      var(--bc-bg);
    transition: background .25s ease, filter .25s ease, transform .18s ease;

    &:first-child {
      padding: 0 18px 0 12px;
      clip-path: polygon(0 0, 0 100%, calc(100% - 9px) 100%, 100% 50%, calc(100% - 9px) 0);
    }
    &:not(:first-child) {
      padding: 0 18px 0 20px;
      clip-path: polygon(0 0, 9px 50%, 0 100%, calc(100% - 9px) 100%, 100% 50%, calc(100% - 9px) 0);
    }

    .el-breadcrumb__inner {
      color: inherit;
      opacity: 1;
      font-weight: 500;
      letter-spacing: .3px;

      a {
        color: inherit;
        font-weight: inherit;
        transition: filter .2s ease;
        &:hover { filter: brightness(1.14); }
      }
    }

    // 配色递进：由深到浅，沿用项目主色体系
    &:nth-child(1) { --bc-bg: var(--color-primary-dark-2); }
    &:nth-child(2) { --bc-bg: var(--color-primary); }
    &:nth-child(3) { --bc-bg: var(--color-primary-light-3); }
    &:nth-child(4) { --bc-bg: var(--color-primary-light-5); }
    &:nth-child(5) {
      --bc-bg: var(--color-primary-light-7);
      color: var(--base-navbar-text-color);
    }
    &:nth-child(n+6) {
      --bc-bg: var(--color-primary-light-9);
      color: var(--base-navbar-text-color);
    }

    // 仅可点击项（含 <a>）才有悬浮上浮动画，不可点击项（.no-redirect / 当前项）不响应
    &:has(a):hover {
      filter: brightness(1.06);
      transform: translateY(-1px);
    }
  }

  .no-redirect,
  .breadcrumb-current {
    cursor: text;
  }
}
</style>
