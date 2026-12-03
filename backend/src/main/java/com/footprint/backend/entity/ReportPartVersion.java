package com.footprint.backend.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

// report_part_version 테이블과 대응합니다. 보고서 파트의 글을 한 번 저장한 기록(판)입니다.
// 저장할 때마다 새 행을 만들고, 저장한 판은 고치거나 지우지 않습니다. 그래서 값을 바꾸는 메서드가 없습니다.
// 글쓴이 칸은 두지 않습니다. 판은 파트의 담당 조원만 쓰고, 담당은 바뀌지 않기 때문입니다.
// (report_part_id, version_no)의 unique 제약은 migration V6에 있습니다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReportPartVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 이 판이 속한 파트입니다.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_part_id", nullable = false)
    private ReportPart part;

    // 판 번호입니다. 파트마다 1부터 서버가 매깁니다.
    @Column(nullable = false)
    private int versionNo;

    // 글 본문(Markdown)입니다. 긴 글이라 varchar(255) 대신 길이 20000으로 둡니다.
    @Column(nullable = false, length = 20000)
    private String content;

    // 저장한 시각입니다. 서버가 기록하고, 사용자가 보낸 시각은 받지 않습니다.
    @Column(nullable = false)
    private LocalDateTime createdAt;

    public ReportPartVersion(ReportPart part, int versionNo, String content) {
        this.part = part;
        this.versionNo = versionNo;
        this.content = content;
        this.createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }
}
