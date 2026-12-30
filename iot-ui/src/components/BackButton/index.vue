<template>
  <el-button
    v-if="visible"
    type="text"
    :size="embedded ? 'mini' : undefined"
    :icon="embedded ? 'el-icon-arrow-left' : 'el-icon-back'"
    :class="['back-button', { 'back-button--embedded': embedded }]"
    @click="handleBack"
  >
    {{ $t('common.action.back') }}
  </el-button>
</template>

<script>
export default {
  name: 'BackButton',
  props: {
    embedded: {
      type: Boolean,
      default: false
    }
  },
  computed: {
    visible() {
      if (this.embedded) {
        return true
      }
      return this.showBackButton
    },
    showBackButton() {
      const path = this.$route.path
      const detailPagePatterns = [
        '/project/ViewProjectDetails',
        '/build/ViewBuildDetails',
        '/space/ViewSpaceDetails',
        '/system/user-auth',
        '/system/role-auth',
        '/system/dict-data',
        '/monitor/job-log',
        '/device/ViewAddDevice',
        '/device/ViewEditDevice',
        '/device/ViewDeviceDetail',
        '/device/ViewVariableTemplateItems',
        '/alarm/ViewAlarmConfig'
      ]

      return detailPagePatterns.some(pattern => path.includes(pattern))
    }
  },
  methods: {
    handleBack() {
      if (window.history.length > 1) {
        this.$router.back()
      } else {
        const path = this.$route.path
        let redirectPath = '/'

        if (path.includes('/project/ViewProjectDetails')) {
          redirectPath = '/project/ProjectDetails'
        } else if (path.includes('/build/ViewBuildDetails')) {
          redirectPath = '/build/buildDetails'
        } else if (path.includes('/space/ViewSpaceDetails')) {
          redirectPath = '/space/spaceDetails'
        } else if (path.includes('/system/user-auth')) {
          redirectPath = '/permission/user'
        } else if (path.includes('/system/role-auth')) {
          redirectPath = '/system/role'
        } else if (path.includes('/system/dict-data')) {
          redirectPath = '/system/dict'
        } else if (path.includes('/monitor/job-log')) {
          redirectPath = '/monitor/job'
        } else if (path.includes('/device/ViewAddDevice') || path.includes('/device/ViewEditDevice') || path.includes('/device/ViewDeviceDetail')) {
          redirectPath = '/device/ViewDeviceList'
        } else if (path.includes('/device/ViewVariableTemplateItems')) {
          redirectPath = '/device/ViewVariableTemplate'
        } else if (path.includes('/alarm/ViewAlarmConfig')) {
          redirectPath = '/alarm/ViewAlarmRules'
        }

        this.$router.push(redirectPath)
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.back-button {
  display: block;
  margin-left: 15px;
  color: #1d1d1f;

  ::v-deep .el-icon-back {
    font-weight: bold;
  }
}

.back-button--embedded {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin: 0;
  height: 28px;
  line-height: 28px;
  font-size: 12px;
  color: #606266;

  ::v-deep .el-icon-arrow-left {
    font-size: 12px;
  }
}
</style>
