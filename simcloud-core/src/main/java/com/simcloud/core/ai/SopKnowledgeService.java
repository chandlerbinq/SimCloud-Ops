package com.simcloud.core.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.dto.SopCreateRequest;
import com.simcloud.core.dto.SopSearchHit;
import com.simcloud.core.entity.SopKnowledge;
import com.simcloud.core.mapper.SopKnowledgeMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 排障 SOP 知识库与轻量本地混合检索（RAG）服务：
 * - 基于中英文词元 + 字符 2-gram 余弦相似度 + 标签加权召回最相关排障手册
 * - 生产切 PostgreSQL + pgvector 时可直接替换为 vector_cosine_ops 向量索引查询
 */
@Service
public class SopKnowledgeService {

    private final SopKnowledgeMapper sopMapper;

    public SopKnowledgeService(SopKnowledgeMapper sopMapper) {
        this.sopMapper = sopMapper;
    }

    public List<SopKnowledge> listAll() {
        return sopMapper.selectList(new LambdaQueryWrapper<SopKnowledge>().orderByDesc(SopKnowledge::getId));
    }

    public SopKnowledge create(SopCreateRequest req) {
        SopKnowledge sop = new SopKnowledge();
        sop.setTitle(req.title().trim());
        sop.setCategory(req.category().trim().toUpperCase(Locale.ROOT));
        sop.setTags(req.tags() == null ? "" : req.tags().trim());
        sop.setContent(req.content().trim());
        LocalDateTime now = LocalDateTime.now();
        sop.setCreatedAt(now);
        sop.setUpdatedAt(now);
        sopMapper.insert(sop);
        return sop;
    }

    public void delete(Long id) {
        if (sopMapper.selectById(id) == null) {
            throw new BusinessException(404, "知识库文档不存在: id=" + id);
        }
        sopMapper.deleteById(id);
    }

    public List<SopSearchHit> search(String query, int topK) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        int limit = topK <= 0 ? 3 : Math.min(topK, 10);
        Map<String, Double> queryVec = buildTermVector(query);
        String qLower = query.toLowerCase(Locale.ROOT);

        return listAll().stream()
                .map(sop -> {
                    String corpus = sop.getTitle() + " " + sop.getCategory() + " "
                            + (sop.getTags() == null ? "" : sop.getTags()) + " " + sop.getContent();
                    double cosine = cosineSimilarity(queryVec, buildTermVector(corpus));
                    double tagBoost = computeTagBoost(qLower, sop.getTags(), sop.getCategory());
                    double score = Math.min(1.0, Math.round((cosine + tagBoost) * 1000.0) / 1000.0);
                    return new SopSearchHit(sop.getId(), sop.getTitle(), sop.getCategory(), sop.getTags(), sop.getContent(), score);
                })
                .filter(hit -> hit.score() > 0.05)
                .sorted(Comparator.comparingDouble(SopSearchHit::score).reversed())
                .limit(limit)
                .toList();
    }

    private double computeTagBoost(String queryLower, String tags, String category) {
        double boost = 0.0;
        if (category != null && !category.isBlank() && queryLower.contains(category.toLowerCase(Locale.ROOT))) {
            boost += 0.25;
        }
        if (tags != null && !tags.isBlank()) {
            for (String tag : tags.split("[,，\\s]+")) {
                String t = tag.trim().toLowerCase(Locale.ROOT);
                if (t.length() >= 2 && queryLower.contains(t)) {
                    boost += 0.15;
                }
            }
        }
        return Math.min(boost, 0.45);
    }

    private Map<String, Double> buildTermVector(String text) {
        Map<String, Double> vec = new HashMap<>();
        String normalized = text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{IsHan}a-z0-9\\s]", " ");
        // 英文/数字词元
        for (String token : normalized.split("\\s+")) {
            if (token.length() >= 2 && token.matches("[a-z0-9]+")) {
                vec.merge(token, 1.5, Double::sum);
            }
        }
        // 中文字符 2-gram
        String hanOnly = normalized.replaceAll("[^\\p{IsHan}]", "");
        for (int i = 0; i < hanOnly.length() - 1; i++) {
            String bigram = hanOnly.substring(i, i + 2);
            vec.merge(bigram, 1.0, Double::sum);
        }
        return vec;
    }

    private double cosineSimilarity(Map<String, Double> a, Map<String, Double> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (Map.Entry<String, Double> entry : a.entrySet()) {
            double av = entry.getValue();
            normA += av * av;
            Double bv = b.get(entry.getKey());
            if (bv != null) {
                dot += av * bv;
            }
        }
        for (double bv : b.values()) {
            normB += bv * bv;
        }
        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
