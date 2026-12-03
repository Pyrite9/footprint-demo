import { useEffect, useRef, useState } from 'react'
import { useParams } from 'react-router'
import { getAiStatus, polishReportPart } from '../api/ai'
import { getMe } from '../api/auth'
import { createReportPartComment, getReportPartComments } from '../api/comments'
import { cancelReportPart, createReport, createReportPart, createReportPartVersion, getReportPartVersions, getReportParts, getReports, updateReportPartOrder } from '../api/reports'
import { getTeam, getTeamMembers } from '../api/teams'
import { compileReport, findPartsWithContent, findPartsWithoutContent, joinPolishedContents, toMarkdownFileName } from '../compileReport'
import CommentThread from '../components/CommentThread'
import ConfirmBox from '../components/ConfirmBox'
import DetailPanel from '../components/DetailPanel'
import Icon from '../components/Icon'
import PageError from '../components/PageError'
import PageLoading from '../components/PageLoading'
import ReportCompiled from '../components/ReportCompiled'
import ReportCreateForm from '../components/ReportCreateForm'
import ReportList from '../components/ReportList'
import ReportPartCreateForm from '../components/ReportPartCreateForm'
import ReportPartDetail from '../components/ReportPartDetail'
import ReportPartList from '../components/ReportPartList'
import ReportPartVersionList from '../components/ReportPartVersionList'
import ReportPartWriteForm from '../components/ReportPartWriteForm'
import TopBar from '../components/TopBar'
import { saveBlob } from '../saveBlob'

