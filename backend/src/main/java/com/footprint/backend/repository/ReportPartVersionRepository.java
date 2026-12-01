package com.footprint.backend.repository;

import com.footprint.backend.entity.ReportPartVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// report_part_version 테이블을 저장·조회합니다.
public interface ReportPartVersionRepository extends JpaRepository<ReportPartVersion, Long> {

    // 한 파트의 판을 최근에 저장한 것부터 찾습니다. 첫 줄이 최신 판입니다.
    List<ReportPartVersion> findByPartIdOrderByVersionNoDesc(Long partId);

    // 한 파트의 가장 마지막 판을 찾습니다. 다음 판 번호를 정할 때 씁니다. 아직 판이 없으면 비어 있습니다.
    Optional<ReportPartVersion> findFirstByPartIdOrderByVersionNoDesc(Long partId);
}
