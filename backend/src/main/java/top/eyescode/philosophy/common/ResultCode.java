package top.eyescode.philosophy.common;

/**
 * 业务错误码字典，对齐 api-spec.md §1.3。
 * 注意：鉴权码 20000~20008 由 eyesUser 定义，见 GlobalExceptionHandler 映射。
 */
public enum ResultCode {

    SUCCESS(200, "success"),

    PARAM_INVALID(40001, "参数校验失败"),
    INPUT_TOO_LONG(40002, "输入超长"),
    INPUT_EMPTY(40003, "输入不能为空"),

    NOT_FOUND(40401, "资源不存在"),
    SESSION_NOT_FOUND(40402, "会话不存在或已删除"),
    FORBIDDEN(40301, "无权访问该会话"),
    CONTENT_OFFLINE(40901, "内容已下架"),

    QUOTA_EXCEEDED(42901, "今日对话次数已用完"),

    MODEL_TIMEOUT(50001, "模型响应超时"),
    MODEL_FAILED(50002, "模型暂时无法回答"),
    SYSTEM_ERROR(50000, "系统繁忙，请稍后重试"),

    // 鉴权（与 eyesUser 对齐）
    AUTH_NO_PERMISSION(20000, "权限不足"),
    AUTH_TOKEN_INVALID(20001, "登录状态已失效，请重新登录"),
    AUTH_TOKEN_EXPIRED(20002, "登录已过期，请重新登录"),
    AUTH_FROZEN(20003, "账号被冻结"),
    AUTH_NO_ACCOUNT(20004, "账户不存在"),
    AUTH_BAD_ROLE(20005, "非法角色");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() { return code; }
    public String getMessage() { return message; }
}
