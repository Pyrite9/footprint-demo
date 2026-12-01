package com.footprint.backend.dto;

import com.footprint.backend.entity.Comment;
import com.footprint.backend.service.CommentWithMentions;

import java.time.LocalDateTime;
import java.util.List;

// 댓글 한 줄의 모양입니다. 쓴 조원은 화면에 바로 쓰도록 회원 번호와 이름으로 펼칩니다.
// 어느 기록에 단 댓글인지는 요청한 주소로 이미 알아서 담지 않습니다.
// mentions: 이 댓글에서 부른 조원입니다(X-14-3). 요청에 넣은 순서이고, 부르지 않았으면 빈 배열입니다.
public record CommentResponse(Long id, Long authorMemberId, String authorName, String content, LocalDateTime createdAt,
                              List<CommentMentionResponse> mentions) {

    // 댓글과 부른 기록의 묶음을 응답 DTO로 바꿉니다.
    public static CommentResponse from(CommentWithMentions commentWithMentions) {
        Comment comment = commentWithMentions.comment();
        List<CommentMentionResponse> mentions = commentWithMentions.mentions().stream()
                .map(CommentMentionResponse::from)
                .toList();
        return new CommentResponse(comment.getId(), comment.getAuthor().getMember().getId(),
                comment.getAuthor().getMember().getName(), comment.getContent(), comment.getCreatedAt(), mentions);
    }
}
