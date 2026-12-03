package com.footprint.backend.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

// 조장이 보고서의 파트 순서를 바꿀 때 보내는 요청 body의 모양입니다. 그 보고서의 모든 파트 번호를 새 순서대로 담습니다.
// 빠진 번호, 겹친 번호, null은 여기서 막지 않고 ReportService가 같은 문장으로 거절합니다.
public record ReportPartOrderUpdateRequest(
    @NotEmpty List<Long> partIds
) { }
