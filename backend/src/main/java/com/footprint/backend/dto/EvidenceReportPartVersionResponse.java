package com.footprint.backend.dto;

import com.footprint.backend.entity.ReportPartVersion;

import java.time.LocalDateTime;

// 근거 패널에서 파트에 저장한 판 한 줄입니다. 판 번호와 저장 시각만 담고 글(content)은 담지 않습니다.
// 글은 화면이 판 목록(GET /report-parts/{partId}/versions)으로 불러옵니다.
public record EvidenceReportPartVersionResponse(Long id, int versionNo, LocalDateTime createdAt) {

    // 판 Entity를 응답 DTO로 바꿉니다.
    public static EvidenceReportPartVersionResponse from(ReportPartVersion version) {
        return new EvidenceReportPartVersionResponse(version.getId(), version.getVersionNo(), version.getCreatedAt());
    }
}
