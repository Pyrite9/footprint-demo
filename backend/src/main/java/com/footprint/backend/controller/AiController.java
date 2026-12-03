package com.footprint.backend.controller;

import com.footprint.backend.dto.AiStatusResponse;
import com.footprint.backend.dto.PolishResponse;
import com.footprint.backend.service.PolishService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

// AI 문체·맞춤법 정리(X-11) 요청을 받아 Service를 호출합니다. 주소가 /ai/..와 /report-parts/.. 두 갈래라서 클래스에 @RequestMapping을 두지 않습니다.
@RestController
public class AiController {

    private final PolishService polishService;

    public AiController(PolishService polishService) {
        this.polishService = polishService;
    }

    // AI 기능이 켜져 있는지와 모델 이름을 돌려줍니다. 로그인한 회원이면 누구나 부릅니다.
    // 누구인지는 쓰지 않아서 memberId를 받지 않습니다. token이 없는 요청은 SecurityConfig가 먼저 401로 막습니다.
    @GetMapping("/ai/status")
    public AiStatusResponse status() {
        return new AiStatusResponse(polishService.isEnabled(), polishService.modelName());
    }

    // 조원이 파트의 최신 판을 AI로 다듬고, 다듬은 글을 돌려줍니다. 요청 body는 없고 아무것도 저장하지 않습니다.
    @PostMapping("/report-parts/{partId}/polish")
    public PolishResponse polish(@AuthenticationPrincipal Long memberId, @PathVariable Long partId) {
        return PolishResponse.from(polishService.polish(partId, memberId));
    }
}
