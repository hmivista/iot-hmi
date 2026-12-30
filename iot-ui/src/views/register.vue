<template>
  <div class="register-wrapper">
    <!-- 语言切换 -->
    <div class="lang-selector">
      <lang-select class="lang-select" />
    </div>

    <!-- 表单主区：单列居中 -->
    <div class="register-main">
      <div class="form-section">
        <div class="reg-header">
          <h2>{{ $t('register.createAccount') }}</h2>
        </div>

        <el-form ref="registerForm" :model="registerForm" :rules="registerRules" class="register-form" label-position="top">
          <!-- 账号信息 -->
          <div class="section-title">{{ $t('register.sectionAccount') }}</div>

          <el-form-item :label="$t('register.phone')" prop="phone">
            <el-input
              v-model.trim="registerForm.phone"
              maxlength="11"
              autocomplete="off"
              :placeholder="$t('register.phonePlaceholder')"
            />
          </el-form-item>

          <el-form-item :label="$t('register.username')" prop="username">
            <el-input
              v-model.trim="registerForm.username"
              maxlength="20"
              autocomplete="off"
              :placeholder="$t('register.usernamePlaceholder')"
            />
          </el-form-item>

          <div class="form-row">
            <el-form-item :label="$t('register.password')" prop="password">
              <el-input
                v-model="registerForm.password"
                type="password"
                show-password
                autocomplete="new-password"
                :placeholder="$t('register.passwordPlaceholder')"
              />
            </el-form-item>
            <el-form-item :label="$t('register.confirmPassword')" prop="confirmPassword">
              <el-input
                v-model="registerForm.confirmPassword"
                type="password"
                show-password
                autocomplete="new-password"
                :placeholder="$t('register.confirmPasswordPlaceholder')"
              />
            </el-form-item>
          </div>

          <!-- 密码强度 -->
          <div v-if="registerForm.password" class="strength">
            <div class="strength-bar">
              <i v-for="n in 3" :key="n" :class="[{ on: passwordScore >= n }, 'level-' + passwordScore]"></i>
            </div>
            <span class="strength-text" :class="'level-' + passwordScore">{{ strengthText }}</span>
          </div>

          <!-- 组织信息 -->
          <div class="section-title">{{ $t('register.sectionOrg') }}</div>

          <el-form-item :label="$t('register.companyName')" prop="companyName">
            <el-input
              v-model.trim="registerForm.companyName"
              maxlength="100"
              :placeholder="$t('register.companyNamePlaceholder')"
            />
          </el-form-item>

          <div class="form-row">
            <el-form-item :label="$t('register.contactName')" prop="contactName">
              <el-input
                v-model.trim="registerForm.contactName"
                maxlength="30"
                :placeholder="$t('register.contactNamePlaceholder')"
              />
            </el-form-item>
            <el-form-item :label="$t('register.region')" prop="regionCode">
              <el-select
                v-model="registerForm.regionCode"
                filterable
                :placeholder="$t('register.regionPlaceholder')"
                style="width: 100%"
              >
                <el-option
                  v-for="item in regions"
                  :key="item.regionCode"
                  :label="item.regionName"
                  :value="item.regionCode"
                />
              </el-select>
            </el-form-item>
          </div>

          <el-form-item :label="$t('register.email')" prop="email">
            <el-input
              v-model.trim="registerForm.email"
              maxlength="50"
              :placeholder="$t('register.emailPlaceholder')"
            />
          </el-form-item>

          <!-- 安全校验 -->
          <div v-if="captchaEnabled" class="section-title">{{ $t('register.sectionSecurity') }}</div>

          <el-form-item v-if="captchaEnabled" :label="$t('register.code')" prop="code">
            <div class="captcha-row">
              <el-input
                v-model.trim="registerForm.code"
                maxlength="8"
                autocomplete="off"
                :placeholder="$t('register.codePlaceholder')"
                @keyup.enter.native="handleRegister"
              />
              <div class="captcha-img" :title="$t('register.refreshCode')" @click="getCode">
                <img v-if="codeUrl" :src="codeUrl" :alt="$t('register.code')" />
              </div>
            </div>
          </el-form-item>

          <el-form-item prop="agreement" class="agreement-item">
            <el-checkbox v-model="registerForm.agreement">
              <span class="agreement-text">{{ $t('register.agreementPrefix') }}</span>
              <a class="agreement-link" @click.prevent="openAgreement('terms')">{{ $t('register.agreementUser') }}</a>
              <span class="agreement-text">{{ $t('register.agreementAnd') }}</span>
              <a class="agreement-link" @click.prevent="openAgreement('privacy')">{{ $t('register.agreementPrivacy') }}</a>
            </el-checkbox>
          </el-form-item>

          <el-form-item class="action-item">
            <el-button
              :loading="loading"
              type="primary"
              class="register-btn"
              @click.native.prevent="handleRegister"
            >
              <span v-if="!loading">{{ $t('register.submit') }}</span>
              <span v-else>{{ $t('register.submitting') }}</span>
            </el-button>
          </el-form-item>

          <div class="footer-links">
            <span>{{ $t('register.hasAccount') }}</span>
            <a class="link" @click="$router.push('/login')">{{ $t('register.goLogin') }}</a>
          </div>
        </el-form>
      </div>
    </div>

    <!-- 协议弹窗 -->
    <el-dialog
      :title="$t('register.agreementTitle')"
      :visible.sync="agreementVisible"
      width="640px"
      append-to-body
      class="agreement-dialog"
    >
      <div class="agreement-content">
        <h4>{{ $t('register.termsTitle') }}</h4>
        <p>{{ $t('register.termsBody') }}</p>
        <h4>{{ $t('register.privacyTitle') }}</h4>
        <p>{{ $t('register.privacyBody') }}</p>
      </div>
      <div slot="footer">
        <el-button @click="agreementVisible = false">{{ $t('register.close') }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { getCodeImg, getProvinces, register } from '@/api/login'
import LangSelect from '@/components/LangSelect'

export default {
  name: 'Register',
  components: { LangSelect },
  data() {
    return {
      loading: false,
      captchaEnabled: true,
      codeUrl: '',
      agreementVisible: false,
      regions: [],
      registerForm: {
        phone: '',
        username: '',
        password: '',
        confirmPassword: '',
        companyName: '',
        contactName: '',
        regionCode: '',
        email: '',
        code: '',
        uuid: '',
        agreement: false
      }
    }
  },
  computed: {
    // 校验规则用 computed：切换语言后错误提示会立刻跟着变，不会停留在旧语言
    registerRules() {
      const t = this.$t.bind(this)
      const validateConfirm = (rule, value, callback) => {
        if (value !== this.registerForm.password) callback(new Error(t('register.passwordMismatch')))
        else callback()
      }
      const validateAgreement = (rule, value, callback) => {
        if (!value) callback(new Error(t('register.agreementRequired')))
        else callback()
      }
      return {
        phone: [
          { required: true, message: t('register.phoneRequired'), trigger: 'blur' },
          { pattern: /^1\d{10}$/, message: t('register.phoneInvalid'), trigger: 'blur' }
        ],
        username: [
          { required: true, message: t('register.usernameRequired'), trigger: 'blur' },
          { pattern: /^[a-zA-Z0-9_]{4,20}$/, message: t('register.usernameRule'), trigger: 'blur' }
        ],
        password: [
          { required: true, message: t('register.passwordRequired'), trigger: 'blur' },
          { min: 6, max: 20, message: t('register.passwordRule'), trigger: 'blur' }
        ],
        confirmPassword: [
          { required: true, message: t('register.confirmRequired'), trigger: 'blur' },
          { validator: validateConfirm, trigger: 'blur' }
        ],
        companyName: [
          { required: true, message: t('register.companyRequired'), trigger: 'blur' },
          { max: 100, message: t('register.companyMax'), trigger: 'blur' }
        ],
        contactName: [{ required: true, message: t('register.contactRequired'), trigger: 'blur' }],
        regionCode: [{ required: true, message: t('register.regionRequired'), trigger: 'change' }],
        email: [{ type: 'email', message: t('register.emailInvalid'), trigger: 'blur' }],
        code: [{ required: true, message: t('register.codeRequired'), trigger: 'blur' }],
        agreement: [{ validator: validateAgreement, trigger: 'change' }]
      }
    },
    passwordScore() {
      const pwd = this.registerForm.password || ''
      if (pwd.length < 6) return 0
      let score = 1
      if (pwd.length >= 10) score++
      if (/[a-z]/.test(pwd) && /[A-Z]/.test(pwd)) score++
      if (/\d/.test(pwd) && /[^a-zA-Z0-9]/.test(pwd)) score++
      return Math.min(score, 3)
    },
    strengthText() {
      return [this.$t('register.strengthWeak'), this.$t('register.strengthWeak'), this.$t('register.strengthMedium'), this.$t('register.strengthStrong')][this.passwordScore]
    }
  },
  created() {
    this.getCode()
    getProvinces()
      .then(res => {
        this.regions = res.data || []
      })
      .catch(() => {
        this.$modal.msgError(this.$t('register.regionLoadFail'))
      })
  },
  methods: {
    getCode() {
      getCodeImg().then(res => {
        this.captchaEnabled = res.captchaEnabled === undefined ? true : res.captchaEnabled
        if (this.captchaEnabled) {
          this.codeUrl = 'data:image/gif;base64,' + res.img
          this.registerForm.uuid = res.uuid
        }
      })
    },
    openAgreement(type) {
      this.agreementVisible = true
    },
    handleRegister() {
      this.$refs.registerForm.validate(valid => {
        if (!valid || this.loading) return
        this.loading = true
        register(this.registerForm)
          .then(() => {
            this.loading = false
            this.$alert(
              this.$t('register.successTitle'),
              {
                confirmButtonText: this.$t('register.goLoginBtn'),
                callback: () => this.$router.push('/login')
              }
            )
          })
          .catch(() => {
            this.loading = false
            this.registerForm.code = ''
            if (this.captchaEnabled) this.getCode()
          })
      })
    }
  }
}
</script>

<style rel="stylesheet/scss" lang="scss" scoped>
.register-wrapper {
  position: relative;
  min-height: 100vh;
  overflow-x: hidden;
  background-color: #ffffff;
  font-family: -apple-system, BlinkMacSystemFont, "SF Pro Text", "Helvetica Neue", Arial, sans-serif;

  .lang-selector {
    position: fixed;
    top: 20px;
    right: 20px;
    z-index: 100;
  }
}

/* 表单主区：单列居中，超长时整页滚动 */
.register-main {
  display: flex;
  justify-content: center;
  min-height: 100vh;
  padding: 48px 24px 56px;
  background-color: #fff;

  .form-section {
    width: 100%;
    max-width: 460px;
  }
}

@media (min-width: 1024px) {
  .register-main {
    padding: 64px 24px 72px;

    .form-section {
      max-width: 480px;
    }
  }
}

.reg-header {
  margin: 0 0 32px;
  padding: 0;
  border: none;

  h2 {
    font-size: 28px;
    font-weight: 700;
    color: #1a1a1a;
    margin: 0;
    letter-spacing: -0.5px;
  }
}

.section-title {
  margin: 22px 0 10px;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 1px;
  text-transform: uppercase;
  color: #9a9a9a;

  &:first-child {
    margin-top: 0;
  }
}

.register-form {
  ::v-deep .el-form-item {
    margin-bottom: 16px;
  }

  ::v-deep .el-form-item__label {
    font-size: 13px;
    font-weight: 600;
    color: #1a1a1a;
    padding-bottom: 6px;
    line-height: 1.4;
  }

  /* Element 默认把错误提示绝对定位，会和下方的密码强度条叠在一起，这里改为占位撑开 */
  ::v-deep .el-form-item__error {
    position: static;
    padding-top: 4px;
    font-size: 12px;
  }

  ::v-deep .el-input,
  ::v-deep .el-select {
    width: 100%;
  }

  ::v-deep .el-input__inner {
    height: 44px;
    line-height: 44px;
    background-color: #f4f4f7;
    border: 2px solid transparent;
    border-radius: 0;
    padding: 0 14px !important;
    font-size: 14px;
    color: #1a1a1a;
    transition: all 0.2s;

    &:focus {
      background-color: #fff;
      border-color: #0071e3;
      box-shadow: 0 0 0 4px rgba(0, 113, 227, 0.1);
    }
  }

  ::v-deep .el-select .el-input.is-focus .el-input__inner {
    border-color: #0071e3;
    background-color: #fff;
  }
}

.form-row {
  display: flex;
  gap: 16px;

  ::v-deep .el-form-item {
    flex: 1;
    min-width: 0;
  }
}

/* 密码强度 */
.strength {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 2px 0 6px;

  .strength-bar {
    display: flex;
    gap: 4px;
    flex: 1;

    i {
      flex: 1;
      height: 3px;
      background-color: #ececf0;
      transition: background-color 0.2s;

      &.on.level-1 { background-color: #ff4d4f; }
      &.on.level-2 { background-color: #faad14; }
      &.on.level-3 { background-color: #22c55e; }
    }
  }

  .strength-text {
    font-size: 12px;
    color: #999;

    &.level-1 { color: #ff4d4f; }
    &.level-2 { color: #faad14; }
    &.level-3 { color: #22c55e; }
  }
}

.captcha-row {
  display: flex;
  gap: 12px;

  .el-input {
    flex: 1;
  }

  .captcha-img {
    flex-shrink: 0;
    width: 108px;
    height: 44px;
    cursor: pointer;
    overflow: hidden;
    background-color: #f4f4f7;

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  }
}

.agreement-item {
  margin-top: 6px;

  ::v-deep .el-checkbox {
    display: flex;
    align-items: flex-start;
    white-space: normal;

    .el-checkbox__inner {
      border-radius: 0;
      margin-top: 2px;
    }

    &.is-checked .el-checkbox__inner {
      background-color: #0071e3;
      border-color: #0071e3;
    }

    .el-checkbox__label {
      font-size: 13px;
      color: #666;
      line-height: 1.6;
      padding-left: 8px;
    }
  }

  .agreement-link {
    color: #0071e3;
    cursor: pointer;
    text-decoration: none;
    margin: 0 3px;

    &:hover {
      text-decoration: underline;
    }
  }
}

.register-btn {
  width: 100%;
  height: 52px;
  font-size: 15px;
  font-weight: 700;
  border-radius: 0;
  background-color: #0071e3;
  border: none;
  color: #fff;
  transition: all 0.2s;
  letter-spacing: 1px;

  &:hover {
    background-color: #0077ed;
    transform: translateY(-1px);
    box-shadow: 0 10px 20px rgba(0, 113, 227, 0.2);
  }
  &:active {
    transform: translateY(0);
  }
}

.action-item {
  margin-top: 20px;
}

.footer-links {
  margin-top: 16px;
  font-size: 13px;
  color: #999;

  .link {
    color: #0066cc;
    font-weight: 600;
    cursor: pointer;
    margin-left: 6px;
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }
  }
}

.agreement-content {
  max-height: 56vh;
  overflow: auto;
  line-height: 1.8;
  font-size: 14px;
  color: #333;

  h4 {
    margin: 18px 0 6px;
    font-size: 15px;
    color: #1a1a1a;

    &:first-child {
      margin-top: 0;
    }
  }

  p {
    color: #666;
  }
}

/* 响应式 */
@media (max-width: 1024px) {
  .register-main {
    padding: 40px 24px 48px;
  }
}

@media (max-width: 640px) {
  .form-row {
    display: block;
  }
  .register-main {
    padding: 32px 18px 40px;
  }
  .reg-header h2 {
    font-size: 24px;
  }
}
</style>
