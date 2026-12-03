import { BrowserRouter, Navigate, Route, Routes } from 'react-router'
import RequireLogin from './components/RequireLogin'
import AppLayout from './pages/AppLayout'
import AssignmentCreatePage from './pages/AssignmentCreatePage'
import AssignmentDetailPage from './pages/AssignmentDetailPage'
import BoardPage from './pages/BoardPage'
import ContributionsPage from './pages/ContributionsPage'
import DeliverablesPage from './pages/DeliverablesPage'
import EvaluationPage from './pages/EvaluationPage'
import EvaluationResultsPage from './pages/EvaluationResultsPage'
import HomePage from './pages/HomePage'
import JoinPage from './pages/JoinPage'
import LoginPage from './pages/LoginPage'
import NotificationsPage from './pages/NotificationsPage'
import PrivacyNoticePage from './pages/PrivacyNoticePage'
import ProgressPage from './pages/ProgressPage'
import RecordsPage from './pages/RecordsPage'
import ReportsPage from './pages/ReportsPage'
import RequirePrivacyConsent from './pages/RequirePrivacyConsent'
import TeamMembersPage from './pages/TeamMembersPage'
import TeamPage from './pages/TeamPage'

// 화면 전체의 시작점입니다. 주소마다 어떤 화면을 보여 줄지 정합니다.
function App() {
    return (
        <BrowserRouter>
            <Routes>
                <Route path="/login" element={<LoginPage />} />

                {/* 이 안쪽 주소는 로그인해야 볼 수 있습니다(RequireLogin). */}
                {/* Route를 겹쳐 두면 바깥 element 안의 <Outlet /> 자리에 안쪽 화면이 들어갑니다. 순서: 로그인 확인 → 고지 동의 확인 → 틀(AppLayout) → 화면 */}
                {/* 새 화면은 AppLayout 안에 Route를 한 줄 추가합니다. */}
                <Route element={<RequireLogin />}>
                    {/* 개인정보 고지입니다. 동의 전에도 열려야 하므로 동의 확인(RequirePrivacyConsent) 바깥에 둡니다. */}
                    <Route path="/privacy" element={<PrivacyNoticePage />} />
                    {/* 이 안쪽 주소는 고지에 동의해야 볼 수 있습니다. 동의 전이면 /privacy로 보내고, 동의한 뒤 원래 주소로 돌아옵니다. */}
                    <Route element={<RequirePrivacyConsent />}>
                        {/* 초대 링크입니다. 로그인하지 않았으면 로그인한 뒤 이 주소로 돌아옵니다(RequireLogin, LoginPage). 아직 조에 들어가기 전이라 틀 없이 보여 줍니다. */}
                        <Route path="/join/:inviteCode" element={<JoinPage />} />
                        <Route element={<AppLayout />}>
                            <Route path="/" element={<HomePage />} />
                            <Route path="/assignments/new" element={<AssignmentCreatePage />} />
                            <Route path="/notifications" element={<NotificationsPage />} />
                            {/* :assignmentId 자리의 값은 page에서 useParams()로 꺼냅니다. React Router는 더 구체적인 /assignments/new를 먼저 고르므로 "new"가 id로 읽히지 않습니다. */}
                            <Route path="/assignments/:assignmentId" element={<AssignmentDetailPage />} />
                            <Route path="/teams/:teamId" element={<TeamPage />} />
                            <Route path="/teams/:teamId/members" element={<TeamMembersPage />} />
                            <Route path="/teams/:teamId/deliverables" element={<DeliverablesPage />} />
                            <Route path="/teams/:teamId/contributions" element={<ContributionsPage />} />
                            <Route path="/teams/:teamId/reports" element={<ReportsPage />} />
                            <Route path="/teams/:teamId/board" element={<BoardPage />} />
                            <Route path="/teams/:teamId/records" element={<RecordsPage />} />
                            <Route path="/teams/:teamId/progress" element={<ProgressPage />} />
                            <Route path="/teams/:teamId/evaluation" element={<EvaluationPage />} />
                            <Route path="/teams/:teamId/evaluation-results" element={<EvaluationResultsPage />} />
                        </Route>
                    </Route>
                </Route>

                {/* 없는 주소는 첫 화면으로 보냅니다. */}
                <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
        </BrowserRouter>
    )
}

export default App
