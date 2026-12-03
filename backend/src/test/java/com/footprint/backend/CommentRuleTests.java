package com.footprint.backend;

import com.footprint.backend.entity.Comment;
import com.footprint.backend.entity.Contribution;
import com.footprint.backend.entity.Deliverable;
import com.footprint.backend.entity.Member;
import com.footprint.backend.entity.MemberType;
import com.footprint.backend.entity.Report;
import com.footprint.backend.entity.ReportPart;
import com.footprint.backend.entity.Team;
import com.footprint.backend.entity.TeamMember;
import com.footprint.backend.repository.CommentRepository;
import com.footprint.backend.repository.ContributionRepository;
import com.footprint.backend.repository.DeliverableRepository;
import com.footprint.backend.repository.MemberRepository;
import com.footprint.backend.repository.ReportPartRepository;
import com.footprint.backend.repository.ReportRepository;
import com.footprint.backend.repository.TeamMemberRepository;
import com.footprint.backend.repository.TeamRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 기록별 스레드 댓글(X-14-2) 규칙을 실제 요청으로 확인합니다. PostgreSQL과 MinIO가 켜져 있어야 합니다.
// 시작 데이터의 1조(student01 조장, student02~05 조원)를 씁니다. student01이 올린 산출물 "기획서.txt"가 있습니다.
// @Transactional: 테스트가 끝나면 데이터베이스 변경을 되돌립니다. 그래서 테스트끼리 서로 영향을 주지 않습니다.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CommentRuleTests {

    private static final String TIME_PATTERN = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}";

    // 평가 단계 오류의 문장입니다. AssignmentPhaseChecker가 돌려줍니다.
    private static final String EVALUATION_PHASE_MESSAGE = "평가 단계에서는 조 운영과 과정 기록을 바꿀 수 없습니다";

    private final TestApi api;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final MemberRepository memberRepository;
    private final DeliverableRepository deliverableRepository;
    private final ContributionRepository contributionRepository;
    private final ReportRepository reportRepository;
    private final ReportPartRepository reportPartRepository;
    private final CommentRepository commentRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager entityManager;

    private Long teamId;
    private List<TeamMember> members;

    // 테스트 클래스는 JUnit이 만들기 때문에, 생성자 주입을 하려면 생성자에 @Autowired를 붙여야 합니다.
    @Autowired
    CommentRuleTests(MockMvc mockMvc, TeamRepository teamRepository, TeamMemberRepository teamMemberRepository,
                     MemberRepository memberRepository, DeliverableRepository deliverableRepository,
                     ContributionRepository contributionRepository, ReportRepository reportRepository,
                     ReportPartRepository reportPartRepository, CommentRepository commentRepository,
                     PasswordEncoder passwordEncoder, EntityManager entityManager) {
        this.api = new TestApi(mockMvc);
        this.teamRepository = teamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.memberRepository = memberRepository;
        this.deliverableRepository = deliverableRepository;
        this.contributionRepository = contributionRepository;
        this.reportRepository = reportRepository;
        this.reportPartRepository = reportPartRepository;
        this.commentRepository = commentRepository;
        this.passwordEncoder = passwordEncoder;
        this.entityManager = entityManager;
    }

    // 시작 데이터의 1조와 조원을 찾아 둡니다. members의 순서는 student01, student02, ...입니다.
    @BeforeEach
    void findSeedTeam() {
        Team team = teamRepository.findByInviteCode("demo-team-1").orElseThrow();
        teamId = team.getId();
        members = teamMemberRepository.findByTeamIdOrderByIdAsc(teamId);
    }

    // 조원이 산출물에 댓글을 달면 쓴 조원이 펼쳐진 모양으로 돌아오고, 쓴 시각은 서버가 넣습니다. 보낸 시각은 무시합니다.
    // 응답에 대상 번호나 건수 칸은 없습니다.
    @Test
    void memberCommentsOnDeliverable() throws Exception {
        String body = "{ \"content\": \"3장 그림 번호가 본문과 다릅니다.\", \"createdAt\": \"2000-01-01T00:00:00\" }";

        api.post(deliverableCommentsPath(seedDeliverableId()), api.login("student02@example.com"), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.authorMemberId").value(members.get(1).getMember().getId()))
                .andExpect(jsonPath("$.authorName").value("이서연"))
                .andExpect(jsonPath("$.content").value("3장 그림 번호가 본문과 다릅니다."))
                .andExpect(jsonPath("$.createdAt").value(matchesPattern(TIME_PATTERN)))
                .andExpect(jsonPath("$.createdAt").value(not(startsWith("2000"))))
                .andExpect(jsonPath("$.deliverableId").doesNotExist())
                .andExpect(jsonPath("$.count").doesNotExist());
    }

    // 세 종류의 기록 모두 댓글이 먼저 쓴 것부터 나옵니다. 같은 조원과 교수가 같은 목록을 봅니다. 응답은 건수 없는 배열입니다.
    @Test
    void threadsOfAllThreeKindsAreOldestFirst() throws Exception {
        String student02 = api.login("student02@example.com");
        String student03 = api.login("student03@example.com");
        List<String> paths = List.of(
                deliverableCommentsPath(seedDeliverableId()),
                "/contributions/" + createContribution() + "/comments",
                "/report-parts/" + createPart() + "/comments");

        for (String path : paths) {
            int first = commentId(api.post(path, student02, commentBody("첫 댓글")));
            int second = commentId(api.post(path, student03, commentBody("둘째 댓글")));
            int third = commentId(api.post(path, student02, commentBody("셋째 댓글")));

            for (String email : List.of("student04@example.com", "professor@example.com")) {
                api.get(path, api.login(email))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$").isArray())
                        .andExpect(jsonPath("$[*].id", contains(first, second, third)))
                        .andExpect(jsonPath("$[*].authorName", contains("이서연", "박도윤", "이서연")))
                        .andExpect(jsonPath("$[*].content", contains("첫 댓글", "둘째 댓글", "셋째 댓글")));
            }
        }
    }

    // 댓글이 없으면 빈 배열입니다.
    @Test
    void emptyThreadIsEmptyArray() throws Exception {
        api.get(deliverableCommentsPath(seedDeliverableId()), api.login("student01@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // 자기가 올린 산출물, 자기가 맡은 항목, 자기가 맡은 파트에도 댓글을 답니다. 완료확인과 다른 점입니다.
    @Test
    void ownerCanCommentOnOwnRecords() throws Exception {
        String leader = api.login("student01@example.com");
        String student02 = api.login("student02@example.com");

        api.post(deliverableCommentsPath(seedDeliverableId()), leader, commentBody("수정본 곧 올립니다"))
                .andExpect(status().isOk());
        api.post("/contributions/" + createContribution() + "/comments", student02, commentBody("내일까지 하겠습니다"))
                .andExpect(status().isOk());
        api.post("/report-parts/" + createPart() + "/comments", student02, commentBody("초안 썼습니다"))
                .andExpect(status().isOk());
    }

    // 역할이 아직 없는 조원도 댓글을 답니다. 산출물 업로드와 다른 점입니다.
    @Test
    void memberWithoutRoleCanComment() throws Exception {
        memberRepository.save(new Member("new-student@example.com", passwordEncoder.encode("pass1234"), "새학생", MemberType.STUDENT));
        String newStudent = api.login("new-student@example.com");
        api.post("/teams/join", newStudent, "{ \"inviteCode\": \"demo-team-1\" }").andExpect(status().isOk());

        api.post(deliverableCommentsPath(seedDeliverableId()), newStudent, commentBody("저도 봤습니다"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorName").value("새학생"));
    }

    // 앞뒤 공백은 지우고 저장합니다. 가운데 줄바꿈은 그대로 둡니다.
    @Test
    void contentIsTrimmed() throws Exception {
        String path = deliverableCommentsPath(seedDeliverableId());
        String student02 = api.login("student02@example.com");

        api.post(path, student02, "{ \"content\": \"  \\n 첫 줄\\n둘째 줄  \\n\" }")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("첫 줄\n둘째 줄"));
        api.get(path, student02).andExpect(jsonPath("$[0].content").value("첫 줄\n둘째 줄"));
    }

    // 공백만 있거나, 칸이 없거나, 1000자를 넘으면 400이고 틀린 칸을 message 끝에 붙입니다(X-7). body가 없어도 400입니다. 1000자는 됩니다.
    @Test
    void wrongContentIsRejected() throws Exception {
        String path = deliverableCommentsPath(seedDeliverableId());
        String student02 = api.login("student02@example.com");

        expectBadRequest(api.post(path, student02, commentBody("   ")), "입력값이 올바르지 않습니다. content: 비어 있습니다");
        expectBadRequest(api.post(path, student02, "{}"), "입력값이 올바르지 않습니다. content: 비어 있습니다");
        expectBadRequest(api.post(path, student02, commentBody("가".repeat(1001))), "입력값이 올바르지 않습니다. content: 1000자 이하여야 합니다");
        expectBadRequest(api.post(path, student02, ""), "요청 body의 형식이 올바르지 않습니다");
        api.post(path, student02, commentBody("가".repeat(1000))).andExpect(status().isOk());
        api.get(path, student02).andExpect(jsonPath("$", hasSize(1)));
    }

    // 교수와 다른 조 학생은 댓글을 달 수 없습니다. 교수는 목록을 보고, 다른 조 학생은 목록도 403입니다.
    @Test
    void professorAndOutsiderCannotComment() throws Exception {
        List<String> paths = List.of(
                deliverableCommentsPath(seedDeliverableId()),
                "/contributions/" + createContribution() + "/comments",
                "/report-parts/" + createPart() + "/comments");
        String professor = api.login("professor@example.com");
        String outsider = api.login("student06@example.com");

        for (String path : paths) {
            TestApi.expectError(api.post(path, professor, commentBody("교수 댓글")), 403, "FORBIDDEN");
            TestApi.expectError(api.post(path, outsider, commentBody("다른 조 댓글")), 403, "FORBIDDEN");
            api.get(path, professor).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
            TestApi.expectError(api.get(path, outsider), 403, "FORBIDDEN");
        }
    }

    // 없는 기록은 등록과 목록 모두 404, 주소의 번호가 숫자가 아니면 400입니다.
    @Test
    void unknownRecordIsNotFound() throws Exception {
        String member = api.login("student02@example.com");

        for (String kind : List.of("deliverables", "contributions", "report-parts")) {
            TestApi.expectError(api.post("/" + kind + "/999999/comments", member, commentBody("댓글")), 404, "NOT_FOUND");
            TestApi.expectError(api.get("/" + kind + "/999999/comments", member), 404, "NOT_FOUND");
            TestApi.expectError(api.post("/" + kind + "/abc/comments", member, commentBody("댓글")), 400, "INVALID_INPUT");
            TestApi.expectError(api.get("/" + kind + "/abc/comments", member), 400, "INVALID_INPUT");
        }
    }

    // 삭제된 산출물에는 새 댓글을 달 수 없습니다. 삭제 전의 댓글은 목록에 남습니다.
    @Test
    void deletedDeliverableKeepsCommentsButRejectsNewOne() throws Exception {
        String uploader = api.login("student02@example.com");
        // 시작 산출물을 지우면 MinIO 파일이 되돌아오지 않아서 새로 올린 파일을 지웁니다.
        MockMultipartFile file = new MockMultipartFile("file", "지울 파일.txt", "text/plain", "내용".getBytes(StandardCharsets.UTF_8));
        String uploaded = api.upload("/teams/" + teamId + "/deliverables", uploader, file)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        int deliverableId = JsonPath.read(uploaded, "$.id");
        String path = deliverableCommentsPath(deliverableId);
        api.post(path, api.login("student03@example.com"), commentBody("삭제 전 댓글")).andExpect(status().isOk());

        api.delete("/deliverables/" + deliverableId, uploader).andExpect(status().isOk());

        expectBadRequest(api.post(path, uploader, commentBody("삭제 뒤 댓글")), "삭제된 산출물에는 댓글을 달 수 없습니다");
        api.get(path, api.login("professor@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].content").value("삭제 전 댓글"));
    }

    // 취소된 기여 항목에는 새 댓글을 달 수 없습니다. 취소 전의 댓글은 목록에 남습니다.
    @Test
    void canceledContributionKeepsCommentsButRejectsNewOne() throws Exception {
        String leader = api.login("student01@example.com");
        String path = "/contributions/" + createContribution() + "/comments";
        api.post(path, leader, commentBody("취소 전 댓글")).andExpect(status().isOk());
        api.post(path.replace("/comments", "/cancel"), leader, "").andExpect(status().isOk());

        expectBadRequest(api.post(path, leader, commentBody("취소 뒤 댓글")), "취소된 항목에는 댓글을 달 수 없습니다");
        api.get(path, leader)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].content").value("취소 전 댓글"));
    }

    // 취소된 보고서 파트에는 새 댓글을 달 수 없습니다. 취소 전의 댓글은 목록에 남습니다.
    @Test
    void canceledPartKeepsCommentsButRejectsNewOne() throws Exception {
        String leader = api.login("student01@example.com");
        int partId = createPart();
        String path = "/report-parts/" + partId + "/comments";
        api.post(path, api.login("student03@example.com"), commentBody("취소 전 댓글")).andExpect(status().isOk());
        api.post("/report-parts/" + partId + "/cancel", leader, "").andExpect(status().isOk());

        expectBadRequest(api.post(path, leader, commentBody("취소 뒤 댓글")), "취소된 파트에는 댓글을 달 수 없습니다");
        api.get(path, leader)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].content").value("취소 전 댓글"));
    }

    // 평가 단계에서는 조원도 댓글을 달 수 없습니다. 권한 검사가 먼저라 교수는 403입니다. 목록은 조원과 교수 모두 그대로 봅니다.
    // 평가 단계의 조에는 API로 댓글과 파트를 만들 수 없어서 Repository로 바로 저장해 둡니다.
    @Test
    void evaluationPhaseBlocksCommentButKeepsThread() throws Exception {
        Team evaluationTeam = teamRepository.findByInviteCode("demo-evaluation-1").orElseThrow();
        List<TeamMember> evaluationMembers = teamMemberRepository.findByTeamIdOrderByIdAsc(evaluationTeam.getId());
        Deliverable deliverable = deliverableRepository.findByTeamMemberTeamIdOrderByIdDesc(evaluationTeam.getId()).get(0);
        Contribution contribution = contributionRepository.findByTeamIdOrderByIdDesc(evaluationTeam.getId()).get(0);
        Report report = reportRepository.save(new Report(evaluationTeam, "최종 보고서"));
        ReportPart part = reportPartRepository.save(new ReportPart(report, evaluationMembers.get(1), "1. 개요", 1));
        commentRepository.save(new Comment(evaluationMembers.get(0), deliverable, "기록 단계 댓글"));
        commentRepository.save(new Comment(evaluationMembers.get(0), contribution, "기록 단계 댓글"));
        commentRepository.save(new Comment(evaluationMembers.get(0), part, "기록 단계 댓글"));
        List<String> paths = List.of(
                deliverableCommentsPath(deliverable.getId()),
                "/contributions/" + contribution.getId() + "/comments",
                "/report-parts/" + part.getId() + "/comments");
        String member = api.login("student02@example.com");
        String professor = api.login("professor@example.com");

        for (String path : paths) {
            expectBadRequest(api.post(path, member, commentBody("평가 단계 댓글")), EVALUATION_PHASE_MESSAGE);
            TestApi.expectError(api.post(path, professor, commentBody("평가 단계 댓글")), 403, "FORBIDDEN");
            for (String token : List.of(member, professor)) {
                api.get(path, token)
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$", hasSize(1)))
                        .andExpect(jsonPath("$[0].content").value("기록 단계 댓글"));
            }
        }
    }

    // 대상 열이 둘 채워진 행은 데이터베이스의 check 제약이 막습니다(V8). Entity 생성자로는 만들 수 없어서 SQL로 바로 넣어 봅니다.
    @Test
    void databaseRejectsCommentWithTwoTargets() {
        Deliverable deliverable = deliverableRepository.findByTeamMemberTeamIdOrderByIdDesc(teamId).get(0);
        Contribution contribution = contributionRepository.findByTeamIdOrderByIdDesc(teamId).get(0);

        assertThrows(PersistenceException.class, () -> entityManager.createNativeQuery("""
                        insert into record_comment (author_id, deliverable_id, contribution_id, content, created_at)
                        values (?1, ?2, ?3, '댓글', now())
                        """)
                .setParameter(1, members.get(1).getId())
                .setParameter(2, deliverable.getId())
                .setParameter(3, contribution.getId())
                .executeUpdate());
    }

    // 대상 열이 모두 빈 행도 check 제약이 막습니다.
    @Test
    void databaseRejectsCommentWithoutTarget() {
        assertThrows(PersistenceException.class, () -> entityManager.createNativeQuery("""
                        insert into record_comment (author_id, content, created_at)
                        values (?1, '댓글', now())
                        """)
                .setParameter(1, members.get(1).getId())
                .executeUpdate());
    }

    // 댓글에서 조원을 부르면 응답의 mentions에 그 조원이 담기고, 불린 조원이 알림을 한 줄 받습니다(X-14-3).
    // 알림 문장은 기록의 종류마다 다르고 댓글의 글은 담지 않습니다. 알림은 최근 것부터 나옵니다.
    @Test
    void mentionNotifiesMemberOnAllThreeKinds() throws Exception {
        String student02 = api.login("student02@example.com");
        TeamMember student03 = members.get(2);
        String body = "{ \"content\": \"확인 부탁드립니다\", \"mentionTeamMemberIds\": [" + student03.getId() + "] }";

        for (String path : List.of(
                deliverableCommentsPath(seedDeliverableId()),
                "/contributions/" + createContribution() + "/comments",
                "/report-parts/" + createPart() + "/comments")) {
            api.post(path, student02, body)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.mentions", hasSize(1)))
                    .andExpect(jsonPath("$.mentions[0].memberId").value(student03.getMember().getId()))
                    .andExpect(jsonPath("$.mentions[0].name").value("박도윤"));
        }

        api.get("/notifications", api.login("student03@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.type == 'COMMENT_MENTIONED')].message", contains(
                        "[발자국 데모 과제 1조] 이서연 님이 보고서 \"중간 보고서\"의 파트 \"3. 구현\"의 댓글에서 불렀습니다.",
                        "[발자국 데모 과제 1조] 이서연 님이 기여 항목 \"회의 진행\"의 댓글에서 불렀습니다.",
                        "[발자국 데모 과제 1조] 이서연 님이 산출물 \"기획서.txt\"의 댓글에서 불렀습니다.")))
                .andExpect(jsonPath("$[?(@.type == 'COMMENT_MENTIONED')].teamId", contains(
                        teamId.intValue(), teamId.intValue(), teamId.intValue())));
    }

    // 여럿을 부르면 요청에 넣은 순서대로 mentions에 담기고, 불린 조원마다 한 줄씩 받습니다. 쓴 조원과 불리지 않은 조원은 받지 않습니다.
    // 목록에서도 같은 순서입니다.
    @Test
    void mentionsKeepRequestOrderAndNotifyEachOnce() throws Exception {
        String path = deliverableCommentsPath(seedDeliverableId());
        String student02 = api.login("student02@example.com");
        String body = "{ \"content\": \"같이 봐 주세요\", \"mentionTeamMemberIds\": ["
                + members.get(4).getId() + ", " + members.get(0).getId() + ", " + members.get(2).getId() + "] }";

        api.post(path, student02, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mentions[*].memberId", contains(memberIdOf(4), memberIdOf(0), memberIdOf(2))))
                .andExpect(jsonPath("$.mentions[*].name", contains("정하준", "김민준", "박도윤")));
        api.get(path, student02)
                .andExpect(jsonPath("$[0].mentions[*].name", contains("정하준", "김민준", "박도윤")));

        for (String email : List.of("student05@example.com", "student01@example.com", "student03@example.com")) {
            api.get("/notifications", api.login(email))
                    .andExpect(jsonPath("$[?(@.type == 'COMMENT_MENTIONED')]", hasSize(1)));
        }
        for (String email : List.of("student02@example.com", "student04@example.com", "professor@example.com")) {
            api.get("/notifications", api.login(email))
                    .andExpect(jsonPath("$[?(@.type == 'COMMENT_MENTIONED')]", hasSize(0)));
        }
    }

    // 칸이 없거나, null이거나, 빈 배열이면 아무도 부르지 않습니다. mentions는 빈 배열이고 알림은 없습니다.
    @Test
    void noMentionMeansEmptyMentionsAndNoNotification() throws Exception {
        String path = deliverableCommentsPath(seedDeliverableId());
        String student02 = api.login("student02@example.com");

        for (String body : List.of(
                commentBody("부르지 않음"),
                "{ \"content\": \"부르지 않음\", \"mentionTeamMemberIds\": null }",
                "{ \"content\": \"부르지 않음\", \"mentionTeamMemberIds\": [] }")) {
            api.post(path, student02, body)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.mentions").isArray())
                    .andExpect(jsonPath("$.mentions", hasSize(0)));
        }
        api.get(path, student02).andExpect(jsonPath("$[*].mentions[*]", hasSize(0)));

        for (int i = 1; i <= 5; i++) {
            api.get("/notifications", api.login("student0" + i + "@example.com"))
                    .andExpect(jsonPath("$[?(@.type == 'COMMENT_MENTIONED')]", hasSize(0)));
        }
    }

    // 같은 조원을 두 번, 다른 조의 조원, 없는 번호, 자기 자신을 부르면 400이고 댓글도 알림도 저장되지 않습니다.
    // 다른 과제에서 같은 학생의 조 참여 번호(평가 단계 과제의 student03)도 이 조의 조원이 아니라서 400입니다.
    // 검사 순서는 두 번 → 이 조의 조원 → 자기 자신입니다. 배열 안의 null은 형식 오류로 칸 이름을 붙입니다(X-7).
    @Test
    void wrongMentionsAreRejectedAndNothingIsSaved() throws Exception {
        String path = deliverableCommentsPath(seedDeliverableId());
        String student02 = api.login("student02@example.com");
        Long self = members.get(1).getId();
        Long student03 = members.get(2).getId();
        Team otherTeam = teamRepository.findByInviteCode("demo-team-2").orElseThrow();
        Long otherTeamMember = teamMemberRepository.findByTeamIdOrderByIdAsc(otherTeam.getId()).get(1).getId();
        Team evaluationTeam = teamRepository.findByInviteCode("demo-evaluation-1").orElseThrow();
        Long sameStudentOtherAssignment = teamMemberRepository.findByTeamIdOrderByIdAsc(evaluationTeam.getId()).get(2).getId();

        expectBadRequest(api.post(path, student02, mentionBody(student03 + ", " + student03)), "같은 조원을 두 번 부를 수 없습니다");
        expectBadRequest(api.post(path, student02, mentionBody(String.valueOf(otherTeamMember))), "이 조의 조원만 부를 수 있습니다");
        expectBadRequest(api.post(path, student02, mentionBody(String.valueOf(sameStudentOtherAssignment))), "이 조의 조원만 부를 수 있습니다");
        expectBadRequest(api.post(path, student02, mentionBody("999999")), "이 조의 조원만 부를 수 있습니다");
        expectBadRequest(api.post(path, student02, mentionBody(String.valueOf(self))), "자기 자신은 부를 수 없습니다");
        // 순서 확인: 자신이 두 번이면 "두 번"이 먼저, 자신과 없는 번호면 "이 조의 조원"이 먼저입니다.
        expectBadRequest(api.post(path, student02, mentionBody(self + ", " + self)), "같은 조원을 두 번 부를 수 없습니다");
        expectBadRequest(api.post(path, student02, mentionBody(self + ", 999999")), "이 조의 조원만 부를 수 있습니다");
        // 앞의 조원이 맞아도 뒤에 틀린 번호가 있으면 아무것도 저장하지 않습니다.
        expectBadRequest(api.post(path, student02, mentionBody(student03 + ", " + self)), "자기 자신은 부를 수 없습니다");
        expectBadRequest(api.post(path, student02, mentionBody("null")),
                "입력값이 올바르지 않습니다. mentionTeamMemberIds[0]: 값이 없습니다");
        expectBadRequest(api.post(path, student02, mentionBody("\"abc\"")),
                "요청 body의 형식이 올바르지 않습니다. mentionTeamMemberIds[0]: 정수여야 합니다");

        api.get(path, student02).andExpect(jsonPath("$", hasSize(0)));
        api.get("/notifications", api.login("student03@example.com"))
                .andExpect(jsonPath("$[?(@.type == 'COMMENT_MENTIONED')]", hasSize(0)));
    }

    // 목록에서 댓글마다 그 댓글에서 부른 조원만 담깁니다. 부르지 않은 댓글은 빈 배열입니다.
    @Test
    void threadShowsEachCommentsOwnMentions() throws Exception {
        String path = "/contributions/" + createContribution() + "/comments";
        String student02 = api.login("student02@example.com");
        String student03 = api.login("student03@example.com");

        api.post(path, student02, "{ \"content\": \"첫 댓글\", \"mentionTeamMemberIds\": [" + members.get(2).getId() + "] }")
                .andExpect(status().isOk());
        api.post(path, student03, commentBody("둘째 댓글")).andExpect(status().isOk());
        api.post(path, student03, "{ \"content\": \"셋째 댓글\", \"mentionTeamMemberIds\": ["
                + members.get(3).getId() + ", " + members.get(0).getId() + "] }").andExpect(status().isOk());

        api.get(path, api.login("professor@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mentions[*].name", contains("박도윤")))
                .andExpect(jsonPath("$[1].mentions", hasSize(0)))
                .andExpect(jsonPath("$[2].mentions[*].name", contains("최서윤", "김민준")))
                .andExpect(jsonPath("$[2].mentions[*].memberId", contains(memberIdOf(3), memberIdOf(0))));
    }

    // 400 INVALID_INPUT이고 메시지가 같은지 확인합니다.
    private void expectBadRequest(ResultActions result, String message) throws Exception {
        TestApi.expectError(result, 400, "INVALID_INPUT");
        result.andExpect(jsonPath("$.message").value(message));
    }

    // 1조의 시작 산출물 중 student01이 올린 "기획서.txt"의 번호입니다.
    private int seedDeliverableId() throws Exception {
        String list = api.get("/teams/" + teamId + "/deliverables", api.login("student01@example.com"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<Integer> ids = JsonPath.read(list, "$[?(@.fileName == '기획서.txt')].id");
        return ids.get(0);
    }

    // student02가 맡은 기여 항목을 새로 등록하고 번호를 돌려줍니다. 보고 전 상태입니다.
    private int createContribution() throws Exception {
        String body = "{ \"title\": \"회의 진행\", \"teamMemberId\": " + members.get(1).getId() + " }";
        String created = api.post("/teams/" + teamId + "/contributions", api.login("student01@example.com"), body)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(created, "$.id");
    }

    // 조장이 보고서를 만들고 student02가 맡은 파트를 등록해 파트 번호를 돌려줍니다.
    private int createPart() throws Exception {
        String leader = api.login("student01@example.com");
        String report = api.post("/teams/" + teamId + "/reports", leader, "{ \"title\": \"중간 보고서\" }")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int reportId = JsonPath.read(report, "$.id");
        String body = "{ \"title\": \"3. 구현\", \"teamMemberId\": " + members.get(1).getId() + " }";
        String part = api.post("/reports/" + reportId + "/parts", leader, body)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(part, "$.id");
    }

    // 산출물 댓글 주소입니다.
    private String deliverableCommentsPath(long deliverableId) {
        return "/deliverables/" + deliverableId + "/comments";
    }

    // 댓글 등록 요청 body를 만듭니다. 따옴표와 줄바꿈이 없는 글에만 씁니다.
    private String commentBody(String content) {
        return "{ \"content\": \"" + content + "\" }";
    }

    // 부를 조원 칸을 담은 댓글 등록 요청 body를 만듭니다. ids는 배열 안에 그대로 들어갈 글자입니다(예: "12, 13").
    private String mentionBody(String ids) {
        return "{ \"content\": \"불러 봅니다\", \"mentionTeamMemberIds\": [" + ids + "] }";
    }

    // 1조 members의 index번째 조원의 회원 번호입니다. JSON의 숫자는 Integer로 읽혀서 contains 비교에 맞게 int로 바꿉니다.
    private int memberIdOf(int index) {
        return members.get(index).getMember().getId().intValue();
    }

    // 등록 요청이 성공했는지 보고 새 댓글의 번호를 돌려줍니다.
    private int commentId(ResultActions result) throws Exception {
        return JsonPath.read(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
