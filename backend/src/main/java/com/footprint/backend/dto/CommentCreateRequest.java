package com.footprint.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 조원이 기록에 댓글을 달 때 보내는 요청 body의 모양입니다.
public record CommentCreateRequest(
    @NotBlank @Size(max = 1000) String content
) { }
