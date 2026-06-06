package com.cnss.agent_hub_api;

import com.cnss.agent_hub_api.user.UserDocument;
import com.cnss.agent_hub_api.user.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Minimal auth bridge so existing React app can work while JWT phase is pending.
 */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final UserRepository userRepository;

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String email = body == null ? null : body.get("email");
        String password = body == null ? null : body.get("password");
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            return ResponseEntity.badRequest().body(error("invalid_credentials", "Identifiants invalides."));
        }

        Optional<UserDocument> maybeUser = userRepository.findByEmail(email.trim().toLowerCase());
        if (maybeUser.isEmpty()) {
            return ResponseEntity.badRequest().body(error("invalid_credentials", "Identifiants invalides."));
        }

        UserDocument user = maybeUser.get();
        if (!"approved".equalsIgnoreCase(user.getStatus())) {
            return ResponseEntity.status(403).body(error("account_not_approved", "Votre compte n'est pas encore approuve."));
        }

        if (!StringUtils.hasText(user.getPasswordHash()) || !BCrypt.checkpw(password, user.getPasswordHash())) {
            return ResponseEntity.badRequest().body(error("invalid_credentials", "Identifiants invalides."));
        }

        return ResponseEntity.ok(serializeUser(user));
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(
            @org.springframework.web.bind.annotation.RequestHeader(value = "X-User-Id", required = false) String userId,
            @org.springframework.web.bind.annotation.RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        String resolvedUserId = resolveUserId(userId, authorization);
        if (!StringUtils.hasText(resolvedUserId)) {
            return ResponseEntity.status(401).body(error("not_authenticated", "Non connecte."));
        }

        Optional<UserDocument> maybeUser = userRepository.findById(resolvedUserId);
        if (maybeUser.isEmpty() || !"approved".equalsIgnoreCase(maybeUser.get().getStatus())) {
            return ResponseEntity.status(401).body(error("not_authenticated", "Non connecte."));
        }

        return ResponseEntity.ok(serializeUser(maybeUser.get()));
    }

    private String resolveUserId(String userIdHeader, String authorization) {
        if (StringUtils.hasText(userIdHeader)) return userIdHeader.trim();
        if (!StringUtils.hasText(authorization)) return null;
        if (!authorization.startsWith("Bearer ")) return null;
        String token = authorization.substring("Bearer ".length()).trim();
        if (!StringUtils.hasText(token)) return null;
        if (token.startsWith("uid:")) return token.substring(4);
        return token;
    }

    private Map<String, Object> serializeUser(UserDocument user) {
        String role = normalizeRole(user.getRole());
        boolean isAdmin = "admin".equals(role) || isAdminEmail(user.getEmail());
        boolean canCreate = isAdmin || "editor".equals(role) || "ajouter".equals(role);
        boolean canEdit = isAdmin || "editor".equals(role) || "modifier".equals(role);
        boolean canDelete = isAdmin || "editor".equals(role) || "suppression".equals(role);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", user.getId());
        out.put("email", user.getEmail());
        out.put("fullName", user.getFullName() == null ? "" : user.getFullName());
        out.put("role", role);
        out.put("nickname", user.getNickname() == null ? out.get("fullName") : user.getNickname());
        out.put("companyName", user.getCompanyName());
        out.put("companyId", user.getCompanyId());
        out.put("canCreatePartenariat", canCreate);
        out.put("canEditPartenariat", canEdit);
        out.put("canDeletePartenariat", canDelete);
        // Temporary token format until JWT migration phase.
        out.put("token", "uid:" + user.getId());
        return out;
    }

    private String normalizeRole(String role) {
        if (role == null) return "spectate";
        return switch (role) {
            case "admin", "editor", "spectate", "ajouter", "modifier", "suppression" -> role;
            default -> "spectate";
        };
    }

    private boolean isAdminEmail(String email) {
        return "admin@local".equalsIgnoreCase(email) || "ilyas@local".equalsIgnoreCase(email);
    }

    private Map<String, Object> error(String code, String message) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("code", code);
        out.put("message", message);
        return out;
    }
}
