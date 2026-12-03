package com.footprint.backend.dto;

import com.footprint.backend.entity.ReportPartVersion;

import java.time.LocalDateTime;

// 파트의 판 한 줄의 모양입니다. 글쓴이는 파트의 담당 조원과 같아서 담지 않습니다.
public record ReportPartVersionResponse(Long id, int versionNo, String content, LocalDateTime createdAt) {

    // 판 Entity를 응답 DTO로 바꿉니다.
    public static ReportPartVersionResponse from(ReportPartVersion version) {
        return new ReportPartVersionResponse(version.getId(), version.getVersionNo(),
                version.getContent(), version.getCreatedAt());
    }
}
