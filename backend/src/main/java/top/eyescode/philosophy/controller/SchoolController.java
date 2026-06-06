package top.eyescode.philosophy.controller;

import com.eyes.eyesAuth.permission.Permission;
import org.springframework.web.bind.annotation.*;
import top.eyescode.philosophy.common.Result;
import top.eyescode.philosophy.service.ContentService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 流派内容接口（公开，SEO 预留页），对齐 api-spec §3.5。
 */
@RestController
@RequestMapping("/api/v1/schools")
public class SchoolController {

    private final ContentService contentService;

    public SchoolController(ContentService contentService) {
        this.contentService = contentService;
    }

    @Permission
    @GetMapping
    public Result<Map<String, Object>> list() {
        List<Map<String, Object>> list = contentService.listSchools();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("list", list);
        return Result.success(data);
    }

    @Permission
    @GetMapping("/{slug}")
    public Result<Map<String, Object>> detail(@PathVariable String slug) {
        return Result.success(contentService.schoolDetail(slug));
    }
}
