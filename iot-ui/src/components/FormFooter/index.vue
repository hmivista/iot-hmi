<template>
  <!-- Anchor stays in the page for layout (:has). The bar is moved to
       document.body so router fade-transform does not affect fixed width. -->
  <div class="form-footer-anchor">
    <div ref="bar" class="form-footer" :class="footerClass">
      <slot />
    </div>
  </div>
</template>

<script>
import { mapState } from 'vuex'

const FADE_MS = 280

export default {
  name: 'FormFooter',
  computed: {
    ...mapState({
      sidebar: state => state.app.sidebar,
      device: state => state.app.device
    }),
    footerClass() {
      return {
        'is-collapsed': !this.sidebar.opened,
        'is-hidden-sidebar': this.sidebar.hide,
        'is-mobile': this.device === 'mobile',
        'is-mobile-sidebar-open': this.device === 'mobile' && this.sidebar.opened,
        'is-no-animation': this.sidebar.withoutAnimation
      }
    }
  },
  watch: {
    'sidebar.opened'() {
      this.$nextTick(() => this._ensureVisible && this._ensureVisible())
    },
    'sidebar.hide'() {
      this.$nextTick(() => this._ensureVisible && this._ensureVisible())
    }
  },
  mounted() {
    const bar = this.$refs.bar
    if (!bar) return
    if (bar.parentNode !== document.body) {
      document.body.appendChild(bar)
    }
    this._ensureVisible = () => {
      if (this._isBeingDestroyed || this._isDestroyed) return
      bar.classList.remove('is-leaving')
      bar.classList.add('is-ready')
    }
    this._handleResize = () => this._ensureVisible()
    window.addEventListener('resize', this._handleResize)
    // Double rAF so the initial opacity:0 paint commits before fading in
    requestAnimationFrame(() => {
      requestAnimationFrame(() => {
        if (this._isBeingDestroyed || this._isDestroyed) return
        bar.classList.add('is-ready')
      })
    })
  },
  beforeDestroy() {
    if (this._handleResize) {
      window.removeEventListener('resize', this._handleResize)
      this._handleResize = null
    }
    const bar = this.$refs.bar
    if (!bar || !bar.parentNode) return
    bar.classList.remove('is-ready')
    bar.classList.add('is-leaving')
    const el = bar
    window.setTimeout(() => {
      if (el.parentNode) {
        el.parentNode.removeChild(el)
      }
    }, FADE_MS)
  }
}
</script>
