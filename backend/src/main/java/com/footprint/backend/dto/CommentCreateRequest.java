package com.footprint.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

// 조원이 기록에 댓글을 달 때 보내는 요청 body의 모양입니다.
// mentionTeamMemberIds: 부를 조원의 조 참여 번호입니다(X-14-3). 칸이 없거나 null이거나 빈 배열이면 아무도 부르지 않습니다.
public record CommentCreateRequest(
    @NotBlank @Size(max = 1000) String content,
    // 배열 자체는 없어도 되지만, 배열 안의 칸이 null이면 안 됩니다. 걸리면 "mentionTeamMemberIds[0]: 값이 없습니다"처럼 나갑니다.
    List<@NotNull Long> mentionTeamMemberIds
) { }
