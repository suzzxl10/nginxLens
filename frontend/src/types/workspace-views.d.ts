declare module 'virtual:workspace-views' {
  const views: Record<string, () => Promise<{ default: import('vue').Component }>>
  export default views
}
