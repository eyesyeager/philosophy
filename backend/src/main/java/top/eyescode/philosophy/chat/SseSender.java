package top.eyescode.philosophy.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

/**
 * SSE 事件发送封装，严格对齐 api-spec §六事件名：
 * message_start / delta / suggestions / message_end / error / done。
 */
public final class SseSender {

    private static final Logger log = LoggerFactory.getLogger(SseSender.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final SseEmitter emitter;
    private volatile boolean closed = false;

    public SseSender(SseEmitter emitter) {
        this.emitter = emitter;
    }

    public synchronized boolean send(String event, Object data) {
        if (closed) {
            return false;
        }
        try {
            emitter.send(SseEmitter.event().name(event).data(MAPPER.writeValueAsString(data)));
            return true;
        } catch (IOException | IllegalStateException e) {
            // 客户端断开或连接已关闭：标记 closed，由调用方处理网络中断（E010）
            log.info("SSE 发送失败（连接可能已断开）: event={}, msg={}", event, e.getMessage());
            closed = true;
            return false;
        }
    }

    public boolean isClosed() {
        return closed;
    }

    public void markClosed() {
        this.closed = true;
    }

    public synchronized void complete() {
        if (!closed) {
            try {
                emitter.complete();
            } catch (Exception ignore) {
            }
            closed = true;
        }
    }
}
