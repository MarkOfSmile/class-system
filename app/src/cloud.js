import { createWorkBuddyCloud } from '@tencent-ai/workbuddy-cloud-sdk'

// 应用的公开配置来自云服务激活结果；endpoint / publishableKey 必须显式传入，
// 且 endpoint 只能来自 publicConfig，不能硬编码或从 location 推导。
const publicConfig = {
  endpoint: 'https://mp-api.app.workbuddy.host',
  oauthRelayBaseUrl: 'https://www.workbuddy.cn/v2/as/genie-baas/oauth',
  publishableKey: 'wbpk_tw4y2dFY2bDgvew148weDs_E3VX6YepIEalR0ayXmY1hHt36o05TPw1',
}

export const cloud = createWorkBuddyCloud({
  endpoint: publicConfig.endpoint,
  oauthRelayBaseUrl: publicConfig.oauthRelayBaseUrl,
  publishableKey: publicConfig.publishableKey,
})

// 统一把 { data, error } 解包成 data，出错时抛出，页面用 try/catch 处理。
export function unwrap({ data, error }) {
  if (error) throw error
  return data
}
