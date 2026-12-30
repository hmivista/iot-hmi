<template>
  <div class="app-container system-page system-profile-page">
    <el-row :gutter="20">
      <el-col :span="7" :lg="7" :md="10" :sm="12" :xs="24">
        <el-card class="box-card">
          <div slot="header" class="clearfix">
            <span>{{ $t('common.prop.personalInfo') }}</span>
          </div>
          <div>
            <div class="text-center">
              <userAvatar />
            </div>
            <ul class="list-group list-group-striped">
              <li class="list-group-item">
                <svg-icon icon-class="user" class="item-icon" />
                <span class="item-label">{{ $t('system.user.userName') }}</span>
                <span class="item-value" :title="user.userName">{{ user.userName }}</span>
              </li>
              <li class="list-group-item">
                <svg-icon icon-class="phone" class="item-icon" />
                <span class="item-label">{{ $t('common.prop.phoneNumber') }}</span>
                <span class="item-value" :title="user.phonenumber">{{ user.phonenumber }}</span>
              </li>
              <li class="list-group-item">
                <svg-icon icon-class="email" class="item-icon" />
                <span class="item-label">{{ $t('common.prop.email') }}</span>
                <span class="item-value" :title="user.email">{{ user.email }}</span>
              </li>
              <li class="list-group-item">
                <svg-icon icon-class="tree" class="item-icon" />
                <span class="item-label">{{ $t('common.prop.dept') }}</span>
                <span class="item-value" v-if="user.dept" :title="user.dept.deptName + ' / ' + postGroup">{{ user.dept.deptName }} / {{ postGroup }}</span>
              </li>
              <li class="list-group-item">
                <svg-icon icon-class="peoples" class="item-icon" />
                <span class="item-label">{{ $t('common.prop.role') }}</span>
                <span class="item-value" :title="roleGroup">{{ roleGroup }}</span>
              </li>
              <li class="list-group-item">
                <svg-icon icon-class="date" class="item-icon" />
                <span class="item-label">{{ $t('common.prop.createTime') }}</span>
                <span class="item-value" :title="user.createTime">{{ user.createTime }}</span>
              </li>
            </ul>
          </div>
        </el-card>
      </el-col>
      <el-col :span="7" :lg="7" :md="10" :sm="12" :xs="24">
        <el-card>
          <div slot="header" class="clearfix">
            <span>{{ $t('common.prop.basicInfo') }}</span>
          </div>
          <el-tabs v-model="selectedTab">
            <el-tab-pane :label="$t('common.prop.basicInfo')" name="userinfo">
              <userInfo :user="user" />
            </el-tab-pane>
            <el-tab-pane :label="$t('common.prop.updatePassword')" name="resetPwd">
              <resetPwd />
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import userAvatar from "./userAvatar"
import userInfo from "./userInfo"
import resetPwd from "./resetPwd"
import { getUserProfile } from "@/api/system/user"

export default {
  name: "Profile",
  components: { userAvatar, userInfo, resetPwd },
  data() {
    return {
      user: {},
      roleGroup: {},
      postGroup: {},
      selectedTab: "userinfo"
    }
  },
  created() {
    const activeTab = this.$route.params && this.$route.params.activeTab
    if (activeTab) {
      this.selectedTab = activeTab
    }
    this.getUser()
  },
  methods: {
    getUser() {
      getUserProfile().then(response => {
        this.user = response.data
        this.roleGroup = response.roleGroup
        this.postGroup = response.postGroup
      })
    }
  }
}
</script>
