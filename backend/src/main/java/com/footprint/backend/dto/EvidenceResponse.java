package com.footprint.backend.dto;

import com.footprint.backend.entity.ReportPart;
import com.footprint.backend.service.TeamMemberEvidence;

import java.util.ArrayList;
import java.util.List;

// 근거 패널에 보여 줄 한 조원의 기록을 종류별로 담습니다. 건수나 점수는 담지 않습니다.
public record EvidenceResponse(List<DeliverableResponse> deliverables, List<ContributionResponse> contributions,
                               List<EvidenceConfirmationResponse> receivedConfirmations,
                               List<EvidenceConfirmationResponse> givenConfirmations,
                               List<EvidenceReportPartResponse> reportParts) {

    // Service가 모은 Entity 묶음을 응답 DTO로 바꿉니다.
    public static EvidenceResponse from(TeamMemberEvidence evidence) {
        // 파트마다 그 파트의 판을 함께 담아야 해서, 판 목록 전체를 같이 넘깁니다.
        List<EvidenceReportPartResponse> reportParts = new ArrayList<>();
        for (ReportPart part : evidence.reportParts()) {
            reportParts.add(EvidenceReportPartResponse.from(part, evidence.reportPartVersions()));
        }
        return new EvidenceResponse(
                evidence.deliverables().stream().map(DeliverableResponse::from).toList(),
                evidence.contributions().stream().map(ContributionResponse::from).toList(),
                evidence.receivedConfirmations().stream().map(EvidenceConfirmationResponse::from).toList(),
                evidence.givenConfirmations().stream().map(EvidenceConfirmationResponse::from).toList(),
                reportParts);
    }
}
