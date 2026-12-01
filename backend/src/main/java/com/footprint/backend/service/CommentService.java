package com.footprint.backend.service;

import com.footprint.backend.entity.Comment;
import com.footprint.backend.entity.Contribution;
import com.footprint.backend.entity.Deliverable;
import com.footprint.backend.entity.ReportPart;
import com.footprint.backend.entity.Team;
import com.footprint.backend.entity.TeamMember;
import com.footprint.backend.exception.InvalidInputException;
import com.footprint.backend.exception.NotFoundException;
import com.footprint.backend.repository.CommentRepository;
import com.footprint.backend.repository.ContributionRepository;
import com.footprint.backend.repository.DeliverableRepository;
import com.footprint.backend.repository.ReportPartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 산출물, 기여 항목, 보고서 파트에 단 댓글을 저장하고 찾습니다. 댓글은 고치거나 지우지 않고, 건수를 세지 않고, 알림을 남기지 않습니다.
@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final DeliverableRepository deliverableRepository;
    private final ContributionRepository contributionRepository;
    private final ReportPartRepository reportPartRepository;
    private final TeamAccessChecker teamAccessChecker;
    private final AssignmentPhaseChecker assignmentPhaseChecker;

    public CommentService(CommentRepository commentRepository, DeliverableRepository deliverableRepository,
                          ContributionRepository contributionRepository, ReportPartRepository reportPartRepository,
                          TeamAccessChecker teamAccessChecker, AssignmentPhaseChecker assignmentPhaseChecker) {
        this.commentRepository = commentRepository;
        this.deliverableRepository = deliverableRepository;
        this.contributionRepository = contributionRepository;
        this.reportPartRepository = reportPartRepository;
        this.teamAccessChecker = teamAccessChecker;
        this.assignmentPhaseChecker = assignmentPhaseChecker;
    }

    // 같은 조 조원이 기록 단계에서 산출물에 댓글을 답니다. 역할이 없어도 되고, 자기가 올린 산출물에도 답니다. 교수는 목록만 봅니다.
    @Transactional
    public Comment createForDeliverable(Long deliverableId, String content, Long memberId) {
        Deliverable deliverable = findDeliverable(deliverableId);
        Team team = deliverable.getTeamMember().getTeam();
        TeamMember author = teamAccessChecker.checkTeamMember(team, memberId);
        assignmentPhaseChecker.checkRecording(team.getAssignment());
        if (deliverable.isDeleted()) {
            throw new InvalidInputException("삭제된 산출물에는 댓글을 달 수 없습니다");
        }

        // @NotBlank가 공백만 있는 글을 막았으니, 여기서는 앞뒤 공백만 지웁니다.
        return commentRepository.save(new Comment(author, deliverable, content.trim()));
    }

    // 같은 조 조원이 기록 단계에서 기여 항목에 댓글을 답니다. 보고 전 항목에도 답니다. 규칙은 createForDeliverable과 같습니다.
    @Transactional
    public Comment createForContribution(Long contributionId, String content, Long memberId) {
        Contribution contribution = findContribution(contributionId);
        Team team = contribution.getTeam();
        TeamMember author = teamAccessChecker.checkTeamMember(team, memberId);
        assignmentPhaseChecker.checkRecording(team.getAssignment());
        if (contribution.isCanceled()) {
            throw new InvalidInputException("취소된 항목에는 댓글을 달 수 없습니다");
        }

        return commentRepository.save(new Comment(author, contribution, content.trim()));
    }

    // 같은 조 조원이 기록 단계에서 보고서 파트에 댓글을 답니다. 담당 조원이 아니어도 됩니다. 규칙은 createForDeliverable과 같습니다.
    @Transactional
    public Comment createForReportPart(Long partId, String content, Long memberId) {
        ReportPart part = findReportPart(partId);
        Team team = part.getReport().getTeam();
        TeamMember author = teamAccessChecker.checkTeamMember(team, memberId);
        assignmentPhaseChecker.checkRecording(team.getAssignment());
        if (part.isCanceled()) {
            throw new InvalidInputException("취소된 파트에는 댓글을 달 수 없습니다");
        }

        return commentRepository.save(new Comment(author, part, content.trim()));
    }

    // 산출물의 댓글을 먼저 쓴 것부터 찾습니다. 그 조의 조원과 그 과제를 만든 교수가 모든 단계에서 봅니다. 삭제된 산출물의 댓글도 남습니다.
    public List<Comment> findForDeliverable(Long deliverableId, Long memberId) {
        Deliverable deliverable = findDeliverable(deliverableId);
        teamAccessChecker.checkTeamAccess(deliverable.getTeamMember().getTeam(), memberId);
        return commentRepository.findByDeliverableIdOrderByIdAsc(deliverableId);
    }

    // 기여 항목의 댓글을 먼저 쓴 것부터 찾습니다. 그 조의 조원과 그 과제를 만든 교수가 모든 단계에서 봅니다.
    public List<Comment> findForContribution(Long contributionId, Long memberId) {
        Contribution contribution = findContribution(contributionId);
        teamAccessChecker.checkTeamAccess(contribution.getTeam(), memberId);
        return commentRepository.findByContributionIdOrderByIdAsc(contributionId);
    }

    // 보고서 파트의 댓글을 먼저 쓴 것부터 찾습니다. 그 조의 조원과 그 과제를 만든 교수가 모든 단계에서 봅니다.
    public List<Comment> findForReportPart(Long partId, Long memberId) {
        ReportPart part = findReportPart(partId);
        teamAccessChecker.checkTeamAccess(part.getReport().getTeam(), memberId);
        return commentRepository.findByReportPartIdOrderByIdAsc(partId);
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
