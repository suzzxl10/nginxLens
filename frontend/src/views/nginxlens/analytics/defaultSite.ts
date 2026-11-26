import * as SiteApi from '@/api/nginxlens/site'

export const defaultSiteRevision = ref(0)

export const resolveDefaultSite = async (sites: SiteApi.SiteVO[]) => {
  try {
    const id = await SiteApi.getSitePreference()
    if (!id) return sites[0]
    return sites.find((site) => site.id === id) ?? (await SiteApi.getSite(id))
  } catch {
    return sites[0]
  }
}
