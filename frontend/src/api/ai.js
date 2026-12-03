import { request } from './client'

// AI 기능이 켜져 있는지 { enabled, model }을 가져옵니다. 꺼져 있으면 model은 null입니다.
export function getAiStatus() {
  return request('/ai/status')
}

// 파트의 최신 판을 AI로 다듬은 글 { partId, versionNo, content }를 가져옵니다. 서버는 아무것도 저장하지 않습니다.
export function polishReportPart(partId) {
  return request(`/report-parts/${partId}/polish`, { method: 'POST' })
}
