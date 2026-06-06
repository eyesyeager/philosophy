package top.eyescode.philosophy.service;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.region.Region;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import top.eyescode.philosophy.config.CosProperties;

import java.net.URL;
import java.util.Date;

/**
 * COS 立绘/图片能力。
 * - secret 配置后初始化 COS 客户端，生成带签名的临时访问 URL（有效期 24h）。
 * - secret 未配置时仅做 URL 拼装（优雅降级，不阻塞启动）。
 */
@Service
public class CosService {

    private static final Logger log = LoggerFactory.getLogger(CosService.class);

    /** 签名 URL 有效期：24 小时（毫秒） */
    private static final long URL_EXPIRE_MS = 24L * 3600 * 1000;

    private final CosProperties props;
    private final COSClient cosClient;

    public CosService(CosProperties props) {
        this.props = props;
        if (props.isConfigured()) {
            COSCredentials cred = new BasicCOSCredentials(props.getSecretId(), props.getSecretKey());
            ClientConfig clientConfig = new ClientConfig(new Region(props.getRegion()));
            this.cosClient = new COSClient(cred, clientConfig);
            log.info("COS 已配置（签名模式）: bucket={}, region={}", props.getBucket(), props.getRegion());
        } else {
            this.cosClient = null;
            log.info("COS secret 未配置，仅做 URL 拼装（降级），不影响启动");
        }
    }

    /** 获取对象的访问 URL（已配置密钥时返回带签名的临时 URL，否则拼接普通 URL）。 */
    public String objectUrl(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) {
            return null;
        }
        if (objectKey.startsWith("http://") || objectKey.startsWith("https://")) {
            return objectKey;
        }
        String key = objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;

        if (cosClient != null) {
            try {
                Date expiration = new Date(System.currentTimeMillis() + URL_EXPIRE_MS);
                URL signed = cosClient.generatePresignedUrl(props.getBucket(), key, expiration);
                return signed.toString();
            } catch (Exception e) {
                log.warn("生成 COS 签名 URL 失败，回退到普通 URL: key={}, error={}", key, e.getMessage());
            }
        }

        String base = props.getBaseUrl();
        if (base == null || base.isBlank()) {
            base = "https://" + props.getBucket() + ".cos." + props.getRegion() + ".myqcloud.com";
        }
        return base.replaceAll("/+$", "") + "/" + key;
    }

    /** 哲学家立绘 URL（约定 avatars/{slug}.png）。 */
    public String avatarUrl(String slug) {
        return objectUrl("avatars/" + slug + ".png");
    }
}
