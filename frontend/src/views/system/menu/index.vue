<template>
  <WorkspaceList
    title="菜单管理"
    description="组织导航结构，配置页面入口与操作权限。"
    :total="menuCount"
    :loading="loading"
    :error="loadError"
    @refresh="getList"
  >
    <template #actions>
      <el-button v-hasPermi="['system:menu:create']" type="primary" @click="openForm('create')">
        <Icon class="mr-5px" icon="ep:plus" />
        新增菜单
      </el-button>
      <el-button plain @click="toggleExpandAll">
        <Icon class="mr-5px" icon="ep:sort" />
        展开/折叠
      </el-button>
      <el-button plain @click="refreshMenu">
        <Icon class="mr-5px" icon="ep:refresh" />
        刷新菜单缓存
      </el-button>
      <el-button
        :aria-pressed="showTechnicalColumns"
        @click="showTechnicalColumns = !showTechnicalColumns"
        ><Icon icon="ep:setting" />{{
          showTechnicalColumns ? '收起技术信息' : '显示技术信息'
        }}</el-button
      >
    </template>
    <template #filters>
      <el-form
        ref="queryFormRef"
        :inline="true"
        :model="queryParams"
        class="-mb-15px"
        label-width="68px"
      >
        <el-form-item label="菜单名称" prop="name">
          <el-input
            v-model="queryParams.name"
            class="!w-240px"
            clearable
            placeholder="请输入菜单名称"
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select
            v-model="queryParams.status"
            class="!w-240px"
            clearable
            placeholder="请选择菜单状态"
          >
            <el-option
              v-for="dict in getIntDictOptions(DICT_TYPE.COMMON_STATUS)"
              :key="dict.value"
              :label="dict.label"
              :value="dict.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item class="workspace-query-actions">
          <el-button @click="handleQuery">
            <Icon class="mr-5px" icon="ep:search" />
            搜索
          </el-button>
          <el-button @click="resetQuery">
            <Icon class="mr-5px" icon="ep:refresh" />
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </template>
    <template #default="{ compact }">
      <div v-loading="loading" :style="{ height: tableHeight + 'px' }">
        <el-auto-resizer>
          <template #default="{ width }">
            <el-table-v2
              v-model:expanded-row-keys="expandedRowKeys"
              :columns="visibleColumns"
              :data="list"
              :expand-column-key="String(columns[0].key)"
              :height="tableHeight"
              :row-height="compact ? 36 : 50"
              :width="width"
              fixed
              row-key="id"
            >
              <template #empty>
                <WorkspaceEmpty v-if="!loading" @reset="resetQuery" />
              </template>
            </el-table-v2>
          </template>
        </el-auto-resizer>
      </div>
    </template>
  </WorkspaceList>
  <MenuForm ref="formRef" @success="getList" />
</template>
<script lang="tsx" setup>
import { useWindowSize } from '@vueuse/core'
import WorkspaceList from '@/components/Workspace/ListPage.vue'
import WorkspaceEmpty from '@/components/Workspace/EmptyState.vue'
import { DICT_TYPE, getIntDictOptions } from '@/utils/dict'
import { handleTree } from '@/utils/tree'
import * as MenuApi from '@/api/system/menu'
import { MenuVO } from '@/api/system/menu'
import MenuForm from './MenuForm.vue'
import DictTag from '@/components/DictTag/src/DictTag.vue'
import { Icon } from '@/components/Icon'
import { ElButton, TableV2FixedDir, ElSwitch, type Column } from 'element-plus'
import { checkPermi } from '@/utils/permission'
import { CommonStatusEnum } from '@/utils/constants'
import { CACHE_KEY, useCache } from '@/hooks/web/useCache'

defineOptions({ name: 'SystemMenu' })

