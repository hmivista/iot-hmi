<template>
    <div :class="{'has-logo':true, 'sidebar-expanding': expanding}" :style="{ backgroundColor: settings.sideTheme === 'theme-dark' ? variables.menuBackground : variables.menuLightBackground }">
        <el-scrollbar :class="settings.sideTheme" wrap-class="scrollbar-wrapper">
            <el-menu
                :default-active="activeMenu"
                :collapse="isCollapse"
                :background-color="settings.sideTheme === 'theme-dark' ? variables.menuBackground : variables.menuLightBackground"
                :text-color="settings.sideTheme === 'theme-dark' ? variables.menuColor : variables.menuLightColor"
                :unique-opened="true"
                :active-text-color="settings.theme"
                :collapse-transition="false"
                mode="vertical"
            >
                <sidebar-item
                    v-for="(route, index) in sidebarRouters"
                    :key="route.path  + index"
                    :item="route"
                    :base-path="route.path"
                />
            </el-menu>
        </el-scrollbar>
        <div class="menu-bottom">
            <!-- <div v-show="!isCollapse" class="version" :style="{ color: settings.sideTheme === 'theme-dark' ? variables.menuColor : variables.menuLightColor }">{{ version }}</div> -->
            <div></div>
            <hamburger id="hamburger-container" :is-active="sidebar.opened" class="hamburger-container" :style="{ color: settings.sideTheme === 'theme-dark' ? variables.menuColor : variables.menuLightColor }" @toggleClick="toggleSideBar" />
        </div>
    </div>
</template>

<script>
import { mapGetters, mapState } from "vuex"
import SidebarItem from "./SidebarItem"
import variables from "@/assets/styles/variables.scss"
import Hamburger from '@/components/Hamburger'

export default {
    components: { SidebarItem, Hamburger },
    data() {
      return {
        version: process.env.VUE_APP_VERSION,
        // 展开动画期间隐藏一级菜单右侧的展开箭头，动画结束后再淡入，
        // 否则箭头会跟着侧栏右边界一路滑过去，看着很乱
        expanding: false,
        expandTimer: null
      }
    },
    watch: {
      'sidebar.opened'(val) {
        clearTimeout(this.expandTimer)
        if (!val) { this.expanding = false; return }
        this.expanding = true
        this.expandTimer = setTimeout(() => { this.expanding = false }, 280)
      }
    },
    beforeDestroy() {
      clearTimeout(this.expandTimer)
    },
    computed: {
        ...mapState(["settings"]),
        ...mapGetters(["sidebarRouters", "sidebar"]),
        device() {
          return this.$store.state.app.device
        },
        activeMenu() {
            const route = this.$route
            const { meta, path } = route
            // if set path, the sidebar will highlight the path you set
            if (meta.activeMenu) {
                return meta.activeMenu
            }
            return path
        },
        showLogo() {
            return this.$store.state.settings.sidebarLogo
        },
        variables() {
            return variables
        },
        isCollapse() {
            return !this.sidebar.opened
        }
    },
    methods: {
      toggleSideBar() {
        this.$store.dispatch('app/toggleSideBar')
      }
    }
}
</script>
<style lang="scss" scoped>
  .sidebar-wrapper {
    display: flex;
    flex-direction: column;
    height: 100%;

    ::v-deep .el-scrollbar {
      flex: 1;
      height: 0 !important;
    }
  }

  .mobile-header {
    display: flex;
    align-items: center;
    justify-content: flex-start;
    padding: 10px 15px;
    border-bottom: 1px solid rgba(0, 0, 0, 0.05);

    .hamburger-container {
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
      transition: all 0.3s;
    }
  }

  .menu-bottom {
    display: flex;
    align-items: center;
    width: 100%;
    height: 40px;
    margin-top: 10px;
    padding: 0 15px;
    border-top: 1px solid rgba(0, 0, 0, 0.05);
    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    justify-content: space-between;

    &.is-collapsed {
      justify-content: flex-start;
      padding-left: 17px; // Align with other icons
      border-top: none;
    }

    .hamburger-container {
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
      transition: all 0.3s;
    }

    .version {
      font-size: 12px;
      font-weight: 400;
      opacity: 0.8;
      white-space: nowrap;
      overflow: hidden;
    }
  }
</style>
