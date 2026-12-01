package com.footprint.backend.repository;

import com.footprint.backend.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// record_comment 테이블을 저장·조회합니다.
public interface CommentRepository extends JpaRepository<Comment, Long> {

    // 한 산출물의 댓글을 먼저 쓴 것부터 찾습니다.
    List<Comment> findByDeliverableIdOrderByIdAsc(Long deliverableId);

    // 한 기여 항목의 댓글을 먼저 쓴 것부터 찾습니다.
    List<Comment> findByContributionIdOrderByIdAsc(Long contributionId);

    // 한 보고서 파트의 댓글을 먼저 쓴 것부터 찾습니다. ReportPartId는 reportPart.id입니다.
    List<Comment> findByReportPartIdOrderByIdAsc(Long reportPartId);
}
