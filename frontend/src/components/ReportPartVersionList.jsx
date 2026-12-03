import { formatDateTime, formatShortDateTime } from '../format'

// 파트 글의 판을 그립니다. 위에는 보고 있는 판의 글을, 아래에는 판 목록(최신부터)을 둡니다.
// 판 번호를 누르면 그 판의 글을 봅니다. 데이터와 동작은 page에서 props로 받습니다.
function ReportPartVersionList({ versions, viewedVersion, onView }) {
    if (versions.length === 0) {
        return <p className="sub">아직 쓴 글이 없습니다. 담당 조원이 글을 저장하면 여기에 나옵니다.</p>
    }

    const isLatest = viewedVersion.id === versions[0].id

    return (
        <>
            <section className="sec">
                <h3>{viewedVersion.versionNo}판{isLatest ? ' (최신)' : ''}</h3>
                <p className="sub small">{formatDateTime(viewedVersion.createdAt)}에 저장했습니다.</p>
                {/* Markdown을 그리지 않고 쓴 글자 그대로 보여 줍니다. .memo가 줄바꿈을 그대로 둡니다. */}
                <div className="memo">{viewedVersion.content}</div>
            </section>
            <section className="sec">
                <h3>판 목록</h3>
                <ul className="version-list">
                    {versions.map((version) => (
                        <li key={version.id} className="log">
                            {/* aria-pressed: 화면 읽기 프로그램에 지금 보고 있는 판을 알려 줍니다. */}
                            <button type="button" className="cell-btn log-text" aria-pressed={version.id === viewedVersion.id} onClick={() => onView(version.id)}>
                                {version.versionNo}판
                            </button>
                            <time dateTime={version.createdAt}>{formatShortDateTime(version.createdAt)}</time>
                        </li>
                    ))}
                </ul>
            </section>
        </>
    )
}

export default ReportPartVersionList
