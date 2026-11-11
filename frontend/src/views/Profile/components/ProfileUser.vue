<template>
  <div class="profile-summary">
    <div class="profile-summary__top">
      <div class="profile-summary__identity">
        <UserAvatar :img="userInfo?.avatar" />
        <div class="profile-summary__name"
          ><h2>{{ userInfo?.nickname || userStore.getUser.nickname || '—' }}</h2
          ><p
            >{{ t('profile.user.username') }}<span>{{ userInfo?.username || '—' }}</span></p
          ></div
        >
      </div>
      <dl class="profile-summary__organization">
        <div
          ><dt>{{ t('profile.user.dept') }}</dt
          ><dd>{{ userInfo?.dept?.name || '—' }}</dd></div
        >
        <div
          ><dt>{{ t('profile.user.posts') }}</dt
          ><dd>{{ userInfo?.posts?.map((post) => post.name).join('、') || '—' }}</dd></div
        >
        <div
          ><dt>{{ t('profile.user.roles') }}</dt
          ><dd>{{ userInfo?.roles?.map((role) => role.name).join('、') || '—' }}</dd></div
        >
        <div
          ><dt>{{ t('profile.user.createTime') }}</dt
          ><dd>{{ userInfo.createTime ? formatDate(userInfo.createTime) : '—' }}</dd></div
        >
      </dl>
    </div>
    <dl class="profile-summary__contact">
      <div
        ><Icon icon="ep:phone" :size="16" /><dt>{{ t('profile.user.mobile') }}</dt
        ><dd>{{ userInfo?.mobile || '—' }}</dd></div
      >
      <div
        ><Icon icon="ep:message" :size="16" /><dt>{{ t('profile.user.email') }}</dt
        ><dd>{{ userInfo?.email || '—' }}</dd></div
      >
    </dl>
  </div>
</template>
<script lang="ts" setup>
import { formatDate } from '@/utils/formatTime'
import UserAvatar from './UserAvatar.vue'
import { useUserStore } from '@/store/modules/user'

import { getUserProfile, ProfileVO } from '@/api/system/user/profile'

defineOptions({ name: 'ProfileUser' })

const { t } = useI18n()
const userStore = useUserStore()
const userInfo = ref({} as ProfileVO)

const getUserInfo = async () => {
  const users = await getUserProfile()
  userInfo.value = users
}

// 监听 userStore 中头像的变化，同步更新本地 userInfo
watch(
  () => userStore.getUser.avatar,
  (newAvatar) => {
    if (newAvatar && userInfo.value) {
      userInfo.value.avatar = newAvatar
    }
  }
)

// 暴露刷新方法
defineExpose({
  refresh: getUserInfo
})

onMounted(async () => {
  await getUserInfo()
})
</script>
<style scoped lang="scss">
.profile-summary {
  &__top {
    display: grid;
    grid-template-columns: minmax(240px, 1fr) minmax(0, 1.6fr);
    gap: 40px;
    align-items: center;
  }
  &__identity {
    display: flex;
    min-width: 0;
    gap: 24px;
    align-items: center;
  }
  &__name {
    min-width: 0;
    padding-bottom: 30px;
  }
  h2 {
    margin: 0 0 10px;
    font-size: 24px;
    font-weight: 600;
    line-height: 1.5;
    color: var(--workspace-ink);
    overflow-wrap: anywhere;
  }
  &__name p {
    margin: 0;
    font-size: 12px;
    line-height: 1.8;
    color: var(--workspace-muted);
  }
  &__name span {
    margin-left: 12px;
    color: var(--el-text-color-regular);
    overflow-wrap: anywhere;
  }
  &__organization {
    display: grid;
    margin: 0;
    padding-bottom: 16px;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 22px 28px;
  }
  dt {
    font-size: 12px;
    line-height: 1.8;
    color: var(--workspace-muted);
  }
  dd {
    margin: 4px 0 0;
    font-size: 13px;
    line-height: 1.8;
    color: var(--el-text-color-regular);
    overflow-wrap: anywhere;
  }
  &__contact {
    display: grid;
    margin: 24px 0 0;
    padding: 14px 0;
    border-top: 1px solid var(--workspace-line);
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 16px 28px;
  }
  &__contact > div {
    display: grid;
    min-width: 0;
    grid-template-columns: 18px auto minmax(0, 1fr);
    gap: 12px;
    align-items: center;
  }
  &__contact .el-icon {
    color: var(--workspace-muted);
  }
  &__contact dd {
    margin: 0;
  }
}
@media (width <= 1000px) {
  .profile-summary__top {
    grid-template-columns: minmax(0, 1fr);
    gap: 24px;
  }
}
@media (width <= 767px) {
  .profile-summary {
    &__top {
      gap: 20px;
    }
    &__identity {
      gap: 20px;
    }
    &__organization {
      padding-bottom: 0;
      gap: 18px;
    }
    &__contact {
      grid-template-columns: minmax(0, 1fr);
      margin-top: 20px;
    }
    h2 {
      font-size: 22px;
    }
  }
}
</style>
