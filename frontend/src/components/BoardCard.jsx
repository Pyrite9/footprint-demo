import { Link } from 'react-router'
import { formatShortDateTime } from '../format'

// 보드의 카드 하나입니다. 무슨 일인지, 누가 맡았는지, 이 열에 온 시각을 그립니다. 읽기만 하고 옮기거나 상태를 바꾸지 않습니다.
// 제목을 누르면 그 기록을 다루는 화면으로 갑니다. 기여 항목은 그 화면에서 상세가 바로 열립니다.
function BoardCard({ teamId, card }) {
    const isContribution = card.kind === 'contribution'

    return (
        <article className="board-card">
            <header>
                <span className={isContribution ? 'pill blue' : 'pill gray'}>{isContribution ? '기여 항목' : '보고서 파트'}</span>
                <h3>
                    {isContribution ? (
                        <Link to={`/teams/${teamId}/contributions`} state={{ selectedId: card.id }} className={card.column === 'canceled' ? 'record-link struck' : 'record-link'}>{card.title}</Link>
                    ) : (
                        // 보고서 화면은 넘겨받은 번호로 상세를 열지 않아서 화면으로만 보냅니다.
                        <Link to={`/teams/${teamId}/reports`} className={card.column === 'canceled' ? 'record-link struck' : 'record-link'}>{card.title}</Link>
                    )}
                </h3>
            </header>
            <p className="sub">
                담당 {card.assigneeName}
                {card.reportTitle !== null && ` · 보고서 “${card.reportTitle}”`}
            </p>
            <p className="sub small">
                {card.timeLabel} <time dateTime={card.time.slice(0, 19)}>{formatShortDateTime(card.time)}</time>
            </p>
        </article>
    )
}

export default BoardCard