// 虚拟列表表格
const columns: Column<MenuVO>[] = [
  {
    key: 'name',
    title: '菜单名称',
    dataKey: 'name',
    width: 250,
    fixed: TableV2FixedDir.LEFT
  },
  {
    key: 'icon',
    title: '图标',
    dataKey: 'icon',
    width: 100,
    align: 'center',
    cellRenderer: ({ cellData: icon }) => <Icon icon={icon} />
  },
  {
    key: 'sort',
    title: '排序',
    dataKey: 'sort',
    width: 60
  },
  {
    key: 'permission',
    title: '权限标识',
    dataKey: 'permission',
    width: 300
  },
  {
    key: 'component',
    title: '组件路径',
    dataKey: 'component',
    width: 500
  },
  {
    key: 'componentName',
    title: '组件名称',
    dataKey: 'componentName',
    width: 200
  },
  {
    key: 'status',
    title: '状态',
    dataKey: 'status',
    width: 60,
    fixed: TableV2FixedDir.RIGHT,
    cellRenderer: ({ rowData }) => {
      // 检查权限
      if (!checkPermi(['system:menu:update'])) {
        return <DictTag type={DICT_TYPE.COMMON_STATUS} value={rowData.status} />
      }

      // 如果有权限，渲染 ElSwitch
      return (
        <ElSwitch
          v-model={rowData.status}
          active-value={CommonStatusEnum.ENABLE}
          inactive-value={CommonStatusEnum.DISABLE}
          loading={menuStatusUpdating[rowData.id]}
          class="ml-4px"
          onChange={(val) => handleStatusChanged(rowData, val)}
        />
      )
    }
  },
  {
    key: 'operations',
    title: '操作',
    align: 'center',
    width: 160,
    fixed: TableV2FixedDir.RIGHT,
    cellRenderer: ({ rowData }) => {
      // 定义按钮列表
      const buttons: InstanceType<typeof ElButton>[] = []

      // 检查权限并添加按钮
      if (checkPermi(['system:menu:update'])) {
        buttons.push(
          <ElButton key="edit" link type="primary" onClick={() => openForm('update', rowData.id)}>
            修改
          </ElButton>
        )
      }
      if (checkPermi(['system:menu:create'])) {
        buttons.push(
          <ElButton
            key="create"
            link
            type="primary"
            onClick={() => openForm('create', undefined, rowData.id)}
          >
            新增
          </ElButton>
        )
      }
      if (checkPermi(['system:menu:delete'])) {
        buttons.push(
          <ElButton key="delete" link type="danger" onClick={() => handleDelete(rowData.id)}>
            删除
          </ElButton>
        )
      }
      // 如果没有权限，返回 null
      if (buttons.length === 0) {
        return null
      }
      // 渲染按钮列表
      return <>{buttons}</>
    }
  }
]

const { wsCache } = useCache()
const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const loadError = ref('')
const loading = ref(true) // 列表的加载中
const list = ref<any[]>([]) // 列表的数据
const showTechnicalColumns = ref(false)
const visibleColumns = computed(() =>
  showTechnicalColumns.value
    ? columns
    : columns.filter(
        (column) => !['permission', 'component', 'componentName'].includes(String(column.key))
      )
)
const menuCount = computed(() => {
  const count = (nodes: any[]): number =>
    nodes.reduce((sum, node) => sum + 1 + count(node.children || []), 0)
  return count(list.value)
})
const { height: viewportHeight } = useWindowSize()
const tableHeight = computed(() => Math.max(320, Math.min(640, viewportHeight.value - 360)))
const queryParams = reactive({
  name: undefined,
  status: undefined
})
const queryFormRef = ref() // 搜索的表单
const isExpandAll = ref(false) // 是否展开，默认全部折叠

// 添加展开行控制
const expandedRowKeys = ref<number[]>([])

/** 查询列表 */
let listRequestId = 0
const getList = async () => {
  const requestId = ++listRequestId
  loading.value = true
  loadError.value = ''
  try {
    const data = await MenuApi.getMenuList(queryParams)
    if (requestId !== listRequestId) return
    list.value = handleTree(data)
  } catch {
    if (requestId !== listRequestId) return
    loadError.value = '请检查网络连接，或稍后重试。'
  } finally {
    if (requestId === listRequestId) loading.value = false
  }
}

/** 搜索按钮操作 */
const handleQuery = () => {
  getList()
}

/** 重置按钮操作 */
const resetQuery = () => {
  queryFormRef.value.resetFields()
  handleQuery()
}

/** 添加/修改操作 */
const formRef = ref()
const openForm = (type: string, id?: number, parentId?: number) => {
  formRef.value.open(type, id, parentId)
}

/** 展开/折叠操作 */
const toggleExpandAll = () => {
  if (!isExpandAll.value) {
    // 展开所有
    expandedRowKeys.value = list.value.map((item) => item.id)
  } else {
    // 折叠所有
    expandedRowKeys.value = []
  }
  isExpandAll.value = !isExpandAll.value
}

/** 刷新菜单缓存按钮操作 */
const refreshMenu = async () => {
  try {
    await message.confirm('即将更新缓存刷新浏览器！', '刷新菜单缓存')
    // 清空，从而触发刷新
    wsCache.delete(CACHE_KEY.USER)
    wsCache.delete(CACHE_KEY.ROLE_ROUTERS)
    // 刷新浏览器
    location.reload()
  } catch {}
}

/** 删除按钮操作 */
const handleDelete = async (id: number) => {
  try {
    // 删除的二次确认
    await message.delConfirm()
    // 发起删除
    await MenuApi.deleteMenu(id)
    message.success(t('common.delSuccess'))
    // 刷新列表
    await getList()
  } catch {}
}

/** 开启/关闭菜单的状态 */
const menuStatusUpdating = ref({}) // 菜单状态更新中的 menu 映射。key：菜单编号，value：是否更新中
const handleStatusChanged = async (menu: MenuVO, val: number) => {
  // 1. 标记 menu.id 更新中
  menuStatusUpdating.value[menu.id] = true
  try {
    // 2. 发起更新状态
    menu.status = val
    await MenuApi.updateMenu(menu)
  } finally {
    // 3. 标记 menu.id 更新完成
    menuStatusUpdating.value[menu.id] = false
  }
}

/** 初始化 **/
onMounted(() => {
  getList()
})
</script>
