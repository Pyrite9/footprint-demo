import { request } from './client'

// 산출물의 댓글 [{ id, authorMemberId, authorName, content, createdAt, mentions: [{ memberId, name }] }]을 먼저 쓴 것부터 가져옵니다.
export function getDeliverableComments(deliverableId) {
  return request(`/deliverables/${deliverableId}/comments`)
}

// 산출물에 댓글을 달고 저장된 댓글을 돌려줍니다. mentionTeamMemberIds는 부를 조원의 조 참여 번호 배열입니다(빈 배열이면 아무도 부르지 않습니다).
export function createDeliverableComment(deliverableId, content, mentionTeamMemberIds) {
  return request(`/deliverables/${deliverableId}/comments`, { method: 'POST', body: { content, mentionTeamMemberIds } })
}

// 기여 항목의 댓글을 먼저 쓴 것부터 가져옵니다. 모양은 산출물의 댓글과 같습니다.
export function getContributionComments(contributionId) {
  return request(`/contributions/${contributionId}/comments`)
}

// 기여 항목에 댓글을 달고 저장된 댓글을 돌려줍니다. mentionTeamMemberIds는 산출물 댓글과 같습니다.
export function createContributionComment(contributionId, content, mentionTeamMemberIds) {
  return request(`/contributions/${contributionId}/comments`, { method: 'POST', body: { content, mentionTeamMemberIds } })
}

// 보고서 파트의 댓글을 먼저 쓴 것부터 가져옵니다. 모양은 산출물의 댓글과 같습니다.
export function getReportPartComments(partId) {
  return request(`/report-parts/${partId}/comments`)
}

// 보고서 파트에 댓글을 달고 저장된 댓글을 돌려줍니다. mentionTeamMemberIds는 산출물 댓글과 같습니다.
export function createReportPartComment(partId, content, mentionTeamMemberIds) {
  return request(`/report-parts/${partId}/comments`, { method: 'POST', body: { content, mentionTeamMemberIds } })
}
