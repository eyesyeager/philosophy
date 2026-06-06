package top.eyescode.philosophy.controller;

import com.eyes.eyesAuth.permission.Permission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import top.eyescode.philosophy.common.Result;
import top.eyescode.philosophy.config.ConfigService;

import java.util.Map;

/**
 * 配置下发接口。对齐 api-spec.md §2.1。
 * 前端启动时拉取 is_frontend=1 的配置，禁止前端硬编码业务参数。
 */
@RestController
@RequestMapping("/api/v1/config")
public class ConfigController {

    private final ConfigService configService;

    public ConfigController(ConfigService configService) {
        this.configService = configService;
    }

    @Permission
    @GetMapping("/frontend")
    public Result<Map<String, Object>> frontend() {
        return Result.success(configService.getFrontendConfig());
    }
}
