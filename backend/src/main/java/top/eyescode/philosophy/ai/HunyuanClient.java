package top.eyescode.philosophy.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import top.eyescode.philosophy.common.ResultCode;
import top.eyescode.philosophy.config.HunyuanProperties;

import java.io.BufferedReader;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 混元 OpenAI 兼容接口客户端（KD-04）。
 * - streamChat：流式转发，逐 token 回调；支持中断检测、超时与失败映射。
 * - chatOnce：一次性（非流式）调用，用于追问生成 / 上下文摘要。
 * 仅使用连接信息（base-url / api-key），模型名由调用方从 ConfigService 取得后传入。
 */
@Component
public class HunyuanClient {

    private static final Logger log = LoggerFactory.getLogger(HunyuanClient.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private final HunyuanProperties props;
    private final OkHttpClient httpClient;

    public HunyuanClient(HunyuanProperties props) {
        this.props = props;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(props.getConnectTimeoutMs(), TimeUnit.MILLISECONDS)
                .readTimeout(props.getReadTimeoutMs(), TimeUnit.MILLISECONDS)
                .writeTimeout(props.getReadTimeoutMs(), TimeUnit.MILLISECONDS)
                .build();
    }

    /**
     * 流式对话。阻塞当前线程读取流（应在异步线程中调用）。
     *
     * @param model        模型名（来自 ConfigService）
     * @param messages     含 system + 历史 + 当前 user
     * @param timeoutMs    业务级整体超时（chat.sse.model_timeout_ms）
     * @param callback     流式回调
     */
    public void streamChat(String model, List<ChatMsg> messages, long timeoutMs, StreamCallback callback) {
        Request request = buildRequest(model, messages, true);
        long deadline = System.currentTimeMillis() + timeoutMs;

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                int httpCode = response.code();
                log.error("混元流式接口返回异常: httpCode={}, msg={}", httpCode, response.message());
                callback.onError(ResultCode.MODEL_FAILED.getCode(), "模型服务返回异常: " + httpCode);
                return;
            }

            try (BufferedReader reader = new BufferedReader(response.body().charStream())) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (callback.shouldStop()) {
                        log.info("流式读取被中止（用户中断或越界重试）");
                        return;
                    }
                    if (System.currentTimeMillis() > deadline) {
                        log.warn("混元流式接口业务超时: timeoutMs={}", timeoutMs);
                        callback.onError(ResultCode.MODEL_TIMEOUT.getCode(), ResultCode.MODEL_TIMEOUT.getMessage());
                        return;
                    }
                    line = line.trim();
                    if (line.isEmpty() || !line.startsWith("data:")) {
                        continue;
                    }
                    String data = line.substring(5).trim();
                    if ("[DONE]".equals(data)) {
                        callback.onComplete();
                        return;
                    }
                    String delta = extractDelta(data);
                    if (delta != null && !delta.isEmpty()) {
                        callback.onDelta(delta);
                    }
                }
                // 流自然结束未见 [DONE]，视为完成
                callback.onComplete();
            }
        } catch (SocketTimeoutException e) {
            log.warn("混元流式接口超时", e);
            callback.onError(ResultCode.MODEL_TIMEOUT.getCode(), ResultCode.MODEL_TIMEOUT.getMessage());
        } catch (Exception e) {
            log.error("混元流式接口调用失败", e);
            callback.onError(ResultCode.MODEL_FAILED.getCode(), ResultCode.MODEL_FAILED.getMessage());
        }
    }

    /**
     * 一次性（非流式）调用，返回完整文本；失败返回 null（由调用方降级）。
     */
    public String chatOnce(String model, List<ChatMsg> messages) {
        Request request = buildRequest(model, messages, false);
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                log.warn("混元一次性接口返回异常: httpCode={}", response.code());
                return null;
            }
            String body = response.body().string();
            JsonNode root = MAPPER.readTree(body);
            JsonNode choices = root.path("choices");
            if (choices.isArray() && !choices.isEmpty()) {
                return choices.get(0).path("message").path("content").asText(null);
            }
            return null;
        } catch (Exception e) {
            log.warn("混元一次性接口调用失败", e);
            return null;
        }
    }

    private Request buildRequest(String model, List<ChatMsg> messages, boolean stream) {
        ObjectNode payload = MAPPER.createObjectNode();
        payload.put("model", model);
        payload.put("stream", stream);
        ArrayNode arr = payload.putArray("messages");
        for (ChatMsg m : messages) {
            ObjectNode node = arr.addObject();
            node.put("role", m.getRole());
            node.put("content", m.getContent());
        }
        RequestBody reqBody = RequestBody.create(payload.toString(), JSON);
        return new Request.Builder()
                .url(props.getBaseUrl() + "/chat/completions")
                .addHeader("Authorization", "Bearer " + props.getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(reqBody)
                .build();
    }

    private String extractDelta(String data) {
        try {
            JsonNode root = MAPPER.readTree(data);
            JsonNode choices = root.path("choices");
            if (choices.isArray() && !choices.isEmpty()) {
                JsonNode delta = choices.get(0).path("delta").path("content");
                if (!delta.isMissingNode() && !delta.isNull()) {
                    return delta.asText();
                }
            }
        } catch (Exception e) {
            log.debug("解析流式片段失败，已忽略: {}", data);
        }
        return null;
    }
}
