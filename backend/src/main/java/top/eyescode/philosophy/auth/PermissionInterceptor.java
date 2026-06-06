package top.eyescode.philosophy.auth;

import com.eyes.eyesAuth.context.UserInfoHolder;
import com.eyes.eyesAuth.exception.EyesAuthException;
import com.eyes.eyesAuth.permission.Permission;
import com.eyes.eyesAuth.permission.PermissionEnum;
import com.eyes.eyesAuth.starter.EyesAuthProperties;
import com.eyes.eyesAuth.thrift.TTClientPool;
import com.eyes.eyesAuth.thrift.config.TTSocket;
import com.eyes.eyesAuth.thrift.generate.auth.AuthSingleReturnee;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.lang.reflect.Method;

/**
 * 自定义鉴权拦截器（jakarta.servlet，兼容 Spring Boot 3），替代 starter 的 PermissionAdvice。
 *
 * 行为对齐接入文档 §四 / api-spec §1.2：
 * - 读方法/类上的 {@link Permission}（缺省 NO）。NO 放行；USER/ADMIN 需登录。
 * - auth-type=1（单 token）：用 thrift {@code checkAuthBySingle(token, appId)} 校验，
 *   成功后将 uid/role 注入 {@link UserInfoHolder}，并把续期 token 写回响应头 authorization。
 * - 校验失败抛 {@link EyesAuthException}，由 GlobalExceptionHandler 映射为 20001~20005。
 */
@Component
public class PermissionInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(PermissionInterceptor.class);
    private static final String HEADER_TOKEN = "authorization";

    private final TTClientPool ttClientPool;
    private final EyesAuthProperties props;

    public PermissionInterceptor(TTClientPool ttClientPool, EyesAuthProperties props) {
        this.ttClientPool = ttClientPool;
        this.props = props;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        PermissionEnum required = resolvePermission(handlerMethod);
        if (required == null || required == PermissionEnum.NO) {
            return true; // 公开接口
        }

        String token = request.getHeader(HEADER_TOKEN);
        if (token == null || token.isBlank()) {
            throw new EyesAuthException("Token 缺失");
        }

        AuthSingleReturnee returnee = checkSingle(token);
        long uid = returnee.getUid();
        String role = returnee.getRole();

        // ADMIN 越权校验
        if (required == PermissionEnum.ADMIN && !"ADMIN".equalsIgnoreCase(role)) {
            throw new EyesAuthException("permission denied");
        }

        UserInfoHolder.setUserInfo(uid, role);

        // 单 token 续期回写
        String newToken = returnee.getToken();
        if (newToken != null && !newToken.isBlank()) {
            response.setHeader(HEADER_TOKEN, newToken);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserInfoHolder.removeAll();
    }

    private PermissionEnum resolvePermission(HandlerMethod handlerMethod) {
        Method method = handlerMethod.getMethod();
        Permission p = method.getAnnotation(Permission.class);
        if (p == null) {
            p = handlerMethod.getBeanType().getAnnotation(Permission.class);
        }
        return p == null ? null : p.value();
    }

    /** 调 thrift 校验单 token；失败映射为 EyesAuthException。 */
    private AuthSingleReturnee checkSingle(String token) {
        TTSocket socket = null;
        try {
            socket = ttClientPool.getConnect();
            return socket.getAuthClient().checkAuthBySingle(token, props.getAppId());
        } catch (EyesAuthException e) {
            throw e;
        } catch (Exception e) {
            // thrift 返回的校验失败（TTCustomException）或连接异常
            if (socket != null) {
                ttClientPool.invalidateObject(socket);
                socket = null;
            }
            log.warn("eyesUser token 校验失败: {}", e.getMessage());
            throw new EyesAuthException(e.getMessage() == null ? "token invalid" : e.getMessage());
        } finally {
            if (socket != null) {
                ttClientPool.returnConnection(socket);
            }
        }
    }
}
