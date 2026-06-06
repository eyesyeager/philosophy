package top.eyescode.philosophy.config;

import com.eyes.eyesAuth.starter.EyesAuthProperties;
import com.eyes.eyesAuth.thrift.TTClientPool;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * eyesUser 鉴权装配（自管，兼容 Spring Boot 3）。
 *
 * 背景：eyesAuth-spring-boot-starter 1.1.0 的 PermissionAdvice/WebHelper 仍编译绑定 javax.servlet，
 * 在 Spring Boot 3（jakarta.servlet）下运行时抛 NoSuchMethodError，其自动配置也仅经 spring.factories
 * 注册（Boot3 不再加载）。因此本工程：
 *  - 复用 starter 的 {@code TTClientPool} / {@code AuthService.Client.checkAuthBySingle}（纯 thrift，无 servlet 依赖）
 *    与 {@code UserInfoHolder}（纯 ThreadLocal）；
 *  - 自行实现 {@link top.eyescode.philosophy.auth.PermissionInterceptor}（jakarta.servlet）替代 PermissionAdvice，
 *    使 {@code @Permission} 鉴权在 Boot3 下正确生效。
 *
 * 该兼容性问题已上报 @架构师（见交付说明）。
 */
@Configuration
public class EyesAuthConfig {

    /** 绑定 eyes-auth.* 配置（app-id / auth-type / thrift.host / thrift.port）。 */
    @Bean
    @ConfigurationProperties(prefix = "eyes-auth")
    public EyesAuthProperties eyesAuthProperties() {
        return new EyesAuthProperties();
    }

    /** thrift 连接池（自行 init），供拦截器调用 token 校验。 */
    @Bean(destroyMethod = "")
    public TTClientPool ttClientPool(EyesAuthProperties props) {
        TTClientPool pool = new TTClientPool(props);
        pool.init();
        return pool;
    }
}
