package top.eyescode.philosophy.controller;

import com.eyes.eyesAuth.permission.Permission;
import org.springframework.web.bind.annotation.*;
import top.eyescode.philosophy.common.PageResult;
import top.eyescode.philosophy.common.Result;
import top.eyescode.philosophy.service.ContentService;

import java.util.Map;

/**
 * 议题内容接口（公开），对齐 api-spec §3.3 / §3.4。
 */
@RestController
@RequestMapping("/api/v1/topics")
public class TopicController {

    private final ContentService contentService;

    public TopicController(ContentService contentService) {
        this.contentService = contentService;
    }

    @Permission
    @GetMapping
    public Result<PageResult<Map<String, Object>>> list(
            @RequestParam(required = false) String schoolSlug,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        return Result.success(contentService.listTopics(schoolSlug, keyword, page, pageSize));
    }

    @Permission
    @GetMapping("/{slug}")
    public Result<Map<String, Object>> detail(@PathVariable String slug) {
        return Result.success(contentService.topicDetail(slug));
    }
}
