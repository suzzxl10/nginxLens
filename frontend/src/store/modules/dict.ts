import { defineStore } from 'pinia'
import { store } from '../index'
import type { DictDataVO } from '@/api/system/dict/dict.data'
import { getSimpleDictDataList } from '@/api/system/dict/dict.data'
import { CACHE_KEY, useCache } from '@/hooks/web/useCache'
import type { ElementPlusInfoType } from '@/types/elementPlus'
import { isEnabledDictType } from '@/config/modules'

const { wsCache } = useCache('sessionStorage')
const pendingLoads = new WeakMap<object, Promise<void>>()

export interface DictValueType {
  value: DictDataVO['value']
  label: string
  colorType: ElementPlusInfoType | ''
  clorType?: string
  cssClass: string
}
export interface DictTypeType {
  dictType: string
  dictValue: DictValueType[]
}
export interface DictState {
  dictMap: Record<string, DictValueType[]>
  isSetDict: boolean
}

const createDictMap = (rows: DictDataVO[]): DictState['dictMap'] => {
  const result: DictState['dictMap'] = Object.create(null)
  rows.forEach(({ dictType, value, label, colorType, cssClass }) => {
    if (!isEnabledDictType(dictType)) return
    ;(result[dictType] ||= []).push({
      value,
      label,
      colorType: colorType as DictValueType['colorType'],
      cssClass
    })
  })
  return result
}

export const useDictStore = defineStore('dict', {
  state: (): DictState => ({
    dictMap: {},
    isSetDict: false
  }),
  getters: {
    getDictMap(): DictState['dictMap'] {
      return this.dictMap
    },
    getIsSetDict(): boolean {
      return this.isSetDict
    }
  },
  actions: {
    setDictMap(force = false): Promise<void> {
      const pending = pendingLoads.get(this)
      if (pending && !force) return pending
      if (force) wsCache.delete(CACHE_KEY.DICT_CACHE)
      const cached = force ? undefined : wsCache.get(CACHE_KEY.DICT_CACHE)
      if (cached) {
        const dictMap = Object.fromEntries(
          Object.entries(cached).filter(([type]) => isEnabledDictType(type))
        ) as DictState['dictMap']
        this.dictMap = dictMap
        if (Object.keys(dictMap).length !== Object.keys(cached).length) {
          wsCache.set(CACHE_KEY.DICT_CACHE, dictMap, { exp: 60 })
        }
        this.isSetDict = true
        return Promise.resolve()
      }
      const loading: Promise<void> = Promise.resolve()
        .then(() => getSimpleDictDataList())
        .then((rows: DictDataVO[]) => {
          // resetDict 发起新请求后，较早的响应不能覆盖刷新结果。
          if (pendingLoads.get(this) !== loading) return
          const dictMap = createDictMap(rows || [])
          this.dictMap = dictMap
          this.isSetDict = true
          wsCache.set(CACHE_KEY.DICT_CACHE, dictMap, { exp: 60 })
        })
        .finally(() => {
          if (pendingLoads.get(this) === loading) pendingLoads.delete(this)
        })
      pendingLoads.set(this, loading)
      return loading
    },
    getDictByType(type: string): DictValueType[] | undefined {
      if (!this.isSetDict) {
        this.setDictMap().catch((error) => console.error('字典加载失败:', error))
      }
      return this.dictMap[type]
    },
    resetDict(): Promise<void> {
      return this.setDictMap(true)
    }
  }
})

export const useDictStoreWithOut = () => {
  return useDictStore(store)
}
