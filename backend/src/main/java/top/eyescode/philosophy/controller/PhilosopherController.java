package top.eyescode.philosophy.controller;

import com.eyes.eyesAuth.permission.Permission;
import org.springframework.web.bind.annotation.*;
import top.eyescode.philosophy.common.PageResult;
import top.eyescode.philosophy.common.Result;
import top.eyescode.philosophy.service.ContentService;

import java.util.Map;

/**
 * 哲学家内容接口（公开），对齐 api-spec §3.1 / §3.2。
 */
@RestController
@RequestMapping("/api/v1/philosophers")
public class PhilosopherController {

    private final ContentService contentService;

    public PhilosopherController(ContentService contentService) {
        this.contentService = contentService;
    }

    @Permission
    @GetMapping
    public Result<PageResult<Map<String, Object>>> list(
            @RequestParam(required = false) String schoolSlug,
            @RequestParam(required = false) String era,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "recommended") String sort,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        return Result.success(contentService.listPhilosophers(schoolSlug, era, region, keyword, sort, page, pageSize));
    }

    @Permission
    @GetMapping("/{slug}")
    public Result<Map<String, Object>> detail(@PathVariable String slug) {
        return Result.success(contentService.philosopherDetail(slug));
    }
}
