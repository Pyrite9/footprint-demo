import { useEffect, useRef } from 'react'
import { formatShortDateTime, initialOf } from '../format'

// 보고서의 파트를 파트 순서대로 표로 그립니다. 합본도 이 순서입니다. 취소된 파트도 빼지 않고 "취소됨"으로 보여 줍니다.
// 줄의 파트 제목을 누르면 오른쪽 상세가 열립니다. canReorder이면 줄마다 "위로", "아래로" 버튼을 둡니다.
// lastMove는 마지막으로 옮긴 { partId, direction }입니다. 데이터와 동작은 page에서 props로 받습니다.
function ReportPartList({ parts, selectedId, onSelect, canReorder, onMove, moving, lastMove }) {
    const listRef = useRef(null)

    // 순서를 바꾸면 줄이 옮겨지고, 요청 중에는 버튼이 막혀서 누른 버튼의 focus가 사라집니다.
    // 키보드로 이어서 옮길 수 있게, 옮긴 파트의 같은 버튼에 focus를 되돌립니다. 그 버튼이 끝에 닿아 막혔으면 반대쪽 버튼에 둡니다.
    useEffect(() => {
        if (lastMove === null || listRef.current === null) return
        const buttons = listRef.current.querySelectorAll(`[data-part-id="${lastMove.partId}"] button[data-direction]`)
        const same = [...buttons].find((button) => button.dataset.direction === lastMove.direction && !button.disabled)
        const other = [...buttons].find((button) => !button.disabled)
        const target = same ?? other
        if (target) target.focus()
    }, [lastMove])

    if (parts.length === 0) {
        return (
            <section className="card empty">
                <b>아직 나눈 파트가 없습니다</b>
                <p className="sub">조장이 파트와 담당을 정하면 여기에 나옵니다.</p>
            </section>
        )
    }

    const colsClass = canReorder ? 'cols-report-part-order' : 'cols-report-part'
    const movedPart = lastMove === null ? undefined : parts.find((part) => part.id === lastMove.partId)

    return (
        <section className="card scroll-x" ref={listRef}>
            <div className={`tr th ${colsClass}`}>
                <span>파트</span>
                <span>담당</span>
                <span>상태</span>
                <span>등록</span>
                {canReorder && <span>순서</span>}
            </div>
            {parts.map((part, index) => (
                <div key={part.id} data-part-id={part.id} className={part.id === selectedId ? `tr body ${colsClass} sel` : `tr body ${colsClass}`}>
                    <button type="button" className="cell-btn" onClick={() => onSelect(part.id)}>
                        <span className={part.canceledAt === null ? undefined : 'struck'}>{part.title}</span>
                    </button>
                    <span className="row nowrap">
                        <span className="av sm">{initialOf(part.assigneeName)}</span>
                        <span>{part.assigneeName}</span>
                    </span>
                    <span>{part.canceledAt === null ? '-' : <span className="pill gray">취소됨</span>}</span>
                    <span className="sub">{formatShortDateTime(part.createdAt)}</span>
                    {canReorder && (
                        <span className="row nowrap">
                            {/* aria-label: "위로"만 읽으면 어느 파트인지 모르므로 파트 제목을 붙여 읽게 합니다. */}
                            <button type="button" className="btn sm" data-direction="up" aria-label={`${part.title} 위로`}
                                disabled={moving || index === 0} onClick={() => onMove(part.id, 'up')}>
                                위로
                            </button>
                            <button type="button" className="btn sm" data-direction="down" aria-label={`${part.title} 아래로`}
                                disabled={moving || index === parts.length - 1} onClick={() => onMove(part.id, 'down')}>
                                아래로
                            </button>
                        </span>
                    )}
                </div>
            ))}
            {/* role="status": 순서를 바꾼 결과를 화면 읽기 프로그램에 한 번만 알립니다. 글자가 바뀌기 전부터 화면에 있어야 읽힙니다. */}
            <p className="visually-hidden" role="status">
                {movedPart === undefined ? '' : `${movedPart.title} 파트를 ${lastMove.direction === 'up' ? '위로' : '아래로'} 옮겼습니다.`}
            </p>
        </section>
    )
}

export default ReportPartList
