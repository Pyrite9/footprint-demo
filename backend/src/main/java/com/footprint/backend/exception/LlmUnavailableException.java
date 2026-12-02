package com.footprint.backend.exception;

// LLM 서버가 답하지 않았거나 빈 글을 돌려줬을 때 LlmClient가 던지는 예외입니다. GlobalExceptionHandler가 500 응답으로 바꿉니다.
// reason은 로그에만 남기는 짧은 원인(예: "HTTP 500", "ResourceAccessException")입니다. 글, 응답 본문, 이름은 담지 않습니다.
// 원래 예외(cause)는 담지 않습니다. 원래 예외의 메시지에는 LLM 응답 본문이 들어 있을 수 있어서 로그에 섞여 나가지 않게 하기 위해서입니다.
public class LlmUnavailableException extends RuntimeException {

    private final String reason;

    public LlmUnavailableException(String reason) {
        super("AI가 응답하지 않았습니다. 잠시 뒤 다시 시도해 주세요");
        this.reason = reason;
    }

    // 로그에 남길 짧은 원인을 돌려줍니다.
    public String getReason() {
        return reason;
    }
}
