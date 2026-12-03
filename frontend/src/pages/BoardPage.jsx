import { useEffect, useState } from 'react'
import { useParams } from 'react-router'
import { getContributions } from '../api/contributions'
import { getTeamRecords } from '../api/records'
import { getReportParts, getReports } from '../api/reports'
import { getTeam } from '../api/teams'
import BoardColumn from '../components/BoardColumn'
import PageError from '../components/PageError'
import PageLoading from '../components/PageLoading'
import TopBar from '../components/TopBar'
import { BOARD_COLUMNS, boardCardsByColumn } from '../board'

// 조의 칸반 보드 화면입니다. 기여 항목과 보고서 파트를 상태별 열로 보여 줍니다. 새 API 없이 기존 목록을 그대로 씁니다.
// 조원과 교수가 기록 단계와 평가 단계 모두 봅니다(서버가 확인합니다). 카드를 옮기는 기능은 없습니다. 등록한 항목은 고칠 수 없기 때문입니다.
function BoardPage() {
    const { teamId } = useParams()
    const [team, setTeam] = useState(null)
    const [contributions, setContributions] = useState([])
    // 보고서마다 파트 목록을 묶은 [{ report, parts }]입니다.
    const [reportParts, setReportParts] = useState([])
    const [records, setRecords] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState(null)

    useEffect(() => {
        Promise.all([getTeam(teamId), getContributions(teamId), getReports(teamId), getTeamRecords(teamId)])
            .then(([teamData, contributionsData, reportsData, recordsData]) => {
                setTeam(teamData)
                setContributions(contributionsData)
                setRecords(recordsData)
                // 파트 목록은 보고서마다 따로 불러옵니다. then 안에서 Promise를 돌려주면 다음 then이 그 결과를 받습니다.
                return Promise.all(reportsData.map((report) => getReportParts(report.id).then((parts) => ({ report, parts }))))
            })
            .then((reportPartsData) => setReportParts(reportPartsData))
            .catch((err) => setError(err.message))
            .finally(() => setLoading(false))
    }, [teamId])

    if (loading) return <PageLoading />
    if (error) return <PageError message={error} />

    // 열과 카드는 불러온 목록에서 매번 계산합니다(board.js).
    const cardsByColumn = boardCardsByColumn(contributions, reportParts, records)

    return (
        <>
            <TopBar crumbs={[team.assignmentTitle, team.name, '보드']} />
            <main className="content">
                <div className="page-head">
                    <div>
                        <h1>보드</h1>
                        <p>기여 항목과 보고서 파트를 상태별로 보여 줍니다. 카드는 옮길 수 없고, 상태는 각 화면에서 한 일로 바뀝니다.</p>
                    </div>
                </div>
                <div className="board-wrap">
                    <div className="board">
                        {BOARD_COLUMNS.map((column) => (
                            <BoardColumn key={column.key} teamId={teamId} columnKey={column.key} title={column.title} cards={cardsByColumn[column.key]} />
                        ))}
                    </div>
                </div>
            </main>
        </>
    )
}

export default BoardPage
