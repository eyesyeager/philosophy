package top.eyescode.philosophy.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import top.eyescode.philosophy.common.JsonUtil;
import top.eyescode.philosophy.common.PageResult;
import top.eyescode.philosophy.common.ResultCode;
import top.eyescode.philosophy.exception.BizException;
import top.eyescode.philosophy.model.*;
import top.eyescode.philosophy.repository.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 内容只读服务：哲学家 / 议题 / 流派 的列表、筛选、搜索、详情、JSON-LD 组装。
 * 仅返回 status=published 内容；字段名严格对齐 api-spec.md（§三）。
 */
@Service
@Transactional(readOnly = true)
public class ContentService {

    private static final String PUBLISHED = "published";
    private static final int MAX_PAGE_SIZE = 50;
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final CosService cosService;

    private final PhilosopherRepository philosopherRepository;
    private final TopicRepository topicRepository;
    private final SchoolRepository schoolRepository;
    private final PhilosopherQuoteRepository quoteRepository;
    private final PhilosopherSchoolRepository philosopherSchoolRepository;
    private final PhilosopherRecommendedTopicRepository philosopherRecommendedTopicRepository;
    private final TopicSchoolRepository topicSchoolRepository;
    private final TopicRelatedRepository topicRelatedRepository;
    private final TopicRecommendedPhilosopherRepository topicRecommendedPhilosopherRepository;

    public ContentService(PhilosopherRepository philosopherRepository,
                          TopicRepository topicRepository,
                          SchoolRepository schoolRepository,
                          PhilosopherQuoteRepository quoteRepository,
                          PhilosopherSchoolRepository philosopherSchoolRepository,
                          PhilosopherRecommendedTopicRepository philosopherRecommendedTopicRepository,
                          TopicSchoolRepository topicSchoolRepository,
                          TopicRelatedRepository topicRelatedRepository,
                          TopicRecommendedPhilosopherRepository topicRecommendedPhilosopherRepository,
                          CosService cosService) {
        this.philosopherRepository = philosopherRepository;
        this.topicRepository = topicRepository;
        this.schoolRepository = schoolRepository;
        this.quoteRepository = quoteRepository;
        this.philosopherSchoolRepository = philosopherSchoolRepository;
        this.philosopherRecommendedTopicRepository = philosopherRecommendedTopicRepository;
        this.topicSchoolRepository = topicSchoolRepository;
        this.topicRelatedRepository = topicRelatedRepository;
        this.topicRecommendedPhilosopherRepository = topicRecommendedPhilosopherRepository;
        this.cosService = cosService;
    }

    private int normPageSize(Integer pageSize) {
        if (pageSize == null || pageSize <= 0) return DEFAULT_PAGE_SIZE;
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private int normPage(Integer page) {
        return (page == null || page < 1) ? 1 : page;
    }

    private String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private Long schoolIdBySlug(String schoolSlug) {
        if (trimToNull(schoolSlug) == null) return null;
        return schoolRepository.findBySlugAndStatusAndDeletedAtIsNull(schoolSlug, PUBLISHED)
                .map(School::getId).orElse(-1L); // -1 保证查不到
    }

    // ============ 哲学家 ============

    public PageResult<Map<String, Object>> listPhilosophers(String schoolSlug, String era, String region,
                                                            String keyword, String sort, Integer page, Integer pageSize) {
        int p = normPage(page);
        int ps = normPageSize(pageSize);
        Sort sortBy = "era".equalsIgnoreCase(sort)
                ? Sort.by(Sort.Order.asc("birthDeath"))
                : Sort.by(Sort.Order.desc("sortWeight"), Sort.Order.asc("id"));
        Pageable pageable = PageRequest.of(p - 1, ps, sortBy);

        Page<Philosopher> result = philosopherRepository.search(
                schoolIdBySlug(schoolSlug), trimToNull(era), trimToNull(region), trimToNull(keyword), pageable);

        List<Philosopher> phis = result.getContent();
        Map<Long, List<SchoolRef>> schoolMap = loadSchoolsForPhilosophers(
                phis.stream().map(Philosopher::getId).collect(Collectors.toList()));

        List<Map<String, Object>> list = phis.stream()
                .map(phi -> philosopherCard(phi, schoolMap.getOrDefault(phi.getId(), List.of())))
                .collect(Collectors.toList());
        return new PageResult<>(list, result.getTotalElements(), p, ps);
    }

    public Map<String, Object> philosopherDetail(String slug) {
        Philosopher phi = philosopherRepository.findBySlugAndStatusAndDeletedAtIsNull(slug, PUBLISHED)
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND, "哲学家不存在或未发布"));

