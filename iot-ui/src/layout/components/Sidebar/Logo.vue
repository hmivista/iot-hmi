<template>
  <div class="sidebar-logo-container" :class="{'collapse':collapse}" :style="{ '--brand-collapse-width': brandCollapseWidth + 'px' }">
    <transition name="sidebarLogoFade">
      <div v-if="collapse" key="collapse" class="sidebar-logo-link">
        <img v-if="logo && showLogo" :src="logo" class="sidebar-logo" :style="collapseLogoStyle" />
        <h1 class="sidebar-title" :class="{'no-logo': !showLogo}" :style="{ color: sideTheme === 'theme-dark' && navType !== 3 ? variables.logoTitleColor : variables.logoLightTitleColor }">
          <div class="title" :style="{ fontSize: titleFontSize + 'px' }">{{ title }}</div>
        </h1>
      </div>
      <div v-else key="expand" class="sidebar-logo-link">
        <img v-if="logo && showLogo" :src="logo" class="sidebar-logo" :style="expandLogoStyle" />
        <h1 class="sidebar-title" :class="{'no-logo': !showLogo, 'is-wide': titleWide}" :style="{ color: sideTheme === 'theme-dark' && navType !== 3 ? variables.logoTitleColor : variables.logoLightTitleColor }">
          <div class="title" :style="{ fontSize: titleFontSize + 'px' }">{{ title }}</div>
        </h1>
        <div class="sidebar-title-mini">{{ miniTitle }}</div>
      </div>
    </transition>
  </div>
</template>

<script>
import variables from '@/assets/styles/variables.scss'
import { readImageSize, fitBox } from '@/utils/imageSize'

