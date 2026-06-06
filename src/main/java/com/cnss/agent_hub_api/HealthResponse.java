package com.cnss.agent_hub_api;
import java.time.Instant;
public record  HealthResponse (
        boolean ok,
        String api,
        String mongo,
        String database,
        String timestamp,
        String code,
        String message
){
    public static HealthResponse up (String database) {
        return new HealthResponse(
                true, "ok", "ok", database, Instant.now().toString(), null, null
        );
    }
    public static HealthResponse mongoDown (String database) {
        return new HealthResponse(
                false, "ok", "down", database, Instant.now().toString(),
                "mongo_unavailable", "MongoDB indisponible."
        );

    }
}
