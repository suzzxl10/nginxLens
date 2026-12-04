<template>
  <section class="ip-page">
    <header class="ip-heading">
      <h1><Icon icon="ep:location" aria-hidden="true" />{{ t('ipAreas.title') }}</h1>
      <div class="ip-actions">
        <el-button v-if="canViewBans" :disabled="!query.banServerId" @click="openBanPanel">
          {{ t('ipBan.title') }}
        </el-button>
        <el-button
          v-hasPermi="['nginxlens:settings:query']"
          :disabled="loading"
          :loading="exporting"
          @click="exportExcel"
          >{{ t('ipAreas.export') }}</el-button
        >
        <el-button
          v-hasPermi="['nginxlens:settings:update']"
          :loading="importing"
          @click="fileInput?.click()"
          >{{ t('ipAreas.import') }}</el-button
        >
        <el-button v-hasPermi="['nginxlens:settings:update']" type="primary" @click="add"
          ><Icon icon="ep:plus" />{{ t('ipAreas.add') }}</el-button
        >
        <input ref="fileInput" type="file" accept=".xlsx,.xls" hidden @change="importExcel" />
      </div>
    </header>
    <el-form class="ip-search ip-surface" label-position="top" @submit.prevent="search">
      <el-form-item label="IP">
        <el-input v-model="query.ip" clearable placeholder="IPv4 / IPv6">
          <template #prefix><Icon icon="ep:search" /></template>
        </el-input>
      </el-form-item>
      <el-form-item :label="t('analytics.filters.site')">
        <el-select
          v-model="query.siteId"
          clearable
          filterable
          remote
          :placeholder="t('ipAreas.allSites')"
          :loading="sitesLoading"
          :remote-method="loadSites"
          :no-data-text="sitesFailed ? t('analytics.loadError') : undefined"
          @visible-change="(visible) => visible && loadSites()"
        >
          <el-option v-for="site in sites" :key="site.id" :label="site.name" :value="site.id" />
        </el-select>
      </el-form-item>
      <el-form-item
        v-show="moreFiltersVisible"
        class="ip-request-range ip-advanced"
        :label="t('ipAreas.requestCount')"
      >
        <div class="ip-request-bounds">
          <el-input
            v-model="query.requestCount"
            :aria-label="t('ipAreas.minRequestCount')"
            :placeholder="t('ipAreas.minRequestCount')"
            inputmode="numeric"
            pattern="[0-9]{1,19}"
            clearable
          />
          <span aria-hidden="true">–</span>
          <el-input
            v-model="query.maxRequestCount"
            :aria-label="t('ipAreas.maxRequestCount')"
            :placeholder="t('ipAreas.maxRequestCount')"
            inputmode="numeric"
            pattern="[0-9]{1,19}"
            clearable
          />
        </div>
      </el-form-item>
      <el-form-item v-show="moreFiltersVisible" class="ip-advanced" :label="t('ipAreas.status')">
        <el-select v-model="query.status" clearable :placeholder="t('ipAreas.allStatuses')">
          <el-option
            v-for="status in ['normal', 'general', 'abnormal', 'unmarked']"
            :key="status"
            :label="t('ipAreas.' + status)"
            :value="status"
          />
        </el-select>
      </el-form-item>
      <el-form-item
        v-show="moreFiltersVisible"
        class="ip-advanced"
        :label="t('ipAreas.behaviorTags')"
      >
        <el-select v-model="query.behaviorTag" clearable :placeholder="t('ipAreas.allTags')">
          <el-option
            v-for="tag in behaviorTags"
            :key="tag"
            :label="t('ipAreas.tags.' + tag)"
            :value="tag"
          />
        </el-select>
      </el-form-item>
      <el-form-item v-show="moreFiltersVisible" class="ip-advanced" :label="t('ipAreas.reason')">
        <el-input v-model="query.reason" maxlength="500" clearable />
      </el-form-item>
      <el-form-item
        v-if="canViewBans"
        v-show="moreFiltersVisible"
        class="ip-advanced"
        :label="t('ipBan.legacyBlocked')"
      >
        <el-select v-model="query.legacyBlocked" clearable :placeholder="t('ipAreas.allStatuses')">
          <el-option :label="t('ipBan.legacyBlocked')" :value="true" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="canViewBans" :label="t('ipBan.targetServer')">
        <el-select
          v-model="query.banServerId"
          clearable
          filterable
          remote
          :placeholder="t('analytics.allServers')"
          :loading="banServersLoading"
          :remote-method="loadBanServers"
          :no-data-text="banServersFailed ? t('analytics.loadError') : undefined"
          @visible-change="(visible) => visible && loadBanServers()"
        >
          <el-option
            v-for="server in banServers"
            :key="server.id"
            :label="server.name"
            :value="server.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item v-if="canViewBans" :label="t('ipAreas.nginxBlocked')">
        <el-select v-model="query.blocked" clearable :placeholder="t('ipAreas.allBanStatuses')">
          <el-option :label="t('ipAreas.blocked')" :value="true" />
          <el-option :label="t('ipAreas.notBlocked')" :value="false" />
        </el-select>
        <span class="ip-ban-filter-hint">{{ t('ipBan.databaseFilterHint') }}</span>
      </el-form-item>
      <el-form-item v-if="canViewBans" :label="t('ipBan.region')">
        <el-select v-model="query.region" clearable :placeholder="t('ipBan.allRegions')">
          <el-option :label="t('ipBan.foreign')" value="foreign" />
          <el-option :label="t('ipBan.unknown')" value="unknown" />
        </el-select>
      </el-form-item>
      <div class="ip-actions ip-search-actions">
        <el-button type="primary" native-type="submit" :loading="loading">{{
          t('common.query')
        }}</el-button>
        <el-button @click="resetSearch">{{ t('common.reset') }}</el-button>
        <el-button
          :aria-expanded="moreFiltersVisible"
          @click="moreFiltersVisible = !moreFiltersVisible"
        >
          {{ t(moreFiltersVisible ? 'ipAreas.hideFilters' : 'ipAreas.moreFilters')
          }}<template v-if="advancedFilterCount">（{{ advancedFilterCount }}）</template>
          <Icon :icon="moreFiltersVisible ? 'ep:arrow-up' : 'ep:arrow-down'" />
        </el-button>
      </div>
    </el-form>
    <section class="ip-results ip-surface">
      <div v-if="canViewBans" class="ip-sync-status" role="status">
        <span v-if="syncStatesFailed">{{ t('ipBan.syncFailed') }}</span>
        <span v-else-if="!syncStates.length">{{ t('ipBan.noSyncServers') }}</span>
        <span v-for="server in syncStates" :key="server.serverId">
          {{ server.name }} ·
          {{
            t(
              server.readable && server.reportedAt && syncClock - server.reportedAt < 20000
                ? 'ipBan.syncOnline'
                : 'ipBan.syncOffline'
            )
          }}
          <template v-if="server.syncedAt">
            · {{ t('ipBan.lastSync') }} {{ new Date(server.syncedAt).toLocaleString() }}</template
          >
          <template v-if="server.complete === false"> · {{ t('ipBan.syncPartial') }}</template>
          <template v-if="server.error"> · {{ t('ipBan.errors.' + server.error) }}</template>
          <template v-if="server.version && server.syncedAt">
            ·
            {{
              t(
                server.version === server.confirmedVersion
                  ? 'ipBan.reloadConfirmed'
                  : 'ipBan.reloadPending'
              )
            }}
            <el-button
              v-if="canUpdateBans && server.version !== server.confirmedVersion && server.readable"
              link
              type="primary"
              @click="confirmReload(server)"
              >{{ t('ipBan.confirmReload') }}</el-button
            >
          </template>
        </span>
      </div>
      <header class="ip-results-header">
        <h2>{{ t('ipAreas.records') }}</h2>
        <div v-if="canUpdate || canUpdateBans" class="ip-actions">
          <el-button
            v-if="canUpdate && canUpdateBans"
            size="small"
            :disabled="!selectedIps.length || loading || failed"
            @click="clearLegacyMarks"
          >
            {{ t('ipBan.clearLegacy') }}
          </el-button>
          <el-button
            v-if="canUpdateBans"
            size="small"
            type="danger"
            plain
            :disabled="!selectedIps.length || loading || failed"
            @click="openBulkBan"
          >
            {{ t('ipBan.block') }}
          </el-button>
          <el-button
            v-show="canUpdate"
            v-for="action in batchActions"
            :key="action"
            size="small"
            :disabled="failed || loading || batchSaving || !selectedIps.length"
            @click="openBatch(action)"
          >
            {{ t('ipAreas.' + action)
            }}<span v-if="selectedIps.length">（{{ selectedIps.length }}）</span>
          </el-button>
        </div>
      </header>
      <div v-if="failed" class="ip-error" role="alert">
        {{ t('analytics.loadError') }}
        <el-button link type="primary" @click="load">{{ t('analytics.retry') }}</el-button>
      </div>
      <el-table
        v-else
        v-loading="loading"
        :data="rows"
        row-key="ip"
        @selection-change="(items) => (selectedIps = items.map((item: api.IpAreaRow) => item.ip))"
      >
        <el-table-column v-if="canUpdate || canUpdateBans" type="selection" width="44" />
        <el-table-column label="IP" min-width="176">
          <template #default="{ row }"
            ><div class="ip-address">
              <el-button
                v-if="canViewRequests"
                type="primary"
                link
                class="ip-request-link"
                @click="openRequests(row as api.IpAreaRow)"
                ><code>{{ row.ip }}</code></el-button
              >
              <code v-else>{{ row.ip }}</code>
              <CopyValueButton :value="row.ip" /></div
          ></template>
        </el-table-column>
        <el-table-column :label="t('ipAreas.area')" min-width="180">
          <template #default="{ row }"
            ><strong>{{ row.country || '—' }}</strong
            ><div v-if="row.area && row.area !== row.country" class="ip-secondary">{{
              row.area
            }}</div></template
          >
        </el-table-column>
        <el-table-column :label="t('analytics.filters.site')" min-width="145" show-overflow-tooltip>
          <template #default="{ row }">{{ row.siteNames?.join(', ') || '—' }}</template>
        </el-table-column>
        <el-table-column :label="t('ipAreas.requestCount')" min-width="106" align="right">
          <template #default="{ row }"
            ><span class="ip-count">{{ formatCount(row.requestCount) }}</span></template
          >
        </el-table-column>
        <el-table-column :label="t('ipAreas.status')" min-width="125">
          <template #default="{ row }">
            <div class="ip-tags">
              <IpStatusTag :status="row.isNormal" />
              <el-tag
                v-if="hasExactBan(row.banStatuses)"
                size="small"
                type="danger"
                :title="formatBanStatuses(row.banStatuses)"
              >
                {{ t('ipBan.inBlacklist') }}
              </el-tag>
              <el-tag
                v-if="hasCidrBan(row.banStatuses)"
                size="small"
                type="warning"
                :title="formatBanStatuses(row.banStatuses)"
              >
                {{ t('ipBan.cidrMatchTag') }}
              </el-tag>
              <el-tag
                v-if="row.legacyBlocked"
                size="small"
                type="warning"
                :title="t('ipBan.legacyHint')"
              >
                {{ t('ipBan.legacyBlocked') }}
              </el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column :label="t('ipAreas.tagsAndReason')" min-width="200">
          <template #default="{ row }">
            <div v-if="row.behaviorTags?.length" class="ip-tags">
              <el-tag v-for="tag in row.behaviorTags" :key="tag" size="small" type="warning">{{
                t('ipAreas.tags.' + tag)
              }}</el-tag>
            </div>
            <el-popover v-if="row.reason" trigger="click" placement="top" width="min(360px, 85vw)">
              <div class="ip-reason-content">{{ row.reason }}</div>
              <template #reference
                ><button type="button" class="ip-reason">{{ row.reason }}</button></template
              >
            </el-popover>
            <span v-if="!row.behaviorTags?.length && !row.reason" class="ip-secondary">—</span>
          </template>
        </el-table-column>
        <el-table-column
          v-if="canUpdate || canUpdateBans"
          :label="t('table.action')"
          min-width="150"
        >
          <template #default="{ row }">
            <el-button
              v-if="canUpdate"
              link
              type="primary"
              @click="edit(row.ip, row.country, row.area)"
              >{{ t('action.edit') }}</el-button
            >
            <el-button link type="primary" @click="classify(row as api.IpAreaRow)">{{
              t('ipAreas.classify')
            }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!failed && total" class="ip-pagination"
        ><Pagination
          v-model:page="query.pageNo"
          v-model:limit="query.pageSize"
          :total="total"
          @pagination="load"
      /></div>
    </section>
    <Dialog
      v-model="visible"
      :title="t(creating ? 'ipAreas.add' : 'ipAreas.edit')"
      width="min(520px, calc(100vw - 32px))"
      :close-on-click-modal="false"
    >
      <el-form class="ip-edit" label-position="top" @submit.prevent="save">
        <el-form-item label="IP" required
          ><el-input v-model="form.ip" :disabled="!creating" maxlength="45"
        /></el-form-item>
        <el-form-item :label="t('ipAreas.country')" required
          ><el-input v-model="form.country" maxlength="80"
        /></el-form-item>
        <el-form-item class="ip-full" :label="t('ipAreas.area')" required
          ><el-input v-model="form.area" maxlength="256"
        /></el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="saving" @click="visible = false">{{ t('common.cancel') }}</el-button>
        <el-button
          type="primary"
          :loading="saving"
          :disabled="!form.ip.trim() || !form.country.trim() || !form.area.trim()"
          @click="save"
        >
          {{ t('common.save') }}
        </el-button>
      </template>
    </Dialog>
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
              :loading="banServersLoading"
              :disabled="saving"
              :placeholder="t('source.selectServer')"
              :no-data-text="banServersFailed ? t('analytics.loadError') : undefined"
              @visible-change="(visible) => visible && loadBanServers()"
            >
              <el-option
                v-for="server in banServers"
                :key="server.id"
                :label="server.name"
                :value="server.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item v-if="classificationBanTargets.length" :label="t('ipAreas.nginxBlocked')">
            <div class="ip-ban-targets">
              <div
                v-for="target in classificationBanTargets"
                :key="target.id"
                class="ip-ban-target"
              >
                <span>{{ banServerName(target.id) }}</span>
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
                      targetIpsToAdd(target.snapshot).length
                        ? 'ipBan.pendingWrite'
                        : 'ipAreas.blocked'
                    )
                  }}
                </el-text>
                <Icon v-else icon="ep:loading" class="is-loading" />
                <el-text
                  v-if="target.outcome"
                  :type="target.outcome === 'written' ? 'success' : 'danger'"
                  size="small"
                >
                  {{
                    t(
                      target.outcome === 'written'
                        ? 'ipBan.serverWritten'
                        : 'ipBan.serverUnconfirmed'
                    )
                  }}
                </el-text>
              </div>
            </div>
          </el-form-item>
          <el-alert
            v-if="classificationBanTargets.some((target) => target.snapshot?.complete === false)"
            :title="t('ipBan.partialFile')"
            type="warning"
            :closable="false"
          />
          <p v-if="classificationBanEdits.length" class="ip-ban-hint">{{
            t('ipBan.confirmHint')
          }}</p>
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
    <Dialog
      v-model="batchVisible"
      :title="t('ipAreas.' + batchAction)"
      width="min(520px, calc(100vw - 32px))"
      :close-on-click-modal="false"
      :close-on-press-escape="!batchSaving"
      :show-close="!batchSaving"
    >
      <el-form label-position="top" @submit.prevent="saveBatch">
        <el-form-item :label="t('ipAreas.' + batchAction + 'Count', { count: batchIps.length })">
          <el-radio-group
            v-if="batchAction === 'batchStatus'"
            v-model="batchStatus"
            :disabled="batchSaving"
          >
            <el-radio v-for="(_, status) in statusValues" :key="status" :value="status">
              {{ t('ipAreas.' + status) }}
            </el-radio>
          </el-radio-group>
          <el-select v-else v-model="batchTags" multiple clearable :disabled="batchSaving">
            <el-option
              v-for="tag in behaviorTags"
              :key="tag"
              :label="t('ipAreas.tags.' + tag)"
              :value="tag"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="batchSaving" @click="batchVisible = false">{{
          t('common.cancel')
        }}</el-button>
        <el-button
          type="primary"
          :disabled="!canSaveBatch"
          :loading="batchSaving"
          @click="saveBatch"
        >
          {{ t('common.save') }}
        </el-button>
      </template>
    </Dialog>
    <Dialog
      v-model="requestSiteVisible"
      :title="t('analytics.request.title')"
      width="min(400px, calc(100vw - 32px))"
    >
      <el-form label-position="top" @submit.prevent="confirmRequestSite">
        <el-form-item label="IP"
          ><code>{{ requestIp }}</code></el-form-item
        >
        <el-form-item :label="t('analytics.filters.site')">
          <el-select
            v-model="requestSiteId"
            filterable
            :remote="!visitedSites.length"
            :remote-method="loadSites"
            :loading="!visitedSites.length && sitesLoading"
            :placeholder="t('analytics.selectSite')"
            :no-data-text="
              !visitedSites.length && sitesFailed ? t('analytics.loadError') : undefined
            "
            @visible-change="(visible) => visible && !visitedSites.length && loadSites()"
          >
            <el-option
              v-for="site in visitedSites.length ? visitedSites : sites"
              :key="site.id"
              :label="site.name"
              :value="site.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="requestSiteVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :disabled="!requestSiteId" @click="confirmRequestSite">{{
          t('common.query')
        }}</el-button>
      </template>
    </Dialog>
    <IpBanPanel
      v-if="canViewBans"
      v-model="banPanelVisible"
      :server-id="banPanelServerId"
      :server-name="banPanelServerName"
      :can-update="canUpdateBans"
      @changed="load"
    />
  </section>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import * as api from '@/api/nginxlens/request'
