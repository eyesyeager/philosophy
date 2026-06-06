package top.eyescode.philosophy.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 混元 OpenAI 兼容接口连接配置（基础设施）。模型名属业务配置，走 ConfigService。
 */
@Component
@ConfigurationProperties(prefix = "hunyuan")
public class HunyuanProperties {

    private String baseUrl;
    private String apiKey;
    private int connectTimeoutMs = 10000;
    private int readTimeoutMs = 60000;

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public int getConnectTimeoutMs() { return connectTimeoutMs; }
    public void setConnectTimeoutMs(int connectTimeoutMs) { this.connectTimeoutMs = connectTimeoutMs; }
    public int getReadTimeoutMs() { return readTimeoutMs; }
    public void setReadTimeoutMs(int readTimeoutMs) { this.readTimeoutMs = readTimeoutMs; }
}