export default {
  name: 'SidebarLogo',
  props: {
    collapse: {
      type: Boolean,
      required: true
    }
  },
  data() {
    return {
      // 品牌标题字号：按可用宽度实测后自适应，保证标题尽量完整显示
      titleFontSize: 20,
      // 折叠态品牌区的目标宽度：按标题完整排版算出来，用具体像素值才能参与宽度过渡动画
      brandCollapseWidth: 200,
      // 标题是否宽到放不进“整块品牌区居中”的安全宽度，需要退回图标右侧区域
      titleWide: false,
      // logo 实际宽高比：上传方图 / 横版长图都能按原比例显示，不做拉伸
      logoRatio: 0
    }
  },
  computed: {
    variables() {
      return variables
    },
    // 控制台名称：企业资料配置里的 sys.brand.title，未配置时用打包默认标题
    title() {
      const brand = this.$store.state.brand
      return (brand && brand.title) || process.env.VUE_APP_TITLE
    },
    // 控制台 logo：只认企业资料配置里的 sys.brand.logo，没有配置就什么都不显示
    // （不再回退内置 logo，避免每个没配 logo 的组织都被塞一张平台默认图）
    logo() {
      const brand = this.$store.state.brand
      return (brand && brand.logo) || ''
    },
    // 显示开关以企业资料配置里的 sys.brand.showLogo 为准，且必须真的配了 logo：
    // 开关打开但没上传图片时同样不显示（以前会回退到若依内置 logo，已去掉）
    showLogo() {
      const brand = this.$store.state.brand || {}
      if (!brand.logo) return false
      if (brand.showLogo === 'false') return false
      return true
    },
    sideTheme() {
      return this.$store.state.settings.sideTheme
    },
    navType() {
      return this.$store.state.settings.navType
    },
    // 展开态：高度 29px，宽度按原图比例展开，最宽 88px（再宽会挤掉标题）
    expandLogoStyle() {
      const box = fitBox(this.logoRatio, 88, 29, 19)
      return { width: box.width + 'px', height: box.height + 'px' }
    },
    // 折叠态侧栏只有 54px：可用宽 32px，高度留够 27px
    collapseLogoStyle() {
      const box = fitBox(this.logoRatio, 32, 27, 15)
      return { width: box.width + 'px', height: box.height + 'px' }
    },
    // 折叠态只留品牌首字母，避免 54px 里塞不下完整标题
    miniTitle() {
      const text = String(this.title || '').trim()
      return text ? text.charAt(0).toUpperCase() : ''
    },
  },
  mounted() {
    this.loadLogoSize()
    this.$nextTick(this.fitTitle)
    if (window.ResizeObserver) {
      this.resizeObserver = new ResizeObserver(() => this.fitTitle())
      const box = this.$el && this.$el.querySelector('.sidebar-title')
      if (box) this.resizeObserver.observe(box)
    }
    window.addEventListener('resize', this.fitTitle)
    // 字体加载完成后再校准一次，避免用回退字体量出来的宽度偏大
    if (document.fonts && document.fonts.ready) {
      document.fonts.ready.then(() => this.fitTitle())
    }
  },
  beforeDestroy() {
    if (this.resizeObserver) {
      this.resizeObserver.disconnect()
      this.resizeObserver = null
    }
    window.removeEventListener('resize', this.fitTitle)
  },
  watch: {
    title() {
      this.$nextTick(this.fitTitle)
    },
    logo() {
      this.loadLogoSize()
    }
  },
  methods: {
    // 读 logo 的实际宽高，算出显示比例（换图后标题可用宽度跟着变，要重新排版）
    loadLogoSize() {
      readImageSize(this.logo).then(size => {
        this.logoRatio = size && size.ratio > 0 ? size.ratio : 1
        this.$nextTick(this.fitTitle)
      })
    },
    // 用 canvas 按当前字重量测文字宽度，避免反复改 DOM 造成抖动
    measureTitleWidth(text, size) {
      if (!this.measureCtx) {
        this.measureCtx = document.createElement('canvas').getContext('2d')
      }
      this.measureCtx.font =
        '600 ' + size + 'px Avenir, "Helvetica Neue", Arial, "PingFang SC", "Microsoft YaHei", sans-serif'
      return this.measureCtx.measureText(text).width
    },
    // 字号自适应：品牌区宽度固定为侧栏基准 200px，按“20px 下量到的文字宽度”换算出能放下的最大字号
    // 全部用公式计算、不读 DOM 的实时宽度，保证首次加载和来回收起展开后结果完全一致
    fitTitle() {
      const text = String(this.title || '').trim()
      if (!text) return
      const MAX = 20
      const MIN = 12
      const BRAND_WIDTH = 200
      // 有 logo：左 padding 8 + 图标宽 + gap 8 + 右 padding 8；无 logo：左右 padding 各 8
      const logoWidth = parseFloat(this.expandLogoStyle.width) || 35
      const extra = this.showLogo ? 8 + logoWidth + 8 + 8 : 16
      const avail = BRAND_WIDTH - extra
      if (avail <= 0) return
      const need = this.measureTitleWidth(text, MAX)
      this.brandCollapseWidth = BRAND_WIDTH
      const size = need > avail
        ? Math.max(MIN, Math.floor((MAX * avail) / need * 2) / 2)
        : MAX
      this.titleFontSize = size
      // 现在是“logo + 标题”整组居中，不存在文字压到图标上的情况
      this.titleWide = false
    }
  }
}
</script>

<style lang="scss" scoped>
.sidebarLogoFade-enter-active {
  transition: opacity 1.5s;
}

.sidebarLogoFade-enter,
.sidebarLogoFade-leave-to {
  opacity: 0;
}

