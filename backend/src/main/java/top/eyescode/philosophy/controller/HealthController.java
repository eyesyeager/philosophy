package top.eyescode.philosophy.controller;

import com.eyes.eyesAuth.permission.Permission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import top.eyescode.philosophy.common.Result;

import java.util.HashMap;
import java.util.Map;

/**
 * 健康检查（可启动验证）。对齐 api-spec.md §7。
 */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    @Permission
    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new HashMap<>();
        data.put("status", "UP");
        data.put("time", System.currentTimeMillis());
        return Result.success(data);
    }
}
