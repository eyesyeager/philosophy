package top.eyescode.philosophy.checker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 启动时连接验证：
 * - 数据库连接必须可用（连接池初始化 + SELECT 1），不可用则中止启动（红线）。
 * - Redis 连接做心跳检测；不可用仅告警不阻断启动（运行时按 KD-03 保守降级）。
 */
@Component
public class DatabaseConnectionChecker implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConnectionChecker.class);

    private final DataSource dataSource;
    private final StringRedisTemplate redisTemplate;

    public DatabaseConnectionChecker(DataSource dataSource, StringRedisTemplate redisTemplate) {
        this.dataSource = dataSource;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        checkDatabase();
        checkRedis();
    }

    private void checkDatabase() {
        try (Connection conn = dataSource.getConnection();
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT 1")) {
            if (rs.next()) {
                log.info("数据库连接验证成功: {}", conn.getMetaData().getURL());
            }
        } catch (SQLException e) {
            log.error("数据库连接失败，服务启动中止，请检查 application.yml 数据源配置", e);
            throw new IllegalStateException("无法连接数据库", e);
        }
    }

    private void checkRedis() {
        try {
            String pong = redisTemplate.getConnectionFactory().getConnection().ping();
            log.info("Redis 连接验证成功: ping={}", pong);
        } catch (Exception e) {
            log.warn("Redis 连接不可用（不阻断启动，风控将按保守策略降级）: {}", e.getMessage());
        }
    }
}
