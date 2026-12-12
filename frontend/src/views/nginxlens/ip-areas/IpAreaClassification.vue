<template>
  <Dialog
    v-model="classificationVisible"
    :title="t(bulkBanIps.length ? 'ipBan.block' : 'ipAreas.classify')"
    width="min(520px, calc(100vw - 32px))"
    :close-on-click-modal="false"
    :close-on-press-escape="!saving"
    :show-close="!saving"
  >
    <el-form label-position="top" @submit.prevent="saveClassification">
      <el-form-item
        v-if="bulkBanIps.length"
        :label="t('ipBan.blockCount', { count: bulkBanIps.length })"
      >
        <span class="ip-ban-addresses">{{ bulkBanIps.join(', ') }}</span>
      </el-form-item>
      <el-form-item v-else label="IP"
        ><el-input :model-value="classification.ip" disabled
      /></el-form-item>
      <el-form-item
        v-if="classificationRow && !bulkBanIps.length"
        :label="t('ipAreas.reviewContext')"
      >
        <div
          >{{ t('ipAreas.requestCount') }}: {{ formatCount(classificationRow.requestCount) }} ·
          {{ t('analytics.filters.site') }}:
          {{ classificationRow.siteNames?.join(', ') || '—' }}</div
        >
        <div
          >{{ t('ipAreas.lastVisit') }}:
          {{
            lastVisitLoading
              ? t('ipAreas.loadingVisit')
              : lastVisit
                ? new Date(lastVisit).toLocaleString()
                : t(`ipAreas.${lastVisitState}`)
          }}</div
        >
        <el-select
          v-if="classificationRow.sites?.length && !siteId && classificationRow.sites.length > 1"
          v-model="visitSiteId"
          :placeholder="t('analytics.selectSite')"
          @change="loadLastVisit"
        >
          <el-option
            v-for="site in classificationRow.sites"
            :key="site.id"
            :label="site.name"
            :value="site.id"
          />
        </el-select>
        <div
          >{{ t('ipAreas.tagsAndReason') }}:
          {{
            classificationRow.behaviorTags?.map((tag) => t('ipAreas.tags.' + tag)).join(', ') || '—'
          }}
          {{ classificationRow.reason || '' }}</div
        >
        <el-button v-if="canViewRequests" link type="primary" @click="openClassificationRequests">{{
          t('ipAreas.viewLogs')
        }}</el-button>
      </el-form-item>
      <el-form-item v-if="editClassification" :label="t('ipAreas.status')">
        <el-radio-group v-model="classification.status" :disabled="saving">
          <el-radio v-for="(_, status) in statusValues" :key="status" :value="status">
            {{ t('ipAreas.' + status) }}
          </el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item v-if="editClassification" :label="t('ipAreas.behaviorTags')">
        <el-select v-model="classification.behaviorTags" multiple clearable :disabled="saving">
          <el-option
            v-for="tag in behaviorTags"
            :key="tag"
            :label="t('ipAreas.tags.' + tag)"
            :value="tag"
          />
        </el-select>
      </el-form-item>
      <template v-if="canViewBans">
        <el-form-item :label="t('ipBan.targetServer')">
          <el-select
            v-model="classificationServerIds"
            multiple
            filterable
            remote
            :remote-method="loadBanServers"
            :loading="serverOptions.loading"
            :disabled="saving"
            :placeholder="t('source.selectServer')"
            :no-data-text="serverOptions.failed ? t('analytics.loadError') : undefined"
            @visible-change="(visible) => visible && loadBanServers()"
          >
            <el-option
              v-for="server in serverOptions.list"
              :key="server.id"
              :label="server.name"
              :value="server.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="classificationBanTargets.length" :label="t('ipAreas.nginxBlocked')">
          <div class="ip-ban-targets">
            <div v-for="target in classificationBanTargets" :key="target.id" class="ip-ban-target">
              <span>{{ serverOptions.name(target.id) }}</span>
              <el-text v-if="target.snapshot === null" type="warning" size="small">{{
                t('ipBan.noFile')
              }}</el-text>
              <el-text
                v-else-if="
                  target.snapshot && !bulkBanIps.length && target.snapshot.matchedCidrs?.length
                "
                type="warning"
                size="small"
              >
                {{ t('ipBan.cidrMatched', { cidrs: target.snapshot.matchedCidrs.join(', ') }) }}
              </el-text>
              <el-text
                v-else-if="
                  target.snapshot &&
                  !bulkBanIps.length &&
                  !target.snapshot.complete &&
                  !target.snapshot.ips.includes(classification.ip)
                "
                type="warning"
                size="small"
              >
                {{ t('ipBan.unknownRule') }}
              </el-text>
              <template v-else-if="target.snapshot && !bulkBanIps.length">
                <el-text size="small">
                  {{ t('ipBan.currentStatus') }}
                  {{
                    t(
                      target.snapshot.ips.includes(classification.ip)
                        ? 'ipAreas.blocked'
                        : 'ipAreas.notBlocked'
                    )
                  }}
                  <template
                    v-if="target.blocked !== target.snapshot.ips.includes(classification.ip)"
                  >
                    → {{ t(target.blocked ? 'ipBan.willBlock' : 'ipBan.willUnblock') }}
                  </template>
                </el-text>
                <el-button
                  v-if="canUpdateBans"
                  link
                  type="primary"
                  :disabled="saving"
                  @click="toggleBanTarget(target)"
                  >{{
                    t(
                      target.blocked !== target.snapshot.ips.includes(classification.ip)
                        ? 'ipBan.cancelAction'
                        : target.blocked
                          ? 'ipBan.unblockAction'
                          : 'ipBan.blockAction'
                    )
                  }}</el-button
                >
              </template>
              <el-text v-else-if="target.snapshot" size="small">
                {{
                  t(
                    !target.snapshot.complete
                      ? 'ipBan.unknownRule'
                      : targetIpsToAdd(target).length
                        ? 'ipBan.pendingWrite'
                        : 'ipAreas.blocked'
                  )
                }}
              </el-text>
              <Icon v-else icon="ep:loading" class="is-loading" />
              <div v-if="target.snapshot && bulkBanIps.length" class="ip-ban-bulk-summary">
                <div>{{
                  t('ipBan.bulkExact', {
                    ips:
                      bulkBanIps.filter((ip) => target.snapshot?.ips.includes(ip)).join(', ') || '—'
                  })
                }}</div>
                <div>{{
                  t('ipBan.bulkRanges', {
                    ips: Object.keys(target.matchedRanges || {}).join(', ') || '—'
                  })
                }}</div>
                <div>{{
                  t('ipBan.bulkNew', { ips: targetIpsToAdd(target).join(', ') || '—' })
                }}</div>
              </div>
              <el-button
                v-if="target.snapshot === null"
                link
                type="primary"
                :disabled="saving"
                @click="retryBanTarget(target)"
                >{{ t('analytics.retry') }}</el-button
              >
              <el-button
                v-if="target.outcome === 'written'"
                link
                type="primary"
                :disabled="saving"
                @click="confirmTargetReload(target)"
                >{{ t('ipBan.confirmReload') }}</el-button
              >
              <el-text
                v-if="target.outcome"
                :type="target.outcome === 'written' ? 'success' : 'danger'"
                size="small"
              >
                {{
                  t(
                    target.outcome === 'written' ? 'ipBan.serverWritten' : 'ipBan.serverUnconfirmed'
                  )
                }}
              </el-text>
              <el-button
                v-if="target.outcome === 'unconfirmed' && target.snapshot"
                link
                type="primary"
                :disabled="saving"
                @click="retryUnconfirmed(target)"
                >{{ t('ipBan.retryUnconfirmed') }}</el-button
              >
            </div>
          </div>
        </el-form-item>
        <p v-if="classificationBanTargets.some((target) => target.outcome)" class="ip-ban-hint">{{
          t('ipBan.outcomeSummary', {
            written: classificationBanTargets.filter((target) => target.outcome === 'written')
              .length,
            unconfirmed: classificationBanTargets.filter(
              (target) => target.outcome === 'unconfirmed'
            ).length
          })
        }}</p>
        <el-alert
          v-if="classificationBanTargets.some((target) => target.snapshot?.complete === false)"
          :title="t('ipBan.partialFile')"
          type="warning"
          :closable="false"
        />
        <p v-if="classificationBanEdits.length" class="ip-ban-hint">{{ t('ipBan.confirmHint') }}</p>
      </template>
      <el-form-item v-if="editClassification" :label="t('ipAreas.reason')"
        ><el-input
          v-model="classification.reason"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          :disabled="saving"
      /></el-form-item>
    </el-form>
    <template #footer>
      <el-button :disabled="saving" @click="classificationVisible = false">{{
        t('common.cancel')
      }}</el-button>
      <el-button
        type="primary"
        :loading="saving"
        :disabled="
          classificationBanLoading || (!editClassification && !classificationBanEdits.length)
        "
        @click="saveClassification"
        >{{ classificationSaveLabel }}</el-button
      >
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import * as api from '@/api/nginxlens/request'
import {
  changeIpBanWithVersion,
  confirmIpBanReload,
  getIpBanOverview,
  matchIpBanRanges
} from '@/api/nginxlens/request/ipBan'
import type { IpBanChange, IpBanSnapshot } from '@/api/nginxlens/request/ipBan'
import { formatCount } from '../analytics/formatCount'
import { behaviorTags, statusKey, statusValues, type StatusKey } from './ipAreaOptions'
import type { BanServerOptions } from './useIpAreaFilters'

