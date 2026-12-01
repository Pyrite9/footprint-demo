package com.footprint.backend.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

// record_comment 테이블과 대응합니다. 조원이 산출물, 기여 항목, 보고서 파트 하나에 단 댓글 하나가 행 하나입니다.
// 대상은 산출물(deliverable), 기여 항목(contribution), 보고서 파트(reportPart) 중 하나만 채웁니다. 대상 열을 셋으로 나눠 외래 키 제약을 유지합니다.
// "세 대상 중 정확히 하나만 값"은 데이터베이스의 check 제약도 막습니다(V8 migration). 여러 칸을 함께 보는 조건이라 여기 어노테이션으로는 적을 수 없습니다.
// 등록한 댓글은 고치거나 지우지 않아서 값을 바꾸는 메서드가 없습니다.
// 테이블 이름을 comment로 두면 SQL의 COMMENT 문과 헷갈려서 record_comment로 정합니다.
@Entity
@Table(name = "record_comment")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 댓글을 쓴 조원의 조 참여 기록입니다.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    private TeamMember author;

    // 댓글을 단 산출물입니다. 다른 대상에 단 행에서는 null입니다.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deliverable_id")
    private Deliverable deliverable;

    // 댓글을 단 기여 항목입니다. 다른 대상에 단 행에서는 null입니다.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contribution_id")
    private Contribution contribution;

    // 댓글을 단 보고서 파트입니다. 다른 대상에 단 행에서는 null입니다.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_part_id")
    private ReportPart reportPart;

    // 댓글 내용입니다. 앞뒤 공백을 지운 값을 저장합니다.
    @Column(nullable = false, length = 1000)
    private String content;

    // 쓴 시각입니다. 서버가 기록하고, 사용자가 보낸 시각은 받지 않습니다.
    @Column(nullable = false)
    private LocalDateTime createdAt;

    // 산출물에 단 댓글을 만듭니다.
    public Comment(TeamMember author, Deliverable deliverable, String content) {
        this.author = author;
        this.deliverable = deliverable;
        this.content = content;
        this.createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    // 기여 항목에 단 댓글을 만듭니다.
    public Comment(TeamMember author, Contribution contribution, String content) {
        this.author = author;
        this.contribution = contribution;
        this.content = content;
        this.createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    // 보고서 파트에 단 댓글을 만듭니다.
    public Comment(TeamMember author, ReportPart reportPart, String content) {
        this.author = author;
        this.reportPart = reportPart;
        this.content = content;
        this.createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }
}
