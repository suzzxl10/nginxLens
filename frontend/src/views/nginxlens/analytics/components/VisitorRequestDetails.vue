<template>
  <ContentWrap class="mt-16px" :title="t('analytics.request.title')">
    <div v-if="error" role="alert">
      {{ t('analytics.loadError') }}
      <el-button link type="primary" @click="load">{{ t('analytics.retry') }}</el-button>
    </div>
    <p v-else-if="disabled">{{ t('analytics.request.disabled') }}</p>
    <template v-else>
      <RequestRecordTable v-loading="loading" :records="records" :timezone="timezone" />
      <Pagination
        v-model:page="pageNo"
        v-model:limit="pageSize"
        :total="total"
        @pagination="load"
      />
    </template>
  </ContentWrap>
</template>

<script setup lang="ts">
import * as RequestApi from '@/api/nginxlens/request'
import RequestRecordTable from './RequestRecordTable.vue'

const props = defineProps<{
  siteId: string
  serverId: string
  range: { startEpochMillis: number; endEpochMillis: number }
  timezone: string
}>()
const { t } = useI18n()
const pageNo = ref(1)
const pageSize = ref(10)
const records = ref<RequestApi.RequestRecord[]>([])
const total = ref(0)
const loading = ref(false)
const error = ref(false)
const disabled = ref(false)
let version = 0

const load = async () => {
  const current = ++version
  loading.value = true
  error.value = false
  disabled.value = false
  records.value = []
  try {
    const policy = await RequestApi.getRequestPolicy()
    if (current !== version) return
    if (!policy.detailsEnabled) {
      disabled.value = true
      total.value = 0
      return
    }
    const result = await RequestApi.getRequestPage({
      siteId: props.siteId,
      serverId: props.serverId || undefined,
      ...props.range,
      pageNo: pageNo.value,
      pageSize: pageSize.value
    })
    if (current !== version) return
    records.value = result.list
    total.value = result.total
  } catch {
    if (current === version) error.value = true
  } finally {
    if (current === version) loading.value = false
  }
}

watch(
  () => [props.siteId, props.serverId, props.range],
  () => {
    pageNo.value = 1
    total.value = 0
    void load()
  },
  { immediate: true }
)
onBeforeUnmount(() => version++)
</script>
