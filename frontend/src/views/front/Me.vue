<template>
  <div class="page-container">
    <div class="section-title">个人中心</div>
    <el-row :gutter="16">
      <el-col :span="5">
        <el-card>
          <el-menu :default-active="$route.path" router>
            <el-menu-item index="/front/me/profile">个人资料</el-menu-item>
            <el-menu-item index="/front/me/password">修改密码</el-menu-item>
            <el-menu-item index="/front/me/tickets">门票预订</el-menu-item>
            <el-menu-item index="/front/me/hotels">酒店预订</el-menu-item>
            <el-menu-item index="/front/me/shares">旅游分享</el-menu-item>
            <el-menu-item index="/front/me/notes">游记攻略</el-menu-item>
            <el-menu-item index="/front/me/plans">路线规划</el-menu-item>
            <el-menu-item index="/front/me/favorites">我的收藏</el-menu-item>
            <el-menu-item index="/front/me/follows">我的关注</el-menu-item>
            <el-menu-item index="/front/me/coupons">优惠券/积分</el-menu-item>
            <el-menu-item index="/front/me/notifications">消息通知</el-menu-item>
          </el-menu>
        </el-card>
      </el-col>
      <el-col :span="19">
        <router-view />
      </el-col>
    </el-row>
  </div>
</template>
