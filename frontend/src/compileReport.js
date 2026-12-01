// 보고서 합본을 만드는 함수입니다. 화면(합본 미리보기)과 .md 내려받기가 같은 결과를 쓰도록 한곳에 둡니다.

// 파트 순서대로, 취소되지 않은 파트의 최신 판 글을 빈 줄 하나("\n\n")로 이어 붙여 돌려줍니다.
// parts는 파트 목록(파트 순서대로), versionsByPartId는 { 파트 번호: 판 목록(최신부터) }입니다.
// 보고서 제목, 파트 제목, 담당 이름은 끼워 넣지 않습니다. 쓴 글이 없는 파트는 빠집니다. 글이 하나도 없으면 ''입니다.
export function compileReport(parts, versionsByPartId) {
    return parts
        .filter((part) => part.canceledAt === null)
        .map((part) => versionsByPartId[part.id] ?? [])
        .filter((versions) => versions.length > 0)
        .map((versions) => versions[0].content)
        .join('\n\n')
}

// 취소되지 않았지만 아직 쓴 글이 없어 합본에서 빠진 파트를 파트 순서대로 돌려줍니다.
export function findPartsWithoutContent(parts, versionsByPartId) {
    return parts.filter((part) => part.canceledAt === null && (versionsByPartId[part.id] ?? []).length === 0)
}

// 보고서 제목으로 내려받을 파일 이름 "<보고서 제목>.md"를 만듭니다.
// Windows 파일 이름에 쓸 수 없는 글자(\ / : * ? " < > |)는 _로 바꿉니다.
export function toMarkdownFileName(title) {
    return `${title.replace(/[\\/:*?"<>|]/g, '_')}.md`
}
