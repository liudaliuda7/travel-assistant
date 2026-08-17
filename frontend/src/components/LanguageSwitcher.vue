<template>
  <el-dropdown @command="switchLang">
    <span class="lang-switch">
      {{ currentLabel }} <el-icon><ArrowDown /></el-icon>
    </span>
    <template #dropdown>
      <el-dropdown-menu>
        <el-dropdown-item command="zh-CN" :disabled="langStore.locale === 'zh-CN'">中文</el-dropdown-item>
        <el-dropdown-item command="en-US" :disabled="langStore.locale === 'en-US'">English</el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<script setup>
import { computed } from 'vue'
import { useLanguageStore } from '../store/language'
import { useRouter, useRoute } from 'vue-router'

const langStore = useLanguageStore()
const router = useRouter()
const route = useRoute()

const currentLabel = computed(() => langStore.locale === 'zh-CN' ? '中文' : 'EN')

function switchLang(lang) {
  langStore.setLocale(lang)
  const prefix = lang === 'zh-CN' ? '/zh' : '/en'
  const currentPath = route.path.replace(/^\/(en|zh)/, '') || '/front/home'
  router.replace(prefix + currentPath)
}
</script>

<style scoped>
.lang-switch {
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 14px;
  color: #333;
  padding: 4px 8px;
  border-radius: 4px;
  transition: background 0.2s;
  outline: none;
  border: none;
}
.lang-switch:hover {
  background: #f5f5f5;
}
.lang-switch:focus,
.lang-switch:active {
  outline: none;
  box-shadow: none;
}
</style>
