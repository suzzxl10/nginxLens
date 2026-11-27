<template>
  <div class="change-avatar">
    <CropperAvatar
      v-if="moduleConfig.features.file"
      ref="cropperRef"
      :btnProps="{ preIcon: 'ant-design:cloud-upload-outlined' }"
      :showBtn="false"
      :value="img"
      width="88px"
      @change="handelUpload"
    />
    <el-avatar v-else :size="88" :src="img">
      <img src="@/assets/imgs/avatar.gif" alt="" />
    </el-avatar>
    <el-button
      v-if="moduleConfig.features.file"
      text
      type="primary"
      class="change-avatar__button"
      @click="cropperRef?.open()"
      >{{ t('cropper.modalTitle') }}</el-button
    >
  </div>
</template>
<script lang="ts" setup>
import { propTypes } from '@/utils/propTypes'
import { moduleConfig } from '@/config/modules'
import { updateUserProfile } from '@/api/system/user/profile'
import { CropperAvatar } from '@/components/Cropper'
import { useUserStore } from '@/store/modules/user'
import { useUpload } from '@/components/UploadFile/src/useUpload'
import { UploadRequestOptions } from 'element-plus/es/components/upload/src/upload'

defineOptions({ name: 'UserAvatar' })

defineProps({
  img: propTypes.string.def('')
})

const userStore = useUserStore()
const { t } = useI18n()

const cropperRef = ref()
const handelUpload = async ({ data }) => {
  const { httpRequest } = useUpload()
  const avatar = (
    (await httpRequest({
      file: data,
      filename: 'avatar.png'
    } as UploadRequestOptions)) as unknown as { data: string }
  ).data
  await updateUserProfile({ avatar })

  // 关闭弹窗，并更新 userStore
  cropperRef.value.close()
  await userStore.setUserAvatarAction(avatar)
}
</script>

<style lang="scss" scoped>
.change-avatar {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-direction: column;
  :deep(.el-avatar) {
    width: 88px;
    height: 88px;
    border: 4px solid var(--workspace-surface);
    box-shadow: 0 0 0 1px var(--workspace-line);
  }
  &__button {
    height: 28px;
    padding: 4px 10px;
    font-size: 12px;
  }
}
</style>
