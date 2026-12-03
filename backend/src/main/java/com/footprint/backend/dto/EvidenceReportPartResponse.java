package com.footprint.backend.dto;

import com.footprint.backend.entity.ReportPart;
import com.footprint.backend.entity.ReportPartVersion;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// 근거 패널의 보고서 파트 한 줄입니다. 파트 목록의 한 줄에 보고서 번호·제목과 판 목록을 더한 모양입니다.
// canceledAt은 취소하지 않았으면 null입니다. versions는 최근 판부터이고, 쓴 글이 없으면 빈 목록입니다. 글자 수와 판의 개수는 담지 않습니다.
public record EvidenceReportPartResponse(Long id, Long reportId, String reportTitle, String title,
                                         Long assigneeMemberId, String assigneeName,
                                         LocalDateTime createdAt, LocalDateTime canceledAt,
                                         List<EvidenceReportPartVersionResponse> versions) {

    // 파트 Entity와 판 목록을 응답 DTO로 바꿉니다. 판 목록에는 다른 파트의 판도 섞여 있어서 이 파트의 판만 고릅니다.
    public static EvidenceReportPartResponse from(ReportPart part, List<ReportPartVersion> allVersions) {
        List<EvidenceReportPartVersionResponse> versions = new ArrayList<>();
        // allVersions가 최근 판부터라서, 고른 판도 최근 판부터입니다.
        for (ReportPartVersion version : allVersions) {
            if (version.getPart().getId().equals(part.getId())) {
                versions.add(EvidenceReportPartVersionResponse.from(version));
            }
        }
        return new EvidenceReportPartResponse(part.getId(), part.getReport().getId(), part.getReport().getTitle(), part.getTitle(),
                part.getAssignee().getMember().getId(), part.getAssignee().getMember().getName(),
                part.getCreatedAt(), part.getCanceledAt(), versions);
    }
}
