package top.eyescode.philosophy.controller;

import com.eyes.eyesAuth.context.UserInfoHolder;
import com.eyes.eyesAuth.permission.Permission;
import com.eyes.eyesAuth.permission.PermissionEnum;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import top.eyescode.philosophy.common.PageResult;
import top.eyescode.philosophy.common.Result;
import top.eyescode.philosophy.dto.CreateSessionReq;
import top.eyescode.philosophy.dto.UpdateSessionReq;
import top.eyescode.philosophy.service.SessionService;

import java.util.Map;

/**
 * 会话管理接口（需登录），对齐 api-spec §四。
 */
@RestController
@RequestMapping("/api/v1/sessions")
public class SessionController {

    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @Permission(PermissionEnum.USER)
    @PostMapping
    public Result<Map<String, Object>> create(@RequestBody @Valid CreateSessionReq req) {
        return Result.success(sessionService.createSession(UserInfoHolder.getUserId(), req));
    }

    @Permission(PermissionEnum.USER)
    @GetMapping
    public Result<PageResult<Map<String, Object>>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "false") Boolean includeDeleted,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        return Result.success(sessionService.listSessions(
                UserInfoHolder.getUserId(), keyword, includeDeleted, page, pageSize));
    }

    @Permission(PermissionEnum.USER)
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(sessionService.sessionDetail(UserInfoHolder.getUserId(), id));
    }

    @Permission(PermissionEnum.USER)
    @PatchMapping("/{id}")
    public Result<Map<String, Object>> update(@PathVariable Long id, @RequestBody UpdateSessionReq req) {
        return Result.success(sessionService.updateSession(UserInfoHolder.getUserId(), id, req));
    }

    @Permission(PermissionEnum.USER)
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(@PathVariable Long id) {
        return Result.success(sessionService.deleteSession(UserInfoHolder.getUserId(), id));
    }
}
