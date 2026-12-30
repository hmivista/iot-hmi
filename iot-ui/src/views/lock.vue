<template>
  <div class="apple-lock-container">
    <!-- 背景图层 -->
    <div class="lock-bg-image" :style="{ backgroundImage: `url(${bgImage})` }"></div>
    <!-- 全屏模糊层 (毛玻璃效果) -->
    <div class="lock-bg-blur"></div>

    <!-- 骨架屏加载状态 -->
    <div v-if="isInitializing" class="skeleton-container">
      <div class="skeleton-time"></div>
      <div class="skeleton-date"></div>
      <div class="skeleton-card">
        <div class="skeleton-avatar"></div>
        <div class="skeleton-text short"></div>
        <div class="skeleton-text long"></div>
        <div class="skeleton-input"></div>
      </div>
    </div>

    <!-- 真实内容 -->
    <template v-else>
      <header class="lock-header">
        <div class="lock-time" aria-label="当前时间">{{ currentTime }}</div>
        <div class="lock-date" aria-label="当前日期">{{ currentDate }}</div>
      </header>

      <main class="lock-main">
        <div class="lock-card">
          <div class="avatar-wrap">
            <img :src="avatar" class="lock-avatar" @error="onAvatarError" alt="用户头像" />
            <div class="lock-icon-indicator" aria-hidden="true">
              <svg-icon icon-class="lock" />
            </div>
          </div>
          
          <h1 class="lock-username">{{ nickName }}</h1>
          <p class="lock-hint">{{ $t('lock.title') }}</p>

          <div class="input-group" :class="{ 'has-error': errorMsg, 'is-shaking': isShaking }">
            <input 
              ref="passwordInput" 
              v-model="password" 
              type="password" 
              :placeholder="$t('lock.password')" 
              class="apple-input" 
              @keydown.enter="handleUnlock" 
              autocomplete="current-password"
              aria-required="true"
              :aria-invalid="!!errorMsg"
            />
            <button 
              class="apple-unlock-btn" 
              @click="handleUnlock" 
              :disabled="loading"
              :aria-label="$t('lock.password')"
            >
              <span v-if="!loading" class="btn-arrow">→</span>
              <span v-else class="loading-spinner"></span>
            </button>
          </div>

          <div v-if="errorMsg" class="error-feedback" role="alert">{{ errorMsg }}</div>

          <footer class="lock-footer">
            <button class="text-btn" @click="goLogin">{{ $t('lock.exit') }}</button>
          </footer>
        </div>
      </main>
    </template>
  </div>
</template>

<script>
import { mapGetters } from 'vuex'
import { unlockScreen } from '@/api/login'
import defAva from '@/assets/images/profile.jpg'
import bgImage from '@/assets/images/lock_background.png'

export default {
  name: 'LockScreen',
  data() {
    return {
      bgImage,
      password: '',
      loading: false,
      isInitializing: true, // 新增初始化状态
      errorMsg: '',
      isShaking: false,
      currentTime: '',
      currentDate: '',
      timer: null,
      animationId: null,
      particles: []
    }
  },
  computed: {
    ...mapGetters(['avatar', 'nickName'])
  },
  mounted() {
    this.startClock()
    // 模拟初始化加载
    setTimeout(() => {
      this.isInitializing = false
      this.$nextTick(() => {
        this.$refs.passwordInput && this.$refs.passwordInput.focus()
      })
    }, 800)
  },
  beforeDestroy() {
    clearInterval(this.timer)
    cancelAnimationFrame(this.animationId)
  },
  methods: {
    onAvatarError(e) {
      e.target.src = defAva
    },
    startClock() {
      const update = () => {
        const now = new Date()
        const h = String(now.getHours()).padStart(2, '0')
        const m = String(now.getMinutes()).padStart(2, '0')
        const s = String(now.getSeconds()).padStart(2, '0')
        this.currentTime = `${h}:${m}:${s}`
        const days = ['星期日','星期一','星期二','星期三','星期四','星期五','星期六']
        this.currentDate = `${now.getFullYear()}年${now.getMonth()+1}月${now.getDate()}日 ${days[now.getDay()]}`
      }
      update()
      this.timer = setInterval(update, 1000)
    },
    async handleUnlock() {
      if (!this.password) {
        this.showError('请输入密码')
        return
      }
      this.loading = true
      this.errorMsg = ''
      try {
        await unlockScreen(this.password)
        const lockPath = this.$store.getters.lockPath
        await this.$store.dispatch('lock/unlockScreen')
        this.$router.replace(lockPath)
      } catch (err) {
        this.showError(err.message || '密码错误')
        this.isShaking = true
        setTimeout(() => { this.isShaking = false }, 500)
      } finally {
        this.loading = false
      }
    },
    showError(msg) {
      this.errorMsg = msg
    },
    goLogin() {
      this.$store.dispatch('LogOut').then(() => {
        location.href = '/login'
      })
    }
  }
}
</script>

