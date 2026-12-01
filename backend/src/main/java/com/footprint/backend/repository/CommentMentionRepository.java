package com.footprint.backend.repository;

import com.footprint.backend.entity.CommentMention;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// record_comment_mention 테이블을 저장·조회합니다.
// 메서드 이름의 CommentDeliverableId는 comment.deliverable.id처럼 연관을 따라간 필드를 뜻합니다.
// 한 기록에 달린 모든 댓글의 멘션을 한 번에 찾아서, 댓글마다 따로 조회하지 않게 합니다.
public interface CommentMentionRepository extends JpaRepository<CommentMention, Long> {

    // 한 산출물의 댓글들에서 부른 기록을 저장한 순서로 찾습니다.
    List<CommentMention> findByCommentDeliverableIdOrderByIdAsc(Long deliverableId);

    // 한 기여 항목의 댓글들에서 부른 기록을 저장한 순서로 찾습니다.
    List<CommentMention> findByCommentContributionIdOrderByIdAsc(Long contributionId);

    // 한 보고서 파트의 댓글들에서 부른 기록을 저장한 순서로 찾습니다.
    List<CommentMention> findByCommentReportPartIdOrderByIdAsc(Long reportPartId);
}
