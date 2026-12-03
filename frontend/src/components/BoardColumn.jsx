import BoardCard from './BoardCard'

// 보드의 열 하나입니다. 열 이름과 그 열의 카드를 위에서 아래로 그립니다. 건수는 보여 주지 않습니다.
function BoardColumn({ teamId, columnKey, title, cards }) {
    // aria-labelledby: 화면 읽기 프로그램이 이 구역을 열 제목(h2)의 이름으로 읽게 합니다.
    const headingId = `board-col-${columnKey}`

    return (
        <section className="card group board-col" aria-labelledby={headingId}>
            <header className="group-h">
                <h2 id={headingId}>{title}</h2>
            </header>
            {cards.length === 0 ? (
                <p className="sub group-empty">없습니다.</p>
            ) : (
                <ul className="board-cards">
                    {cards.map((card) => (
                        <li key={card.key}>
                            <BoardCard teamId={teamId} card={card} />
                        </li>
                    ))}
                </ul>
            )}
        </section>
    )
}

export default BoardColumn
