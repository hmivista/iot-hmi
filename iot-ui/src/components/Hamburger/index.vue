<template>
  <div class="hamburger-container" @click="toggleClick">
    <!-- 收起图标 (isActive 为 true 时显示，表示当前已展开，点击收起) -->
    <svg v-if="isActive" width="20" height="20" viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg"class="hamburger is-active">
      <path d="M14 23.9917H42" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M26 36L14 24L26 12" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M5 36V12" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>
    </svg>
    <!-- 展开图标 (isActive 为 false 时显示，表示当前已收起，点击展开) -->
    <svg v-else width="20" height="20" viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg" class="hamburger">
      <path d="M34 24.0083H6" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M22 12L34 24L22 36" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M42 12V36" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>
    </svg> 
  </div>
</template>

<script>
export default {
  name: 'Hamburger',
  props: {
    isActive: {
      type: Boolean,
      default: false
    }
  },
  methods: {
    toggleClick() {
      this.$emit('toggleClick')
    }
  }
}
</script>

<style scoped>
.hamburger-container:hover .hamburger {
  transform: translateX(3px);
}

.hamburger-container:hover .hamburger.is-active {
  transform: translateX(-3px);
}

.hamburger {
  display: inline-block;
  vertical-align: middle;
  width: 20px;
  height: 20px;
  transition: transform 0.2s ease-in-out;
}
</style>