import {
  changeIpBan,
  confirmIpBanReload,
  getIpBanOverview,
  getIpBanServers,
  getIpBanSyncStatus
} from '@/api/nginxlens/request/ipBan'
import type { IpBanChange, IpBanSnapshot, IpBanSyncState } from '@/api/nginxlens/request/ipBan'
import { formatCount } from '../analytics/formatCount'
import download from '@/utils/download'
import CopyValueButton from '../analytics/components/CopyValueButton.vue'
import IpStatusTag from './IpStatusTag.vue'
import IpBanPanel from './IpBanPanel.vue'
import { hasPermission } from '@/directives/permission/hasPermi'

defineOptions({ name: 'NginxLensIpAreas' })
const { t } = useI18n()
const message = useMessage()
const route = useRoute()
const router = useRouter()
const canUpdate = hasPermission(['nginxlens:settings:update'])
const canUpdateBans = hasPermission(['nginxlens:ip-ban:update'])
const canViewBans = canUpdateBans || hasPermission(['nginxlens:ip-ban:query'])
const formatBanStatuses = (statuses: NonNullable<api.IpAreaRow['banStatuses']>) =>
  statuses
    .map(({ serverName, matchedCidr }) =>
      matchedCidr ? `${serverName}: ${matchedCidr}` : serverName
    )
    .join('\n')
