package com.footprint.backend.dto;

import com.footprint.backend.entity.Comment;

import java.time.LocalDateTime;

// 댓글 한 줄의 모양입니다. 쓴 조원은 화면에 바로 쓰도록 회원 번호와 이름으로 펼칩니다.
// 어느 기록에 단 댓글인지는 요청한 주소로 이미 알아서 담지 않습니다.
public record CommentResponse(Long id, Long authorMemberId, String authorName, String content, LocalDateTime createdAt) {

    // 댓글 Entity를 응답 DTO로 바꿉니다.
    public static CommentResponse from(Comment comment) {
        return new CommentResponse(comment.getId(), comment.getAuthor().getMember().getId(),
                comment.getAuthor().getMember().getName(), comment.getContent(), comment.getCreatedAt());
    }
}
