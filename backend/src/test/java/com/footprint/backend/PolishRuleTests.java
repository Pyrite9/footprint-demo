package com.footprint.backend;

import com.footprint.backend.entity.Report;
import com.footprint.backend.entity.ReportPart;
import com.footprint.backend.entity.ReportPartVersion;
import com.footprint.backend.entity.Team;
import com.footprint.backend.entity.TeamMember;
import com.footprint.backend.exception.LlmUnavailableException;
import com.footprint.backend.repository.ReportPartRepository;
import com.footprint.backend.repository.ReportPartVersionRepository;
import com.footprint.backend.repository.ReportRepository;
import com.footprint.backend.repository.TeamMemberRepository;
import com.footprint.backend.repository.TeamRepository;
import com.footprint.backend.service.LlmClient;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// AI 문체·맞춤법 정리(X-11) 규칙을 실제 요청으로 확인합니다. PostgreSQL과 MinIO가 켜져 있어야 합니다.
// 시작 데이터의 1조(student01 조장, student02~05 조원)를 씁니다. 실제 LLM은 부르지 않습니다.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PolishRuleTests {

    // LLM 서버가 답하지 않았을 때의 문장입니다. LlmUnavailableException이 돌려줍니다.
    private static final String LLM_UNAVAILABLE_MESSAGE = "AI가 응답하지 않았습니다. 잠시 뒤 다시 시도해 주세요";

    // 테스트에는 LLM 서버가 없어서 LlmClient를 Mockito 대역으로 바꿉니다.
    // 대역은 when(...)으로 정하지 않으면 false, null을 돌려줍니다. 그래서 정하지 않은 테스트에서는 AI 기능이 꺼져 있습니다.
    @MockitoBean
    private LlmClient llmClient;

    private final TestApi api;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final ReportRepository reportRepository;
    private final ReportPartRepository reportPartRepository;
    private final ReportPartVersionRepository reportPartVersionRepository;

    private Long teamId;
    private List<TeamMember> members;

    // 테스트 클래스는 JUnit이 만들기 때문에, 생성자 주입을 하려면 생성자에 @Autowired를 붙여야 합니다.
    @Autowired
    PolishRuleTests(MockMvc mockMvc, TeamRepository teamRepository, TeamMemberRepository teamMemberRepository,
                    ReportRepository reportRepository, ReportPartRepository reportPartRepository,
                    ReportPartVersionRepository reportPartVersionRepository) {
        this.api = new TestApi(mockMvc);
        this.teamRepository = teamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.reportRepository = reportRepository;
        this.reportPartRepository = reportPartRepository;
        this.reportPartVersionRepository = reportPartVersionRepository;
    }

    // 시작 데이터의 1조와 조원을 찾아 둡니다. members의 순서는 student01, student02, ...입니다.
    @BeforeEach
    void findSeedTeam() {
        Team team = teamRepository.findByInviteCode("demo-team-1").orElseThrow();
        teamId = team.getId();
        members = teamMemberRepository.findByTeamIdOrderByIdAsc(teamId);
    }

    // 꺼져 있으면 상태는 false와 null이고, 다듬기는 파트를 찾기 전에 404입니다. 없는 파트 번호여도 같은 404 문장입니다.
    @Test
    void disabledAiReturnsStatusFalseAndNotFound() throws Exception {
        String member = api.login("student02@example.com");
        int partId = createPartWithVersion("둘째 조원의 글");

        api.get("/ai/status", member)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.model").isEmpty());
        expectError(api.post(polishPath(partId), member, ""), 404, "NOT_FOUND", "AI 기능이 꺼져 있습니다");
        expectError(api.post(polishPath(999999), member, ""), 404, "NOT_FOUND", "AI 기능이 꺼져 있습니다");
        verify(llmClient, never()).polish(anyString());
    }

    // 켜져 있으면 상태는 true와 모델 이름입니다. 교수도 상태를 봅니다. token이 없으면 401입니다.
    @Test
    void enabledAiReturnsModelName() throws Exception {
        enableAi();

        for (String email : List.of("student02@example.com", "professor@example.com")) {
            api.get("/ai/status", api.login(email))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.enabled").value(true))
                    .andExpect(jsonPath("$.model").value("test-model"));
        }
        TestApi.expectError(api.getWithoutToken("/ai/status"), 401, "UNAUTHORIZED");
    }

    // 조원이 부르면 최신 판의 글을 LLM에 그대로 넘기고, LLM이 돌려준 글을 파트 번호·판 번호와 함께 돌려줍니다.
    // 담당이 아닌 조원과 조장도 부를 수 있습니다.
    @Test
    void memberPolishesLatestVersion() throws Exception {
        enableAi();
        String assignee = api.login("student02@example.com");
        int partId = createPartWithVersion("첫 판");
        api.post(versionsPath(partId), assignee, "{ \"content\": \"  ## 3. 구현\\n둘째 판 글  \" }").andExpect(status().isOk());
        when(llmClient.polish("  ## 3. 구현\n둘째 판 글  ")).thenReturn("## 3. 구현\n고친 글");

        for (String email : List.of("student02@example.com", "student03@example.com", "student01@example.com")) {
            api.post(polishPath(partId), api.login(email), "")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.partId").value(partId))
                    .andExpect(jsonPath("$.versionNo").value(2))
                    .andExpect(jsonPath("$.content").value("## 3. 구현\n고친 글"));
        }
        verify(llmClient, never()).polish("첫 판");
    }

    // 교수와 다른 조 학생은 403이고 LLM을 부르지 않습니다.
    @Test
    void professorAndOtherTeamAreForbidden() throws Exception {
        enableAi();
        int partId = createPartWithVersion("둘째 조원의 글");

        for (String email : List.of("professor@example.com", "student06@example.com")) {
            TestApi.expectError(api.post(polishPath(partId), api.login(email), ""), 403, "FORBIDDEN");
        }
        verify(llmClient, never()).polish(anyString());
    }

    // 없는 파트는 404, 주소의 번호가 숫자가 아니면 400입니다.
    @Test
    void wrongPartIsRejected() throws Exception {
        enableAi();
        String member = api.login("student02@example.com");

        expectError(api.post(polishPath(999999), member, ""), 404, "NOT_FOUND", "보고서 파트가 없습니다. id=999999");
        TestApi.expectError(api.post("/report-parts/abc/polish", member, ""), 400, "INVALID_INPUT");
    }

    // 취소된 파트는 쓴 판이 있어도 400이고 LLM을 부르지 않습니다.
    @Test
    void canceledPartIsRejected() throws Exception {
        enableAi();
        int partId = createPartWithVersion("취소 전 글");
        api.post("/report-parts/" + partId + "/cancel", api.login("student01@example.com"), "").andExpect(status().isOk());

        expectError(api.post(polishPath(partId), api.login("student02@example.com"), ""), 400, "INVALID_INPUT",
                "취소된 파트는 다듬을 수 없습니다");
        verify(llmClient, never()).polish(anyString());
    }

    // 아직 판이 없는 파트는 400입니다.
    @Test
    void partWithoutVersionIsRejected() throws Exception {
        enableAi();
        int partId = createPart(createReport());

        expectError(api.post(polishPath(partId), api.login("student02@example.com"), ""), 400, "INVALID_INPUT",
                "아직 쓴 글이 없습니다");
        verify(llmClient, never()).polish(anyString());
    }

    // LLM이 답하지 않으면 500 SERVER_ERROR와 다시 시도하라는 문장입니다.
    @Test
    void llmFailureReturnsServerError() throws Exception {
        enableAi();
        int partId = createPartWithVersion("둘째 조원의 글");
        when(llmClient.polish(anyString())).thenThrow(new LlmUnavailableException("HTTP 500"));

        expectError(api.post(polishPath(partId), api.login("student02@example.com"), ""), 500, "SERVER_ERROR",
                LLM_UNAVAILABLE_MESSAGE);
    }

    // 다듬어도 아무것도 저장하지 않습니다. 판 목록과 기록 열람의 줄 수가 그대로입니다.
    @Test
    void polishSavesNothing() throws Exception {
        enableAi();
        String member = api.login("student02@example.com");
        int partId = createPartWithVersion("둘째 조원의 글");
        when(llmClient.polish(anyString())).thenReturn("고친 글");
        int versionsBefore = countOf(api.get(versionsPath(partId), member).andReturn().getResponse().getContentAsString());
        int recordsBefore = countOf(api.get(recordsPath(), member).andReturn().getResponse().getContentAsString());

        api.post(polishPath(partId), member, "").andExpect(status().isOk());

        api.get(versionsPath(partId), member)
                .andExpect(jsonPath("$.length()").value(versionsBefore))
                .andExpect(jsonPath("$[0].content").value("둘째 조원의 글"));
        api.get(recordsPath(), member).andExpect(jsonPath("$.length()").value(recordsBefore));
        assertThat(versionsBefore).isEqualTo(1);
    }

    // 평가 단계에서도 다듬을 수 있습니다. 평가 단계의 조에는 API로 파트와 판을 만들 수 없어서 Repository로 바로 저장해 둡니다.
    @Test
    void evaluationPhaseAllowsPolish() throws Exception {
        enableAi();
        Team evaluationTeam = teamRepository.findByInviteCode("demo-evaluation-1").orElseThrow();
        TeamMember assigneeMember = teamMemberRepository.findByTeamIdOrderByIdAsc(evaluationTeam.getId()).get(1);
        Report report = reportRepository.save(new Report(evaluationTeam, "최종 보고서"));
        ReportPart part = reportPartRepository.save(new ReportPart(report, assigneeMember, "1. 개요", 1));
        reportPartVersionRepository.save(new ReportPartVersion(part, 1, "기록 단계에 쓴 글"));
        when(llmClient.polish("기록 단계에 쓴 글")).thenReturn("고친 글");

        api.post(polishPath(part.getId()), api.login(assigneeMember.getMember().getEmail()), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versionNo").value(1))
                .andExpect(jsonPath("$.content").value("고친 글"));
    }

    // 대역이 AI 기능이 켜진 것처럼 답하게 합니다.
    private void enableAi() {
        when(llmClient.isEnabled()).thenReturn(true);
        when(llmClient.modelName()).thenReturn("test-model");
    }

    // 상태 코드, code, message를 함께 확인합니다.
    private void expectError(ResultActions result, int httpStatus, String code,
                             String message) throws Exception {
        TestApi.expectError(result, httpStatus, code);
        result.andExpect(jsonPath("$.message").value(message));
    }

    // 조장이 보고서를 만들고 둘째 조원(student02)이 담당인 파트를 등록한 뒤, 담당 조원이 판 하나를 저장합니다. 파트 번호를 돌려줍니다.
    private int createPartWithVersion(String content) throws Exception {
        int partId = createPart(createReport());
        api.post(versionsPath(partId), api.login("student02@example.com"), "{ \"content\": \"" + content + "\" }")
                .andExpect(status().isOk());
        return partId;
    }

    // 조장이 보고서를 만들고 번호를 돌려줍니다.
    private int createReport() throws Exception {
        String response = api.post("/teams/" + teamId + "/reports", api.login("student01@example.com"), "{ \"title\": \"중간 보고서\" }")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    // 조장이 둘째 조원(student02)이 담당인 파트를 등록하고 번호를 돌려줍니다.
    private int createPart(int reportId) throws Exception {
        String body = """
                { "title": "3. 구현", "teamMemberId": %d }
                """.formatted(members.get(1).getId());
        String response = api.post("/reports/" + reportId + "/parts", api.login("student01@example.com"), body)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    // JSON 배열 응답의 줄 수를 셉니다.
    private int countOf(String jsonArray) {
        return JsonPath.read(jsonArray, "$.length()");
    }

    // 다듬기 주소입니다.
    private String polishPath(long partId) {
        return "/report-parts/" + partId + "/polish";
    }

    // 파트의 판 저장·목록 주소입니다.
    private String versionsPath(long partId) {
        return "/report-parts/" + partId + "/versions";
    }

    // 1조의 기록 열람 주소입니다.
    private String recordsPath() {
        return "/teams/" + teamId + "/records";
    }
}
