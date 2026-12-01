package com.footprint.backend.service;

import com.footprint.backend.entity.Report;
import com.footprint.backend.entity.ReportPart;
import com.footprint.backend.entity.ReportPartVersion;
import com.footprint.backend.entity.Team;
import com.footprint.backend.entity.TeamMember;
import com.footprint.backend.exception.InvalidInputException;
import com.footprint.backend.exception.NotFoundException;
import com.footprint.backend.repository.ReportPartRepository;
import com.footprint.backend.repository.ReportPartVersionRepository;
import com.footprint.backend.repository.ReportRepository;
import com.footprint.backend.repository.TeamMemberRepository;
import com.footprint.backend.repository.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 보고서를 만들고, 파트를 나눠 담당을 정하고, 파트를 취소하고, 파트 순서를 바꿉니다. 담당 조원이 파트의 글을 판으로 저장하고, 조원과 교수가 판 목록을 봅니다.
@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final ReportPartRepository reportPartRepository;
    private final ReportPartVersionRepository reportPartVersionRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final TeamAccessChecker teamAccessChecker;
    private final AssignmentPhaseChecker assignmentPhaseChecker;
    private final NotificationService notificationService;

    public ReportService(ReportRepository reportRepository, ReportPartRepository reportPartRepository,
                         ReportPartVersionRepository reportPartVersionRepository,
                         TeamRepository teamRepository, TeamMemberRepository teamMemberRepository,
                         TeamAccessChecker teamAccessChecker, AssignmentPhaseChecker assignmentPhaseChecker,
                         NotificationService notificationService) {
        this.reportRepository = reportRepository;
        this.reportPartRepository = reportPartRepository;
        this.reportPartVersionRepository = reportPartVersionRepository;
        this.teamRepository = teamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.teamAccessChecker = teamAccessChecker;
        this.assignmentPhaseChecker = assignmentPhaseChecker;
        this.notificationService = notificationService;
    }

    // 조장이 제목으로 보고서를 만듭니다. 한 조에 여러 개를 만들 수 있습니다.
    @Transactional
    public Report create(Long teamId, String title, Long memberId) {
        Team team = findTeam(teamId);
        teamAccessChecker.checkLeader(team, memberId);
        assignmentPhaseChecker.checkRecording(team.getAssignment());
        return reportRepository.save(new Report(team, title.trim()));
    }

    // 조의 보고서를 최근에 만든 것부터 찾습니다. 그 조의 조원과 그 과제를 만든 교수가 볼 수 있습니다.
    public List<Report> findAll(Long teamId, Long memberId) {
        Team team = findTeam(teamId);
        teamAccessChecker.checkTeamAccess(team, memberId);
        return reportRepository.findByTeamIdOrderByIdDesc(teamId);
    }

    // 조장이 파트 제목과 담당 조원 한 명을 정해 파트를 등록하고, 담당 조원에게 알림을 남깁니다. 조장 자신도 담당이 될 수 있습니다.
    // 새 파트는 그 보고서의 맨 뒤에 붙습니다. 순서 번호는 마지막 번호 + 1이고, 첫 파트는 1입니다.
    @Transactional
    public ReportPart createPart(Long reportId, String title, Long assigneeId, Long memberId) {
        Report report = findReport(reportId);
        Team team = report.getTeam();
        teamAccessChecker.checkLeader(team, memberId);
        assignmentPhaseChecker.checkRecording(team.getAssignment());

        // 다른 조의 조원은 담당이 될 수 없습니다. 조원 번호가 있어도 이 조의 조원이 아니면 없는 것으로 봅니다.
        TeamMember assignee = teamMemberRepository.findById(assigneeId)
                .filter(teamMember -> teamMember.getTeam().getId().equals(team.getId()))
                .orElseThrow(() -> new NotFoundException("이 조의 조원이 아닙니다. id=" + assigneeId));
        // 등록이 동시에 겹치면 같은 번호가 나올 수 있습니다. 목록은 번호가 같으면 먼저 등록한 것을 앞에 두므로 그대로 둡니다.
        int nextSortOrder = reportPartRepository.findFirstByReportIdOrderBySortOrderDesc(reportId)
                .map(last -> last.getSortOrder() + 1)
                .orElse(1);
        ReportPart part = reportPartRepository.save(new ReportPart(report, assignee, title.trim(), nextSortOrder));
        // 같은 트랜잭션이라 알림 저장이 실패하면 등록도 취소됩니다.
        notificationService.notifyReportPartAssigned(part, memberId);
        return part;
    }

    // 보고서의 파트를 파트 순서대로 찾습니다. 취소된 파트도 빼지 않습니다. 그 조의 조원과 그 과제를 만든 교수가 볼 수 있습니다.
    public List<ReportPart> findParts(Long reportId, Long memberId) {
        Report report = findReport(reportId);
        teamAccessChecker.checkTeamAccess(report.getTeam(), memberId);
        return reportPartRepository.findByReportIdOrderBySortOrderAscIdAsc(reportId);
    }

    // 조장이 파트 순서를 바꿉니다. 그 보고서의 모든 파트 번호(취소된 것 포함)를 새 순서대로 한 번씩 받아, 그 순서대로 1부터 번호를 매깁니다.
    @Transactional
    public List<ReportPart> updatePartOrder(Long reportId, List<Long> partIds, Long memberId) {
        Report report = findReport(reportId);
        Team team = report.getTeam();
        teamAccessChecker.checkLeader(team, memberId);
        assignmentPhaseChecker.checkRecording(team.getAssignment());

        // 순서 바꾸기 두 개가 겹치면 번호가 섞일 수 있습니다. 이 보고서의 파트 행을 모두 잠가 한 번에 하나씩 처리합니다.
        List<ReportPart> parts = reportPartRepository.findWithLockByReportIdOrderByIdAsc(reportId);
        Map<Long, ReportPart> partsById = new HashMap<>();
        for (ReportPart part : parts) {
            partsById.put(part.getId(), part);
        }

        // 보낸 번호가 이 보고서의 파트와 정확히 한 번씩 맞는지 봅니다.
        // 개수가 같고, 모든 번호가 이 보고서의 파트이고, 겹치는 번호가 없으면 빠진 파트도 없습니다.
        if (partIds.size() != parts.size()) {
            throw new InvalidInputException("파트 번호가 이 보고서의 파트와 맞지 않습니다");
        }
        Set<Long> seenIds = new HashSet<>();
        for (Long partId : partIds) {
            // null, 없는 번호, 다른 보고서의 파트는 partsById에 없습니다. seenIds.add는 이미 있던 번호면 false입니다.
            if (!partsById.containsKey(partId) || !seenIds.add(partId)) {
                throw new InvalidInputException("파트 번호가 이 보고서의 파트와 맞지 않습니다");
            }
        }

        int sortOrder = 1;
        for (Long partId : partIds) {
            partsById.get(partId).changeSortOrder(sortOrder);
            sortOrder++;
        }
        // 아래 조회 전에 JPA가 바뀐 번호를 데이터베이스에 먼저 반영(flush)해서, 새 순서로 돌아옵니다.
        return reportPartRepository.findByReportIdOrderBySortOrderAscIdAsc(reportId);
    }

    // 조장이 파트를 취소합니다. 행은 남고 목록에 "취소됨"으로 보이며 합본에서 빠집니다. 고치고 싶으면 취소하고 다시 등록합니다.
    @Transactional
    public ReportPart cancelPart(Long partId, Long memberId) {
        // 취소 요청 두 개가 겹치면 둘 다 성공할 수 있습니다. 행을 잠가 한 번에 하나씩 처리합니다. 잠금은 트랜잭션이 끝나면 풀립니다.
        ReportPart part = reportPartRepository.findWithLockById(partId)
                .orElseThrow(() -> new NotFoundException("보고서 파트가 없습니다. id=" + partId));
        Team team = part.getReport().getTeam();
        teamAccessChecker.checkLeader(team, memberId);
        assignmentPhaseChecker.checkRecording(team.getAssignment());
        if (part.isCanceled()) {
            throw new InvalidInputException("이미 취소된 파트입니다");
        }

        part.cancel();
        return part;
    }

    // 담당 조원이 파트의 글을 새 판으로 저장합니다. 판 번호는 그 파트의 마지막 번호 + 1이고, 첫 판은 1입니다.
    @Transactional
    public ReportPartVersion createVersion(Long partId, String content, Long memberId) {
        // 저장 요청 두 개가 겹치면 같은 판 번호를 매길 수 있습니다. 파트 행을 잠가 한 번에 하나씩 번호를 매깁니다.
        ReportPart part = reportPartRepository.findWithLockById(partId)
                .orElseThrow(() -> new NotFoundException("보고서 파트가 없습니다. id=" + partId));
        teamAccessChecker.checkPartAssignee(part, memberId);
        assignmentPhaseChecker.checkRecording(part.getReport().getTeam().getAssignment());
        if (part.isCanceled()) {
            throw new InvalidInputException("취소된 파트에는 글을 저장할 수 없습니다");
        }

        int nextVersionNo = reportPartVersionRepository.findFirstByPartIdOrderByVersionNoDesc(partId)
                .map(last -> last.getVersionNo() + 1)
                .orElse(1);
        // Markdown은 앞뒤 공백과 줄바꿈도 글의 일부라서 trim 하지 않고 보낸 그대로 저장합니다.
        return reportPartVersionRepository.save(new ReportPartVersion(part, nextVersionNo, content));
    }

    // 파트의 판을 최근에 저장한 것부터 찾습니다. 취소된 파트의 판도 돌려줍니다. 그 조의 조원과 그 과제를 만든 교수가 볼 수 있습니다.
    public List<ReportPartVersion> findVersions(Long partId, Long memberId) {
        ReportPart part = reportPartRepository.findById(partId)
                .orElseThrow(() -> new NotFoundException("보고서 파트가 없습니다. id=" + partId));
        teamAccessChecker.checkTeamAccess(part.getReport().getTeam(), memberId);
        return reportPartVersionRepository.findByPartIdOrderByVersionNoDesc(partId);
    }

    // 보고서를 찾습니다. 없으면 NotFoundException을 던집니다.
    private Report findReport(Long reportId) {
        return reportRepository.findById(reportId)
                .orElseThrow(() -> new NotFoundException("보고서가 없습니다. id=" + reportId));
    }

    // 조를 찾습니다. 없으면 NotFoundException을 던집니다.
    private Team findTeam(Long teamId) {
        return teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException("조가 없습니다. id=" + teamId));
    }
}
