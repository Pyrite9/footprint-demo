package com.footprint.backend.repository;

import com.footprint.backend.entity.ReportPart;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

// report_part 테이블을 저장·조회합니다.
public interface ReportPartRepository extends JpaRepository<ReportPart, Long> {

    // 한 보고서의 파트를 순서 번호가 작은 것부터 찾습니다. 번호가 같으면 먼저 등록한 것이 앞입니다. 합본도 이 순서입니다. 취소된 파트도 빼지 않습니다.
    List<ReportPart> findByReportIdOrderBySortOrderAscIdAsc(Long reportId);

    // 한 조의 모든 보고서에 있는 파트를 최근에 등록한 것부터 찾습니다. 기록 열람에 씁니다. 취소된 파트도 빼지 않습니다.
    List<ReportPart> findByReportTeamIdOrderByIdDesc(Long teamId);

    // 한 조원이 담당인 파트를 최근에 등록한 것부터 찾습니다. 근거 패널에 씁니다. 취소된 파트도 빼지 않습니다.
    List<ReportPart> findByAssigneeIdOrderByIdDesc(Long teamMemberId);

    // 한 보고서에서 순서 번호가 가장 큰 파트를 찾습니다. 새 파트의 번호를 매길 때 씁니다. 파트가 없으면 빈 Optional입니다.
    Optional<ReportPart> findFirstByReportIdOrderBySortOrderDesc(Long reportId);

    // 파트를 찾으면서 그 행을 잠급니다. 다른 요청이 같은 파트를 잠그려면 이 트랜잭션이 끝날 때까지 기다립니다.
    // 메서드 이름의 "WithLock"은 읽기 쉽게 붙인 말이고, 실제 잠금은 @Lock이 합니다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ReportPart> findWithLockById(Long id);

    // 한 보고서의 파트를 모두 잠그면서 찾습니다. 파트 순서를 바꿀 때 씁니다. 취소된 파트도 빼지 않습니다.
    // 순서 바꾸기가 겹치면 뒤에 온 요청은 앞 요청이 끝날 때까지 기다립니다. 늘 id 순서로 잠가서 두 요청이 서로를 기다리며 멈추지 않습니다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<ReportPart> findWithLockByReportIdOrderByIdAsc(Long reportId);
}
