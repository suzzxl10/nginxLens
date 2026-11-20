<script lang="ts" setup>
import { useLocaleStore } from '@/store/modules/locale'
import { propTypes } from '@/utils/propTypes'
import { useDesign } from '@/hooks/web/useDesign'

defineOptions({ name: 'LocaleDropdown' })

const { getPrefixCls } = useDesign()

const prefixCls = getPrefixCls('locale-dropdown')

defineProps({
  color: propTypes.string.def(''),
  workbench: Boolean
})

const localeStore = useLocaleStore()

const langMap = computed(() => localeStore.getLocaleMap)

const currentLang = computed(() => localeStore.getCurrentLocale)

const setLang = (lang: LocaleType) => {
  if (lang === unref(currentLang).lang) return
  localeStore.setCurrentLocale({
    lang
  })
  // 路由标题和表单 schema 在初始化时翻译，保存语言后统一刷新，避免重复加载语言包。
  window.location.reload()
}
</script>

<template>
  <ElDropdown :class="prefixCls" trigger="click" @command="setLang">
    <button
      v-if="workbench"
      class="wb-language"
      type="button"
      :aria-label="currentLang.lang === 'en' ? 'Language' : '界面语言'"
      >{{ currentLang.lang === 'en' ? '中' : 'EN' }}</button
    >
    <Icon
      v-else
      :class="$attrs.class"
      :color="color"
      :size="18"
      class="cursor-pointer !p-0"
      icon="ep:reading"
    />
    <template #dropdown>
      <ElDropdownMenu>
        <ElDropdownItem v-for="item in langMap" :key="item.lang" :command="item.lang">
          {{ item.name }}
        </ElDropdownItem>
      </ElDropdownMenu>
    </template>
  </ElDropdown>
</template>
