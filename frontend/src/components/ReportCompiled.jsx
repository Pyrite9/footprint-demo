import Markdown from 'react-markdown'
import Icon from './Icon'

// 보고서 합본을 그립니다. 아직 글이 없는 파트의 제목, Markdown으로 그린 미리보기, .md 내려받기 버튼을 둡니다.
// 합본 글은 page가 compileReport로 만들어 props로 줍니다. 불러오는 중과 실패도 page가 알려 줍니다.
function ReportCompiled({ text, missingParts, loading, error, onDownload, onClose }) {
    return (
        <section className="card pad">
            <div className="row between">
                <span className="title">합본 미리보기</span>
                <span className="row nowrap">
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
            {!loading && !error && (
                <>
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
