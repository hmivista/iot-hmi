<template>
  <div class="navbar" :class="'nav' + navType">

    <top-nav id="topmenu-container" class="topmenu-container" v-if="topNav"/>
    <logo :collapse="false"/>
    <top-nav v-if="navType == 2" id="topmenu-container" class="topmenu-container" />
    <template v-if="navType == 3">
      <logo v-show="showLogo" :collapse="false"></logo>
      <top-bar id="topbar-container" class="topbar-container" />
    </template>
    
    <div class="right-menu">
      <template>
        <!-- <el-tooltip content="消息通知" effect="dark" placement="bottom">
          <header-notice id="header-notice" class="right-menu-item hover-effect" />
        </el-tooltip> -->

        <lang-select class="right-menu-item hover-effect" />

        <el-tooltip :disabled="!isSmallScreen" :content="$t('navbar.theme')" placement="bottom" v-hasPermi="['system:theme:list']">
          <div class="right-menu-item hover-effect" @click="setLayout" v-if="setting">
            <svg-icon icon-class="theme" />
            <span class="menu-text">{{ $t('navbar.theme') }}</span>
          </div>
        </el-tooltip>

        <el-tooltip :disabled="!isSmallScreen" :content="$t('navbar.lockScreen')" placement="bottom">
          <div class="right-menu-item hover-effect" @click="lockScreen">
            <svg-icon icon-class="lock" />
            <span class="menu-text">{{ $t('navbar.lockScreen') }}</span>
          </div>
        </el-tooltip>

        <!-- 帮助：文档地址与报告问题统一收进下拉，顶栏不再各占一个按钮 -->
        <el-dropdown
          ref="helpDropdown"
          class="help-container right-menu-item hover-effect"
          trigger="hover"
          :show-timeout="120"
          :hide-timeout="120"
          @visible-change="markHelpPopper"
        >
          <div class="help-wrapper">
            <svg-icon icon-class="question" />
            <span class="menu-text">{{ $t('navbar.help') }}</span>
          </div>
          <el-dropdown-menu slot="dropdown">
            <el-dropdown-item class="help-dropdown-item" @click.native="gotoDoc">
              <i class="el-icon-document" />
              <span>{{ $t('navbar.helpDoc') }}</span>
            </el-dropdown-item>
            <el-dropdown-item class="help-dropdown-item" @click.native="openIssueReport">
              <i class="el-icon-warning-outline" />
              <span>{{ $t('navbar.helpReportIssue') }}</span>
            </el-dropdown-item>
          </el-dropdown-menu>
        </el-dropdown>
      </template>

      <el-dropdown ref="userDropdown" class="avatar-container right-menu-item hover-effect" trigger="hover" :show-timeout="120" :hide-timeout="120" @visible-change="markNavbarPopper">
        <div class="avatar-wrapper">
          <img :src="avatar" class="user-avatar">
          <span class="user-nickname">{{ nickName }}</span>
        </div>
        <el-dropdown-menu slot="dropdown">
          <router-link to="/user/profile">
            <el-dropdown-item>{{ $t('navbar.profile') }}</el-dropdown-item>
          </router-link>
          <el-dropdown-item divided @click.native="logout">
            <span>{{ $t('navbar.logOut') }}</span>
          </el-dropdown-item>
        </el-dropdown-menu>
      </el-dropdown>
    </div>

    <!-- 报告问题弹窗：入口在「帮助 → 报告问题」，弹窗 append-to-body 挂到 body 上 -->
    <issue-report-dialog :visible.sync="issueDialogVisible" />
  </div>
</template>

<script>
import { mapGetters } from 'vuex'
import Breadcrumb from '@/components/Breadcrumb'
import TopNav from '@/components/TopNav'
import TopBar from './TopBar'
import Logo from './Sidebar/Logo'
import Screenfull from '@/components/Screenfull'
import HeaderNotice from './HeaderNotice'
import TagsView from '../components/TagsView'
import LangSelect from '@/components/LangSelect'
import Hamburger from '@/components/Hamburger'
import SvgIcon from '@/components/SvgIcon/index.vue'
import IssueReportDialog from '@/components/IssueReportDialog'

export default {
  components: {
    SvgIcon,
    IssueReportDialog,
    Breadcrumb,
    Logo,
    TopNav,
    TopBar,
    Screenfull,
    TagsView,
    HeaderNotice,
    LangSelect,
    Hamburger
  },
  data() {
    return {
      theme: 'light',
      isSmallScreen: false,
      issueDialogVisible: false
    }
  },
  mounted() {
    this.checkScreenSize()
    window.addEventListener('resize', this.checkScreenSize)
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.checkScreenSize)
  },
  computed: {
    ...mapGetters([
      'sidebar',
      'avatar',
      'device',
      'nickName'
    ]),
    setting: {
      get() {
        return this.$store.state.settings.showSettings
      }
    },
    topNav: {
      get() {
        return this.$store.state.settings.topNav
      }
    },
    navType: {
      get() {
        return this.$store.state.settings.navType
      }
    },
    showLogo: {
      get() {
        return this.$store.state.settings.sidebarLogo
      }
    }
  },
  methods: {
    // 弹层挂到 body 上，scoped 样式管不到；展开时补一个标识类，供全局样式上收间距
    markNavbarPopper(visible) {
      if (!visible) return
      const dd = this.$refs.userDropdown
      const el = dd && dd.popperElm
      if (el) el.classList.add('navbar-dropdown')
    },

    // 「帮助」下拉同头像下拉，复用 navbar-dropdown 的间距修正
    markHelpPopper(visible) {
      if (!visible) return
      const dd = this.$refs.helpDropdown
      const el = dd && dd.popperElm
      if (el) el.classList.add('navbar-dropdown')
    },

    // 报告问题：打开弹窗，环境信息由弹窗在打开时自行快照
    openIssueReport() {
      this.issueDialogVisible = true
    },

    checkScreenSize() {
      this.isSmallScreen = window.innerWidth <= 768
    },
    toggleSideBar() {
      this.$store.dispatch('app/toggleSideBar')
    },
    setLayout() {
      this.$router.push('/enterprise/theme')
    },
    gotoDoc() {
      window.open('/help.html')
    },
    lockScreen() {
      const currentPath = this.$route.fullPath
      this.$store.dispatch('lock/lockScreen', currentPath).then(() => {
        this.$router.push('/lock')
      })
    },
    logout() {
      this.$confirm(this.$t('common.message.confirmLogout'), this.$t('common.message.tip'), {
        confirmButtonText: this.$t('common.action.ok'),
        cancelButtonText: this.$t('common.action.cancel'),
        type: 'warning'
      }).then(() => {
        this.$store.dispatch('LogOut').then(() => {
          location.href = '/index'
        })
      }).catch(() => {})
    },
    initTheme() {
      const savedTheme = localStorage.getItem('theme')
      if (savedTheme) {
        this.theme = savedTheme
        document.documentElement.setAttribute('theme', savedTheme)
      }
    }
  }
}
</script>

