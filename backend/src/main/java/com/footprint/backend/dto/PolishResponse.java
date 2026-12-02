package com.footprint.backend.dto;

import com.footprint.backend.service.PolishedPart;

// 다듬은 글의 모양입니다. versionNo는 다듬은 원문의 판 번호이고, content는 LLM이 돌려준 글입니다. 저장하지 않아서 id와 시각이 없습니다.
public record PolishResponse(Long partId, int versionNo, String content) {

    // 다듬은 결과 묶음을 응답 DTO로 바꿉니다.
    public static PolishResponse from(PolishedPart polished) {
        return new PolishResponse(polished.version().getPart().getId(), polished.version().getVersionNo(), polished.content());
    }
}
