import request from '@/config/axios'

export interface AgentStatus {
  status: 'not_registered' | 'not_connected' | 'online' | 'offline' | 'revoked'
  lastHeartbeat: number | null
}

export const getAgentStatus = (serverId: string) =>
  request.get<AgentStatus>({ url: '/nginxlens/agent/status', params: { serverId } })
export const rotateAgentCredential = (serverId: string) =>
  request.post<string>({ url: '/nginxlens/agent/credential/rotate', params: { serverId } })
export const revokeAgentCredential = (serverId: string) =>
  request.post<boolean>({ url: '/nginxlens/agent/credential/revoke', params: { serverId } })