const hasExactBan = (statuses: api.IpAreaRow['banStatuses']) =>
  statuses?.some((status) => !status.matchedCidr)
const hasCidrBan = (statuses: api.IpAreaRow['banStatuses']) =>
  statuses?.some((status) => Boolean(status.matchedCidr))
const canViewRequests =
  hasPermission(['nginxlens:request:query']) &&
  router.getRoutes().some((route) => route.path === '/nginxlens/request')
const statusValues = { unmarked: null, normal: 1, general: 2, abnormal: 0 } as const
type StatusKey = keyof typeof statusValues
const selectedIps = ref<string[]>([])
const batchIps = ref<string[]>([])
const batchActions = ['batchStatus', 'batchTags'] as const
const batchAction = ref<(typeof batchActions)[number]>('batchTags')
const batchStatus = ref<StatusKey>()
const batchTags = ref<string[]>([])
const batchVisible = ref(false)
const batchSaving = ref(false)
const canSaveBatch = computed(() =>
  batchAction.value === 'batchStatus' ? batchStatus.value !== undefined : batchTags.value.length > 0
)
const openBatch = (action: (typeof batchActions)[number]) => {
  batchAction.value = action
  batchIps.value = [...selectedIps.value]
  batchStatus.value = undefined
  batchTags.value = []
  batchVisible.value = true
}
const saveBatch = async () => {
  if (!canUpdate || batchSaving.value || !canSaveBatch.value || !batchIps.value.length) return
  batchSaving.value = true
  try {
    if (batchAction.value === 'batchStatus' && batchStatus.value !== undefined) {
      await api.setIpStatuses({ ips: batchIps.value, isNormal: statusValues[batchStatus.value] })
    } else {
      await api.addIpBehaviorTags({ ips: batchIps.value, behaviorTags: batchTags.value })
    }
    batchVisible.value = false
    message.success(t('common.updateSuccess'))
    await load()
  } finally {
    batchSaving.value = false
  }
}
const query = reactive<{
  ip: string
  siteId?: string
  banServerId?: string
  blocked?: boolean
  legacyBlocked?: boolean
  region?: 'foreign' | 'unknown'
  requestCount: string
  maxRequestCount: string
  reason: string
  behaviorTag?: string
  status: 'normal' | 'abnormal' | 'general' | 'unmarked' | ''
  pageNo: number
  pageSize: number
}>({
  ip: '',
  requestCount: '',
  maxRequestCount: '',
  reason: '',
  status: '',
  pageNo: 1,
  pageSize: 50
})
const moreFiltersVisible = ref(false)
const advancedFilterCount = computed(
  () =>
    Number(Boolean(query.requestCount.trim() || query.maxRequestCount.trim())) +
    Number(Boolean(query.legacyBlocked)) +
    Number(Boolean(query.status)) +
    Number(Boolean(query.behaviorTag)) +
    Number(Boolean(query.reason.trim()))
)
const filters = () => ({
  ip: query.ip.trim() || undefined,
  siteId: query.siteId || undefined,
  region: query.region || undefined,
  banServerId: query.banServerId || undefined,
  blocked: typeof query.blocked === 'boolean' ? query.blocked : undefined,
  legacyBlocked: query.legacyBlocked || undefined,
  requestCount: query.requestCount.trim() || undefined,
  maxRequestCount: query.maxRequestCount.trim() || undefined,
  reason: query.reason.trim() || undefined,
  status: query.status || undefined,
  behaviorTag: query.behaviorTag || undefined
})
const sites = ref<Awaited<ReturnType<typeof api.getIpAreaSites>>>([])
const sitesLoading = ref(false)
const sitesFailed = ref(false)
const requestSiteVisible = ref(false)
const requestSiteId = ref('')
const requestIp = ref('')
const visitedSites = ref<api.IpAreaSite[]>([])
let siteRequest = 0
const loadSites = async (name = '') => {
  const current = ++siteRequest
  sitesLoading.value = true
  sitesFailed.value = false
  try {
    const result = await api.getIpAreaSites({ pageNo: 1, pageSize: 50, name: name.trim() })
    if (current !== siteRequest) return
    const selected = sites.value.filter(
      (site) =>
        (site.id === query.siteId || site.id === requestSiteId.value) &&
        !result.some((option) => option.id === site.id)
    )
    sites.value = [...selected, ...result]
  } catch {
    if (current === siteRequest) sitesFailed.value = true
  } finally {
    if (current === siteRequest) sitesLoading.value = false
  }
}
const appliedFilters = ref(filters())
const syncStates = ref<IpBanSyncState[]>([])
const syncStatesFailed = ref(false)
const syncClock = ref(Date.now())
let syncRequest = 0
const loadSyncStates = async () => {
  if (!canViewBans) return
  const current = ++syncRequest
  try {
    const states = await getIpBanSyncStatus(appliedFilters.value.banServerId)
    if (current !== syncRequest) return
    syncStates.value = states
    syncStatesFailed.value = false
    syncClock.value = Date.now()
  } catch {
    if (current === syncRequest) syncStatesFailed.value = true
  }
}
const confirmReload = async (server: IpBanSyncState) => {
  if (!server.version) return
  try {
    await message.confirm(t('ipBan.confirmReloadQuestion', { server: server.name }))
  } catch {
    return
  }
  await confirmIpBanReload(server.serverId, server.version)
  message.success(t('common.updateSuccess'))
  await loadSyncStates()
}
let syncTimer: ReturnType<typeof setInterval> | undefined
onMounted(() => {
  void loadSyncStates()
  syncTimer = setInterval(() => void loadSyncStates(), 10000)
})
onBeforeUnmount(() => clearInterval(syncTimer))
const banServers = ref<Awaited<ReturnType<typeof getIpBanServers>>>([])
const banServersLoading = ref(false)
const banServersFailed = ref(false)
const classificationServerIds = ref<string[]>([])
let banServerRequest = 0
const loadBanServers = async (name = '') => {
  const current = ++banServerRequest
  banServersLoading.value = true
  banServersFailed.value = false
  try {
    const result = await getIpBanServers({ pageNo: 1, pageSize: 50, name: name.trim() })
    if (current !== banServerRequest) return
    const selected = banServers.value.filter(
      (server) =>
        (server.id === query.banServerId || classificationServerIds.value.includes(server.id)) &&
        !result.some((option) => option.id === server.id)
    )
    banServers.value = [...selected, ...result]
    return result
  } catch {
    if (current === banServerRequest) banServersFailed.value = true
  } finally {
    if (current === banServerRequest) banServersLoading.value = false
  }
}
const banPanelVisible = ref(false)
const banPanelServerId = ref('')
const banPanelServerName = ref('')
const banServerName = (id: string) =>
  banServers.value.find((server) => server.id === id)?.name || id
