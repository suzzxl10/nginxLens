<template>
  <template v-if="rows.length"
    ><div class="wb-ring"
      ><Echart :options="options" height="156px" not-merge /><b
        >{{ formatCount(total.toString()) }}<small>{{ unit }}</small></b
      ></div
    >
    <ul class="wb-legend"
      ><li v-for="(row, i) in rows" :key="row.label"
        ><i :style="{ background: colors[i % colors.length] }"></i>{{ row.label
        }}<span>{{ formatCount(row.count) }}</span
        ><b
          >{{ total ? (Number((BigInt(row.count) * 1000n) / total) / 10).toFixed(1) : '0.0' }}%</b
        ></li
      ></ul
    ></template
  >
  <el-empty v-else :description="empty || t('analytics.noData')" :image-size="64" />
</template>
<script setup lang="ts">
import type { EChartsOption } from 'echarts'
import { Echart } from '@/components/Echart'
import { formatCount } from '../formatCount'
const props = defineProps<{
  rows: { label: string; count: string | number }[]
  unit: string
  empty?: string
}>()
const { t } = useI18n()
const colors = ['#2a5cf0', '#7b2ff2', '#d6247a', '#0a8f84', '#d07a00']
const total = computed(() => props.rows.reduce((sum, row) => sum + BigInt(row.count), 0n))
const options = computed<EChartsOption>(() => ({
  aria: { enabled: true },
  animation: false,
  color: colors,
  series: [
    {
      type: 'pie',
      stillShowZeroSum: false,
      radius: ['66%', '98%'],
      label: { show: false },
      data: props.rows.map((row) => ({ name: row.label, value: Number(row.count) }))
    }
  ]
}))
</script>
