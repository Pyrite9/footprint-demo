import Markdown from 'react-markdown'
import Icon from './Icon'

// 보고서 합본을 그립니다. 아직 글이 없는 파트의 제목, Markdown으로 그린 미리보기, .md 내려받기 버튼을 둡니다.
// 합본 글은 page가 compileReport로 만들어 props로 줍니다. 불러오는 중과 실패도 page가 알려 줍니다.
// AI 기능이 켜져 있고 조원이면 "AI로 문체·맞춤법 정리" 버튼을 두고, 다듬은 글이 있으면 원문과 AI가 다듬은 글을 오가는 버튼을 둡니다.
// text는 지금 보고 있는 쪽(원문 또는 AI가 다듬은 글)의 글입니다.
function ReportCompiled({
    text,
    missingParts,
    loading,
    error,
    onDownload,
    onClose,
    canPolish,
    polishing,
    polishError,
    onPolish,
    hasPolished,
    viewingPolished,
    onViewChange,
    aiModel,
}) {
    return (
        <section className="card pad">
            <div className="row between">
                <span className="title">합본 미리보기</span>
                <span className="row nowrap">
                    {canPolish && (
                        <button type="button" className="btn" onClick={onPolish} disabled={polishing}>
                            AI로 문체·맞춤법 정리
                        </button>
                    )}
                    <button type="button" className="btn" onClick={onDownload} disabled={loading || text === ''}>
                        <Icon name="download" />.md 내려받기
                    </button>
                    <button type="button" className="icon-btn" aria-label="합본 닫기" onClick={onClose}>
                        <Icon name="close" />
                    </button>
                </span>
            </div>
            {loading && <p className="sub">합본을 만드는 중입니다.</p>}
            {error && <p className="sub" role="alert">{error}</p>}
            {/* role="status": 다듬기를 시작하면 화면 읽기 프로그램이 문구를 읽어 줍니다. 읽히려면 문구가 생기기 전부터 이 칸이 있어야 해서 비어 있어도 그립니다.
                몇 번째 파트인지, 몇 %인지는 보여 주지 않습니다(진척률을 두지 않는 규칙). */}
            {canPolish && (
                <p className="sub" role="status">
                    {polishing ? 'AI가 글을 다듬는 중입니다. 글이 길면 몇 분 걸립니다.' : ''}
                </p>
            )}
            {polishError && <p className="sub" role="alert">{polishError}</p>}
            {!loading && !error && (
                <>
                    {hasPolished && (
                        <div className="tabs">
                            {/* aria-pressed: 화면 읽기 프로그램에 지금 어느 쪽 글을 보고 있는지 알려 줍니다. */}
                            <button type="button" className={viewingPolished ? 'tab' : 'tab on'} aria-pressed={!viewingPolished} onClick={() => onViewChange('original')}>
                                원문
                            </button>
                            <button type="button" className={viewingPolished ? 'tab on' : 'tab'} aria-pressed={viewingPolished} onClick={() => onViewChange('ai')}>
                                AI가 다듬은 글
                            </button>
                        </div>
                    )}
                    {viewingPolished && (
                        <p className="polish-note">
                            AI({aiModel})가 고친 글입니다. 저장되지 않습니다. 내용이 바뀌었을 수 있으니 원문과 견주어 확인하세요.
                        </p>
                    )}
                    {missingParts.length > 0 && (
                        <div className="sec">
                            <h3>아직 글이 없는 파트</h3>
                            <p className="sub small">합본에서 빠졌습니다. 담당 조원이 글을 저장하면 들어갑니다.</p>
                            <ul className="missing-parts">
                                {missingParts.map((part) => (
                                    <li key={part.id}>{part.title}</li>
                                ))}
                            </ul>
                        </div>
                    )}
                    {text === '' ? (
                        <p className="sub">아직 쓴 글이 없습니다.</p>
                    ) : (
                        // react-markdown은 Markdown 글을 React 요소로 그립니다. 글 안의 HTML 태그는 그리지 않아서(기본 설정) 조원이 쓴 글로 script가 실행되지 않습니다.
                        // AI가 다듬은 글도 같은 방식으로 그려서, AI가 돌려준 글에 HTML이 섞여 있어도 실행되지 않습니다.
                        <div className="markdown">
                            <Markdown>{text}</Markdown>
                        </div>
                    )}
                </>
            )}
        </section>
    )
}

export default ReportCompiled
