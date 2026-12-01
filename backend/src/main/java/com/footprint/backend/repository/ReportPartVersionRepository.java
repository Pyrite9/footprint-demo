package com.footprint.backend.repository;

import com.footprint.backend.entity.ReportPartVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// report_part_version 테이블을 저장·조회합니다.
public interface ReportPartVersionRepository extends JpaRepository<ReportPartVersion, Long> {

    // 한 파트의 판을 최근에 저장한 것부터 찾습니다. 첫 줄이 최신 판입니다.
    List<ReportPartVersion> findByPartIdOrderByVersionNoDesc(Long partId);

    // 한 조의 모든 파트에 저장한 판을 최근에 저장한 것부터 찾습니다. 기록 열람에 씁니다. id가 클수록 나중에 저장한 판입니다.
    List<ReportPartVersion> findByPartReportTeamIdOrderByIdDesc(Long teamId);

    // 한 조원이 담당인 파트들의 판을 최근에 저장한 것부터 찾습니다. 근거 패널에 씁니다.
    List<ReportPartVersion> findByPartAssigneeIdOrderByIdDesc(Long teamMemberId);

    // 한 파트의 가장 마지막 판을 찾습니다. 다음 판 번호를 정할 때 씁니다. 아직 판이 없으면 비어 있습니다.
    Optional<ReportPartVersion> findFirstByPartIdOrderByVersionNoDesc(Long partId);
}
