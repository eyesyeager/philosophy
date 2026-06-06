package top.eyescode.philosophy.exception;

import com.eyes.eyesAuth.exception.EyesAuthException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import top.eyescode.philosophy.common.Result;
import top.eyescode.philosophy.common.ResultCode;

/**
 * 全局异常处理：
 * - EyesAuthException → 映射到 20000~20005，使前端拦截器识别并跳登录（对齐接入文档 §4.6）
 * - BizException → 业务码
 * - 参数校验 → 40001
 * - 其它 → 50000
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(EyesAuthException.class)
    public Result<?> handleAuth(EyesAuthException e) {
        // starter 抛出鉴权异常，统一映射；如能从 message 精确解析可细分 20002/20003 等，默认 20001
        int code = mapAuthCode(e.getMessage());
        log.warn("eyesAuth rejected: code={}, msg={}", code, e.getMessage());
        return Result.fail(code, e.getMessage());
    }

    @ExceptionHandler(BizException.class)
    public Result<?> handleBiz(BizException e) {
        return Result.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<?> handleValidation(Exception e) {
        String msg = ResultCode.PARAM_INVALID.getMessage();
        if (e instanceof MethodArgumentNotValidException ex) {
            var fieldError = ex.getBindingResult().getFieldError();
            if (fieldError != null && fieldError.getDefaultMessage() != null) {
                msg = fieldError.getDefaultMessage();
            }
        }
        return Result.fail(ResultCode.PARAM_INVALID.getCode(), msg);
    }

    @ExceptionHandler(Exception.class)
    public Result<?> handleOther(Exception e) {
        log.error("unhandled exception", e);
        return Result.fail(ResultCode.SYSTEM_ERROR);
    }

    /**
     * 简单映射：默认 20001（Token 非法）。后端实现阶段可根据 starter 的具体异常类型/消息细化。
     */
    private int mapAuthCode(String message) {
        if (message == null) {
            return ResultCode.AUTH_TOKEN_INVALID.getCode();
        }
        String m = message.toLowerCase();
        if (m.contains("expire")) return ResultCode.AUTH_TOKEN_EXPIRED.getCode();
        if (m.contains("frozen")) return ResultCode.AUTH_FROZEN.getCode();
        if (m.contains("not exist") || m.contains("account")) return ResultCode.AUTH_NO_ACCOUNT.getCode();
        if (m.contains("role")) return ResultCode.AUTH_BAD_ROLE.getCode();
        if (m.contains("permission")) return ResultCode.AUTH_NO_PERMISSION.getCode();
        return ResultCode.AUTH_TOKEN_INVALID.getCode();
    }
}
