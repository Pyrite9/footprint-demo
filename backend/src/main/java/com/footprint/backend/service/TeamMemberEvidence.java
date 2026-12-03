package com.footprint.backend.service;

import com.footprint.backend.entity.Confirmation;
import com.footprint.backend.entity.Contribution;
import com.footprint.backend.entity.Deliverable;
import com.footprint.backend.entity.ReportPart;
import com.footprint.backend.entity.ReportPartVersion;

import java.util.List;

// EvidenceService가 모은 한 조원의 기록 묶음입니다. 종류가 여럿이라 Entity 목록을 한 값으로 묶어 돌려줍니다. 응답 모양은 EvidenceResponse입니다.
// receivedConfirmations: 이 조원의 기록에 다른 조원이 남긴 확인. givenConfirmations: 이 조원이 다른 조원의 기록에 남긴 확인.
// reportParts: 이 조원이 담당인 보고서 파트. reportPartVersions: 그 파트들에 저장한 판이고, 파트별로 나누는 일은 EvidenceReportPartResponse가 합니다.
public record TeamMemberEvidence(List<Deliverable> deliverables, List<Contribution> contributions,
                                 List<Confirmation> receivedConfirmations, List<Confirmation> givenConfirmations,
                                 List<ReportPart> reportParts, List<ReportPartVersion> reportPartVersions) {
}