        List<SchoolRef> schools = loadSchoolsForPhilosophers(List.of(phi.getId()))
                .getOrDefault(phi.getId(), List.of());

        Map<String, Object> data = philosopherCard(phi, schools);
        data.put("bio", phi.getBio());
        data.put("works", JsonUtil.toStringList(phi.getWorks()));

        // 语录
        List<Map<String, Object>> quotes = quoteRepository.findByPhilosopherIdOrderBySortOrderAsc(phi.getId())
                .stream().map(q -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("content", q.getContent());
                    m.put("source", q.getSource());
                    return m;
                }).collect(Collectors.toList());
        data.put("quotes", quotes);

        // 推荐议题
        List<Long> topicIds = philosopherRecommendedTopicRepository
                .findByPhilosopherIdOrderBySortOrderAsc(phi.getId())
                .stream().map(PhilosopherRecommendedTopic::getTopicId).collect(Collectors.toList());
        List<Map<String, Object>> recTopics = new ArrayList<>();
        if (!topicIds.isEmpty()) {
            Map<Long, Topic> topicById = topicRepository
                    .findByIdInAndStatusAndDeletedAtIsNull(topicIds, PUBLISHED)
                    .stream().collect(Collectors.toMap(Topic::getId, t -> t));
            for (Long tid : topicIds) {
                Topic t = topicById.get(tid);
                if (t != null) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("slug", t.getSlug());
                    m.put("title", t.getTitle());
                    recTopics.add(m);
                }
            }
        }
        data.put("recommendedTopics", recTopics);

        // SEO + JSON-LD
        data.put("seo", buildSeo(phi.getSeoTitle(), phi.getSeoDescription(), phi.getOgImageUrl(),
                "/philosophers/" + phi.getSlug()));
        data.put("jsonLd", buildPersonJsonLd(phi));
        return data;
    }

    private Map<String, Object> philosopherCard(Philosopher phi, List<SchoolRef> schools) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", phi.getId());
        m.put("code", phi.getCode());
        m.put("slug", phi.getSlug());
        m.put("nameZh", phi.getNameZh());
        m.put("nameEn", phi.getNameEn());
        m.put("originalName", phi.getOriginalName());
        m.put("avatarUrl", cosService.avatarUrl(phi.getSlug()));
        m.put("avatarAlt", phi.getAvatarAlt());
        m.put("birthDeath", phi.getBirthDeath());
        m.put("countryRegion", phi.getCountryRegion());
        m.put("era", phi.getEra());
        m.put("oneLiner", phi.getOneLiner());
        m.put("schools", schools.stream().map(s -> schoolBrief(s)).collect(Collectors.toList()));
        m.put("thoughtTags", JsonUtil.toStringList(phi.getThoughtTags()));
        m.put("sortWeight", phi.getSortWeight());
        return m;
    }

    // ============ 议题 ============

    public PageResult<Map<String, Object>> listTopics(String schoolSlug, String keyword,
                                                      Integer page, Integer pageSize) {
        int p = normPage(page);
        int ps = normPageSize(pageSize);
        Pageable pageable = PageRequest.of(p - 1, ps,
                Sort.by(Sort.Order.desc("sortWeight"), Sort.Order.asc("id")));
        Page<Topic> result = topicRepository.search(schoolIdBySlug(schoolSlug), trimToNull(keyword), pageable);

        List<Topic> topics = result.getContent();
        Map<Long, List<SchoolRef>> schoolMap = loadSchoolsForTopics(
                topics.stream().map(Topic::getId).collect(Collectors.toList()));

        List<Map<String, Object>> list = topics.stream()
                .map(t -> topicCard(t, schoolMap.getOrDefault(t.getId(), List.of())))
                .collect(Collectors.toList());
        return new PageResult<>(list, result.getTotalElements(), p, ps);
    }

    public Map<String, Object> topicDetail(String slug) {
        Topic topic = topicRepository.findBySlugAndStatusAndDeletedAtIsNull(slug, PUBLISHED)
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND, "议题不存在或未发布"));

        List<SchoolRef> schools = loadSchoolsForTopics(List.of(topic.getId()))
                .getOrDefault(topic.getId(), List.of());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", topic.getId());
        data.put("code", topic.getCode());
        data.put("slug", topic.getSlug());
        data.put("title", topic.getTitle());
        data.put("intro", topic.getIntro());
        data.put("body", topic.getBody());
        data.put("bodyOutline", JsonUtil.toStringList(topic.getBodyOutline()));
        data.put("schools", schools.stream().map(this::schoolBrief).collect(Collectors.toList()));

        // 推荐哲学家（恰好3位，含 oneLiner / avatar）
        List<Long> phiIds = topicRecommendedPhilosopherRepository
                .findByTopicIdOrderBySortOrderAsc(topic.getId())
                .stream().map(TopicRecommendedPhilosopher::getPhilosopherId).collect(Collectors.toList());
        List<Map<String, Object>> recPhis = new ArrayList<>();
        if (!phiIds.isEmpty()) {
            Map<Long, Philosopher> phiById = philosopherRepository
                    .findByIdInAndStatusAndDeletedAtIsNull(phiIds, PUBLISHED)
                    .stream().collect(Collectors.toMap(Philosopher::getId, x -> x));
            for (Long pid : phiIds) {
                Philosopher phi = phiById.get(pid);
                if (phi != null) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", phi.getId());
                    m.put("slug", phi.getSlug());
                    m.put("nameZh", phi.getNameZh());
                    m.put("avatarUrl", cosService.avatarUrl(phi.getSlug()));
                    m.put("oneLiner", phi.getOneLiner());
                    recPhis.add(m);
                }
            }
        }
        data.put("recommendedPhilosophers", recPhis);
        data.put("seoKeywords", JsonUtil.toStringList(topic.getSeoKeywords()));

        // 相关议题
        List<Long> relatedIds = topicRelatedRepository.findByTopicIdOrderBySortOrderAsc(topic.getId())
                .stream().map(TopicRelated::getRelatedTopicId).collect(Collectors.toList());
        List<Map<String, Object>> related = new ArrayList<>();
        if (!relatedIds.isEmpty()) {
            Map<Long, Topic> relById = topicRepository
                    .findByIdInAndStatusAndDeletedAtIsNull(relatedIds, PUBLISHED)
                    .stream().collect(Collectors.toMap(Topic::getId, x -> x));
            for (Long rid : relatedIds) {
                Topic rt = relById.get(rid);
                if (rt != null) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("slug", rt.getSlug());
                    m.put("title", rt.getTitle());
                    related.add(m);
                }
            }
        }
        data.put("relatedTopics", related);

        data.put("seo", buildSeo(topic.getSeoTitle(), topic.getSeoDescription(), topic.getOgImageUrl(),
                "/topics/" + topic.getSlug()));
        data.put("jsonLd", buildArticleJsonLd(topic));
        return data;
    }

    private Map<String, Object> topicCard(Topic t, List<SchoolRef> schools) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("code", t.getCode());
        m.put("slug", t.getSlug());
        m.put("title", t.getTitle());
        m.put("intro", t.getIntro());
        m.put("schools", schools.stream().map(this::schoolBrief).collect(Collectors.toList()));

        // 推荐哲学家简要（slug + nameZh）
        List<Long> phiIds = topicRecommendedPhilosopherRepository.findByTopicIdOrderBySortOrderAsc(t.getId())
                .stream().map(TopicRecommendedPhilosopher::getPhilosopherId).collect(Collectors.toList());
        List<Map<String, Object>> recPhis = new ArrayList<>();
        if (!phiIds.isEmpty()) {
            Map<Long, Philosopher> phiById = philosopherRepository
                    .findByIdInAndStatusAndDeletedAtIsNull(phiIds, PUBLISHED)
                    .stream().collect(Collectors.toMap(Philosopher::getId, x -> x));
            for (Long pid : phiIds) {
                Philosopher phi = phiById.get(pid);
                if (phi != null) {
                    Map<String, Object> rm = new LinkedHashMap<>();
                    rm.put("slug", phi.getSlug());
                    rm.put("nameZh", phi.getNameZh());
                    recPhis.add(rm);
                }
            }
        }
        m.put("recommendedPhilosophers", recPhis);
        m.put("seoKeywords", JsonUtil.toStringList(t.getSeoKeywords()));
        m.put("sortWeight", t.getSortWeight());
        return m;
    }

    // ============ 流派 ============

    public List<Map<String, Object>> listSchools() {
        return schoolRepository.findByStatusAndDeletedAtIsNullOrderBySortWeightDesc(PUBLISHED)
                .stream().map(s -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("slug", s.getSlug());
                    m.put("nameZh", s.getNameZh());
                    m.put("nameEn", s.getNameEn());
                    m.put("description", s.getDescription());
                    m.put("philosopherCount", s.getPhilosopherCount());
                    m.put("topicCount", s.getTopicCount());
                    return m;
                }).collect(Collectors.toList());
    }

    public Map<String, Object> schoolDetail(String slug) {
        School s = schoolRepository.findBySlugAndStatusAndDeletedAtIsNull(slug, PUBLISHED)
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND, "流派不存在或未发布"));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", s.getId());
        data.put("slug", s.getSlug());
        data.put("nameZh", s.getNameZh());
        data.put("nameEn", s.getNameEn());
        data.put("description", s.getDescription());
        data.put("era", s.getEra());
        data.put("region", s.getRegion());
        data.put("philosopherCount", s.getPhilosopherCount());
        data.put("topicCount", s.getTopicCount());

        // 关联哲学家
        List<Long> phiIds = philosopherSchoolRepository.findBySchoolId(s.getId())
                .stream().map(PhilosopherSchool::getPhilosopherId).collect(Collectors.toList());
        List<Map<String, Object>> phiList = new ArrayList<>();
        if (!phiIds.isEmpty()) {
            for (Philosopher phi : philosopherRepository.findByIdInAndStatusAndDeletedAtIsNull(phiIds, PUBLISHED)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("slug", phi.getSlug());
                m.put("nameZh", phi.getNameZh());
                m.put("avatarUrl", cosService.avatarUrl(phi.getSlug()));
                m.put("oneLiner", phi.getOneLiner());
                phiList.add(m);
            }
        }
        data.put("philosophers", phiList);

        // 关联议题
        List<Long> topicIds = topicSchoolRepository.findBySchoolId(s.getId())
                .stream().map(TopicSchool::getTopicId).collect(Collectors.toList());
        List<Map<String, Object>> topicList = new ArrayList<>();
        if (!topicIds.isEmpty()) {
            for (Topic t : topicRepository.findByIdInAndStatusAndDeletedAtIsNull(topicIds, PUBLISHED)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("slug", t.getSlug());
                m.put("title", t.getTitle());
                m.put("intro", t.getIntro());
                topicList.add(m);
            }
        }
        data.put("topics", topicList);

        data.put("seo", buildSeo(s.getSeoTitle(), s.getSeoDescription(), null, "/schools/" + s.getSlug()));
        Map<String, Object> jsonLd = new LinkedHashMap<>();
        jsonLd.put("@context", "https://schema.org");
        jsonLd.put("@type", "DefinedTermSet");
        jsonLd.put("name", s.getNameZh());
        jsonLd.put("description", s.getDescription());
        data.put("jsonLd", jsonLd);
        return data;
    }

    // ============ 公共组装 ============

    private Map<String, Object> schoolBrief(SchoolRef s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("slug", s.slug);
        m.put("nameZh", s.nameZh);
        m.put("nameEn", s.nameEn);
        return m;
    }

    private Map<String, Object> buildSeo(String title, String description, String ogImageUrl, String canonicalPath) {
        Map<String, Object> seo = new LinkedHashMap<>();
        seo.put("title", title);
        seo.put("description", description);
        seo.put("ogImageUrl", ogImageUrl);
        seo.put("canonical", canonicalPath);
        return seo;
    }

    private Map<String, Object> buildPersonJsonLd(Philosopher phi) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("@context", "https://schema.org");
        m.put("@type", "Person");
        m.put("name", phi.getNameZh());
        m.put("alternateName", phi.getNameEn());
        m.put("description", phi.getOneLiner());
        m.put("image", cosService.avatarUrl(phi.getSlug()));
        return m;
    }

    private Map<String, Object> buildArticleJsonLd(Topic t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("@context", "https://schema.org");
        m.put("@type", "Article");
        m.put("headline", t.getTitle());
        m.put("description", t.getIntro());
        return m;
    }

    // 批量加载哲学家所属流派
    private Map<Long, List<SchoolRef>> loadSchoolsForPhilosophers(List<Long> phiIds) {
        if (phiIds.isEmpty()) return Map.of();
        List<PhilosopherSchool> rels = philosopherSchoolRepository.findByPhilosopherIdIn(phiIds);
        return groupSchools(rels, PhilosopherSchool::getPhilosopherId, PhilosopherSchool::getSchoolId);
    }

    // 批量加载议题所属流派
    private Map<Long, List<SchoolRef>> loadSchoolsForTopics(List<Long> topicIds) {
        if (topicIds.isEmpty()) return Map.of();
        List<TopicSchool> rels = topicSchoolRepository.findByTopicIdIn(topicIds);
        return groupSchools(rels, TopicSchool::getTopicId, TopicSchool::getSchoolId);
    }

    private <T> Map<Long, List<SchoolRef>> groupSchools(List<T> rels,
                                                       java.util.function.Function<T, Long> ownerFn,
                                                       java.util.function.Function<T, Long> schoolFn) {
        Set<Long> schoolIds = rels.stream().map(schoolFn).collect(Collectors.toSet());
        Map<Long, SchoolRef> schoolRefById = schoolRepository.findByIdInAndDeletedAtIsNull(new ArrayList<>(schoolIds))
                .stream().collect(Collectors.toMap(School::getId,
                        s -> new SchoolRef(s.getSlug(), s.getNameZh(), s.getNameEn())));
        Map<Long, List<SchoolRef>> result = new HashMap<>();
        for (T rel : rels) {
            Long owner = ownerFn.apply(rel);
            SchoolRef ref = schoolRefById.get(schoolFn.apply(rel));
            if (ref != null) {
                result.computeIfAbsent(owner, k -> new ArrayList<>()).add(ref);
            }
        }
        return result;
    }

    /** 内部轻量结构。 */
    private static final class SchoolRef {
        final String slug;
        final String nameZh;
        final String nameEn;
        SchoolRef(String slug, String nameZh, String nameEn) {
            this.slug = slug;
            this.nameZh = nameZh;
            this.nameEn = nameEn;
        }
    }
}
