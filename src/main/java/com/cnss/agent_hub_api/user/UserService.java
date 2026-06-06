package com.cnss.agent_hub_api.user;

import com.cnss.agent_hub_api.company.Company;
import com.cnss.agent_hub_api.company.CompanyRepository;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class UserService {
    private static final Set<String> ROLES = Set.of("admin", "editor", "spectate", "ajouter", "modifier", "suppression");

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final MongoTemplate mongoTemplate;

    public UserService(
            UserRepository userRepository,
            CompanyRepository companyRepository,
            MongoTemplate mongoTemplate
    ) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public List<Map<String, Object>> listUsers() {
        List<UserDocument> users = userRepository.findAll();
        users.sort((a, b) -> safe(a.getEmail()).compareToIgnoreCase(safe(b.getEmail())));
        List<Map<String, Object>> out = new ArrayList<>();
        for (UserDocument user : users) {
            out.add(serializeUser(user));
        }
        return out;
    }

    public List<Map<String, Object>> listPendingUsers() {
        Query q = new Query(Criteria.where("status").is("pending"));
        List<UserDocument> users = mongoTemplate.find(q, UserDocument.class, "users");
        users.sort((a, b) -> safe(a.getEmail()).compareToIgnoreCase(safe(b.getEmail())));
        List<Map<String, Object>> out = new ArrayList<>();
        for (UserDocument user : users) {
            out.add(serializeUser(user));
        }
        return out;
    }

    public Map<String, Object> createUser(Map<String, Object> payload) {
        String email = normalizeEmail(getString(payload, "email"));
        String password = getString(payload, "password");
        String fullName = getString(payload, "fullName");
        String role = normalizeRole(getString(payload, "role"));
        String nickname = normalizeNickname(getString(payload, "nickname"), fullName, email);
        String companyId = getString(payload, "companyId");
        String companyName = getString(payload, "companyName");

        if (!StringUtils.hasText(email) || !StringUtils.hasText(password) || !StringUtils.hasText(fullName)) {
            throw new IllegalArgumentException("Champs obligatoires: email, mot de passe, nom complet.");
        }
        if (password.length() < 6) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 6 caracteres.");
        }
        if (userRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("Cet email est deja utilise.");
        }

        CompanyInfo company = resolveCompany(companyId, companyName);

        UserDocument doc = new UserDocument();
        doc.setEmail(email);
        doc.setFullName(fullName.trim());
        doc.setPasswordHash(BCrypt.hashpw(password, BCrypt.gensalt(10)));
        doc.setRole(role);
        doc.setNickname(nickname);
        doc.setStatus("approved");
        doc.setCompanyId(company.id());
        doc.setCompanyName(company.name());
        doc.setCreatedAt(Instant.now().toString());
        doc.setUpdatedAt(Instant.now().toString());
        UserDocument saved = userRepository.save(doc);

        Object partenariats = payload.get("partenariatIds");
        if (partenariats instanceof List<?> ids && !ids.isEmpty()) {
            setUserPartenariats(saved.getId(), castStringList(ids));
        }

        return serializeUser(saved);
    }

    public Map<String, Object> updateUser(String userId, Map<String, Object> payload) {
        UserDocument user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable."));

        if (payload.containsKey("status")) {
            String status = getString(payload, "status");
            if (!List.of("pending", "approved", "rejected").contains(status)) {
                throw new IllegalArgumentException("Statut invalide.");
            }
            user.setStatus(status);
        }

        if (payload.containsKey("role")) {
            user.setRole(normalizeRole(getString(payload, "role")));
        }

        if (payload.containsKey("nickname")) {
            user.setNickname(normalizeNickname(getString(payload, "nickname"), user.getFullName(), user.getEmail()));
        }

        if (payload.containsKey("companyId")) {
            String companyId = getString(payload, "companyId");
            if (!StringUtils.hasText(companyId)) {
                user.setCompanyId(null);
                user.setCompanyName(null);
            } else {
                CompanyInfo company = resolveCompany(companyId, null);
                user.setCompanyId(company.id());
                user.setCompanyName(company.name());
            }
        }

        user.setUpdatedAt(Instant.now().toString());
        UserDocument saved = userRepository.save(user);
        return serializeUser(saved);
    }

    public Map<String, Object> setUserPartenariats(String userId, List<String> partenariatIds) {
        UserDocument user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable."));
        if (!StringUtils.hasText(user.getCompanyName())) {
            throw new IllegalArgumentException("Utilisateur sans entreprise.");
        }

        List<Object> ids = new ArrayList<>();
        for (String id : partenariatIds) {
            if (!StringUtils.hasText(id)) continue;
            String trimmed = id.trim();
            if (ObjectId.isValid(trimmed)) ids.add(new ObjectId(trimmed));
            else ids.add(trimmed);
        }
        if (ids.isEmpty()) {
            return Map.of("ok", true, "count", 0);
        }

        Query query = new Query(Criteria.where("_id").in(ids));
        Update update = new Update()
                .set("company_name", user.getCompanyName())
                .set("updated_at", Instant.now().toString());
        var result = mongoTemplate.updateMulti(query, update, "partenariats");
        return Map.of("ok", true, "count", result.getModifiedCount());
    }

    private CompanyInfo resolveCompany(String companyId, String companyName) {
        if (StringUtils.hasText(companyId)) {
            Company c = companyRepository.findById(companyId.trim())
                    .orElseThrow(() -> new IllegalArgumentException("Entreprise introuvable."));
            return new CompanyInfo(c.getId(), c.getName());
        }
        if (StringUtils.hasText(companyName)) {
            String wanted = companyName.trim();
            Optional<Company> byName = companyRepository.findByNameIgnoreCase(wanted);
            if (byName.isPresent()) return new CompanyInfo(byName.get().getId(), byName.get().getName());
            return new CompanyInfo(null, wanted);
        }
        return new CompanyInfo(null, null);
    }

    private Map<String, Object> serializeUser(UserDocument user) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", user.getId());
        out.put("email", user.getEmail());
        out.put("fullName", safe(user.getFullName()));
        out.put("role", normalizeRole(user.getRole()));
        out.put("nickname", normalizeNickname(user.getNickname(), user.getFullName(), user.getEmail()));
        out.put("companyName", user.getCompanyName());
        out.put("companyId", user.getCompanyId());
        out.put("status", StringUtils.hasText(user.getStatus()) ? user.getStatus() : "approved");
        out.put("createdAt", user.getCreatedAt());
        out.put("lastLogin", findLastLogin(user.getId()));
        return out;
    }

    private String findLastLogin(String userId) {
        Query q = new Query(Criteria.where("user_id").is(userId).and("action").is("login"));
        q.with(Sort.by(Sort.Direction.DESC, "created_at"));
        q.limit(1);
        Map<?, ?> row = mongoTemplate.findOne(q, Map.class, "user_logs");
        if (row == null) return null;
        Object createdAt = row.get("created_at");
        return createdAt == null ? null : String.valueOf(createdAt);
    }

    private String normalizeEmail(String raw) {
        if (!StringUtils.hasText(raw)) return raw;
        return raw.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeRole(String raw) {
        if (!StringUtils.hasText(raw)) return "spectate";
        String v = raw.trim();
        return ROLES.contains(v) ? v : "spectate";
    }

    private String normalizeNickname(String rawNickname, String fullName, String email) {
        if (StringUtils.hasText(rawNickname)) return rawNickname.trim();
        if (StringUtils.hasText(fullName)) return fullName.trim();
        return safe(email);
    }

    private String getString(Map<String, Object> body, String key) {
        if (body == null) return null;
        Object v = body.get(key);
        return v == null ? null : String.valueOf(v);
    }

    private List<String> castStringList(List<?> values) {
        List<String> out = new ArrayList<>();
        for (Object v : values) {
            if (v != null) out.add(String.valueOf(v));
        }
        return out;
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private record CompanyInfo(String id, String name) {}
}
