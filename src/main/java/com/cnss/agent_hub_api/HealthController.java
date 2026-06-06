package com.cnss.agent_hub_api;

import org.bson.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final MongoTemplate mongoTemplate;
    private final String databaseName;

    public HealthController(
            MongoTemplate mongoTemplate,
            @Value("${spring.data.mongodb.uri}") String mongoUri
    ) {
        this.mongoTemplate = mongoTemplate;
        this.databaseName = extractDbName(mongoUri);
    }

    @GetMapping("/health")
    public ResponseEntity<HealthResponse> health() {
        try {
            mongoTemplate.getDb().runCommand(new Document("ping", 1));
            return ResponseEntity.ok(HealthResponse.up(databaseName));
        } catch (Exception e) {
            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(HealthResponse.mongoDown(databaseName));
        }
    }

    /** smiya dyal la table */
    private static String extractDbName(String uri) {
        int slash = uri.lastIndexOf('/');
        if (slash < 0 || slash == uri.length() - 1) {
            return "agent_hub";
        }
        String path = uri.substring(slash + 1);
        int q = path.indexOf('?');
        return q >= 0 ? path.substring(0, q) : path;
    }
}