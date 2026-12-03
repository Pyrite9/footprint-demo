package com.footprint.backend.dto;

import com.footprint.backend.entity.CommentMention;

// 댓글에서 부른 조원 한 명의 모양입니다. 화면에 바로 쓰도록 회원 번호와 이름으로 펼칩니다.
public record CommentMentionResponse(Long memberId, String name) {

    // 부른 기록 Entity를 응답 DTO로 바꿉니다.
    public static CommentMentionResponse from(CommentMention mention) {
        return new CommentMentionResponse(mention.getTeamMember().getMember().getId(),
                mention.getTeamMember().getMember().getName());
    }
}
