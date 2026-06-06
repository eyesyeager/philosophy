package top.eyescode.philosophy.controller;

import com.eyes.eyesAuth.context.UserInfoHolder;
import com.eyes.eyesAuth.permission.Permission;
import com.eyes.eyesAuth.permission.PermissionEnum;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import top.eyescode.philosophy.chat.ChatOrchestrator;
import top.eyescode.philosophy.chat.ChatRedisService;
import top.eyescode.philosophy.chat.SseSender;
import top.eyescode.philosophy.common.Result;
import top.eyescode.philosophy.dto.ChatRegenerateReq;
import top.eyescode.philosophy.dto.ChatStopReq;
import top.eyescode.philosophy.dto.ChatStreamReq;
import top.eyescode.philosophy.model.ChatSession;
import top.eyescode.philosophy.service.SessionService;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 对话接口（需登录），对齐 api-spec §五 / §六。
 * SSE：前置校验失败返回普通 JSON 错误（不进入 SSE）；通过后返回 text/event-stream。
 */
@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    /** SSE 超时（毫秒）：留足模型超时余量。 */
    private static final long SSE_TIMEOUT_MS = 120_000L;

    private final ChatOrchestrator orchestrator;
    private final SessionService sessionService;
    private final ChatRedisService chatRedis;

    public ChatController(ChatOrchestrator orchestrator, SessionService sessionService,
                          ChatRedisService chatRedis) {
        this.orchestrator = orchestrator;
        this.sessionService = sessionService;
        this.chatRedis = chatRedis;
    }

    @Permission(PermissionEnum.USER)
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE + ";charset=UTF-8")
    public SseEmitter stream(@RequestBody @Valid ChatStreamReq req) {
        Long uid = UserInfoHolder.getUserId();
        // 前置校验（会话存在/归属 + content 非空/超长），失败抛 BizException → 普通 JSON
        ChatSession session = orchestrator.validateStream(uid, req.getSessionId(), req.getContent());
        // 落库 + 配额 INCR（失败抛 BizException → 普通 JSON，含 42901 达限）
        ChatOrchestrator.StreamContext ctx = orchestrator.prepareSend(
                uid, session, req.getContent(), req.getClientMessageId());

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        SseSender sender = new SseSender(emitter);
        bindEmitterLifecycle(emitter, sender);
        orchestrator.runStreaming(ctx, sender);
        return emitter;
    }

    @Permission(PermissionEnum.USER)
    @PostMapping("/stop")
    public Result<Map<String, Object>> stop(@RequestBody @Valid ChatStopReq req) {
        Long uid = UserInfoHolder.getUserId();
        sessionService.requireOwnedSession(req.getSessionId(), uid); // 归属校验
        chatRedis.markStop(req.getSessionId(), req.getMessageId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("messageId", req.getMessageId());
        data.put("status", "interrupted");
        return Result.success(data);
    }

    @Permission(PermissionEnum.USER)
    @PostMapping(value = "/regenerate", produces = MediaType.TEXT_EVENT_STREAM_VALUE + ";charset=UTF-8")
    public SseEmitter regenerate(@RequestBody @Valid ChatRegenerateReq req) {
        Long uid = UserInfoHolder.getUserId();
        ChatSession session = sessionService.requireOwnedSession(req.getSessionId(), uid);
        ChatOrchestrator.StreamContext ctx = orchestrator.prepareRegenerate(
                uid, session, req.getAssistantMessageId());

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        SseSender sender = new SseSender(emitter);
        bindEmitterLifecycle(emitter, sender);
        orchestrator.runStreaming(ctx, sender);
        return emitter;
    }

    private void bindEmitterLifecycle(SseEmitter emitter, SseSender sender) {
        emitter.onCompletion(sender::markClosed);
        emitter.onTimeout(() -> {
            sender.markClosed();
            emitter.complete();
        });
        emitter.onError(e -> sender.markClosed());
    }
}