const openBanPanel = () => {
  const serverId = query.banServerId
  if (!serverId) return
  banPanelServerId.value = serverId
  banPanelServerName.value = banServerName(serverId)
  banPanelVisible.value = true
}
const goToRequests = (ip: string, siteId: string) =>
  router.push({ path: '/nginxlens/request', query: { siteId, ip } })
const openRequests = (row: api.IpAreaRow) => {
  const options = row.sites ?? []
  const siteId = appliedFilters.value.siteId || (options.length === 1 ? options[0].id : '')
  if (siteId) {
    void goToRequests(row.ip, siteId)
    return
  }
  requestIp.value = row.ip
  visitedSites.value = options
  requestSiteId.value = ''
  requestSiteVisible.value = true
}
const confirmRequestSite = () => {
  if (!requestSiteId.value) return
  requestSiteVisible.value = false
  void goToRequests(requestIp.value, requestSiteId.value)
}
const rows = ref<api.IpAreaRow[]>([])
const total = ref(0)
const loading = ref(false)
const failed = ref(false)
const visible = ref(false)
const creating = ref(false)
const saving = ref(false)
const exporting = ref(false)
const importing = ref(false)
const fileInput = ref<HTMLInputElement>()
const form = reactive({ ip: '', country: '', area: '' })
const classificationVisible = ref(false)
type BanTarget = {
  id: string
  snapshot: IpBanSnapshot | null | undefined
  blocked: boolean
  outcome?: 'written' | 'unconfirmed'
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
const behaviorTags = [
  'malicious_crawler',
  'brute_force',
  'vulnerability_scan',
  'sensitive_path',
  'request_flood',
  'other'
]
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
let version = 0
const queryPage = () =>
  api.getIpAreaPage({
    ...appliedFilters.value,
    pageNo: query.pageNo,
    pageSize: query.pageSize,
    includeBanStatus: canViewBans || undefined
  })
const load = async () => {
  void loadSyncStates()
  const current = ++version
  loading.value = true
  try {
    const result = await queryPage()
    if (current !== version) return
    selectedIps.value = []
    rows.value = result.list
    total.value = result.total
    failed.value = false
  } catch {
    if (current === version) failed.value = true
  } finally {
    if (current === version) loading.value = false
  }
}
const applySearch = () => {
  query.pageNo = 1
  appliedFilters.value = filters()
  void load()
}
const search = () => {
  const min = query.requestCount.trim()
  const max = query.maxRequestCount.trim()
  if (
    [min, max].some(
      (value) => value && (!/^\d{1,19}$/.test(value) || BigInt(value) > 9223372036854775807n)
    )
  ) {
    message.warning(t('ipAreas.invalidRequestCount'))
    return
  }
  if (min && max && BigInt(min) > BigInt(max)) {
    message.warning(t('ipAreas.invalidRequestCountRange'))
    return
  }
  if (route.query.ip !== undefined) {
    const { ip: _ip, ...nextQuery } = route.query
    void router.replace({ query: nextQuery, hash: route.hash })
  }
  applySearch()
}
const resetSearch = () => {
  Object.assign(query, {
    ip: '',
    siteId: undefined,
    banServerId: undefined,
    blocked: undefined,
    legacyBlocked: undefined,
    region: undefined,
    requestCount: '',
    maxRequestCount: '',
    status: '',
    behaviorTag: undefined,
    reason: ''
  })
  search()
}
const exportExcel = async () => {
  exporting.value = true
  try {
    download.excel(await api.exportIpAreas(appliedFilters.value), 'ip-areas.xlsx')
  } finally {
    exporting.value = false
  }
}
const clearLegacyMarks = async () => {
  if (!selectedIps.value.length || selectedIps.value.length > 100) {
    message.warning(t('ipBan.noChange'))
    return
  }
  try {
    await message.confirm(t('ipBan.clearLegacyConfirm', { count: selectedIps.value.length }))
  } catch {
    return
  }
  await api.clearLegacyMarks(selectedIps.value)
  message.success(t('common.updateSuccess'))
  await load()
}
const importExcel = async (event: Event) => {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file || importing.value) return
  importing.value = true
  try {
    await api.importIpAreas(file)
    message.success(t('ipAreas.importSuccess'))
    await load()
  } finally {
    input.value = ''
    importing.value = false
  }
}
const add = () => {
  creating.value = true
  Object.assign(form, { ip: '', country: '', area: '' })
  visible.value = true
}
const edit = (ip: string, country: string, area: string) => {
  creating.value = false
  Object.assign(form, { ip, country, area })
  visible.value = true
}
const statusKey = (value: api.IpAreaRow['isNormal']) =>
  value === null ? 'unmarked' : value === 2 ? 'general' : value === 1 ? 'normal' : 'abnormal'
