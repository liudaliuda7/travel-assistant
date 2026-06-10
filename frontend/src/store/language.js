import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import i18n from '../locales'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import en from 'element-plus/es/locale/lang/en'
import http from '../api'

const elLocaleMap = { 'zh-CN': zhCn, 'en-US': en }

export const useLanguageStore = defineStore('language', () => {
  const locale = ref(
    localStorage.getItem('locale') ||
    (navigator.language.startsWith('zh') ? 'zh-CN' : 'en-US')
  )
  const availableLocales = ['zh-CN', 'en-US']

  const elementLocale = computed(() => elLocaleMap[locale.value] || zhCn)
  const isZh = computed(() => locale.value === 'zh-CN')
  const isEn = computed(() => locale.value === 'en-US')
  const langPrefix = computed(() => locale.value === 'zh-CN' ? '/zh' : '/en')

  function setLocale(lang) {
    locale.value = lang
    localStorage.setItem('locale', lang)
    i18n.global.locale.value = lang
    document.documentElement.lang = lang === 'zh-CN' ? 'zh-CN' : 'en'
  }

  async function loadOverrides() {
    try {
      const res = await http.get('/admin/i18n/export/' + locale.value)
      if (res.data && typeof res.data === 'object') {
        const messages = { ...i18n.global.getLocaleMessage(locale.value), ...res.data }
        i18n.global.setLocaleMessage(locale.value, messages)
      }
    } catch (e) {
      // ignore for non-admin or when endpoint is not available
    }
  }

  return { locale, availableLocales, elementLocale, isZh, isEn, langPrefix, setLocale, loadOverrides }
})
