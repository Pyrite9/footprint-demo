import { useId } from 'react'

// 담당 조원이 파트의 글을 쓰고 저장하는 form입니다. 저장할 때마다 새 판이 됩니다. 입력값과 저장 동작은 page에서 props로 받습니다.
function ReportPartWriteForm({ content, onContentChange, onSubmit, saving }) {
    // useId: label의 htmlFor와 칸의 id, 안내 문구의 id를 화면마다 겹치지 않게 만듭니다.
    const contentId = useId()
    const hintId = useId()

    // required가 빈 칸을 브라우저가 먼저 막습니다. 공백만 있는 글은 서버가 400으로 돌려줍니다.
    function handleSubmit(event) {
        event.preventDefault()
        onSubmit()
    }

    return (
        <form onSubmit={handleSubmit} className="sec">
            <div className="field">
                <label htmlFor={contentId}>파트 글(Markdown)</label>
                {/* aria-describedby: 칸에 들어가면 화면 읽기 프로그램이 아래 안내 문구를 함께 읽습니다. */}
                <textarea
                    id={contentId}
                    className="input write-area"
                    value={content}
                    maxLength={20000}
                    required
                    aria-describedby={hintId}
                    onChange={(event) => onContentChange(event.target.value)}
                />
            </div>
            <p id={hintId} className="sub small">저장할 때마다 새 판으로 남습니다. 저장한 판은 고치거나 지울 수 없습니다. 20000자까지 씁니다.</p>
            <button type="submit" className="btn primary" disabled={saving}>새 판으로 저장</button>
        </form>
    )
}

export default ReportPartWriteForm