.sidebar-logo-container {
  position: relative;
  width: 200px;
  height: 50px;
  line-height: 50px;
  text-align: center;
  overflow: hidden;
  // 默认直接继承顶栏那条底边线的颜色：品牌区底色和顶栏一致时，
  // 两条线必须是同一像素行、同一颜色，否则接缝处会露出「凸出来」的一截短线。
  // 渐变主题下品牌区是彩块、顶栏是白底，由 sidebar.scss 单独覆盖成白色半透明。
  --logo-border-color: var(--navbar-divider, rgba(15, 23, 42, 0.16));
  // 分隔线用伪元素画在容器内部：加了 border-bottom 会让 50px 的容器实际占 51px，
  // 底部挤出半像素白缝，看起来像“边框 + 一条白线”；伪元素不占布局，只有一根线
  &::after {
    content: '';
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    height: 1px;
    background: var(--logo-border-color);
    pointer-events: none;
  }

  & .sidebar-logo-link {
    height: 100%;
    width: 100%;
    // logo 与标题作为一整组水平居中：标题短时 logo 紧贴标题，不再出现大段空档
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    padding: 0 8px;
    box-sizing: border-box;
    overflow: hidden;

    & .sidebar-logo {
      // 宽高由 :style 按图片实际比例给，这里只保证不拉伸、不被挤压
      display: block;
      flex: 0 0 auto;
      object-fit: contain;
      // 与标题之间的间距由 .sidebar-logo-link 的 gap 统一控制
      margin: 0;
    }

    & .sidebar-title {
      display: flex;
      flex-direction: column;
      justify-content: center;
      // 按文字宽度取位，紧跟在 logo 右侧；整组由 .sidebar-logo-link 居中
      flex: 0 1 auto;
      min-width: 0;
      margin: 0;
      color: #fff;
      font-weight: 600;
      line-height: normal;
      height: 100%;
      // 折叠时淡出而不是硬切，和侧栏宽度收缩同步
      transition: opacity 0.16s ease, color 0.16s ease;
      font-family: Avenir, Helvetica Neue, Arial, Helvetica, sans-serif;
      vertical-align: middle;
      // 文字在标题区内居中
      text-align: center;

      // 兼容旧类名：现在是整组居中，不需要再单独回退
      &.is-wide {
        margin: 0;
      }

      &.no-logo {
        // 没有 logo 时标题就是主体本身：margin:auto 吸收两侧富余空间，居中显示；
        // 左右保底由 .sidebar-logo-link 的 padding 提供，行为与有 logo 时一致
        flex: 0 1 auto;
        margin: 0 auto;
        text-align: center;
      }

      .title {
        font-size: 20px;
        line-height: 1.2;
        // 单行显示；字号由 fitTitle 实测收缩，极端长标题再用省略号兜底
        transition: font-size 0.28s ease;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }
    }

    // 折叠态的品牌首字母：始终占位并居中，靠 opacity 随折叠动画淡入淡出
    & .sidebar-title-mini {
      position: absolute;
      top: 0;
      left: 0;
      display: flex;
      width: 100%;
      height: 100%;
      align-items: center;
      justify-content: center;
      font-size: 22px;
      font-weight: 700;
      line-height: 1;
      letter-spacing: 0.5px;
      color: var(--base-logo-title-color);
      font-family: Avenir, Helvetica Neue, Arial, Helvetica, sans-serif;
      text-align: center;
      opacity: 0;
      pointer-events: none;
      transition: opacity 0.2s ease;
    }
  }

  &.collapse {
    .sidebar-logo {
      margin: 0;
    }
    .sidebar-title {
      display: none;
      &.no-logo {
        display: flex;
        margin: 0 auto;
      }
    }
  }
}

// Firefox 在分数像素缩放下（Retina / 页面缩放常见）会把侧栏和品牌区按不同的
// 设备像素边界取整：侧栏的 contain:paint 会少画约 0.5px，品牌区仍按 200px
// 满画，于是蓝色块右侧会比下面侧栏多出 1 个设备像素。这里只对 Firefox
// 把品牌区收 0.5px，让右边缘和侧栏对齐；Chrome 不受影响。
@supports (-moz-appearance: none) {
  .sidebar-logo-container {
    width: calc(200px - 0.5px);
  }
}
</style>
