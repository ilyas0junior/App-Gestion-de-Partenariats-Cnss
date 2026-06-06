package com.cnss.agent_hub_api.auth;

import com.cnss.agent_hub_api.user.UserDocument;
import com.cnss.agent_hub_api.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Optional;
import java.util.Set;

@Service
public class RequestAuthService {
    private static final Set<String> ROLES = Set.of("admin", "editor", "spectate", "ajouter", "modifier", "suppression");

    private final UserRepository userRepository;

    public RequestAuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Optional<RequestUser> resolve(String userIdHeader, String authorizationHeader) {
        String userId = resolveUserId(userIdHeader, authorizationHeader);
        if (!StringUtils.hasText(userId)) {
            return Optional.empty();
        }
        Optional<UserDocument> user = userRepository.findById(userId);
        if (user.isEmpty() || !"approved".equalsIgnoreCase(user.get().getStatus())) {
            return Optional.empty();
        }
        return Optional.of(toRequestUser(user.get()));
    }

    public RequestUser requireUser(String userIdHeader, String authorizationHeader) {
        return resolve(userIdHeader, authorizationHeader)
                .orElseThrow(() -> new IllegalArgumentException("Non connecte."));
    }

    public RequestUser requireAdmin(String userIdHeader, String authorizationHeader) {
        RequestUser ru = requireUser(userIdHeader, authorizationHeader);
        if (!ru.admin()) {
            throw new IllegalArgumentException("Acces reserve aux administrateurs.");
        }
        return ru;
    }

    private RequestUser toRequestUser(UserDocument user) {
        String role = normalizeRole(user.getRole());
        boolean admin = "admin".equals(role) || isAdminEmail(user.getEmail());
        boolean canCreate = admin || "editor".equals(role) || "ajouter".equals(role);
        boolean canEdit = admin || "editor".equals(role) || "modifier".equals(role);
        boolean canDelete = admin || "editor".equals(role) || "suppression".equals(role);
        return new RequestUser(user, admin, canCreate, canEdit, canDelete);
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

    private String normalizeRole(String raw) {
        if (!StringUtils.hasText(raw)) return "spectate";
        String v = raw.trim();
        return ROLES.contains(v) ? v : "spectate";
    }

    private boolean isAdminEmail(String email) {
        return "admin@local".equalsIgnoreCase(email) || "ilyas@local".equalsIgnoreCase(email);
    }
}
