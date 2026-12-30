<template>
  <span class="global-alert-center" aria-hidden="true" />
</template>

<script>
import { getToken } from '@/utils/auth'
import { startGlobalAlertServices, stopGlobalAlertServices } from '@/services/iotAlert'

/**
 * Global alert center mounted in Layout.
 * - Starts IoT realtime listeners for all authenticated pages
 * - Alerts are rendered via Element Notification (see services/iotAlert/alertPresenter.js)
 */
export default {
  name: 'GlobalAlertCenter',
  data() {
    return {
      started: false,
      retryTimer: null,
      retryCount: 0
    }
  },
  computed: {
    token() {
      return this.$store.state.user.token
    }
  },
  watch: {
    token: {
      immediate: true,
      handler(value) {
        if (value) {
          this.bootstrap()
        } else {
          this.teardown()
        }
      }
    }
  },
  beforeDestroy() {
    this.teardown()
  },
  methods: {
    async bootstrap() {
      if (this.started || !getToken()) {
        return
      }
      this.started = true
      try {
        await startGlobalAlertServices(this.$store)
        this.retryCount = 0
      } catch (e) {
        this.started = false
        this.scheduleRetry()
      }
    },
    scheduleRetry() {
      if (this.retryTimer || !getToken()) {
        return
      }
      const delay = Math.min(30000, 3000 * Math.pow(2, this.retryCount))
      this.retryCount += 1
      this.retryTimer = window.setTimeout(() => {
        this.retryTimer = null
        this.bootstrap()
      }, delay)
    },
    teardown() {
      if (this.retryTimer) {
        window.clearTimeout(this.retryTimer)
        this.retryTimer = null
      }
      stopGlobalAlertServices()
      this.$store.dispatch('iotAlert/resetPresenceState')
      this.started = false
      this.retryCount = 0
    }
  }
}
</script>

<style scoped>
.global-alert-center {
  display: none;
}
</style>
