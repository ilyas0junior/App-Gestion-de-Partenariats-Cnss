package com.cnss.agent_hub_api.log;

import com.cnss.agent_hub_api.auth.RequestAuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/logs")
public class LogController {

    private final RequestAuthService requestAuthService;
    private final UserLogService userLogService;

    public LogController(RequestAuthService requestAuthService, UserLogService userLogService) {
        this.requestAuthService = requestAuthService;
        this.userLogService = userLogService;
    }

    @GetMapping
    public ResponseEntity<?> list(
            @RequestHeader(value = "X-User-Id", required = false) String headerUserId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false, defaultValue = "500") int limit
    ) {
        try {
            requestAuthService.requireAdmin(headerUserId, authorization);
            List<Map<String, Object>> logs = userLogService.listLogs(action, userId, from, to, limit);
            return ResponseEntity.ok(logs);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(403).body(error("forbidden", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(error("logs_load_failed", "Erreur chargement des logs"));
        }
    }

    private Map<String, Object> error(String code, String message) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("code", code);
        out.put("message", message);
        return out;
    }
}
