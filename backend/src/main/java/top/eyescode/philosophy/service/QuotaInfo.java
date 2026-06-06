package top.eyescode.philosophy.service;

/**
 * 配额信息（对齐 api-spec Quota）。
 */
public class QuotaInfo {
    private final int used;
    private final int limit;
    private final int remaining;

    public QuotaInfo(int used, int limit) {
        this.used = used;
        this.limit = limit;
        this.remaining = Math.max(limit - used, 0);
    }

    public int getUsed() { return used; }
    public int getLimit() { return limit; }
    public int getRemaining() { return remaining; }
}