// 조의 보고서 화면입니다. 보고서를 고르면 아래에 파트가 열립니다. 목록은 조원과 교수가 보고,
// 기록 단계에서 보고서 만들기와 파트 등록·취소는 조장이 합니다(서버가 확인합니다).
// 파트를 열면 그 파트의 판을 불러옵니다. 글은 기록 단계에서 담당 조원이 쓰고, 저장할 때마다 새 판이 됩니다.
// 조장은 기록 단계에서 파트 순서를 바꿉니다. 합본은 조원과 교수가 모든 단계에서 보고 .md로 내려받습니다.
// AI 기능이 켜져 있으면 조원은 합본을 AI로 다듬어 원문과 견주어 봅니다. 다듬은 글은 저장하지 않고 파트 글쓰기 칸에도 넣지 않습니다.
function ReportsPage() {
    const { teamId } = useParams()
    const [me, setMe] = useState(null)
    const [team, setTeam] = useState(null)
    const [members, setMembers] = useState([])
    const [reports, setReports] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState(null)
    const [actionError, setActionError] = useState(null)
    // 고른 보고서의 번호와 그 보고서의 파트입니다. 보고서를 바꾸면 파트를 다시 불러옵니다.
    const [selectedReportId, setSelectedReportId] = useState(null)
    const [parts, setParts] = useState([])
    // 오른쪽 상세에 연 파트의 번호입니다.
    const [selectedPartId, setSelectedPartId] = useState(null)
    // 오른쪽에 연 form입니다. 'report'는 보고서 만들기, 'part'는 파트 등록, null은 닫힌 상태입니다. 파트 상세와 form은 한 번에 하나만 열립니다.
    const [openForm, setOpenForm] = useState(null)
    const [reportTitle, setReportTitle] = useState('')
    const [partTitle, setPartTitle] = useState('')
    // 고른 담당 조원의 조 참여 번호입니다. select의 값은 글자라서 보낼 때 숫자로 바꿉니다.
    const [assigneeId, setAssigneeId] = useState('')
    const [creating, setCreating] = useState(false)
    const [canceling, setCanceling] = useState(false)
    // 파트 취소 확인 상자를 열어 두었으면 true입니다.
    const [confirmingCancel, setConfirmingCancel] = useState(false)
    // 연 파트의 판입니다(최신부터). null은 아직 불러오지 못한 상태입니다.
    const [versions, setVersions] = useState(null)
    // 보고 있는 판의 번호입니다. null이면 최신 판을 봅니다.
    const [viewedVersionId, setViewedVersionId] = useState(null)
    // 담당 조원이 쓰고 있는 글입니다. 판을 불러오면 최신 판의 글로 채워서 이어 쓰게 합니다.
    const [draft, setDraft] = useState('')
    const [saving, setSaving] = useState(false)
    // 파트 순서를 바꾸는 요청 중이면 true입니다.
    const [moving, setMoving] = useState(false)
    // 마지막으로 옮긴 파트 { partId, direction }입니다. 파트 목록이 누른 버튼에 focus를 되돌리고 결과를 읽어 줄 때 씁니다.
    const [lastMove, setLastMove] = useState(null)
    // 합본을 만들 때 불러온 { 파트 번호: 판 목록(최신부터) }입니다. null은 합본을 열지 않은 상태입니다.
    // 합본 글은 이 값과 파트 목록으로 계산하므로 state로 두지 않습니다.
    // 순서를 바꾸거나, 파트를 등록·취소하거나, 글을 저장하면 합본이 낡으므로 닫습니다(null). 다시 "합본 보기"를 누르면 새로 불러옵니다.
    const [compiledVersions, setCompiledVersions] = useState(null)
    const [compiling, setCompiling] = useState(false)
    const [compileError, setCompileError] = useState(null)
    // 합본 요청의 차례 번호입니다. 합본을 새로 만들거나 닫을 때마다 1 늘립니다.
    // 불러오는 동안 보고서를 바꾸거나 합본이 닫히면, 늦게 온 옛 응답이 합본을 다시 열지 않게 번호가 같을 때만 반영합니다.
    // 화면에 그리지 않는 값이라 state 대신 useRef에 둡니다(바꿔도 다시 그리지 않습니다).
    const compileRequestNo = useRef(0)
    // 연 파트의 댓글(먼저 쓴 것부터)입니다. null은 아직 불러오지 못한 상태입니다.
    const [comments, setComments] = useState(null)
    const [commentDraft, setCommentDraft] = useState('')
    const [commentSubmitting, setCommentSubmitting] = useState(false)
    // 방금 단 댓글의 번호입니다. 화면 읽기 프로그램에 "댓글을 달았습니다"를 알릴 때 씁니다.
    const [lastCommentId, setLastCommentId] = useState(null)
    // 댓글에서 부를 조원의 조 참여 번호입니다. 고른 순서대로 둡니다.
    const [commentMentionIds, setCommentMentionIds] = useState([])
    // AI 기능의 상태 { enabled, model }입니다. null은 아직 모르거나 불러오지 못한 상태이고, 꺼진 것으로 봅니다.
    const [aiStatus, setAiStatus] = useState(null)
    // AI가 다듬은 합본 글입니다. null은 아직 다듬지 않은 상태입니다. 화면에만 두고 어디에도 저장하거나 보내지 않습니다.
    const [polishedText, setPolishedText] = useState(null)
    const [polishing, setPolishing] = useState(false)
    const [polishError, setPolishError] = useState(null)
    // 합본 미리보기에서 보고 있는 쪽입니다. 'original'은 원문, 'ai'는 AI가 다듬은 글입니다.
    const [compiledView, setCompiledView] = useState('original')

    useEffect(() => {
        Promise.all([getMe(), getTeam(teamId), getTeamMembers(teamId), getReports(teamId)])
            .then(([meData, teamData, membersData, reportsData]) => {
                setMe(meData)
                setTeam(teamData)
                setMembers(membersData)
                setReports(reportsData)
            })
            .catch((err) => setError(err.message))
            .finally(() => setLoading(false))
    }, [teamId])

    // AI 기능이 켜져 있는지 따로 불러옵니다. 위의 Promise.all에 넣으면 이 요청 하나가 실패해도 화면 전체가 오류가 되므로 나눕니다.
    // 실패하면 꺼진 것으로 보고(null) 버튼만 숨깁니다.
    useEffect(() => {
        getAiStatus()
            .then((data) => setAiStatus(data))
            .catch(() => setAiStatus(null))
    }, [])

    // 보고서를 고르면 그 보고서의 파트를 불러옵니다.
    useEffect(() => {
        if (selectedReportId === null) return undefined
        // 다른 보고서를 빠르게 누르면 늦게 온 옛 응답이 파트를 덮어쓸 수 있습니다. 보고서가 바뀌면 이전 요청의 결과를 버립니다.
        let ignore = false
        getReportParts(selectedReportId)
            .then((data) => {
                if (!ignore) setParts(data)
            })
            .catch((err) => {
                if (!ignore) setActionError(err.message)
            })
        return () => {
            ignore = true
        }
    }, [selectedReportId])

    // 파트를 열면 그 파트의 판을 불러옵니다.
    useEffect(() => {
        if (selectedPartId === null) return undefined
        // 다른 파트를 빠르게 누르면 늦게 온 옛 응답이 판을 덮어쓸 수 있습니다. 파트가 바뀌면 이전 요청의 결과를 버립니다.
        let ignore = false
        getReportPartVersions(selectedPartId)
            .then((data) => {
                if (ignore) return
                setVersions(data)
                setDraft(data.length === 0 ? '' : data[0].content)
            })
            .catch((err) => {
                if (!ignore) setActionError(err.message)
            })
        return () => {
            ignore = true
        }
    }, [selectedPartId])

    // 파트를 열면 그 파트의 댓글을 불러옵니다. 댓글이 없으면 빈 배열이 옵니다.
    useEffect(() => {
        if (selectedPartId === null) return undefined
        // 판과 같은 까닭으로, 파트가 바뀌면 이전 요청의 결과를 버립니다.
        let ignore = false
        getReportPartComments(selectedPartId)
            .then((data) => {
                if (!ignore) setComments(data)
            })
            .catch((err) => {
                if (!ignore) setActionError(err.message)
            })
        return () => {
            ignore = true
        }
    }, [selectedPartId])

    // 보고서를 고릅니다. 이전 보고서의 파트와 오른쪽 상세는 닫습니다.
    function handleSelectReport(reportId) {
        // 이미 고른 보고서를 다시 누르면 아무것도 하지 않습니다. 파트를 비우면 번호가 그대로라 다시 불러오지 않기 때문입니다.
        if (reportId === selectedReportId) return
        setActionError(null)
        setSelectedReportId(reportId)
        setParts([])
        setSelectedPartId(null)
        setConfirmingCancel(false)
        if (openForm === 'part') setOpenForm(null)
        setLastMove(null)
        closeCompiled()
    }

    // 파트를 오른쪽 상세에 엽니다. 이전 파트의 판과 쓰던 글, 댓글은 비웁니다.
    function handleSelectPart(partId) {
        // 이미 연 파트를 다시 누르면 아무것도 하지 않습니다. 판을 비우면 번호가 그대로라 다시 불러오지 않기 때문입니다.
        // 저장 중이나 댓글을 다는 중에도 다른 파트로 옮기지 않습니다. 늦게 온 결과가 다른 파트의 목록에 붙기 때문입니다.
        if (partId === selectedPartId || saving || commentSubmitting) return
        setActionError(null)
        setSelectedPartId(partId)
        setConfirmingCancel(false)
        setOpenForm(null)
        setVersions(null)
        setViewedVersionId(null)
        setDraft('')
        setComments(null)
        setCommentDraft('')
        setLastCommentId(null)
        setCommentMentionIds([])
    }

    // 오른쪽에 form을 엽니다. kind는 'report' 또는 'part'입니다.
    function handleOpenForm(kind) {
        setActionError(null)
        setSelectedPartId(null)
        setConfirmingCancel(false)
        setOpenForm(kind)
    }

    // 보고서를 만듭니다. 성공하면 목록 맨 위에 더하고, 새 보고서를 골라 파트를 나눌 수 있게 합니다.
    function handleCreateReport() {
        setActionError(null)
        setCreating(true)
        createReport(teamId, reportTitle)
            .then((created) => {
                setReports([created, ...reports])
                setReportTitle('')
                setOpenForm(null)
                handleSelectReport(created.id)
            })
            .catch((err) => setActionError(err.message))
            .finally(() => setCreating(false))
    }

    // 파트를 등록합니다. 성공하면 파트 목록 맨 뒤에 더합니다(등록 순서가 합본 순서입니다). form은 열어 둬서 다음 파트를 이어 등록합니다.
    function handleCreatePart() {
        setActionError(null)
        setCreating(true)
        createReportPart(selectedReportId, partTitle, Number(assigneeId))
            .then((created) => {
                setParts([...parts, created])
                setPartTitle('')
                setAssigneeId('')
                closeCompiled()
            })
            .catch((err) => setActionError(err.message))
            .finally(() => setCreating(false))
    }

    // 파트를 취소합니다. 성공하면 그 줄만 서버가 돌려준 값으로 바꿉니다. 목록에서 빼지 않습니다.
    function handleCancelPart() {
        setActionError(null)
        setCanceling(true)
        cancelReportPart(selectedPartId)
            .then((updated) => {
                setParts(parts.map((part) => (part.id === updated.id ? updated : part)))
                setConfirmingCancel(false)
                closeCompiled()
            })
            .catch((err) => setActionError(err.message))
            .finally(() => setCanceling(false))
    }

    // 파트의 글을 새 판으로 저장합니다. 성공하면 판 목록 맨 앞에 더하고 최신 판을 봅니다. 쓰던 글은 그대로 둬서 이어 씁니다.
    function handleSaveVersion() {
        setActionError(null)
        setSaving(true)
        createReportPartVersion(selectedPartId, draft)
            .then((created) => {
                setVersions([created, ...versions])
                setViewedVersionId(null)
                closeCompiled()
            })
            .catch((err) => setActionError(err.message))
            .finally(() => setSaving(false))
    }

    // 열어 둔 파트에 댓글을 답니다. 성공하면 새 댓글을 목록 맨 끝(최근)에 더하고 칸과 부를 조원을 비웁니다.
    function handleSubmitComment() {
        setActionError(null)
        setCommentSubmitting(true)
        createReportPartComment(selectedPartId, commentDraft, commentMentionIds)
            .then((created) => {
                setComments([...comments, created])
                setCommentDraft('')
                setCommentMentionIds([])
                setLastCommentId(created.id)
            })
            .catch((err) => setActionError(err.message))
            .finally(() => setCommentSubmitting(false))
    }

    // 파트 하나를 한 칸 위나 아래로 옮깁니다. 새 순서의 번호 배열을 만들어 보내고, 서버가 돌려준 목록으로 파트를 바꿉니다.
    // direction은 'up' 또는 'down'입니다. 취소된 파트도 목록에 남아 있으므로 함께 보냅니다.
    function handleMovePart(partId, direction) {
        const index = parts.findIndex((part) => part.id === partId)
        const swapIndex = direction === 'up' ? index - 1 : index + 1
        const partIds = parts.map((part) => part.id)
        // 두 자리의 번호를 맞바꿉니다. partIds는 새로 만든 배열이라 parts state를 바꾸지 않습니다.
        partIds[index] = parts[swapIndex].id
        partIds[swapIndex] = partId
        setActionError(null)
        setMoving(true)
        updateReportPartOrder(selectedReportId, partIds)
            .then((data) => {
                setParts(data)
                setLastMove({ partId, direction })
                closeCompiled()
            })
            .catch((err) => setActionError(err.message))
            .finally(() => setMoving(false))
    }

    // 합본을 만듭니다. 취소되지 않은 파트마다 판 목록을 함께 불러와 { 파트 번호: 판 목록 }으로 모읍니다.
    function handleCompile() {
        compileRequestNo.current += 1
        const requestNo = compileRequestNo.current
        setCompileError(null)
        setCompiling(true)
        // 합본을 새로 만들면 이전 합본으로 다듬은 글은 낡으므로 지웁니다.
        clearPolished()
        // 불러오는 동안 빈 합본을 보여 줘서, 낡은 합본이 남아 보이지 않게 합니다.
        setCompiledVersions({})
        const activeParts = parts.filter((part) => part.canceledAt === null)
        Promise.all(activeParts.map((part) => getReportPartVersions(part.id)))
            .then((versionLists) => {
                if (requestNo !== compileRequestNo.current) return
                const byPartId = {}
                activeParts.forEach((part, index) => {
                    byPartId[part.id] = versionLists[index]
                })
                setCompiledVersions(byPartId)
            })
            .catch((err) => {
                if (requestNo === compileRequestNo.current) setCompileError(err.message)
            })
            .finally(() => {
                if (requestNo === compileRequestNo.current) setCompiling(false)
            })
    }

    // 합본을 닫습니다. 파트나 글이 바뀌어 합본이 낡았을 때도 부릅니다. 불러오던 합본 요청과 다듬던 요청의 결과는 버립니다.
    function closeCompiled() {
        compileRequestNo.current += 1
        setCompiling(false)
        setCompiledVersions(null)
        setCompileError(null)
        clearPolished()
    }

    // AI가 다듬은 글과 그 상태를 비우고 원문 보기로 돌아갑니다. 진행 중인 요청의 결과는 부른 쪽이 compileRequestNo를 늘려 버립니다.
    function clearPolished() {
        setPolishedText(null)
        setPolishing(false)
        setPolishError(null)
        setCompiledView('original')
    }

    // 합본에 들어간 파트를 AI로 다듬어 "AI가 다듬은 글"을 만듭니다. 다듬은 글은 화면에만 두고 저장하지 않습니다.
    // LLM은 서버 컴퓨터의 GPU 하나로 돌아서, 파트를 동시에 보내지 않고 한 번에 하나씩 차례로 보냅니다.
    function handlePolish() {
        // 합본 요청과 같은 차례 번호를 씁니다. 다듬는 중에 합본을 닫거나 다시 만들거나 보고서를 바꾸면 번호가 늘어 늦게 온 결과를 버립니다.
        const requestNo = compileRequestNo.current
        const targetParts = findPartsWithContent(parts, compiledVersions)
        // 받은 글을 파트 순서대로 모읍니다. 화면에 그리지 않는 중간 값이라 state가 아니라 이 함수 안의 배열에 둡니다.
        const polishedContents = []
        setPolishError(null)
        setPolishedText(null)
        setCompiledView('original')
        setPolishing(true)
        // reduce로 Promise 사슬을 잇습니다. 시작은 이미 끝난 Promise(Promise.resolve())이고,
        // 파트마다 "앞 사슬이 끝나면(.then) 이 파트를 보낸다"를 한 고리씩 붙입니다.
        // 그래서 1번 파트의 응답이 와야 2번 파트를 보냅니다. Promise.all처럼 한꺼번에 보내지 않습니다.
        // 어느 고리에서든 실패하면 뒤 고리는 건너뛰고 맨 아래 .catch로 갑니다.
        targetParts
            .reduce(
                (chain, part) =>
                    chain
                        .then(() => {
                            // 그사이 합본을 닫거나 다시 만들었으면 남은 파트는 보내지 않습니다(GPU를 헛되이 쓰지 않게).
                            if (requestNo !== compileRequestNo.current) return null
                            return polishReportPart(part.id)
                        })
                        .then((polished) => {
                            if (polished !== null) polishedContents.push(polished.content)
                        }),
                Promise.resolve(),
            )
            .then(() => {
                if (requestNo !== compileRequestNo.current) return
                setPolishedText(joinPolishedContents(polishedContents))
                setCompiledView('ai')
            })
            .catch((err) => {
                // 실패하면 다듬던 것을 모두 버리고 오류만 보여 줍니다. 원문 합본은 그대로 남습니다.
                if (requestNo === compileRequestNo.current) setPolishError(err.message)
            })
            .finally(() => {
                if (requestNo === compileRequestNo.current) setPolishing(false)
            })
    }

    // 보고 있는 쪽의 글을 .md 파일로 저장합니다. 원문은 "<보고서 제목>.md", AI가 다듬은 글은 "<보고서 제목>-AI.md"입니다.
    function handleDownloadCompiled() {
        // Blob은 브라우저 안에서 만든 파일 내용입니다. charset=utf-8로 한글이 깨지지 않게 합니다.
        const blob = new Blob([shownCompiledText], { type: 'text/markdown;charset=utf-8' })
        saveBlob(blob, toMarkdownFileName(selectedReport.title, viewingPolished ? '-AI' : ''))
    }

    if (loading) return <PageLoading />
    if (error) return <PageError message={error} />

    // 내 조 참여 기록입니다. 교수는 조원이 아니라서 없습니다(undefined).
    const myTeamMember = members.find((member) => member.memberId === me.id)
    const isRecording = team.phase === 'RECORDING'
    const isRecordingLeader = isRecording && myTeamMember !== undefined && myTeamMember.leader
    // 만들기, 등록, 취소, 순서 바꾸기는 서로 끝날 때까지 막습니다. 동시에 끝나면 나중에 끝난 쪽이 옛 배열로 덮어써 먼저 끝난 결과가 사라지기 때문입니다.
    const busy = creating || canceling || moving
    const selectedReport = reports.find((report) => report.id === selectedReportId)
    const selectedPart = parts.find((part) => part.id === selectedPartId)
    const detailOpen = openForm !== null || selectedPart !== undefined
    // 글쓰기 칸은 기록 단계에서, 내가 담당이고, 취소되지 않은 파트에만 보여 줍니다. 조장도 담당이 아니면 읽기만 합니다(서버도 확인합니다).
    const canWrite = isRecording && selectedPart !== undefined && selectedPart.assigneeMemberId === me.id && selectedPart.canceledAt === null
    const isMember = myTeamMember !== undefined
    // 댓글에서 부를 수 있는 조원입니다. 같은 조에서 나를 뺀 조원입니다.
    const mentionCandidates = isMember ? members.filter((member) => member.id !== myTeamMember.id) : []
    // 보고 있는 판입니다. 고른 판이 없으면 최신 판(첫 줄)입니다.
    const viewedVersion = versions === null ? undefined : (versions.find((version) => version.id === viewedVersionId) ?? versions[0])
    // 합본 글과 아직 글이 없는 파트입니다. 합본을 열지 않았으면 쓰지 않습니다.
    const compiledText = compiledVersions === null ? '' : compileReport(parts, compiledVersions)
    const partsWithoutContent = compiledVersions === null ? [] : findPartsWithoutContent(parts, compiledVersions)
    // AI로 다듬기 버튼은 AI 기능이 켜져 있고, 내가 이 조의 조원이고(교수는 안 보임), 다 만든 합본에 글이 있을 때만 보여 줍니다.
    const canPolish = aiStatus !== null && aiStatus.enabled && isMember && !compiling && !compileError && compiledText !== ''
    // 다듬은 글이 있고 그쪽을 고른 때만 AI 쪽을 보여 주고 내려받습니다.
    const viewingPolished = compiledView === 'ai' && polishedText !== null
    const shownCompiledText = viewingPolished ? polishedText : compiledText

    return (
        <>
            <TopBar crumbs={[team.assignmentTitle, team.name, '보고서']}>
                {isRecordingLeader && <button type="button" className="btn primary" onClick={() => handleOpenForm('report')}><Icon name="plus" />보고서 만들기</button>}
            </TopBar>
            {!isRecording && <div className="lockband">평가 단계입니다. 보고서와 파트를 더 만들거나 취소할 수 없습니다.</div>}
            {actionError && <div className="errband" role="alert">{actionError}</div>}
            <div className={detailOpen ? 'main-row detail-open' : 'main-row'}>
                <main className="content">
                    <div className="page-head">
                        <div>
                            <h1>보고서</h1>
                            <p>조장이 보고서를 파트로 나누고 파트마다 담당 조원 한 명을 정합니다.</p>
                        </div>
                    </div>
                    <ReportList reports={reports} selectedId={selectedReportId} onSelect={handleSelectReport} />
                    {selectedReport && (
                        <>
                            <div className="page-head">
                                <div>
                                    <h2>{selectedReport.title}의 파트</h2>
                                    <p>{isRecordingLeader ? '파트 순서대로 합칩니다. "위로", "아래로"로 순서를 바꿉니다.' : '파트 순서대로 합칩니다. 순서는 조장이 정합니다.'}</p>
                                </div>
                                <div className="row nowrap">
                                    <button type="button" className="btn" onClick={handleCompile} disabled={compiling}>합본 보기</button>
                                    {isRecordingLeader && <button type="button" className="btn" onClick={() => handleOpenForm('part')}><Icon name="plus" />파트 등록</button>}
                                </div>
                            </div>
                            <ReportPartList
                                parts={parts}
                                selectedId={selectedPartId}
                                onSelect={handleSelectPart}
                                canReorder={isRecordingLeader}
                                onMove={handleMovePart}
                                moving={busy}
                                lastMove={lastMove}
                            />
                            {compiledVersions !== null && (
                                <ReportCompiled
                                    text={shownCompiledText}
                                    missingParts={partsWithoutContent}
                                    loading={compiling}
                                    error={compileError}
                                    onDownload={handleDownloadCompiled}
                                    onClose={closeCompiled}
                                    canPolish={canPolish}
                                    polishing={polishing}
                                    polishError={polishError}
                                    onPolish={handlePolish}
                                    hasPolished={polishedText !== null}
                                    viewingPolished={viewingPolished}
                                    onViewChange={setCompiledView}
                                    aiModel={aiStatus === null ? null : aiStatus.model}
                                />
                            )}
                        </>
                    )}
                </main>
                {openForm === 'report' && (
                    <DetailPanel title="보고서 만들기" onClose={() => setOpenForm(null)}>
                        <ReportCreateForm title={reportTitle} onTitleChange={setReportTitle} onSubmit={handleCreateReport} creating={busy} />
                    </DetailPanel>
                )}
                {openForm === 'part' && selectedReport && (
                    <DetailPanel title={`${selectedReport.title} 파트 등록`} onClose={() => setOpenForm(null)}>
                        {/* key: 파트가 하나 늘면 form을 새로 그립니다. 그래야 비워진 칸이 "사용자가 건드린 틀린 칸"(:user-invalid)으로 빨갛게 남지 않습니다. */}
                        <ReportPartCreateForm
                            key={parts.length}
                            title={partTitle}
                            assigneeId={assigneeId}
                            members={members}
                            onTitleChange={setPartTitle}
                            onAssigneeChange={setAssigneeId}
                            onSubmit={handleCreatePart}
                            creating={busy}
                        />
                    </DetailPanel>
                )}
                {selectedPart && (
                    <DetailPanel title={selectedPart.title} onClose={() => setSelectedPartId(null)} wide>
                        {confirmingCancel && (
                            <ConfirmBox
                                title="이 파트를 취소할까요?"
                                body={'되돌릴 수 없고, 기록은 "취소됨"으로 남습니다. 합칠 때는 빠집니다.'}
                                okLabel="파트 취소"
                                okClass="danger"
                                onOk={handleCancelPart}
                                onCancel={() => setConfirmingCancel(false)}
                                busy={busy}
                            />
                        )}
                        <ReportPartDetail
                            part={selectedPart}
                            isRecordingLeader={isRecordingLeader}
                            onCancel={() => setConfirmingCancel(true)}
                            busy={busy}
                        />
                        {versions === null && <p className="sub">판을 불러오는 중입니다.</p>}
                        {versions !== null && canWrite && (
                            <ReportPartWriteForm content={draft} onContentChange={setDraft} onSubmit={handleSaveVersion} saving={saving} />
                        )}
                        {versions !== null && (
                            <ReportPartVersionList versions={versions} viewedVersion={viewedVersion} onView={setViewedVersionId} />
                        )}
                        {/* 댓글은 판 아래에 둡니다. 담당이 아닌 조원도 기록 단계에서 댓글을 답니다. */}
                        <CommentThread
                            comments={comments}
                            canWrite={isMember && isRecording && selectedPart.canceledAt === null}
                            note={commentNoteOf(isMember, isRecording, selectedPart.canceledAt !== null)}
                            draft={commentDraft}
                            onDraftChange={setCommentDraft}
                            mentionCandidates={mentionCandidates}
                            mentionIds={commentMentionIds}
                            onMentionIdsChange={setCommentMentionIds}
                            onSubmit={handleSubmitComment}
                            submitting={commentSubmitting}
                            lastAddedId={lastCommentId}
                        />
                    </DetailPanel>
                )}
            </div>
        </>
    )
}

// 댓글을 달 수 없을 때의 안내입니다. 교수는 댓글을 달지 않으므로 안내하지 않습니다(null). 달 수 있으면 null입니다.
function commentNoteOf(isMember, isRecording, isCanceled) {
    if (!isMember) return null
    if (!isRecording) return '평가 단계에서는 댓글을 달 수 없습니다.'
    if (isCanceled) return '취소된 파트에는 댓글을 달 수 없습니다.'
    return null
}

export default ReportsPage
