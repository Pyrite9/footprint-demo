import { Link } from 'react-router'
import { formatShortDateTime, initialOf, RECORD_TYPE_LABELS, roleColorClass } from '../format'

// 기록 한 줄입니다. 누가, 무엇을, 언제 했는지 있는 그대로 그립니다. 파일이나 항목 이름을 누르면 그 화면에서 상세가 열립니다.
function RecordRow({ teamId, record }) {
    return (
        <div className="log record-row">
            {record.memberName !== null && <span className="av sm">{initialOf(record.memberName)}</span>}
            <span className="log-text record-text">
                {record.memberName !== null && <b>{record.memberName}</b>}
                <span className="sub">{RECORD_TYPE_LABELS[record.type]}</span>
                {record.type === 'LEADER_CHANGED' && <span>이전 조장 {record.targetMemberName}</span>}
                {record.type.startsWith('CONFIRMATION') && <span>{record.targetMemberName}의 기록</span>}
                <RecordTitle teamId={teamId} record={record} />
                {/* 파트 줄은 어느 보고서의 파트인지 함께 보여 줍니다. 보고서 등록 줄은 제목이 곧 보고서 제목이라 붙이지 않습니다. */}
                {record.reportPartId !== null && <span className="sub">보고서 “{record.reportTitle}”</span>}
                {record.previousRoleName !== null && <span className="sub">{record.previousRoleName} →</span>}
                {record.roleName !== null && (
                    <span className={`role ${roleColorClass(record.roleName)}`}><span className="dot" />{record.roleName}</span>
                )}
            </span>
            <time>{formatShortDateTime(record.occurredAt)}</time>
        </div>
    )
}

// 파일, 항목, 보고서, 파트 이름입니다. 산출물과 기여 항목은 조 홈의 최근 산출물과 같이 state로 번호를 넘겨 그 화면에서 상세를 엽니다.
// 보고서와 파트는 보고서 화면이 넘겨받은 번호로 상세를 열지 않아서 이름만 굵게 보여 줍니다.
function RecordTitle({ teamId, record }) {
    if (record.reportId !== null) {
        return <b>{record.title}</b>
    }
    if (record.deliverableId !== null) {
        return <Link to={`/teams/${teamId}/deliverables`} state={{ selectedId: record.deliverableId }} className="record-link">{record.title}</Link>
    }
    if (record.contributionId !== null) {
        return <Link to={`/teams/${teamId}/contributions`} state={{ selectedId: record.contributionId }} className="record-link">{record.title}</Link>
    }
    return null
}

export default RecordRow
