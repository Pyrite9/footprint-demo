import { request } from './client'

// 산출물의 댓글 [{ id, authorMemberId, authorName, content, createdAt }]을 먼저 쓴 것부터 가져옵니다.
export function getDeliverableComments(deliverableId) {
  return request(`/deliverables/${deliverableId}/comments`)
}

// 산출물에 댓글을 달고 저장된 댓글을 돌려줍니다.
export function createDeliverableComment(deliverableId, content) {
  return request(`/deliverables/${deliverableId}/comments`, { method: 'POST', body: { content } })
}

// 기여 항목의 댓글을 먼저 쓴 것부터 가져옵니다. 모양은 산출물의 댓글과 같습니다.
export function getContributionComments(contributionId) {
  return request(`/contributions/${contributionId}/comments`)
}

// 기여 항목에 댓글을 달고 저장된 댓글을 돌려줍니다.
export function createContributionComment(contributionId, content) {
  return request(`/contributions/${contributionId}/comments`, { method: 'POST', body: { content } })
}

// 보고서 파트의 댓글을 먼저 쓴 것부터 가져옵니다. 모양은 산출물의 댓글과 같습니다.
export function getReportPartComments(partId) {
  return request(`/report-parts/${partId}/comments`)
}

// 보고서 파트에 댓글을 달고 저장된 댓글을 돌려줍니다.
export function createReportPartComment(partId, content) {
  return request(`/report-parts/${partId}/comments`, { method: 'POST', body: { content } })
}
