package com.cnss.agent_hub_api.option;

import com.cnss.agent_hub_api.auth.RequestAuthService;
import com.cnss.agent_hub_api.auth.RequestUser;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/options")
public class OptionController {

    private final RequestAuthService requestAuthService;
    private final OptionService optionService;

    public OptionController(RequestAuthService requestAuthService, OptionService optionService) {
        this.requestAuthService = requestAuthService;
        this.optionService = optionService;
    }

    @GetMapping
    public ResponseEntity<?> list(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        try {
            requestAuthService.requireUser(userId, authorization);
            return ResponseEntity.ok(optionService.listActive());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(401).body(messageBody(e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> create(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        try {
            requestAuthService.requireAdmin(userId, authorization);
            String category = body == null ? "" : String.valueOf(body.getOrDefault("category", "")).trim();
            String label = body == null ? "" : String.valueOf(body.getOrDefault("label", "")).trim();
            return ResponseEntity.status(201).body(optionService.create(category, label));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(statusFor(e)).body(messageBody(e.getMessage()));
        }
    }

    @PatchMapping("/{id}")
    public ResponseEntity<?> update(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        try {
            requestAuthService.requireAdmin(userId, authorization);
            String label = body == null ? "" : String.valueOf(body.getOrDefault("label", "")).trim();
            return ResponseEntity.ok(optionService.updateLabel(id, label));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(statusFor(e)).body(messageBody(e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        try {
            requestAuthService.requireAdmin(userId, authorization);
            optionService.deactivate(id);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            if (e.getMessage() != null && e.getMessage().contains("non trouvee")) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.status(statusFor(e)).build();
        }
    }

    private Map<String, Object> messageBody(String message) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("message", message);
        return out;
    }

    private int statusFor(IllegalArgumentException e) {
        String msg = e.getMessage() == null ? "" : e.getMessage();
        if ("Non connecte.".equals(msg)) return 401;
        if (msg.contains("administrateurs")) return 403;
        if (msg.contains("non trouvee")) return 404;
        return 400;
    }
}
