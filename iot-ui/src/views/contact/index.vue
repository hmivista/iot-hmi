<template>
  <div class="app-container">
    <div class="cards-wrapper">
      <el-card class="contact-card">
        <div slot="header" class="clearfix">
          <span>{{ $t('contact.title') }}</span>
        </div>
        <div class="contact-content">
          <div class="qr-section">
            <div class="qr-wrapper">
              <img :src="wxQrCode" class="qr-image" :alt="$t('contact.wechatQrCode')" />
            </div>
          </div>

          <el-divider></el-divider>

          <div class="info-section">
            <div class="info-item">
              <svg-icon icon-class="phone" class="info-icon" />
              <span class="info-label">{{ $t('contact.phone') }}</span>
              <span class="phone-capsule">{{ phone }}</span>
            </div>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script>
import wxQrCode from '@/assets/images/wx.png'

export default {
  name: 'Contact',
  data() {
    return {
      wxQrCode,
      phone: ''
    }
  },
   created() {
    this.getConfigKey("sys.contact.phone").then(response => {
      this.phone = response.msg
    })
  },
}
</script>

<style lang="scss" scoped>
.cards-wrapper {
  display: flex;
  gap: 20px;
  align-items: stretch;
  justify-content: flex-start;
  padding: 40px 20px;
}

.contact-card {
  width: 360px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  border-radius: 20px;
  box-shadow: 0 2px 16px rgba(0, 0, 0, 0.06);
  border: 1px solid rgba(0, 0, 0, 0.04);
  overflow: hidden;
  background: #ffffff;

  :deep(.el-card__header) {
    background: transparent;
    border-bottom: none;
    padding: 24px 24px 4px;
  }

  .clearfix {
    font-size: 18px;
    font-weight: 600;
    color: #1d1d1f;
    letter-spacing: -0.3px;
  }

  .el-card__body {
    flex: 1;
    padding: 12px 24px 24px;
  }
}

.contact-content {
  .qr-section {
    text-align: center;
    padding: 16px 0 24px;

    .qr-wrapper {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      padding: 18px;
      background: #f5f5f7;
      border-radius: 16px;

      .qr-image {
        width: 200px;
        height: 200px;
        border-radius: 12px;
      }
    }
  }

  .info-section {
    padding: 0;

    .info-item {
      display: flex;
      align-items: center;
      padding: 14px 18px;
      background: #f5f5f7;
      border-radius: 12px;
      border: none;

      .info-icon {
        font-size: 20px;
        color: #1d1d1f;
        margin-right: 12px;
        opacity: 0.75;
      }

      .info-label {
        font-size: 13px;
        color: #6e6e73;
        margin-right: 10px;
        font-weight: 400;
        letter-spacing: -0.1px;
      }

      .phone-capsule {
        display: inline-flex;
        align-items: center;
        padding: 8px 18px;
        background: #ffffff;
        border-radius: 10px;
        font-size: 14px;
        color: #1d1d1f;
        font-weight: 500;
        letter-spacing: -0.2px;
        border: 1px solid #e5e5ea;
        box-shadow: 0 1px 4px rgba(0, 0, 0, 0.03);
      }
    }
  }
}
</style>
