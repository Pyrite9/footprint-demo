// 칸반 보드의 열과 카드를 만드는 함수입니다. 불러온 목록에서 계산하므로 서버에도 state에도 두지 않습니다.

// 보드의 열입니다. 순서대로 왼쪽부터 놓습니다. 열 이름은 기록의 사실만 말하고 건수는 붙이지 않습니다.
export const BOARD_COLUMNS = [
    { key: 'todo', title: '시작 전' },
    { key: 'writing', title: '글 쓰는 중' },
    { key: 'reported', title: '보고됨' },
    { key: 'canceled', title: '취소됨' },
]

// 기록 열람의 "파트 글 저장" 줄에서 파트 번호마다 가장 최근에 저장한 시각을 모아 { 파트 번호: 시각 }으로 돌려줍니다.
// 파트 목록 응답에는 글이 있는지가 없습니다. 파트마다 판 목록을 부르지 않으려고, 이미 한 번에 오는 기록 열람을 씁니다.
export function lastSavedAtByPartId(records) {
    const result = {}
    for (const record of records) {
        if (record.type !== 'REPORT_PART_VERSION_SAVED') continue
        const saved = result[record.reportPartId]
        // 시각 글자('2026-12-01T15:20:41')는 앞에서부터 큰 단위라서 글자 비교가 곧 시각 비교입니다.
        if (saved === undefined || record.occurredAt > saved) {
            result[record.reportPartId] = record.occurredAt
        }
    }
    return result
}

// 기여 항목 하나를 카드로 바꿉니다. 취소 → 보고 → 등록 순으로 먼저 맞는 열에 놓습니다.
function contributionCardOf(contribution) {
    const card = {
        key: `contribution-${contribution.id}`,
        kind: 'contribution',
        id: contribution.id,
        title: contribution.title,
        assigneeName: contribution.assigneeName,
        reportTitle: null,
    }
    if (contribution.canceledAt !== null) return { ...card, column: 'canceled', timeLabel: '취소', time: contribution.canceledAt }
    if (contribution.reportedAt !== null) return { ...card, column: 'reported', timeLabel: '보고', time: contribution.reportedAt }
    return { ...card, column: 'todo', timeLabel: '등록', time: contribution.createdAt }
}

// 보고서 파트 하나를 카드로 바꿉니다. 파트에는 "완료"가 없어서 글을 한 번이라도 저장하면 "글 쓰는 중"에 머뭅니다.
function partCardOf(report, part, savedAtByPartId) {
    const card = {
        key: `part-${part.id}`,
        kind: 'part',
        id: part.id,
        title: part.title,
        assigneeName: part.assigneeName,
        reportTitle: report.title,
    }
    const savedAt = savedAtByPartId[part.id]
    if (part.canceledAt !== null) return { ...card, column: 'canceled', timeLabel: '취소', time: part.canceledAt }
    if (savedAt !== undefined) return { ...card, column: 'writing', timeLabel: '마지막 글 저장', time: savedAt }
    return { ...card, column: 'todo', timeLabel: '등록', time: part.createdAt }
}

// 열마다 카드 목록을 { 열 key: 카드 배열 }로 돌려줍니다. 열 안에서는 카드의 시각이 최근인 것부터 놓습니다.
// reportParts는 [{ report, parts }], records는 기록 열람 응답입니다.
export function boardCardsByColumn(contributions, reportParts, records) {
    const savedAtByPartId = lastSavedAtByPartId(records)
    const cards = [
        ...contributions.map((contribution) => contributionCardOf(contribution)),
        ...reportParts.flatMap(({ report, parts }) => parts.map((part) => partCardOf(report, part, savedAtByPartId))),
    ]
    // localeCompare를 b에서 a로 부르면 큰(최근) 시각이 앞에 옵니다.
    cards.sort((a, b) => b.time.localeCompare(a.time))

    const result = {}
    for (const column of BOARD_COLUMNS) {
        result[column.key] = cards.filter((card) => card.column === column.key)
    }
    return result
}
