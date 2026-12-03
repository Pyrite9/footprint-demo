import { useId } from 'react'
import { formatDateTime, initialOf } from '../format'

// 기록 하나에 달린 댓글을 먼저 쓴 것부터 그리고, 쓸 수 있으면 아래에 댓글 form을 둡니다. 데이터와 동작은 page에서 props로 받습니다.
// comments가 null이면 아직 불러오는 중입니다. 댓글의 개수는 세지 않습니다.
// note: 댓글을 달 수 없는 까닭(평가 단계, 삭제, 취소)입니다. 없으면 null입니다. lastAddedId: 방금 단 댓글의 번호입니다.
// mentionCandidates: 부를 수 있는 조원(나를 뺀 같은 조 조원)입니다. mentionIds: 고른 조 참여 번호를 고른 순서대로 담은 배열입니다.
function CommentThread({ comments, canWrite, note, draft, onDraftChange, mentionCandidates, mentionIds, onMentionIdsChange, onSubmit, submitting, lastAddedId }) {
    // useId: 제목과 칸, 안내 문구의 id를 화면마다 겹치지 않게 만듭니다.
    const headingId = useId()
    const contentId = useId()
    const hintId = useId()
    const mentionHintId = useId()
    const mentionIdPrefix = useId()
    const lastAdded = comments === null ? undefined : comments.find((comment) => comment.id === lastAddedId)

    // required가 빈 칸을 브라우저가 먼저 막습니다. 공백만 있는 댓글은 서버가 400으로 돌려줍니다.
    function handleSubmit(event) {
        event.preventDefault()
        onSubmit()
    }

    // 조원 하나를 고르거나 고른 것을 풉니다. 고르면 배열 끝에 더하고, 풀면 그 번호만 뺀 새 배열을 넘깁니다.
    function handleMentionToggle(teamMemberId, checked) {
        onMentionIdsChange(checked ? [...mentionIds, teamMemberId] : mentionIds.filter((id) => id !== teamMemberId))
    }

    return (
        <section className="sec" aria-labelledby={headingId}>
            <h3 id={headingId}>댓글</h3>
            {comments === null && <p className="sub">댓글을 불러오는 중입니다.</p>}
            {comments !== null && comments.length === 0 && <p className="sub">아직 댓글이 없습니다.</p>}
            {comments !== null && comments.length > 0 && (
                <ol className="comment-list">
                    {comments.map((comment) => (
                        <li key={comment.id}>
                            <div className="log">
                                <span className="av sm">{initialOf(comment.authorName)}</span>
                                <span className="log-text">{comment.authorName}</span>
                                <time dateTime={comment.createdAt}>{formatDateTime(comment.createdAt)}</time>
                            </div>
                            {/* Markdown을 그리지 않고 쓴 글자 그대로 보여 줍니다. .memo가 줄바꿈을 그대로 둡니다. */}
                            <div className="memo">{comment.content}</div>
                            {comment.mentions.length > 0 && (
                                <p className="sub small">부른 조원: {comment.mentions.map((mention) => mention.name).join(', ')}</p>
                            )}
                        </li>
                    ))}
                </ol>
            )}
            {/* 목록을 불러온 뒤에만 form을 보여 줍니다. 새 댓글을 불러온 목록의 끝에 더하기 때문입니다. */}
            {canWrite && comments !== null && (
                <form onSubmit={handleSubmit} className="comment-form">
                    <label htmlFor={contentId}>댓글 쓰기</label>
                    {/* aria-describedby: 칸에 들어가면 화면 읽기 프로그램이 아래 안내 문구를 함께 읽습니다. */}
                    {/* key: 댓글을 달면 칸을 새로 만듭니다. 그대로 두면 비워진 필수 칸을 브라우저가 "틀린 칸"(:user-invalid)으로 빨갛게 표시합니다. */}
                    <textarea
                        key={lastAddedId ?? 'first'}
                        id={contentId}
                        name="content"
                        className="input comment-area"
                        value={draft}
                        maxLength={1000}
                        required
                        aria-describedby={hintId}
                        onChange={(event) => onDraftChange(event.target.value)}
                    />
                    <p id={hintId} className="sub small">단 댓글은 고치거나 지울 수 없습니다. 1000자까지 씁니다.</p>
                    {/* 조원이 나 혼자이면 부를 사람이 없어서 묶음을 그리지 않습니다. */}
                    {/* fieldset과 legend: 체크박스 여러 개를 한 묶음으로 묶고, 화면 읽기 프로그램이 묶음 이름("부를 조원")을 함께 읽습니다. */}
                    {mentionCandidates.length > 0 && (
                        <fieldset className="mention-picker" aria-describedby={mentionHintId}>
                            <legend>부를 조원</legend>
                            {mentionCandidates.map((member) => (
                                <div key={member.id} className="mention-option">
                                    <input
                                        type="checkbox"
                                        id={mentionIdPrefix + member.id}
                                        name="mentionTeamMemberIds"
                                        value={member.id}
                                        checked={mentionIds.includes(member.id)}
                                        onChange={(event) => handleMentionToggle(member.id, event.target.checked)}
                                    />
                                    <label htmlFor={mentionIdPrefix + member.id}>{member.name}</label>
                                </div>
                            ))}
                            <p id={mentionHintId} className="sub small">고른 조원에게 알림이 갑니다. 알림에는 댓글의 글이 담기지 않습니다.</p>
                        </fieldset>
                    )}
                    <div><button type="submit" className="btn primary" disabled={submitting}>댓글 달기</button></div>
                </form>
            )}
            {note && <p className="sub small">{note}</p>}
            {/* role="status": 댓글을 단 결과를 화면 읽기 프로그램에 알립니다. 글자가 바뀌기 전부터 화면에 있어야 읽힙니다. */}
            {/* 시각을 넣어서 댓글을 연달아 달아도 글자가 바뀌어 다시 읽힙니다. */}
            <p className="visually-hidden" role="status">
                {lastAdded === undefined ? '' : `${formatDateTime(lastAdded.createdAt)}에 댓글을 달았습니다.`}
            </p>
        </section>
    )
}

export default CommentThread
