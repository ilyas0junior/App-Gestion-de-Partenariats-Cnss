package com.cnss.agent_hub_api.option;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class OptionService {

    public static final Set<String> CATEGORIES = Set.of("type_partenariat", "nature", "domaine");

    private final PartenariatOptionRepository optionRepository;
    private final MongoTemplate mongoTemplate;

    public OptionService(PartenariatOptionRepository optionRepository, MongoTemplate mongoTemplate) {
        this.optionRepository = optionRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public List<Map<String, Object>> listActive() {
        Query q = new Query(Criteria.where("active").ne(false))
                .with(Sort.by(
                        Sort.Order.asc("category"),
                        Sort.Order.asc("order"),
                        Sort.Order.asc("label")
                ));
        List<PartenariatOptionDocument> rows = mongoTemplate.find(q, PartenariatOptionDocument.class, "partenariat_options");
        List<Map<String, Object>> out = new ArrayList<>();
        for (PartenariatOptionDocument row : rows) {
            out.add(serialize(row));
        }
        return out;
    }

    public Map<String, Object> create(String category, String label) {
        if (!CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("Categorie invalide.");
        }
        if (!StringUtils.hasText(label)) {
            throw new IllegalArgumentException("Libelle obligatoire.");
        }
        String trimmedLabel = label.trim();
        String baseValue = slugify(trimmedLabel);
        if (!StringUtils.hasText(baseValue)) {
            throw new IllegalArgumentException("Libelle invalide.");
        }

        List<PartenariatOptionDocument> existing = optionRepository.findByCategoryAndValue(category, baseValue);
        if (!existing.isEmpty()) {
            PartenariatOptionDocument row = existing.get(0);
            if (row.getActive() == null || row.getActive()) {
                throw new IllegalArgumentException("Cette option existe deja.");
            }
            row.setLabel(trimmedLabel);
            row.setActive(true);
            row.setUpdatedAt(Instant.now().toString());
            return serialize(optionRepository.save(row));
        }

        String now = Instant.now().toString();
        int nextOrder = nextOrderForCategory(category);
        PartenariatOptionDocument doc = new PartenariatOptionDocument();
        doc.setCategory(category);
        doc.setValue(baseValue);
        doc.setLabel(trimmedLabel);
        doc.setActive(true);
        doc.setOrder(nextOrder);
        doc.setCreatedAt(now);
        doc.setUpdatedAt(now);
        return serialize(optionRepository.save(doc));
    }

    public Map<String, Object> updateLabel(String id, String label) {
        if (!StringUtils.hasText(label)) {
            throw new IllegalArgumentException("Libelle obligatoire.");
        }
        PartenariatOptionDocument row = optionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Option non trouvee."));
        row.setLabel(label.trim());
        row.setUpdatedAt(Instant.now().toString());
        return serialize(optionRepository.save(row));
    }

    public void deactivate(String id) {
        PartenariatOptionDocument row = optionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Option non trouvee."));
        row.setActive(false);
        row.setUpdatedAt(Instant.now().toString());
        optionRepository.save(row);
    }

    public Map<String, Object> serialize(PartenariatOptionDocument doc) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", doc.getId());
        out.put("category", doc.getCategory());
        out.put("value", doc.getValue());
        out.put("label", doc.getLabel());
        out.put("active", doc.getActive() == null || doc.getActive());
        out.put("order", doc.getOrder() == null ? 0 : doc.getOrder());
        return out;
    }

    private int nextOrderForCategory(String category) {
        Query q = new Query(Criteria.where("category").is(category))
                .with(Sort.by(Sort.Direction.DESC, "order"))
                .limit(1);
        List<PartenariatOptionDocument> rows = mongoTemplate.find(q, PartenariatOptionDocument.class, "partenariat_options");
        if (rows.isEmpty() || rows.get(0).getOrder() == null) return 0;
        return rows.get(0).getOrder() + 1;
    }

    static String slugify(String label) {
        String normalized = Normalizer.normalize(label.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        normalized = normalized.replace("&", " et ");
        normalized = normalized.replaceAll("[^a-z0-9]+", "_");
        normalized = normalized.replaceAll("^_+|_+$", "");
        return normalized;
    }
}