<style lang="scss" scoped>

.navbar {
  height: 50px;
  overflow: hidden;
  position: relative;
  // 顶栏底边和左侧品牌区的分隔线必须落在同一像素行、同一颜色。
  // 原来的投影是「向下 1px 起、模糊 4px」，形状从顶栏底边往外晕开；
  // 品牌区那条线是 1px 实线、画在 50px 之内，两条线天然差 1px 且深浅不同，
  // 于是品牌区那 200px 看起来像一小截从顶栏边上「凸出来」的短线。
  // 改成 inset 1px 实线：和品牌区 ::after 同一条像素行，颜色由主题统一给。
  // 不能用 border-bottom：会把 50px 内容盒压成 49px，内部元素整体上移半像素。
  --navbar-divider: rgba(15, 23, 42, 0.16);
  box-shadow: inset 0 -1px 0 var(--navbar-divider);
  display: flex;
  align-items: center;
  box-sizing: border-box;

  .hamburger-container {
    line-height: 46px;
    height: 100%;
    cursor: pointer;
    transition: background .3s;
    -webkit-tap-highlight-color:transparent;
    display: flex;
    align-items: center;
    flex-shrink: 0;
    margin-right: 8px;

    &:hover {
      background: rgba(0, 0, 0, .025)
    }
  }

  .breadcrumb-container {
    flex-shrink: 0;
  }

  .topmenu-container {
    position: absolute;
    left: 50px;
  }

  .topbar-container {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
    overflow: hidden;
    margin-left: 8px;
  }

  .right-menu {
    height: 100%;
    line-height: 50px;
    display: flex;
    align-items: center;
    margin-left: auto;

    &:focus {
      outline: none;
    }

    .right-menu-item {
        display: flex;
        align-items: center;
        justify-content: center;
        padding: 0 12px;
        height: 100%;
        font-size: 18px;
        color: var(--base-navbar-icon-color);
        transition: color .2s ease;
        cursor: pointer;
        gap: 6px;

        .menu-text {
          font-size: 13px;
          color: var(--base-navbar-text-color);
          white-space: nowrap;
        }

      // 悬浮只换前景色：图标跟随父级 color（svg-icon 是 fill: currentColor），
      // 文字单独覆盖，头像昵称同理
      &.hover-effect:hover {
        background: transparent;
        color: var(--color-primary);

        .menu-text,
        .user-nickname {
          color: var(--color-primary);
        }
      }

      .icon-wrapper {
        display: flex;
        align-items: center;
        justify-content: center;
      }
    }

    /* 「帮助」下拉：图标与主题、锁屏同尺寸（沿用 right-menu-item 的 font-size），
       只把内部包装层撑满高度做垂直居中 */
    .help-container {
      .help-wrapper {
        display: flex;
        align-items: center;
        height: 100%;
        gap: 6px;
      }
    }

    .avatar-container {
      font-size: 13px;

      .avatar-wrapper {
        display: flex;
        align-items: center;
        height: 100%;

        .user-avatar {
          width: 32px;
          height: 32px;
          border-radius: 50%;
        }

        .user-nickname{
          margin-left: 8px;
          font-weight: bold;
          white-space: nowrap;
          color: var(--base-navbar-text-color);
        }
      }
    }
  }
}

.navbar .right-menu .avatar-container .avatar-wrapper .user-nickname {
  font-size: 13px;
}

@media screen and (max-width: 768px) {
  .navbar .right-menu .right-menu-item .menu-text {
    display: none;
  }
  
  .navbar .right-menu .avatar-container .avatar-wrapper .user-nickname {
    display: none;
  }
}
</style>

<style lang="scss">
/* 顶栏下拉弹层：默认 margin-top 12px 离顶栏太远，上收到 6px，箭头紧贴顶栏底边 */
.navbar-dropdown.el-dropdown-menu {
  margin-top: 6px !important;
}

/* 「帮助」菜单项：图标与文字居中对齐，图标跟随菜单文字颜色 */
.navbar-dropdown.el-dropdown-menu .help-dropdown-item {
  display: flex;
  align-items: center;
  gap: 8px;

  i {
    font-size: 13px;
  }
}
</style>