<style scoped>
/**
 * Apple Minimalism Style System - Dark / Space Gray
 * ---------------------------------------
 * Typography: SF Pro, 基准 16px
 * Palette: Space Gray, White, Gray (#1D1D1F, #FFFFFF, #86868B)
 * Border Radius: 4-12px
 * Transitions: 0.3s ease-out
 * Glassmorphism: backdrop-filter: blur(40px)
 */

:root {
  --apple-black: #000000;
  --apple-dark-gray: #1d1d1f;
  --apple-white: #ffffff;
  --apple-gray: #86868b;
  --apple-blue: #0071e3;
  --apple-error: #ff3b30;
}

.apple-lock-container {
  position: fixed;
  inset: 0;
  background-color: var(--apple-black);
  color: var(--apple-white);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  z-index: 9999;
  font-family: -apple-system, BlinkMacSystemFont, "SF Pro Text", "SF Pro Display", "Helvetica Neue", Arial, sans-serif;
  overflow: hidden;
  font-size: 16px;
}

/* 背景图层 */
.lock-bg-image {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
  z-index: 0;
  transform: scale(1.05); /* 稍微放大防止边缘出现白边 */
}

/* 全屏毛玻璃模糊层 */
.lock-bg-blur {
  position: absolute;
  inset: 0;
  background-color: rgba(0, 0, 0, 0.2); /* 压暗处理 */
  backdrop-filter: blur(20px); /* 全屏模糊效果 */
  -webkit-backdrop-filter: blur(20px);
  z-index: 1;
}

/* 骨架屏样式 - 适配深色 */
.skeleton-container {
  position: relative;
  z-index: 2;
  display: flex; flex-direction: column; align-items: center; gap: 2rem; width: 100%;
}

.skeleton-time, .skeleton-date, .skeleton-avatar, .skeleton-text, .skeleton-input {
  background: linear-gradient(90deg, rgba(255, 255, 255, 0.1) 25%, rgba(255, 255, 255, 0.2) 50%, rgba(255, 255, 255, 0.1) 75%);
  background-size: 200% 100%;
  animation: loading 1.5s infinite;
  border-radius: 8px;
}

@keyframes loading {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

.skeleton-time { width: 240px; height: 80px; }
.skeleton-date { width: 180px; height: 24px; }
.skeleton-card { display: flex; flex-direction: column; align-items: center; gap: 1rem; width: 320px; }
.skeleton-avatar { width: 100px; height: 100px; border-radius: 50%; }
.skeleton-text.short { width: 120px; height: 24px; }
.skeleton-text.long { width: 200px; height: 16px; }
.skeleton-input { width: 100%; height: 44px; border-radius: 22px; }

/* 头部样式 */
.lock-header {
  position: relative;
  z-index: 2;
  text-align: center;
  margin-bottom: 4rem;
}

.lock-time {
  font-size: 5.5rem;
  font-weight: 800; /* iOS 风格的高字重粗体 */
  letter-spacing: -0.01em;
  margin-bottom: 0.5rem;
  color: rgba(255, 255, 255, 0.98);
  text-shadow: 0 4px 20px rgba(0, 0, 0, 0.25);
  font-variant-numeric: tabular-nums; /* 确保数字等宽不跳动 */
  line-height: 1;
}

.lock-date {
  font-size: 1.25rem;
  color: rgba(255, 255, 255, 0.7);
  font-weight: 400;
}

/* 主体内容 */
.lock-main {
  position: relative;
  z-index: 2;
  width: 100%;
  max-width: 400px;
  padding: 0 2rem;
}

.lock-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1.5rem;
  padding: 2.5rem 2rem;
  background: rgba(255, 255, 255, 0.08);
  backdrop-filter: blur(50px);
  -webkit-backdrop-filter: blur(50px);
  border-radius: 28px;
  border: 1px solid rgba(255, 255, 255, 0.15);
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.5);
}

