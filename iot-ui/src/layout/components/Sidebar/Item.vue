<script>
export default {
  name: 'MenuItem',
  functional: true,
  props: {
    icon: {
      type: String,
      default: ''
    },
    title: {
      type: String,
      default: ''
    },
    menuNameEn: {
      type: String,
      default: ''
    }
  },
  render(h, context) {
    const { icon, title, menuNameEn } = context.props
    const vnodes = []

    if (icon) {
      // 带上按图标名生成的 class，个别图形笔画细，可以在样式里单独放大
      vnodes.push(<svg-icon icon-class={icon} class-name={'menu-icon-' + icon} />)
    }

    if (title) {
      // 不再使用国际化文件，直接使用数据库中的menuName和menuNameEn
      const isEn = context.parent.$store?.state?.app?.language === 'en'
      const displayTitle = isEn && menuNameEn ? menuNameEn : title

      if (displayTitle.length > 5) {
        vnodes.push(<span slot='title' title={(displayTitle)}>{(displayTitle)}</span>)
      } else {
        vnodes.push(<span slot='title'>{(displayTitle)}</span>)
      }
    }
    return vnodes
  }
}
</script>
