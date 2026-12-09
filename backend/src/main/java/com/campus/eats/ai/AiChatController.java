package com.campus.eats.ai;

import com.campus.eats.common.Result;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;

/** AI 点餐助手接口。 */
@RestController
@RequestMapping("/api/ai")
public class AiChatController {

    private final AiAssistantService aiAssistantService;
    private final AiRateLimiter aiRateLimiter;
    private final TaskExecutor taskExecutor;
    private final JsonMapper jsonMapper;

    public AiChatController(AiAssistantService aiAssistantService, AiRateLimiter aiRateLimiter,
                            @Qualifier("applicationTaskExecutor") TaskExecutor taskExecutor,
                            JsonMapper jsonMapper) {
        this.aiAssistantService = aiAssistantService;
        this.aiRateLimiter = aiRateLimiter;
        this.taskExecutor = taskExecutor;
        this.jsonMapper = jsonMapper;
    }

    @PostMapping("/chat")
    public Result<AiChatResponse> chat(@RequestBody AiChatRequest request) {
        aiRateLimiter.check();
        return Result.ok(aiAssistantService.chat(request == null ? null : request.message()));
    }

    /**
     * SSE 流式对话：event=delta 推 token，event=done 推完整响应，event=error 推错误。
     *
     * <p>用独立线程执行，避免阻塞 Servlet 线程；客户端断开时 send 会抛异常，直接结束即可。</p>
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestBody AiChatRequest request) {
        SseEmitter emitter = new SseEmitter(120_000L);
        emitter.onTimeout(emitter::complete);
        String message = request == null ? null : request.message();
        taskExecutor.execute(() -> {
            try {
                aiRateLimiter.check();
                AiChatResponse response = aiAssistantService.streamChat(message,
                        token -> send(emitter, "delta", token));
                send(emitter, "done", jsonMapper.writeValueAsString(response));
                emitter.complete();
            } catch (Exception ex) {
                try {
                    send(emitter, "error", "AI 助手暂时不可用，请稍后再试");
                } catch (Exception ignored) {
                    // 客户端已断开，无需再处理
                }
                emitter.complete();
            }
        });
        return emitter;
    }

    private void send(SseEmitter emitter, String event, String data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