const {
  canViewBans,
  canUpdateBans,
  canUpdate,
  canViewRequests,
  siteId,
  serverId,
  serverOptions,
  load
} = defineProps<{
  canViewBans: boolean
  canUpdateBans: boolean
  canUpdate: boolean
  canViewRequests: boolean
  siteId?: string
  serverId?: string
  serverOptions: BanServerOptions
  load: () => Promise<void>
}>()
const classificationServerIds = ref<string[]>([])
const loadBanServers = (name = '') => serverOptions.load(name, classificationServerIds.value)
const emit = defineEmits<{ openRequests: [row: api.IpAreaRow]; synced: [] }>()
const { t } = useI18n()
const message = useMessage()
const saving = ref(false)
const classificationVisible = ref(false)
const classificationRow = ref<api.IpAreaRow>()
const lastVisit = ref<number>()
const lastVisitLoading = ref(false)
const visitSiteId = ref('')
const lastVisitState = ref<'selectVisitSite' | 'detailsOff' | 'noSavedVisit' | 'visitUnavailable'>(
  'selectVisitSite'
)
let visitRequest = 0
type BanTarget = {
  id: string
  snapshot: IpBanSnapshot | null | undefined
  blocked: boolean
  outcome?: 'written' | 'unconfirmed'
  requestedBlocked?: boolean
  writtenVersion?: string
  matchedRanges?: Record<string, string[]>
}
const classificationBanTargets = ref<BanTarget[]>([])
const toggleBanTarget = (target: BanTarget) => {
  target.blocked = !target.blocked
  target.outcome = undefined
}
const bulkBanIps = ref<string[]>([])
const editClassification = computed(() => canUpdate && !bulkBanIps.value.length)
const classificationBanLoading = computed(() =>
  classificationBanTargets.value.some((target) => target.snapshot === undefined)
)
const classification = reactive<{
  behaviorTags: string[]
  ip: string
  status: StatusKey
  reason: string
}>({
  ip: '',
  status: 'unmarked',
  reason: '',
  behaviorTags: []
})
const targetIpsToAdd = (target: BanTarget) =>
  target.snapshot?.complete
    ? bulkBanIps.value.filter(
        (ip) => !target.snapshot?.ips.includes(ip) && !target.matchedRanges?.[ip]?.length
      )
    : []
