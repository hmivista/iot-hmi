<template>
  <div class="login-wrapper">
    <!-- Language Selector -->
    <div class="lang-selector">
      <lang-select class="lang-select" />
    </div>

    <!-- Left Section: Visual Branding -->
    <div class="split-left">
      <div class="visual-content">
        <div class="logo-box">
          <span class="logo-text">{{title}}</span>
        </div>
        <div class="welcome-msg">
          <h1>{{ $t('login.welcomeTitle') }}</h1>
          <p>{{ $t('login.welcomeSubtitle') }}</p>
        </div>
      </div>
      <!-- Background Animated Elements -->
      <div class="bg-decoration">
        <div class="blob-1"></div>
        <div class="blob-2"></div>
      </div>
    </div>

    <!-- Right Section: Functional Login -->
    <div class="split-right">
      <div class="form-section">
        <div class="form-header">
          <h2>{{ $t('login.welcomeUse') }}</h2>
          <p>{{ $t('login.inputAccount') }}</p>
        </div>

        <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="login-form">
          <el-form-item prop="username">
            <div class="input-label">{{ $t('login.username') }}</div>
            <el-input
              v-model="loginForm.username"
              type="text"
              auto-complete="off"
              :placeholder="$t('login.usernamePlaceholder')"
            >
            </el-input>
          </el-form-item>

          <el-form-item prop="password">
            <div class="input-label">{{ $t('login.password') }}</div>
            <el-input
              v-model="loginForm.password"
              :type="passwordVisible ? 'text' : 'password'"
              auto-complete="off"
              :placeholder="$t('login.passwordPlaceholder')"
              @keyup.enter.native="handleLogin"
            >
              <i slot="suffix"
                 :class="passwordVisible ? 'el-icon-view' : 'el-icon-hide'"
                 class="password-toggle"
                 @click="passwordVisible = !passwordVisible">
              </i>
            </el-input>
          </el-form-item>

          <el-form-item prop="code" v-if="captchaEnabled" class="captcha-item">
            <div class="input-label">{{ $t('login.code') }}</div>
            <div class="captcha-wrapper">
              <el-input
                v-model="loginForm.code"
                auto-complete="off"
                :placeholder="$t('login.code')"
                @keyup.enter.native="handleLogin"
              >
              </el-input>
              <div class="login-code">
                <img :src="codeUrl" @click="getCode" class="login-code-img" :title="$t('login.refreshCode')"/>
              </div>
            </div>
          </el-form-item>

          <div class="login-options">
            <el-checkbox v-model="loginForm.rememberMe">{{ $t('login.rememberMe') }}</el-checkbox>
            <router-link v-if="register" class="link" :to="'/register'">{{ $t('login.registerAccount') }}</router-link>
          </div>

          <el-form-item class="action-item">
            <el-button
              :loading="loading"
              type="primary"
              class="login-btn"
              @click.native.prevent="handleLogin"
            >
              <span v-if="!loading">{{ $t('login.logIn') }}</span>
              <span v-else>{{ $t('login.validating') }}</span>
            </el-button>
          </el-form-item>
        </el-form>

        <div class="login-footer">
          <span>{{ footerContent }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { getCodeImg } from "@/api/login"
import Cookies from "js-cookie"
import { encrypt, decrypt } from '@/utils/jsencrypt'
import defaultSettings from '@/settings'
import LangSelect from '@/components/LangSelect'

export default {
  components: {
    LangSelect
  },
  name: "Login",
  data() {
    const isProduction = process.env.NODE_ENV === 'production';
    return {
      title: process.env.VUE_APP_TITLE,
      footerContent: defaultSettings.footerContent,
      codeUrl: "",
      loginForm: {
        username: "",
        password: "",
        rememberMe: false,
        code: "",
        uuid: ""
      },
      loginRules: {
        username: [
          { required: true, trigger: "blur", message: "请输入您的账号" }
        ],
        password: [
          { required: true, trigger: "blur", message: "请输入您的密码" }
        ],
        code: [{ required: true, trigger: "change", message: "请输入验证码" }]
      },
      loading: false,
      // 验证码开关
      captchaEnabled: true,
      // 注册开关
      register: false,
      redirect: undefined,
      passwordVisible: false,
    }
  },
  watch: {
    $route: {
      handler: function(route) {
        this.redirect = route.query && route.query.redirect
      },
      immediate: true
    }
  },
  created() {
    // 注册开关：必须真的调一次，否则 this.register 恒为初始值 false，注册入口永远不渲染
    this.isRegister()
    this.getCode()
    this.getCookie()
  },
  methods: {
    isRegister() {
      this.getConfigKey("sys.account.registerUser").then(response => {
        // 后端返回 {"msg":"true"|"false"}，msg 是字符串。
        // 直接赋值会让 "false" 也变成 truthy，导致关闭注册后入口依然显示，所以必须严格比较。
        this.register = response.msg === 'true'
      })
    },
    getCode() {
      getCodeImg().then(res => {
        this.captchaEnabled = res.captchaEnabled === undefined ? true : res.captchaEnabled
        if (this.captchaEnabled) {
          this.codeUrl = "data:image/gif;base64," + res.img
          this.loginForm.uuid = res.uuid
        }
      })
    },
    getCookie() {
      const username = Cookies.get("username")
      const password = Cookies.get("password")
      const rememberMe = Cookies.get('rememberMe')
      this.loginForm = {
        username: username === undefined ? this.loginForm.username : username,
        password: password === undefined ? this.loginForm.password : decrypt(password),
        rememberMe: rememberMe === undefined ? false : Boolean(rememberMe)
      }
    },
    handleLogin() {
      this.$refs.loginForm.validate(valid => {
        if (valid) {
          this.loading = true
          if (this.loginForm.rememberMe) {
            Cookies.set("username", this.loginForm.username, { expires: 30 })
            Cookies.set("password", encrypt(this.loginForm.password), { expires: 30 })
            Cookies.set('rememberMe', this.loginForm.rememberMe, { expires: 30 })
          } else {
            Cookies.remove("username")
            Cookies.remove("password")
            Cookies.remove('rememberMe')
          }
          this.$store.dispatch("Login", this.loginForm).then(() => {
            // this.$router.push({ path: "/screen/MonitorScreen" }).catch(()=>{})
            this.$router.push({ path: "/index" }).catch(()=>{})
          }).catch(() => {
            this.loading = false
            if (this.captchaEnabled) {
              this.getCode()
            }
          })
        }
      })
    }
  }
}
</script>

<style rel="stylesheet/scss" lang="scss" scoped>
.login-wrapper {
  position: relative;
  display: flex;
  min-height: 100vh;
  background-color: #ffffff;
  font-family: -apple-system, BlinkMacSystemFont, "SF Pro Text", "Helvetica Neue", Arial, sans-serif;

  .lang-selector {
    position: absolute;
    top: 20px;
    right: 20px;
    z-index: 100;
  }
}

/* Left Visual Section */
.split-left {
  position: relative;
  flex: 1.2;
  background: #000;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60px;
  color: #fff;

  .visual-content {
    position: relative;
    z-index: 10;
    width: 100%;
    max-width: 480px;

    .logo-box {
      display: flex;
      align-items: center;
      gap: 12px;
      margin-bottom: 60px;

      .logo {
        width: 42px;
        height: 42px;
      }
      .logo-text {
        font-size: 22px;
        font-weight: 800;
        letter-spacing: -1px;
        background: linear-gradient(135deg, #fff 0%, rgba(255,255,255,0.7) 100%);
        -webkit-background-clip: text;
        background-clip: text;
        -webkit-text-fill-color: transparent;
        text-transform: uppercase;
      }
    }

    .welcome-msg {
      h1 {
        font-size: 40px;
        font-weight: 800;
        line-height: 1.2;
        margin-bottom: 24px;
        letter-spacing: -1px;
      }
      p {
        font-size: 18px;
        color: rgba(255, 255, 255, 0.7);
        font-weight: 400;
      }
    }
  }
}

/* Background Animation */
.bg-decoration {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;

  .blob-1 {
    position: absolute;
    width: 600px;
    height: 600px;
    background: linear-gradient(135deg, #6366f1 0%, #a855f7 100%);
    filter: blur(100px);
    border-radius: 50%;
    top: -200px;
    left: -100px;
    opacity: 0.6;
    animation: rotate 20s infinite linear;
  }

  .blob-2 {
    position: absolute;
    width: 500px;
    height: 500px;
    background: linear-gradient(135deg, #3b82f6 0%, #2dd4bf 100%);
    filter: blur(80px);
    border-radius: 50%;
    bottom: -100px;
    right: -100px;
    opacity: 0.4;
    animation: rotate 25s infinite linear reverse;
  }
}

@keyframes rotate {
  from { transform: rotate(0deg) scale(1); }
  to { transform: rotate(360deg) scale(1.1); }
}

/* Right Form Section */
.split-right {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60px;
  background-color: #fff;

  .form-section {
    width: 100%;
    max-width: 380px;
  }
}

.form-header {
  margin-bottom: 40px;
  h2 {
    font-size: 28px;
    font-weight: 700;
    color: #1a1a1a;
    margin-bottom: 8px;
    letter-spacing: -0.5px;
  }
  p {
    font-size: 14px;
    color: #666;
  }
}

.login-form {
  .input-label {
    font-size: 13px;
    font-weight: 600;
    color: #1a1a1a;
    margin-bottom: 6px;
  }

  ::v-deep .el-form-item {
    margin-bottom: 20px;
  }

  ::v-deep .el-input {
    .el-input__inner {
      height: 48px;
      line-height: 48px;
      background-color: #f4f4f7;
      border: 2px solid transparent;
      border-radius: 0;
      padding: 0 16px !important;
      font-size: 14px;
      color: #1a1a1a;
      transition: all 0.2s;

      &:focus {
        background-color: #fff;
        border-color: #0071e3;
        box-shadow: 0 0 0 4px rgba(0, 113, 227, 0.1);
      }
    }

    .password-toggle {
      cursor: pointer;
      font-size: 16px;
      color: #999;
      &:hover { color: #0071e3; }
    }
  }
}

.captcha-wrapper {
  display: flex;
  gap: 12px;
  .el-input { flex: 1; }
  .login-code {
    flex-shrink: 0;
    height: 48px;
    width: 100px;
    img {
      width: 100%;
      height: 100%;
      cursor: pointer;
      border-radius: 0;
      object-fit: cover;
    }
  }
}

.login-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 24px 0;

  ::v-deep .el-checkbox {
    .el-checkbox__label {
      font-size: 13px;
      color: #666;
    }
    .el-checkbox__inner {
      border-radius: 0;
    }
    &.is-checked .el-checkbox__inner {
      background-color: #0071e3;
      border-color: #0071e3;
    }
    .el-checkbox__input.is-focus .el-checkbox__inner {
      border-color: #0071e3;
    }
  }
  .link {
    font-size: 13px;
    color: #0066cc;
    font-weight: 600;
    text-decoration: none;
    &:hover { text-decoration: underline; }
  }
}

.login-btn {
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
  &:active { transform: translateY(0); }
}

.login-footer {
  margin-top: 50px;
  font-size: 12px;
  color: #999;
  text-align: left;
  border-top: 1px solid #f0f0f0;
  padding-top: 24px;
}

/* Responsive Adaption */
@media (max-width: 1024px) {
  .split-left { display: none; }
  .split-right { padding: 40px 24px; }
  .login-wrapper { background-color: #fff; }
}
</style>
