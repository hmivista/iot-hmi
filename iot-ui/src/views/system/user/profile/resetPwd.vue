<template>
  <el-form ref="form" :model="user" :rules="rules" label-width="auto" class="profile-form">
    <el-form-item :label="$t('common.prop.oldPassword')" prop="oldPassword">
      <el-input v-model="user.oldPassword" :placeholder="$t('common.form.placeholder') + $t('common.prop.oldPassword')" type="password" show-password/>
    </el-form-item>
    <el-form-item :label="$t('common.prop.newPassword')" prop="newPassword">
      <el-input v-model="user.newPassword" :placeholder="$t('common.form.placeholder') + $t('common.prop.newPassword')" type="password" show-password/>
    </el-form-item>
    <el-form-item :label="$t('common.prop.confirmPassword')" prop="confirmPassword">
      <el-input v-model="user.confirmPassword" :placeholder="$t('common.form.placeholder') + $t('common.prop.confirmPassword')" type="password" show-password/>
    </el-form-item>
    <el-form-item>
      <el-button type="primary" size="mini" @click="submit">{{ $t('common.action.save') }}</el-button>
      <el-button type="danger" size="mini" @click="close">{{ $t('common.action.close') }}</el-button>
    </el-form-item>
  </el-form>
</template>

<script>
import { updateUserPwd } from "@/api/system/user"

export default {
  data() {
    const equalToPassword = (rule, value, callback) => {
      if (this.user.newPassword !== value) {
        callback(new Error(this.$t('system.user.profile.pwdDiff')))
      } else {
        callback()
      }
    }
    return {
      user: {
        oldPassword: undefined,
        newPassword: undefined,
        confirmPassword: undefined
      },
      // 表单校验
      rules: {
        oldPassword: [
          { required: true, message: this.$t('common.prop.oldPassword') + this.$t('common.form.notEmpty'), trigger: "blur" }
        ],
        newPassword: [
          { required: true, message: this.$t('common.prop.newPassword') + this.$t('common.form.notEmpty'), trigger: "blur" },
          { min: 6, max: 20, message: this.$t('system.user.profile.pwdLength'), trigger: "blur" },
          { pattern: /^[^<>"'|\\]+$/, message: this.$t('system.user.profile.pwdIllegal'), trigger: "blur" }
        ],
        confirmPassword: [
          { required: true, message: this.$t('common.prop.confirmPassword') + this.$t('common.form.notEmpty'), trigger: "blur" },
          { required: true, validator: equalToPassword, trigger: "blur" }
        ]
      }
    }
  },
  methods: {
    submit() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          updateUserPwd(this.user.oldPassword, this.user.newPassword).then(() => {
            this.$modal.msgSuccess(this.$t('system.user.profile.updateSuccess'))
          })
        }
      })
    },
    close() {
      this.$tab.closePage()
    }
  }
}
</script>

<style scoped>
.profile-form {
  max-width: 720px;
}

.profile-form :deep(.el-form-item) {
  display: flex;
  align-items: flex-start;
}

.profile-form :deep(.el-form-item__label) {
  width: auto !important;
  flex: 0 0 auto;
  white-space: nowrap;
  line-height: 20px;
}

.profile-form :deep(.el-form-item__content) {
  flex: 1 1 auto;
  min-width: 0;
}
</style>
