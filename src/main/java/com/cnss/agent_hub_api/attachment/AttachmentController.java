package com.cnss.agent_hub_api.attachment;

import com.cnss.agent_hub_api.auth.RequestAuthService;
import com.cnss.agent_hub_api.auth.RequestUser;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
public class AttachmentController {

    private final RequestAuthService requestAuthService;
    private final AttachmentService attachmentService;

    public AttachmentController(RequestAuthService requestAuthService, AttachmentService attachmentService) {
        this.requestAuthService = requestAuthService;
        this.attachmentService = attachmentService;
    }

    @GetMapping("/api/partenariats/{id}/attachments")
    public ResponseEntity<?> list(
            @PathVariable("id") String partenariatId,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        try {
            RequestUser user = requestAuthService.requireUser(userId, authorization);
            return ResponseEntity.ok(attachmentService.listForPartenariat(user, partenariatId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(statusFor(e)).body(messageBody(e.getMessage()));
        }
    }

    @PostMapping("/api/partenariats/{id}/attachments")
    public ResponseEntity<?> create(
            @PathVariable("id") String partenariatId,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        try {
            RequestUser user = requestAuthService.requireUser(userId, authorization);
            return ResponseEntity.status(201).body(attachmentService.create(user, partenariatId, body));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(statusFor(e)).body(messageBody(e.getMessage()));
        }
    }

    @DeleteMapping("/api/attachments/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        try {
            RequestUser user = requestAuthService.requireUser(userId, authorization);
            attachmentService.delete(user, id);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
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
        if (msg.contains("droit") || "Acces interdit.".equals(msg)) return 403;
        if (msg.contains("non trouve")) return 404;
        return 400;
    }
}
