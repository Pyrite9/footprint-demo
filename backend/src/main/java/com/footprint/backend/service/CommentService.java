package com.footprint.backend.service;

import com.footprint.backend.entity.Comment;
import com.footprint.backend.entity.CommentMention;
import com.footprint.backend.entity.Contribution;
import com.footprint.backend.entity.Deliverable;
import com.footprint.backend.entity.ReportPart;
import com.footprint.backend.entity.Team;
import com.footprint.backend.entity.TeamMember;
import com.footprint.backend.exception.InvalidInputException;
import com.footprint.backend.exception.NotFoundException;
import com.footprint.backend.repository.CommentMentionRepository;
import com.footprint.backend.repository.CommentRepository;
import com.footprint.backend.repository.ContributionRepository;
import com.footprint.backend.repository.DeliverableRepository;
import com.footprint.backend.repository.ReportPartRepository;
import com.footprint.backend.repository.TeamMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 산출물, 기여 항목, 보고서 파트에 단 댓글을 저장하고 찾습니다. 댓글은 고치거나 지우지 않고, 건수를 세지 않습니다.
// 댓글에서 같은 조 조원을 부르면(X-14-3) 부른 기록을 저장하고, 불린 조원마다 알림을 같은 트랜잭션에서 남깁니다.
@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final CommentMentionRepository commentMentionRepository;
    private final DeliverableRepository deliverableRepository;
    private final ContributionRepository contributionRepository;
    private final ReportPartRepository reportPartRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final TeamAccessChecker teamAccessChecker;
    private final AssignmentPhaseChecker assignmentPhaseChecker;
    private final NotificationService notificationService;

    public CommentService(CommentRepository commentRepository, CommentMentionRepository commentMentionRepository,
                          DeliverableRepository deliverableRepository, ContributionRepository contributionRepository,
                          ReportPartRepository reportPartRepository, TeamMemberRepository teamMemberRepository,
                          TeamAccessChecker teamAccessChecker, AssignmentPhaseChecker assignmentPhaseChecker,
                          NotificationService notificationService) {
        this.commentRepository = commentRepository;
        this.commentMentionRepository = commentMentionRepository;
        this.deliverableRepository = deliverableRepository;
        this.contributionRepository = contributionRepository;
        this.reportPartRepository = reportPartRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.teamAccessChecker = teamAccessChecker;
        this.assignmentPhaseChecker = assignmentPhaseChecker;
        this.notificationService = notificationService;
    }

    // 같은 조 조원이 기록 단계에서 산출물에 댓글을 답니다. 역할이 없어도 되고, 자기가 올린 산출물에도 답니다. 교수는 목록만 봅니다.
    // mentionTeamMemberIds로 같은 조 조원을 부르면 부른 기록과 알림을 함께 저장합니다.
    @Transactional
    public CommentWithMentions createForDeliverable(Long deliverableId, String content, List<Long> mentionTeamMemberIds,
                                                    Long memberId) {
        Deliverable deliverable = findDeliverable(deliverableId);
        Team team = deliverable.getTeamMember().getTeam();
        TeamMember author = teamAccessChecker.checkTeamMember(team, memberId);
        assignmentPhaseChecker.checkRecording(team.getAssignment());
        if (deliverable.isDeleted()) {
            throw new InvalidInputException("삭제된 산출물에는 댓글을 달 수 없습니다");
        }
        List<TeamMember> mentionedMembers = checkMentions(team, author, mentionTeamMemberIds);

        // @NotBlank가 공백만 있는 글을 막았으니, 여기서는 앞뒤 공백만 지웁니다.
        Comment comment = commentRepository.save(new Comment(author, deliverable, content.trim()));
        String recordLabel = "산출물 \"" + deliverable.getFileName() + "\"";
        return saveMentions(comment, author, mentionedMembers, recordLabel);
    }

    // 같은 조 조원이 기록 단계에서 기여 항목에 댓글을 답니다. 보고 전 항목에도 답니다. 규칙은 createForDeliverable과 같습니다.
    @Transactional
    public CommentWithMentions createForContribution(Long contributionId, String content, List<Long> mentionTeamMemberIds,
                                                     Long memberId) {
        Contribution contribution = findContribution(contributionId);
        Team team = contribution.getTeam();
        TeamMember author = teamAccessChecker.checkTeamMember(team, memberId);
        assignmentPhaseChecker.checkRecording(team.getAssignment());
        if (contribution.isCanceled()) {
            throw new InvalidInputException("취소된 항목에는 댓글을 달 수 없습니다");
        }
        List<TeamMember> mentionedMembers = checkMentions(team, author, mentionTeamMemberIds);

        Comment comment = commentRepository.save(new Comment(author, contribution, content.trim()));
        String recordLabel = "기여 항목 \"" + contribution.getTitle() + "\"";
        return saveMentions(comment, author, mentionedMembers, recordLabel);
    }

    // 같은 조 조원이 기록 단계에서 보고서 파트에 댓글을 답니다. 담당 조원이 아니어도 됩니다. 규칙은 createForDeliverable과 같습니다.
    @Transactional
    public CommentWithMentions createForReportPart(Long partId, String content, List<Long> mentionTeamMemberIds,
                                                   Long memberId) {
        ReportPart part = findReportPart(partId);
        Team team = part.getReport().getTeam();
        TeamMember author = teamAccessChecker.checkTeamMember(team, memberId);
        assignmentPhaseChecker.checkRecording(team.getAssignment());
        if (part.isCanceled()) {
            throw new InvalidInputException("취소된 파트에는 댓글을 달 수 없습니다");
        }
        List<TeamMember> mentionedMembers = checkMentions(team, author, mentionTeamMemberIds);

        Comment comment = commentRepository.save(new Comment(author, part, content.trim()));
        String recordLabel = "보고서 \"" + part.getReport().getTitle() + "\"의 파트 \"" + part.getTitle() + "\"";
        return saveMentions(comment, author, mentionedMembers, recordLabel);
    }

    // 산출물의 댓글을 먼저 쓴 것부터 찾습니다. 그 조의 조원과 그 과제를 만든 교수가 모든 단계에서 봅니다. 삭제된 산출물의 댓글도 남습니다.
    public List<CommentWithMentions> findForDeliverable(Long deliverableId, Long memberId) {
        Deliverable deliverable = findDeliverable(deliverableId);
        teamAccessChecker.checkTeamAccess(deliverable.getTeamMember().getTeam(), memberId);
        return withMentions(commentRepository.findByDeliverableIdOrderByIdAsc(deliverableId),
                commentMentionRepository.findByCommentDeliverableIdOrderByIdAsc(deliverableId));
    }

    // 기여 항목의 댓글을 먼저 쓴 것부터 찾습니다. 그 조의 조원과 그 과제를 만든 교수가 모든 단계에서 봅니다.
    public List<CommentWithMentions> findForContribution(Long contributionId, Long memberId) {
        Contribution contribution = findContribution(contributionId);
        teamAccessChecker.checkTeamAccess(contribution.getTeam(), memberId);
        return withMentions(commentRepository.findByContributionIdOrderByIdAsc(contributionId),
                commentMentionRepository.findByCommentContributionIdOrderByIdAsc(contributionId));
    }

    // 보고서 파트의 댓글을 먼저 쓴 것부터 찾습니다. 그 조의 조원과 그 과제를 만든 교수가 모든 단계에서 봅니다.
    public List<CommentWithMentions> findForReportPart(Long partId, Long memberId) {
        ReportPart part = findReportPart(partId);
        teamAccessChecker.checkTeamAccess(part.getReport().getTeam(), memberId);
        return withMentions(commentRepository.findByReportPartIdOrderByIdAsc(partId),
                commentMentionRepository.findByCommentReportPartIdOrderByIdAsc(partId));
    }

    // 부를 조원의 번호를 검사하고, 요청에 넣은 순서대로 조 참여 기록을 돌려줍니다. 칸이 없거나 빈 배열이면 빈 목록입니다.
    // 검사 순서: 같은 번호가 두 번 → 이 조의 조원이 아닌 번호(없는 번호 포함) → 쓴 조원 자신.
    private List<TeamMember> checkMentions(Team team, TeamMember author, List<Long> mentionTeamMemberIds) {
        if (mentionTeamMemberIds == null) {
            return List.of();
        }

        // Set.add는 이미 들어 있는 값이면 false를 돌려줍니다. 그래서 같은 번호가 두 번 온 것을 알 수 있습니다.
        Set<Long> seenIds = new HashSet<>();
        for (Long teamMemberId : mentionTeamMemberIds) {
            if (!seenIds.add(teamMemberId)) {
                throw new InvalidInputException("같은 조원을 두 번 부를 수 없습니다");
            }
        }

        // 이 조의 조원을 한 번에 불러 와 번호로 찾습니다. 다른 조의 번호와 없는 번호는 여기서 찾지 못합니다.
        Map<Long, TeamMember> teamMembersById = new HashMap<>();
        for (TeamMember teamMember : teamMemberRepository.findByTeamIdOrderByIdAsc(team.getId())) {
            teamMembersById.put(teamMember.getId(), teamMember);
        }
        List<TeamMember> mentionedMembers = new ArrayList<>();
        for (Long teamMemberId : mentionTeamMemberIds) {
            TeamMember teamMember = teamMembersById.get(teamMemberId);
            if (teamMember == null) {
                throw new InvalidInputException("이 조의 조원만 부를 수 있습니다");
            }
            mentionedMembers.add(teamMember);
        }

        for (TeamMember teamMember : mentionedMembers) {
            if (teamMember.getId().equals(author.getId())) {
                throw new InvalidInputException("자기 자신은 부를 수 없습니다");
            }
        }
        return mentionedMembers;
    }

    // 저장한 댓글에 부른 기록을 요청 순서대로 저장하고, 불린 조원마다 알림을 남깁니다. 아무도 부르지 않았으면 둘 다 없습니다.
    private CommentWithMentions saveMentions(Comment comment, TeamMember author, List<TeamMember> mentionedMembers,
                                             String recordLabel) {
        List<CommentMention> mentions = new ArrayList<>();
        for (TeamMember mentioned : mentionedMembers) {
            mentions.add(commentMentionRepository.save(new CommentMention(comment, mentioned)));
        }
        // 알림 저장은 이 메서드를 부른 create 메서드의 트랜잭션 안에서 일어납니다. 알림 저장이 실패하면 댓글도 저장되지 않습니다.
        notificationService.notifyCommentMentioned(author, mentionedMembers, recordLabel);
        return new CommentWithMentions(comment, mentions);
    }

    // 댓글마다 자기 댓글의 부른 기록만 골라 묶습니다. 부른 기록은 한 기록의 것을 한 번에 조회해 와서 여기서 나눕니다.
    private List<CommentWithMentions> withMentions(List<Comment> comments, List<CommentMention> allMentions) {
        List<CommentWithMentions> result = new ArrayList<>();
        for (Comment comment : comments) {
            List<CommentMention> mentions = new ArrayList<>();
            for (CommentMention mention : allMentions) {
                if (mention.getComment().getId().equals(comment.getId())) {
                    mentions.add(mention);
                }
            }
            result.add(new CommentWithMentions(comment, mentions));
        }
        return result;
    }

    // 산출물을 찾습니다. 없으면 NotFoundException을 던집니다.
    private Deliverable findDeliverable(Long deliverableId) {
        return deliverableRepository.findById(deliverableId)
                .orElseThrow(() -> new NotFoundException("산출물이 없습니다. id=" + deliverableId));
    }

    // 기여 항목을 찾습니다. 없으면 NotFoundException을 던집니다.
    private Contribution findContribution(Long contributionId) {
        return contributionRepository.findById(contributionId)
                .orElseThrow(() -> new NotFoundException("기여 항목이 없습니다. id=" + contributionId));
    }

    // 보고서 파트를 찾습니다. 없으면 NotFoundException을 던집니다.
    private ReportPart findReportPart(Long partId) {
        return reportPartRepository.findById(partId)
                .orElseThrow(() -> new NotFoundException("보고서 파트가 없습니다. id=" + partId));
    }
}