const classificationBanEdits = computed<IpBanChange[]>(() =>
  canUpdateBans
    ? classificationBanTargets.value.flatMap((target) => {
        const { id, snapshot, blocked } = target
        if (!snapshot) return []
        const ips = bulkBanIps.value.length
          ? targetIpsToAdd(target)
          : blocked !== snapshot.ips.includes(classification.ip)
            ? [classification.ip]
            : []
        return ips.length ? [{ serverId: id, version: snapshot.version, ips, blocked }] : []
      })
    : []
)
const classificationSaveLabel = computed(() => {
  const edits = classificationBanEdits.value
  if (!edits.length) return t('common.save')
  if (edits.every((edit) => edit.blocked)) return t('ipBan.confirmBlock')
  if (edits.every((edit) => !edit.blocked)) return t('ipBan.confirmUnblock')
  return t('ipBan.confirmChanges')
})
const loadBanTarget = async (target: BanTarget) => {
  const ip = classification.ip
  const bulk = bulkBanIps.value.length > 0
  let snapshot = await getIpBanOverview(target.id, bulk ? undefined : ip).catch(() => null)
  if (snapshot && bulk) {
    try {
      const ranges = await matchIpBanRanges(target.id, bulkBanIps.value)
      if (ranges.version !== snapshot.version) snapshot = null
      else target.matchedRanges = ranges.matches
    } catch {
      snapshot = null
    }
  }
  target.snapshot = snapshot
  target.blocked = bulk || Boolean(snapshot?.ips.includes(ip))
  return snapshot
}
const retryBanTarget = async (target: BanTarget) => {
  target.snapshot = undefined
  await loadBanTarget(target)
}
const retryUnconfirmed = async (target: BanTarget) => {
  const desired = target.requestedBlocked ?? target.blocked
  target.snapshot = undefined
  const snapshot = await loadBanTarget(target)
  if (!snapshot) return
  target.blocked = desired
  target.outcome = undefined
  const alreadyApplied = bulkBanIps.value.length
    ? targetIpsToAdd(target).length === 0
    : snapshot.ips.includes(classification.ip) === desired
  message.info(t(alreadyApplied ? 'ipBan.recheckAlreadyApplied' : 'ipBan.recheckReady'))
}
const confirmTargetReload = async (target: BanTarget) => {
  if (!target.writtenVersion) return
  try {
    await message.confirm(
      t('ipBan.confirmVersionQuestion', {
        server: serverOptions.name(target.id),
        version: target.writtenVersion
      })
    )
  } catch {
    return
  }
  await confirmIpBanReload(target.id, target.writtenVersion)
  message.success(t('common.updateSuccess'))
  emit('synced')
}
watch([classificationVisible, classificationServerIds], ([open, ids]) => {
  const previous = new Map(classificationBanTargets.value.map((target) => [target.id, target]))
  classificationBanTargets.value =
    open && canViewBans
      ? ids.map((id) => previous.get(id) ?? { id, snapshot: undefined, blocked: false })
      : []
  for (const target of classificationBanTargets.value) {
    if (!previous.has(target.id)) void loadBanTarget(target)
  }
})
const openClassification = () => {
  classificationBanTargets.value = []
  classificationServerIds.value = serverId ? [serverId] : []
  classificationVisible.value = true
  if (canViewBans && !classificationServerIds.value.length) {
    const selection = classificationServerIds.value
    void loadBanServers().then((servers) => {
      if (
        servers?.length === 1 &&
        classificationVisible.value &&
        classificationServerIds.value === selection
      ) {
        classificationServerIds.value = [servers[0].id]
      }
    })
  }
}
const openBan = (ips: string[]) => {
  bulkBanIps.value = [...ips]
  openClassification()
}
const classify = (row: api.IpAreaRow) => {
  const { ip, isNormal, reason, behaviorTags } = row
  classificationRow.value = row
  visitSiteId.value = siteId || (row.sites?.length === 1 ? row.sites[0].id : '')
  void loadLastVisit()
  Object.assign(classification, {
    ip,
    status: statusKey(isNormal),
    reason: reason || '',
    behaviorTags: [...(behaviorTags ?? [])]
  })
  bulkBanIps.value = []
  openClassification()
}
const loadLastVisit = async () => {
  const current = ++visitRequest
  lastVisit.value = undefined
  const siteId = visitSiteId.value
  const ip = classificationRow.value?.ip
  lastVisitState.value = !canViewRequests
    ? 'visitUnavailable'
    : siteId
      ? 'noSavedVisit'
      : 'selectVisitSite'
  if (!ip) return
  lastVisitLoading.value = Boolean(siteId && canViewRequests)
  if (siteId && canViewRequests) {
    void api
      .getRequestPolicy()
      .then((policy) => {
        if (!policy.detailsEnabled) {
          if (current === visitRequest) lastVisitState.value = 'detailsOff'
          return null
        }
        return api.getRequestPage({ siteId, clientIp: ip, pageNo: 1, pageSize: 1 })
      })
      .then((result) => {
        if (current === visitRequest) lastVisit.value = result?.list[0]?.timestampEpochMillis
      })
      .catch(() => {
        if (current === visitRequest) lastVisitState.value = 'visitUnavailable'
      })
      .finally(() => {
        if (current === visitRequest) lastVisitLoading.value = false
      })
  }
}
const openClassificationRequests = () => {
  if (!classificationRow.value) return
  classificationVisible.value = false
  emit('openRequests', classificationRow.value)
}
const saveClassification = async () => {
  if (saving.value || classificationBanLoading.value) return
  const edits = classificationBanEdits.value
  if (!editClassification.value && !edits.length) return
  saving.value = true
  try {
    const targets = classificationBanTargets.value
    const outcomes = await Promise.allSettled(edits.map(changeIpBanWithVersion))
    const byId = new Map(edits.map((edit, index) => [edit.serverId, outcomes[index]]))
    const changedTargets = targets.filter((target) => byId.has(target.id))
    for (const target of changedTargets) {
      const outcome = byId.get(target.id)
      target.requestedBlocked = edits.find((edit) => edit.serverId === target.id)?.blocked
      target.outcome =
        outcome?.status === 'fulfilled' && Boolean(outcome.value) ? 'written' : 'unconfirmed'
      target.writtenVersion = outcome?.status === 'fulfilled' ? outcome.value : undefined
    }
    const written = changedTargets.some((target) => target.outcome === 'written')
    const incomplete =
      changedTargets.some((target) => target.outcome === 'unconfirmed') ||
      Boolean(bulkBanIps.value.length && targets.some((target) => !target.snapshot))
    if (written) message.success(t('ipBan.written'))
    if (incomplete) {
      await Promise.all([...changedTargets.map(loadBanTarget), load()])
      return
    }
    if (editClassification.value) {
      const saved = await api
        .classifyIp({
          ip: classification.ip,
          isNormal: statusValues[classification.status],
          reason: classification.reason,
          behaviorTags: classification.behaviorTags
        })
        .catch(() => false)
      if (!saved) {
        if (written) await Promise.all([...changedTargets.map(loadBanTarget), load()])
        return
      }
    }
    if (!written) message.success(t('common.updateSuccess'))
    if (changedTargets.length) {
      await Promise.all([...changedTargets.map(loadBanTarget), load()])
    } else {
      classificationVisible.value = false
      await load()
    }
  } finally {
    saving.value = false
  }
}
defineExpose({ classify, openBan })
</script>

<style scoped>
.ip-ban-targets {
  display: grid;
  width: 100%;
  max-height: 190px;
  overflow: auto;
}

.ip-ban-target {
  display: flex;
  flex-wrap: wrap;
  column-gap: 12px;
  align-items: center;
  overflow-wrap: anywhere;
}

.ip-ban-bulk-summary {
  flex-basis: 100%;
  font-size: 12px;
  line-height: 1.6;
  overflow-wrap: anywhere;
}

.ip-ban-addresses {
  max-height: 90px;
  overflow: auto;
  overflow-wrap: anywhere;
}

.ip-ban-hint {
  margin: 8px 0;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}
</style>
