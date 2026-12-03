package com.footprint.backend.service;

import com.footprint.backend.entity.Comment;
import com.footprint.backend.entity.CommentMention;

import java.util.List;

// 댓글 하나와 그 댓글에서 부른 기록의 묶음입니다. Service는 Entity를 돌려주는 규칙이라 묶음으로 돌려주고, 응답 모양은 CommentResponse입니다.
// mentions는 저장한 순서(= 요청에 넣은 순서)이고, 아무도 부르지 않았으면 빈 목록입니다.
public record CommentWithMentions(Comment comment, List<CommentMention> mentions) { }
