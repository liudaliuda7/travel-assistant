<template>
  <el-config-provider :locale="langStore.elementLocale">
    <router-view />
  </el-config-provider>
</template>

<script setup>
import { useLanguageStore } from './store/language'
const langStore = useLanguageStore()
</script>
