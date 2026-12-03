package com.footprint.backend.service;

import com.footprint.backend.entity.ReportPartVersion;

// 다듬은 원문의 판과 LLM이 돌려준 글의 묶음입니다. Service는 Entity를 돌려주는 규칙이라 묶음으로 돌려주고, 응답 모양은 PolishResponse입니다.
// 다듬은 글은 저장하지 않아서 Entity가 없습니다. 판(version)은 원문이고, content는 다듬은 글입니다.
public record PolishedPart(ReportPartVersion version, String content) { }
