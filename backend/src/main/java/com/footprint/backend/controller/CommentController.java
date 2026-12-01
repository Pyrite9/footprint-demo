package com.footprint.backend.controller;

import com.footprint.backend.dto.CommentCreateRequest;
import com.footprint.backend.dto.CommentResponse;
import com.footprint.backend.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 댓글 요청을 받아 Service를 호출합니다. 주소가 /deliverables/.., /contributions/.., /report-parts/.. 세 갈래라서 클래스에 @RequestMapping을 두지 않습니다.
@RestController
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    // 산출물에 댓글을 달고 저장된 댓글을 돌려줍니다.
    @PostMapping("/deliverables/{deliverableId}/comments")
    public CommentResponse createForDeliverable(@AuthenticationPrincipal Long memberId, @PathVariable Long deliverableId,
                                                @Valid @RequestBody CommentCreateRequest request) {
        return CommentResponse.from(commentService.createForDeliverable(deliverableId, request.content(), request.mentionTeamMemberIds(), memberId));
    }

    // 기여 항목에 댓글을 달고 저장된 댓글을 돌려줍니다.
    @PostMapping("/contributions/{contributionId}/comments")
    public CommentResponse createForContribution(@AuthenticationPrincipal Long memberId, @PathVariable Long contributionId,
                                                 @Valid @RequestBody CommentCreateRequest request) {
        return CommentResponse.from(commentService.createForContribution(contributionId, request.content(), request.mentionTeamMemberIds(), memberId));
    }

    // 보고서 파트에 댓글을 달고 저장된 댓글을 돌려줍니다.
    @PostMapping("/report-parts/{partId}/comments")
    public CommentResponse createForReportPart(@AuthenticationPrincipal Long memberId, @PathVariable Long partId,
                                               @Valid @RequestBody CommentCreateRequest request) {
        return CommentResponse.from(commentService.createForReportPart(partId, request.content(), request.mentionTeamMemberIds(), memberId));
    }

    // 산출물의 댓글을 먼저 쓴 것부터 돌려줍니다.
    @GetMapping("/deliverables/{deliverableId}/comments")
    public List<CommentResponse> findForDeliverable(@AuthenticationPrincipal Long memberId, @PathVariable Long deliverableId) {
        return commentService.findForDeliverable(deliverableId, memberId).stream()
                .map(CommentResponse::from)
                .toList();
    }

    // 기여 항목의 댓글을 먼저 쓴 것부터 돌려줍니다.
    @GetMapping("/contributions/{contributionId}/comments")
    public List<CommentResponse> findForContribution(@AuthenticationPrincipal Long memberId, @PathVariable Long contributionId) {
        return commentService.findForContribution(contributionId, memberId).stream()
                .map(CommentResponse::from)
                .toList();
    }

    // 보고서 파트의 댓글을 먼저 쓴 것부터 돌려줍니다.
    @GetMapping("/report-parts/{partId}/comments")
    public List<CommentResponse> findForReportPart(@AuthenticationPrincipal Long memberId, @PathVariable Long partId) {
        return commentService.findForReportPart(partId, memberId).stream()
                .map(CommentResponse::from)
                .toList();
    }
}