.avatar-wrap {
  position: relative;
  margin-bottom: 0.5rem;
}

.lock-avatar {
  width: 90px;
  height: 90px;
  border-radius: 50%;
  object-fit: cover;
  background-color: var(--apple-dark-gray);
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.lock-icon-indicator {
  position: absolute;
  bottom: 0;
  right: 0;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(10px);
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  color: var(--apple-white);
}

.lock-username {
  font-size: 1.5rem;
  font-weight: 600;
  margin: 0;
  color: var(--apple-white);
}

.lock-hint {
  font-size: 0.875rem;
  color: var(--apple-gray);
  margin: 0;
}

/* 输入框组 */
.input-group {
  width: 100%;
  position: relative;
  margin-top: 1rem;
}

.apple-input {
  width: 100%;
  height: 44px;
  background-color: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  padding: 0 1.25rem;
  font-size: 1rem;
  color: var(--apple-white);
  transition: all 0.3s ease-out;
  outline: none;
}

.apple-input:focus {
  background-color: rgba(255, 255, 255, 0.15);
  border-color: var(--apple-blue);
  box-shadow: 0 0 0 1px var(--apple-blue);
}

.apple-input::placeholder {
  color: rgba(255, 255, 255, 0.3);
}

.apple-unlock-btn {
  position: absolute;
  right: 5px;
  top: 5px;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background-color: var(--apple-white);
  border: none;
  color: var(--apple-black);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: opacity 0.2s, transform 0.2s;
}

.apple-unlock-btn:hover:not(:disabled) {
  transform: scale(1.05);
}

.apple-unlock-btn:active {
  opacity: 0.8;
}

.apple-unlock-btn:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}

.btn-arrow { font-size: 1.25rem; line-height: 1; }

.loading-spinner {
  width: 16px; height: 16px; border: 2px solid rgba(0,0,0,0.1);
  border-top-color: var(--apple-black); border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin { to { transform: rotate(360deg); } }

/* 错误反馈 */
.error-feedback {
  color: var(--apple-error);
  font-size: 0.875rem;
  margin-top: 0.5rem;
  text-align: center;
  font-weight: 500;
}

.is-shaking { animation: shake 0.4s cubic-bezier(.36,.07,.19,.97) both; }

@keyframes shake {
  10%, 90% { transform: translate3d(-1px, 0, 0); }
  20%, 80% { transform: translate3d(2px, 0, 0); }
  30%, 50%, 70% { transform: translate3d(-4px, 0, 0); }
  40%, 60% { transform: translate3d(4px, 0, 0); }
}

/* 底部操作 */
.lock-footer { margin-top: 1rem; }

.text-btn {
  background: none; border: none; color: rgba(255, 255, 255, 0.5);
  font-size: 0.875rem; cursor: pointer; padding: 0.5rem 1rem;
  transition: all 0.2s;
}

.text-btn:hover { color: var(--apple-white); text-decoration: none; transform: translateY(-1px); }

/* 响应式适配 */
@media (max-width: 375px) {
  .lock-time { font-size: 4rem; }
  .lock-main { max-width: 100%; }
}

/* 动画 */
</style>
