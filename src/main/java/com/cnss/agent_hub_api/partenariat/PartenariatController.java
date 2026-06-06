package com.cnss.agent_hub_api.partenariat;

import com.cnss.agent_hub_api.auth.RequestAuthService;
import com.cnss.agent_hub_api.auth.RequestUser;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/partenariats")
public class PartenariatController {

    private final RequestAuthService requestAuthService;
    private final PartenariatService partenariatService;

    public PartenariatController(RequestAuthService requestAuthService, PartenariatService partenariatService) {
        this.requestAuthService = requestAuthService;
        this.partenariatService = partenariatService;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        try {
            RequestUser user = requestAuthService.requireUser(userId, authorization);
            return ResponseEntity.ok(partenariatService.list(user));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(401).build();
        }
    }

    @PostMapping
    public ResponseEntity<?> create(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        try {
            RequestUser user = requestAuthService.requireUser(userId, authorization);
            return ResponseEntity.status(201).body(partenariatService.create(user, body));
        } catch (IllegalArgumentException e) {
            return mapError(e);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        try {
            RequestUser user = requestAuthService.requireUser(userId, authorization);
            return ResponseEntity.ok(partenariatService.update(user, id, body));
        } catch (IllegalArgumentException e) {
            return mapError(e);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        try {
            RequestUser user = requestAuthService.requireUser(userId, authorization);
            partenariatService.delete(user, id);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            if ("Non trouve".equals(e.getMessage())) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.status(statusFor(e)).build();
        }
    }

    private ResponseEntity<Map<String, Object>> mapError(IllegalArgumentException e) {
        String msg = e.getMessage() == null ? "Erreur." : e.getMessage();
        int status = statusFor(e);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", msg);
        return ResponseEntity.status(status).body(body);
    }

    private int statusFor(IllegalArgumentException e) {
        String msg = e.getMessage() == null ? "" : e.getMessage();
        if ("Non connecte.".equals(msg)) return 401;
        if (msg.contains("droit") || "Acces interdit.".equals(msg)) return 403;
        if ("Non trouve".equals(msg) || msg.contains("non trouve")) return 404;
        return 400;
    }
}
