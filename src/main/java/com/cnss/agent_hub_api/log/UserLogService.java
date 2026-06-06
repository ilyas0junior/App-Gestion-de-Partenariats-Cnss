package com.cnss.agent_hub_api.log;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserLogService {

    private final MongoTemplate mongoTemplate;

    public UserLogService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public void logAction(String userId, String action, String details) {
        if (!StringUtils.hasText(userId) || !StringUtils.hasText(action)) return;
        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("user_id", userId);
        doc.put("action", action);
        doc.put("details", details == null ? "" : details);
        doc.put("created_at", Instant.now().toString());
        try {
            mongoTemplate.insert(doc, "user_logs");
        } catch (Exception ignored) {
            // best-effort, same as Node
        }
    }

    public List<Map<String, Object>> listLogs(String action, String userId, String from, String to, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 1000);
        Criteria match = new Criteria();
        if (StringUtils.hasText(action) && !"all".equalsIgnoreCase(action.trim())) {
            match = match.and("action").is(action.trim());
        }
        if (StringUtils.hasText(userId) && !"all".equalsIgnoreCase(userId.trim())) {
            match = match.and("user_id").is(userId.trim());
        }
        String fromIso = parseIsoDateBoundary(from, false);
        String toIso = parseIsoDateBoundary(to, true);
        if (fromIso != null || toIso != null) {
            Criteria dateCriteria = Criteria.where("created_at");
            if (fromIso != null && toIso != null) {
                dateCriteria = dateCriteria.gte(fromIso).lte(toIso);
            } else if (fromIso != null) {
                dateCriteria = dateCriteria.gte(fromIso);
            } else {
                dateCriteria = dateCriteria.lte(toIso);
            }
            match = match.andOperator(dateCriteria);
        }

        List<AggregationOperation> ops = new ArrayList<>();
        ops.add(Aggregation.match(match));
        ops.add(context -> new org.bson.Document("$lookup", new org.bson.Document("from", "users")
                .append("let", new org.bson.Document("uid", new org.bson.Document("$convert",
                        new org.bson.Document("input", "$user_id")
                                .append("to", "objectId")
                                .append("onError", null)
                                .append("onNull", null))))
                .append("pipeline", List.of(
                        new org.bson.Document("$match", new org.bson.Document("$expr",
                                new org.bson.Document("$and", List.of(
                                        new org.bson.Document("$ne", List.of("$$uid", null)),
                                        new org.bson.Document("$eq", List.of("$_id", "$$uid"))
                                )))),
                        new org.bson.Document("$project", new org.bson.Document("email", 1)
                                .append("nickname", 1)
                                .append("full_name", 1))
                ))
                .append("as", "u")));
        ops.add(Aggregation.unwind("u", true));
        ops.add(Aggregation.sort(Sort.by(Sort.Direction.DESC, "created_at")));
        ops.add(Aggregation.limit(safeLimit));
        ops.add(context -> new org.bson.Document("$project", new org.bson.Document("id", new org.bson.Document("$toString", "$_id"))
                .append("userId", "$user_id")
                .append("action", 1)
                .append("details", 1)
                .append("createdAt", "$created_at")
                .append("userEmail", "$u.email")
                .append("userNickname", new org.bson.Document("$ifNull", List.of("$u.nickname", "$u.full_name", "$u.email")))));

        return mongoTemplate.aggregate(Aggregation.newAggregation(ops), "user_logs", Map.class)
                .getMappedResults()
                .stream()
                .map(m -> (Map<String, Object>) m)
                .toList();
    }

    private String parseIsoDateBoundary(String value, boolean endOfDay) {
        if (!StringUtils.hasText(value)) return null;
        try {
            Instant instant = Instant.parse(value.trim());
            return instant.toString();
        } catch (Exception ignored) {
        }
        try {
            java.time.LocalDate d = java.time.LocalDate.parse(value.trim().substring(0, Math.min(10, value.trim().length())));
            if (endOfDay) {
                return d.atTime(23, 59, 59, 999_000_000).toInstant(java.time.ZoneOffset.UTC).toString();
            }
            return d.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toString();
        } catch (Exception e) {
            return null;
        }
    }
}
