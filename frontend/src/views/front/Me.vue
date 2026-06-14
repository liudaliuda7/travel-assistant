<template>
  <div class="page-container">
    <div class="section-title">{{ $t('me.title') }}</div>
    <el-row :gutter="16">
      <el-col :span="5">
        <el-card>
          <el-menu :default-active="$route.path" router>
            <el-menu-item index="/front/me/profile">{{ $t('me.profile') }}</el-menu-item>
            <el-menu-item index="/front/me/password">{{ $t('me.password') }}</el-menu-item>
            <el-menu-item index="/front/me/tickets">{{ $t('me.tickets') }}</el-menu-item>
            <el-menu-item index="/front/me/hotels">{{ $t('me.hotels') }}</el-menu-item>
            <el-menu-item index="/front/me/shares">{{ $t('me.shares') }}</el-menu-item>
            <el-menu-item index="/front/me/notes">{{ $t('me.notes') }}</el-menu-item>
            <el-menu-item index="/front/me/plans">{{ $t('me.plans') }}</el-menu-item>
            <el-menu-item index="/front/me/favorites">{{ $t('me.favorites') }}</el-menu-item>
            <el-menu-item index="/front/me/follows">{{ $t('me.follows') }}</el-menu-item>
            <el-menu-item index="/front/me/coupons">{{ $t('me.coupons') }}</el-menu-item>
            <el-menu-item index="/front/me/notifications">{{ $t('me.notifications') }}</el-menu-item>
            <el-menu-item index="/front/me/qa">{{ $t('qa.myQuestions') }}</el-menu-item>
          </el-menu>
        </el-card>
      </el-col>
      <el-col :span="19">
        <router-view />
      </el-col>
    </el-row>
  </div>
</template>
