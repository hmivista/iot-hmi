<template>
  <el-form ref="form" :model="form" :rules="rules" label-width="auto" class="profile-form">
    <el-form-item :label="$t('common.prop.nickName')" prop="nickName">
      <el-input v-model="form.nickName" maxlength="30" />
    </el-form-item> 
    <el-form-item :label="$t('common.prop.phoneNumber')" prop="phonenumber">
      <el-input v-model="form.phonenumber" maxlength="11" />
    </el-form-item>
    <el-form-item :label="$t('common.prop.email')" prop="email">
      <el-input v-model="form.email" maxlength="50" />
    </el-form-item>
    <el-form-item :label="$t('common.prop.sex')">
      <el-radio-group v-model="form.sex">
        <el-radio label="0">{{ $t('common.prop.male') }}</el-radio>
        <el-radio label="1">{{ $t('common.prop.female') }}</el-radio>
      </el-radio-group>
    </el-form-item>
    <el-form-item>
      <el-button type="primary" size="mini" @click="submit">{{ $t('common.action.save') }}</el-button>
      <el-button type="danger" size="mini" @click="close">{{ $t('common.action.close') }}</el-button>
    </el-form-item>
  </el-form>
</template>

<script>
import { updateUserProfile } from "@/api/system/user"

export default {
  props: {
    user: {
      type: Object
    }
  },
  data() {
    return {
      form: {},
      // 表单校验
      rules: {
        nickName: [
          { required: true, message: this.$t('common.prop.nickName') + this.$t('common.form.notEmpty'), trigger: "blur" }
        ],
        email: [
          { required: true, message: this.$t('common.prop.email') + this.$t('common.form.notEmpty'), trigger: "blur" },
          {
            type: "email",
            message: this.$t('system.user.profile.validEmail'),
            trigger: ["blur", "change"]
          }
        ],
        phonenumber: [
          { required: true, message: this.$t('common.prop.phoneNumber') + this.$t('common.form.notEmpty'), trigger: "blur" },
          {
            pattern: /^1[3|4|5|6|7|8|9][0-9]\d{8}$/,
            message: this.$t('system.user.profile.validPhone'),
            trigger: "blur"
          }
        ]
      }
    }
  },
  watch: {
    user: {
      handler(user) {
        if (user) {
          this.form = { nickName: user.nickName, phonenumber: user.phonenumber, email: user.email, sex: user.sex }
        }
      },
      immediate: true
    }
  },
  methods: {
    submit() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          updateUserProfile(this.form).then(() => {
            this.$modal.msgSuccess(this.$t('system.user.profile.updateSuccess'))
            this.user.phonenumber = this.form.phonenumber
            this.user.email = this.form.email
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
