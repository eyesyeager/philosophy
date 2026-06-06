package top.eyescode.philosophy.dto;

/**
 * 更新会话请求（重命名/置顶），对齐 api-spec §4.4。字段均可选。
 * title 长度校验在 Service 层按 sys_config chat.session.title.max_chars 进行（反硬编码）。
 */
public class UpdateSessionReq {

    private String title;
    private Boolean isPinned;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Boolean getIsPinned() { return isPinned; }
    public void setIsPinned(Boolean isPinned) { this.isPinned = isPinned; }
}
