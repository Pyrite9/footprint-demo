package com.footprint.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 담당 조원이 파트의 글을 저장할 때 보내는 요청 body의 모양입니다. content는 Markdown 텍스트입니다.
public record ReportPartVersionCreateRequest(
    @NotBlank @Size(max = 20000) String content
) { }
