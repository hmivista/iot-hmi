<template>
  <section class="app-main">
    <breadcrumb id="breadcrumb-container" class="breadcrumb-container"/>
    <back-button v-if="!$route.meta.embeddedBackButton" />
    <transition name="fade-transform" mode="out-in">
      <keep-alive :include="cachedViews">
        <router-view v-if="!$route.meta.link" :key="key" />
      </keep-alive>
    </transition>
    <iframe-toggle />
    <copyright />
  </section>
</template>

<script>
import copyright from "./Copyright/index"
import iframeToggle from "./IframeToggle/index"
import Breadcrumb from '@/components/Breadcrumb'
import BackButton from '@/components/BackButton'

export default {
  name: 'AppMain',
  components: { iframeToggle, copyright, Breadcrumb, BackButton },
  computed: {
    cachedViews() {
      return this.$store.state.tagsView.cachedViews
    },
    key() {
      return this.$route.path
    }
  },
  watch: {
    $route() {
      this.addIframe()
    }
  },
  mounted() {
    this.addIframe()
  },
  methods: {
    addIframe() {
      const { name } = this.$route
      if (name && this.$route.meta.link) {
        this.$store.dispatch('tagsView/addIframeView', this.$route)
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.app-main {
  min-height: 100%;
  width: 100%;
  position: relative;
  scrollbar-width: thin;
  scrollbar-color: #c1c1c1 transparent;

  &:fullscreen,
  &:-webkit-full-screen,
  &:-moz-full-screen,
  &:-ms-fullscreen {
    background: #fff;
    overflow: hidden;
  }
}

.app-main::-webkit-scrollbar {
  width: 10px;
  height: 10px;
}
.app-main::-webkit-scrollbar-track {
  background: transparent;
  border-radius: 5px;
}
.app-main::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 5px;
  border: 2px solid transparent;
  background-clip: padding-box;
}
.app-main::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}

.fixed-header + .app-main {
  background-color: #ffffff;
  height: 100%;
  overflow-y: auto;
}

.app-main:has(.copyright) {
  padding-bottom: 36px; /* leave room for fixed footer when visible */
}

.hasTagsView {
  .app-main {
    min-height: 100%;
  }

  .fixed-header + .app-main {
    margin-top: 34px; /* tags-view height; navbar already covered by app-wrapper padding */
    height: calc(100% - 34px);
    min-height: calc(100% - 34px);
  }
}

/* 移动端fixed-header优化 */
@media screen and (max-width: 991px) {
  .fixed-header + .app-main {
    padding-bottom: max(60px, calc(constant(safe-area-inset-bottom) + 40px));
    padding-bottom: max(60px, calc(env(safe-area-inset-bottom) + 40px));
    overscroll-behavior-y: none;
  }

  .hasTagsView .fixed-header + .app-main {
    padding-bottom: max(60px, calc(constant(safe-area-inset-bottom) + 40px));
    padding-bottom: max(60px, calc(env(safe-area-inset-bottom) + 40px));
    overscroll-behavior-y: none;
  }
}

@supports (-webkit-touch-callout: none) {
  @media screen and (max-width: 991px) {
    .fixed-header + .app-main {
      padding-bottom: max(17px, calc(constant(safe-area-inset-bottom) + 10px));
      padding-bottom: max(17px, calc(env(safe-area-inset-bottom) + 10px));
      height: 100%;
    }

    .hasTagsView .fixed-header + .app-main {
      padding-bottom: max(17px, calc(constant(safe-area-inset-bottom) + 10px));
      padding-bottom: max(17px, calc(env(safe-area-inset-bottom) + 10px));
      height: calc(100% - 34px);
    }
  }
}
</style>

<style lang="scss">
::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

::-webkit-scrollbar-track {
  background-color: #f1f1f1;
}

::-webkit-scrollbar-thumb {
  background-color: #c0c0c0;
  border-radius: 3px;
}


</style>