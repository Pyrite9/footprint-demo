package com.footprint.backend.service;

import com.footprint.backend.entity.ReportPart;
import com.footprint.backend.entity.ReportPartVersion;
import com.footprint.backend.exception.InvalidInputException;
import com.footprint.backend.exception.NotFoundException;
import com.footprint.backend.repository.ReportPartRepository;
import com.footprint.backend.repository.ReportPartVersionRepository;
import org.springframework.stereotype.Service;

// 보고서 파트의 최신 판을 로컬 LLM으로 다듬어 돌려줍니다(X-11). 다듬은 글, 요청한 사람, 요청한 시각은 어디에도 저장하지 않습니다.
// 저장하는 것이 없어서 @Transactional과 과제 단계 검사가 없습니다. 기록 단계와 평가 단계 모두 됩니다.
@Service
public class PolishService {

    private final LlmClient llmClient;
    private final ReportPartRepository reportPartRepository;
    private final ReportPartVersionRepository reportPartVersionRepository;
    private final TeamAccessChecker teamAccessChecker;

    public PolishService(LlmClient llmClient, ReportPartRepository reportPartRepository,
                         ReportPartVersionRepository reportPartVersionRepository, TeamAccessChecker teamAccessChecker) {
        this.llmClient = llmClient;
        this.reportPartRepository = reportPartRepository;
        this.reportPartVersionRepository = reportPartVersionRepository;
        this.teamAccessChecker = teamAccessChecker;
    }

    // AI 기능이 켜져 있으면 true입니다.
    public boolean isEnabled() {
        return llmClient.isEnabled();
    }

    // 설정한 모델 이름을 돌려줍니다. 꺼져 있으면 null입니다.
    public String modelName() {
        return llmClient.modelName();
    }

    // 그 조의 조원이 파트의 최신 판을 다듬습니다. 교수는 403입니다. LLM에는 그 판의 글만 보내고 이름이나 과제 제목은 보내지 않습니다.
    // 검사 순서: AI 기능이 켜져 있는가 → 파트 찾기 → 조원 검사 → 취소 검사 → 글이 있는가
    public PolishedPart polish(Long partId, Long memberId) {
        // 설정이 비어 있으면 꺼지는 곳: AI 기능이 꺼져 있으면 파트를 찾기 전에 404로 끝냅니다.
        if (!llmClient.isEnabled()) {
            throw new NotFoundException("AI 기능이 꺼져 있습니다");
        }
        ReportPart part = reportPartRepository.findById(partId)
                .orElseThrow(() -> new NotFoundException("보고서 파트가 없습니다. id=" + partId));
        teamAccessChecker.checkTeamMember(part.getReport().getTeam(), memberId);
        if (part.isCanceled()) {
            throw new InvalidInputException("취소된 파트는 다듬을 수 없습니다");
        }
        ReportPartVersion latest = reportPartVersionRepository.findFirstByPartIdOrderByVersionNoDesc(partId)
                .orElseThrow(() -> new InvalidInputException("아직 쓴 글이 없습니다"));

        String polished = llmClient.polish(latest.getContent());
        return new PolishedPart(latest, polished);
    }
}
