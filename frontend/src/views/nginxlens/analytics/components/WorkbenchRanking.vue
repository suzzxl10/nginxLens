<template>
  <ol class="wb-rank" :class="{ ordered }">
    <li v-for="(row, index) in rows" :key="row.label">
      <i v-if="ordered" class="place">{{ index + 1 }}</i>
      <span :title="row.label">{{ row.label }}</span
      ><b>{{ formatCount(row.count) }}</b> <small>{{ percent(row.count) }}%</small
      ><div class="track"><i :style="{ width: percent(row.count) + '%' }"></i></div>
    </li>
  </ol>
</template>
<script setup lang="ts">
import { formatCount } from '../formatCount'
const props = defineProps<{
  rows: { label: string; count: string | number }[]
  total: string | number
  ordered?: boolean
}>()
const percent = (count: string | number) =>
  BigInt(props.total) > 0n
    ? (Number((BigInt(count) * 1000n) / BigInt(props.total)) / 10).toFixed(1)
    : '0.0'
</script>
<style scoped>
.wb-rank {
  padding: 0;
  margin: 0;
  list-style: none;
}

li {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto 48px;
  align-items: center;
  gap: 5px 10px;
  padding: 7px 0;
}

.ordered li {
  grid-template-columns: 22px minmax(0, 1fr) auto 48px;
}

li span {
  overflow: hidden;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ordered span {
  font:
    600 13px Consolas,
    monospace;
}

li small {
  color: var(--workspace-muted);
  text-align: right;
}

.track {
  height: 8px;
  overflow: hidden;
  background: var(--workspace-line);
  border-radius: 8px;
  grid-column: 1/-1;
}

.track i {
  display: block;
  height: 100%;
  background: var(--bar, var(--workspace-accent));
  border-radius: inherit;
}

.ordered .track {
  grid-column: 2/-1;
}

.place {
  display: grid;
  width: 22px;
  height: 22px;
  font: 700 12px var(--workspace-display-font);
  background: var(--workspace-line);
  border-radius: 7px;
  place-items: center;
}

li:nth-child(-n + 3) .place {
  color: white;
  background: var(--bar, var(--workspace-accent));
}
</style>