const targetIpsToAdd = (snapshot: IpBanSnapshot) =>
  bulkBanIps.value.filter((ip) => !snapshot.ips.includes(ip))
const classificationBanEdits = computed<IpBanChange[]>(() =>
  canUpdateBans
    ? classificationBanTargets.value.flatMap(({ id, snapshot, blocked }) => {
        if (!snapshot) return []
        const ips = bulkBanIps.value.length
          ? targetIpsToAdd(snapshot)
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
  const snapshot = await getIpBanOverview(target.id, bulk ? undefined : ip).catch(() => null)
  target.snapshot = snapshot
  target.blocked = bulk || Boolean(snapshot?.ips.includes(ip))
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
  classificationServerIds.value = query.banServerId ? [query.banServerId] : []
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
const openBulkBan = () => {
  if (selectedIps.value.length > 100) {
    message.warning(t('ipBan.noChange'))
    return
  }
  bulkBanIps.value = [...selectedIps.value]
  openClassification()
}
const classify = ({ ip, isNormal, reason, behaviorTags }: api.IpAreaRow) => {
  Object.assign(classification, {
    ip,
    status: statusKey(isNormal),
    reason: reason || '',
    behaviorTags: [...(behaviorTags ?? [])]
  })
  bulkBanIps.value = []
  openClassification()
}
const saveClassification = async () => {
  if (saving.value || classificationBanLoading.value) return
  const edits = classificationBanEdits.value
  if (!editClassification.value && !edits.length) return
  saving.value = true
  try {
    const targets = classificationBanTargets.value
    const outcomes = await Promise.allSettled(edits.map(changeIpBan))
    const byId = new Map(edits.map((edit, index) => [edit.serverId, outcomes[index]]))
    const changedTargets = targets.filter((target) => byId.has(target.id))
    for (const target of changedTargets) {
      const outcome = byId.get(target.id)
      target.outcome =
        outcome?.status === 'fulfilled' && outcome.value === true ? 'written' : 'unconfirmed'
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
const save = async () => {
  if (saving.value || !form.ip.trim() || !form.country.trim() || !form.area.trim()) return
  saving.value = true
  try {
    const data = { ip: form.ip.trim(), country: form.country.trim(), area: form.area.trim() }
    if (creating.value) await api.createIpArea(data)
    else await api.saveIpArea(data)
    message.success(t(creating.value ? 'common.createSuccess' : 'common.updateSuccess'))
    visible.value = false
    await load()
  } finally {
    saving.value = false
  }
}
watch(
  [() => route.path === '/nginxlens/ip-areas', () => route.query.ip],
  ([active, ip], [wasActive]) => {
    if (!active) return
    if (typeof ip === 'string' && ip.trim()) {
      query.ip = ip.trim()
      query.siteId = undefined
      query.banServerId = undefined
      query.blocked = undefined
      query.legacyBlocked = undefined
      query.region = undefined
      query.requestCount = ''
      query.maxRequestCount = ''
      query.status = ''
      query.behaviorTag = undefined
      query.reason = ''
      applySearch()
      return
    }
    if (!wasActive) void load()
  },
  { immediate: true }
)
</script>
<style scoped>
.ip-page {
  display: grid;
  min-width: 0;
  gap: 16px;
  container-type: inline-size;
}

.ip-heading,
.ip-results-header,
.ip-actions,
.ip-tags,
.ip-address {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ip-heading,
.ip-results-header {
  justify-content: space-between;
  flex-wrap: wrap;
}

.ip-heading h1,
.ip-results-header h2 {
  margin: 0;
  color: var(--workspace-ink);
}

.ip-heading h1 {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 22px;
}

.ip-heading h1 :deep(.iconify) {
  color: var(--workspace-accent);
}

.ip-results-header h2 {
  font-size: 16px;
}

.ip-actions,
.ip-tags {
  flex-wrap: wrap;
}

.ip-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

.ip-surface {
  min-width: 0;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: var(--workspace-panel-radius);
  box-shadow: var(--workspace-shadow);
}

.ip-search {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  align-items: start;
  gap: 12px;
  padding: 18px 20px;
}

.ip-search :deep(.el-form-item) {
  min-width: 0;
  margin: 0;
}

.ip-request-range {
  grid-column: span 2;
}

.ip-search-actions {
  grid-column: 1 / -1;
  justify-content: flex-end;
  order: 2;
}

.ip-advanced {
  order: 1;
}

.ip-request-bounds {
  display: grid;
  width: 100%;
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
  align-items: center;
  gap: 8px;
}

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

.ip-ban-filter-hint {
  font-size: 12px;
  line-height: 1.4;
  color: var(--el-text-color-secondary);
}

@container (min-width: 680px) {
  .ip-search {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

@container (min-width: 900px) {
  .ip-search {
    grid-template-columns: repeat(5, minmax(0, 1fr));
  }
}

.ip-results {
  overflow: hidden;
}

.ip-sync-status {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
  padding: 10px 20px;
  font-size: 12px;
  color: var(--workspace-muted);
  border-bottom: 1px solid var(--workspace-line);
}

.ip-results-header {
  padding: 14px 20px;
  border-bottom: 1px solid var(--workspace-line);
}

.ip-address code {
  min-width: 0;
  font-size: 13px;
  overflow-wrap: anywhere;
}

.ip-request-link {
  min-width: 0;
  white-space: normal;
}

.ip-count {
  font-variant-numeric: tabular-nums;
}

.ip-secondary,
.ip-reason {
  font-size: 13px;
  color: var(--workspace-muted);
}

.ip-reason {
  display: block;
  width: 100%;
  padding: 0;
  overflow: hidden;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
  background: transparent;
  border: 0;
}

.ip-reason-content,
.ip-secondary {
  overflow-wrap: anywhere;
}

.ip-reason-content {
  white-space: pre-wrap;
}

.ip-error {
  padding: 20px;
}

.ip-pagination {
  padding: 0 16px;
}

.ip-pagination :deep(.el-pagination) {
  float: none;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 4px;
}

.ip-edit {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.ip-full {
  grid-column: 1 / -1;
}

@container (max-width: 520px) {
  .ip-search {
    padding: 14px;
  }

  .ip-heading {
    align-items: flex-start;
    flex-direction: column;
    gap: 12px;
  }
}

@media (width <= 520px) {
  .ip-edit {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
