package top.eyescode.philosophy.ai;

/**
 * 一条对话消息（OpenAI 兼容格式）：role = system/user/assistant。
 */
public class ChatMsg {
    private final String role;
    private final String content;

    public ChatMsg(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public String getRole() { return role; }
    public String getContent() { return content; }
}
