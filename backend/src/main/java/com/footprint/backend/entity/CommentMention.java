package com.footprint.backend.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// record_comment_mention 테이블과 대응합니다. 댓글 하나에서 조원 한 명을 부른 기록 하나가 행 하나입니다(X-14-3).
// 부른 시각은 댓글의 createdAt과 같아서 따로 두지 않습니다. 고치거나 지우지 않아서 값을 바꾸는 메서드가 없습니다.
// Comment 쪽에 @OneToMany 목록을 두지 않고, 이 Entity가 댓글을 가리키게만 합니다. 이 코드의 다른 Entity와 같은 방식입니다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
// 한 댓글에서 같은 조원을 두 번 부르지 못하도록 (comment_id, team_member_id) 조합에 unique 제약을 둡니다.
@Table(name = "record_comment_mention", uniqueConstraints = @UniqueConstraint(columnNames = {"comment_id", "team_member_id"}))
public class CommentMention {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 부른 댓글입니다.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comment_id", nullable = false)
    private Comment comment;

    // 불린 조원의 조 참여 기록입니다.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_member_id", nullable = false)
    private TeamMember teamMember;

    // 댓글에서 조원 한 명을 부른 기록을 만듭니다.
    public CommentMention(Comment comment, TeamMember teamMember) {
        this.comment = comment;
        this.teamMember = teamMember;
    }
}
