package top.eyescode.philosophy.ai;

/**
 * 流式回调。HunyuanClient 在读取流的过程中回调本接口。
 */
public interface StreamCallback {

    /** 收到一个增量文本片段。 */
    void onDelta(String delta);

    /** 流正常结束（收到 [DONE]）。 */
    void onComplete();

    /**
     * 流异常结束。
     * @param code    业务错误码（50001 超时 / 50002 失败）
     * @param message 错误信息
     */
    void onError(int code, String message);

    /**
     * 编排循环检测是否应中止（用户中断 / 角色越界重试）。
     * @return true 表示请求停止读取并关闭连接。
     */
    boolean shouldStop();
}
