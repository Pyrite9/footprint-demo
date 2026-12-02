package com.footprint.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.footprint.backend.exception.LlmUnavailableException;
import com.footprint.backend.service.LlmClient;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// LlmClient가 LLM 서버에 보내는 요청 모양과 응답 읽기를 확인합니다(X-11). Spring context, 데이터베이스, 실제 LLM이 없어도 됩니다.
// JDK에 들어 있는 작은 HTTP 서버(com.sun.net.httpserver)로 가짜 /chat/completions를 띄웁니다.
class LlmClientTests {

    private final ObjectMapper objectMapper = new ObjectMapper();

    // 가짜 서버가 받은 마지막 요청 body입니다. 요청은 서버의 다른 thread에서 받아서 AtomicReference로 넘깁니다.
    private final AtomicReference<String> receivedBody = new AtomicReference<>();
    private final AtomicReference<String> receivedPath = new AtomicReference<>();

    private HttpServer server;
    // 테스트 thread가 쓰고 서버 thread가 읽어서 volatile로 둡니다.
    private volatile int responseStatus;
    private volatile String responseBody;

    // 비어 있는 포트(0)로 가짜 서버를 켭니다. 돌려줄 상태와 body는 테스트마다 정합니다.
    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    // 주소나 모델 이름이 비어 있으면 꺼져 있고 모델 이름은 null입니다. 둘 다 있으면 켜져 있습니다.
    @Test
    void enabledOnlyWhenBaseUrlAndModelAreSet() {
        assertThat(new LlmClient("", "", 180, "none").isEnabled()).isFalse();
        assertThat(new LlmClient("", "", 180, "none").modelName()).isNull();
        assertThat(new LlmClient("http://localhost:11434/v1", " ", 180, "none").isEnabled()).isFalse();
        assertThat(new LlmClient("", "gemma3:12b", 180, "none").isEnabled()).isFalse();

        LlmClient enabled = new LlmClient("http://localhost:11434/v1", "gemma3:12b", 180, "none");
        assertThat(enabled.isEnabled()).isTrue();
        assertThat(enabled.modelName()).isEqualTo("gemma3:12b");
    }

    // OpenAI 호환 모양으로 보내고, choices[0].message.content를 앞뒤 공백을 지워 돌려줍니다. 모르는 칸은 넘어갑니다.
    @Test
    void sendsChatRequestAndReadsContent() throws Exception {
        respond(200, """
                { "id": "x", "object": "chat.completion",
                  "choices": [ { "index": 0, "finish_reason": "stop",
                                 "message": { "role": "assistant", "content": "\\n## 제목\\n고친 글\\n", "refusal": null } } ],
                  "usage": { "total_tokens": 10 } }
                """);

        // 주소 끝에 /가 있어도 //가 되지 않습니다.
        String polished = clientFor("/v1/").polish("## 제목\n고칠 글");

        assertThat(polished).isEqualTo("## 제목\n고친 글");
        assertThat(receivedPath.get()).isEqualTo("/v1/chat/completions");
        JsonNode request = objectMapper.readTree(receivedBody.get());
        assertThat(request.get("model").asText()).isEqualTo("test-model");
        assertThat(request.get("temperature").asInt()).isZero();
        assertThat(request.get("stream").asBoolean()).isFalse();
        assertThat(request.get("reasoning_effort").asText()).isEqualTo("none");
        assertThat(request.get("messages")).hasSize(2);
        assertThat(request.get("messages").get(0).get("role").asText()).isEqualTo("system");
        assertThat(request.get("messages").get(0).get("content").asText()).contains("맞춤법");
        assertThat(request.get("messages").get(1).get("role").asText()).isEqualTo("user");
        assertThat(request.get("messages").get(1).get("content").asText()).isEqualTo("## 제목\n고칠 글");
    }

    // reasoning-effort 설정이 비어 있으면 요청에 reasoning_effort 칸을 넣지 않습니다. 이 칸을 모르는 LLM 서버를 위한 길입니다.
    @Test
    void blankReasoningEffortIsNotSent() throws Exception {
        respond(200, """
                { "choices": [ { "message": { "role": "assistant", "content": "고친 글" } } ] }
                """);
        LlmClient client = new LlmClient("http://127.0.0.1:" + server.getAddress().getPort() + "/v1", "test-model", 5, " ");

        client.polish("고칠 글");

        JsonNode request = objectMapper.readTree(receivedBody.get());
        assertThat(request.has("reasoning_effort")).isFalse();
    }

    // 2xx가 아닌 응답은 LlmUnavailableException이고, 원인에는 상태 코드만 담습니다. 응답 본문은 담지 않습니다.
    @Test
    void errorStatusThrowsUnavailable() {
        respond(500, "{ \"error\": \"model crashed: 비밀 글\" }");

        assertThatThrownBy(() -> clientFor("/v1").polish("글"))
                .isInstanceOf(LlmUnavailableException.class)
                .hasMessage("AI가 응답하지 않았습니다. 잠시 뒤 다시 시도해 주세요")
                .satisfies(e -> assertThat(((LlmUnavailableException) e).getReason()).isEqualTo("HTTP 500"));
    }

    // 글이 비었거나 공백뿐이거나, choices가 없으면 LlmUnavailableException입니다.
    @Test
    void emptyContentThrowsUnavailable() {
        for (String body : new String[] {
                "{ \"choices\": [ { \"message\": { \"role\": \"assistant\", \"content\": \"  \\n \" } } ] }",
                "{ \"choices\": [ { \"message\": { \"role\": \"assistant\", \"content\": null } } ] }",
                "{ \"choices\": [] }",
                "{}"
        }) {
            respond(200, body);
            assertThatThrownBy(() -> clientFor("/v1").polish("글"))
                    .isInstanceOf(LlmUnavailableException.class);
        }
    }

    // 서버가 꺼져 있으면(연결 실패) LlmUnavailableException입니다.
    @Test
    void connectionFailureThrowsUnavailable() {
        int port = server.getAddress().getPort();
        server.stop(0);

        assertThatThrownBy(() -> new LlmClient("http://127.0.0.1:" + port + "/v1", "test-model", 5, "none").polish("글"))
                .isInstanceOf(LlmUnavailableException.class);
    }

    // 가짜 서버가 돌려줄 상태와 body를 정합니다.
    private void respond(int status, String body) {
        this.responseStatus = status;
        this.responseBody = body;
    }

    // 가짜 서버를 가리키는 LlmClient를 만듭니다.
    private LlmClient clientFor(String path) {
        return new LlmClient("http://127.0.0.1:" + server.getAddress().getPort() + path, "test-model", 5, "none");
    }
}
