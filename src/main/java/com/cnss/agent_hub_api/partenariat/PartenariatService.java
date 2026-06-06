package com.cnss.agent_hub_api.partenariat;

import com.cnss.agent_hub_api.auth.RequestUser;
import com.cnss.agent_hub_api.log.UserLogService;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class PartenariatService {

    private final PartenariatRepository partenariatRepository;
    private final MongoTemplate mongoTemplate;
    private final UserLogService userLogService;

    public PartenariatService(
            PartenariatRepository partenariatRepository,
            MongoTemplate mongoTemplate,
            UserLogService userLogService
    ) {
        this.partenariatRepository = partenariatRepository;
        this.mongoTemplate = mongoTemplate;
        this.userLogService = userLogService;
    }

    public List<Map<String, Object>> list(RequestUser user) {
        Query q = new Query(scopeFilter(user)).with(Sort.by(Sort.Direction.DESC, "created_at"));
        List<PartenariatDocument> rows = mongoTemplate.find(q, PartenariatDocument.class, "partenariats");
        List<Map<String, Object>> out = new ArrayList<>();
        for (PartenariatDocument row : rows) {
            out.add(serialize(row));
        }
        return out;
    }

    public Optional<PartenariatDocument> findAccessible(RequestUser user, String id) {
        if (!ObjectId.isValid(id)) return Optional.empty();
        Optional<PartenariatDocument> doc = partenariatRepository.findById(id);
        if (doc.isEmpty() || !canAccess(user, doc.get())) {
            return Optional.empty();
        }
        return doc;
    }

    public Map<String, Object> create(RequestUser user, Map<String, Object> body) {
        if (!user.canCreatePartenariat()) {
            throw new IllegalArgumentException("Vous n'avez pas le droit de creer un partenariat.");
        }
        String titre = trim(body.get("titre"));
        String typePartenariat = trim(body.get("type_partenariat"));
        String nature = trim(body.get("nature"));
        String domaine = trim(body.get("domaine"));
        String entiteCnss = trim(body.get("entite_cnss"));
        String partenaire = trim(body.get("partenaire"));
        String statut = trim(body.get("statut"));

        if (!StringUtils.hasText(titre) || !StringUtils.hasText(typePartenariat) || !StringUtils.hasText(nature)
                || !StringUtils.hasText(domaine) || !StringUtils.hasText(entiteCnss)
                || !StringUtils.hasText(partenaire) || !StringUtils.hasText(statut)) {
            throw new IllegalArgumentException("Champs obligatoires manquants.");
        }

        String dateDebut = nullableString(body.get("date_debut"));
        String dateFin = nullableString(body.get("date_fin"));
        String datePriseEffet = nullableString(body.get("date_prise_effet"));
        validateDates(dateDebut, dateFin, datePriseEffet);

        String company = resolveCompanyForCreate(user, body);
        if (existsByTitreAndCompany(titre, company, null)) {
            throw new IllegalArgumentException("Un partenariat avec ce titre existe deja.");
        }

        String now = Instant.now().toString();
        PartenariatDocument doc = new PartenariatDocument();
        doc.setTitre(titre);
        doc.setTypePartenariat(typePartenariat);
        doc.setNature(nature);
        doc.setDomaine(domaine);
        doc.setEntiteCnss(entiteCnss);
        doc.setEntiteConcernee(nullableString(body.get("entite_concernee")));
        doc.setPartenaire(partenaire);
        doc.setDateDebut(dateDebut);
        doc.setDateFin(dateFin);
        doc.setDatePriseEffet(datePriseEffet);
        doc.setStatut(statut);
        doc.setDescription(nullableString(body.get("description")));
        doc.setCreatedBy(user.id());
        doc.setCompanyName(company);
        doc.setCreatedAt(now);
        doc.setUpdatedAt(now);

        PartenariatDocument saved = partenariatRepository.save(doc);
        userLogService.logAction(user.id(), "create_partenariat", titre);
        return serialize(saved);
    }

    public Map<String, Object> update(RequestUser user, String id, Map<String, Object> body) {
        if (!user.canEditPartenariat()) {
            throw new IllegalArgumentException("Vous n'avez pas le droit de modifier un partenariat.");
        }
        PartenariatDocument existing = partenariatRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Non trouve"));
        if (!canAccess(user, existing)) {
            throw new IllegalArgumentException("Acces interdit.");
        }

        String titre = body.containsKey("titre") ? trim(body.get("titre")) : existing.getTitre();
        String typePartenariat = body.containsKey("type_partenariat") ? trim(body.get("type_partenariat")) : existing.getTypePartenariat();
        String nature = body.containsKey("nature") ? trim(body.get("nature")) : existing.getNature();
        String domaine = body.containsKey("domaine") ? trim(body.get("domaine")) : existing.getDomaine();
        String entiteCnss = body.containsKey("entite_cnss") ? trim(body.get("entite_cnss")) : existing.getEntiteCnss();
        String partenaire = body.containsKey("partenaire") ? trim(body.get("partenaire")) : existing.getPartenaire();
        String statut = body.containsKey("statut") ? trim(body.get("statut")) : existing.getStatut();
        String dateDebut = body.containsKey("date_debut") ? nullableString(body.get("date_debut")) : existing.getDateDebut();
        String dateFin = body.containsKey("date_fin") ? nullableString(body.get("date_fin")) : existing.getDateFin();
        String datePriseEffet = body.containsKey("date_prise_effet")
                ? nullableString(body.get("date_prise_effet"))
                : existing.getDatePriseEffet();
        String description = body.containsKey("description") ? nullableString(body.get("description")) : existing.getDescription();

        String companyName = existing.getCompanyName();
        if (user.admin() && body.containsKey("company_name")) {
            companyName = normalizeCompany(body.get("company_name"));
        }

        validateDates(dateDebut, dateFin, datePriseEffet);
        if (existsByTitreAndCompany(titre, companyName, id)) {
            throw new IllegalArgumentException("Un partenariat avec ce titre existe deja pour cette entreprise.");
        }

        String now = Instant.now().toString();
        existing.setTitre(titre);
        existing.setTypePartenariat(typePartenariat);
        existing.setNature(nature);
        existing.setDomaine(domaine);
        existing.setEntiteCnss(entiteCnss);
        existing.setEntiteConcernee(body.containsKey("entite_concernee") ? nullableString(body.get("entite_concernee")) : existing.getEntiteConcernee());
        existing.setPartenaire(partenaire);
        existing.setDateDebut(dateDebut);
        existing.setDateFin(dateFin);
        existing.setDatePriseEffet(datePriseEffet);
        existing.setStatut(statut);
        existing.setDescription(description);
        existing.setCompanyName(companyName);
        if (existing.getCreatedBy() != null) {
            existing.setCreatedBy(String.valueOf(existing.getCreatedBy()));
        }
        existing.setUpdatedAt(now);

        PartenariatDocument saved = partenariatRepository.save(existing);
        userLogService.logAction(user.id(), "update_partenariat", existing.getTitre() + " (id: " + id + ")");
        return serialize(saved);
    }

    public void delete(RequestUser user, String id) {
        if (!user.canDeletePartenariat()) {
            throw new IllegalArgumentException("Vous n'avez pas le droit de supprimer un partenariat.");
        }
        PartenariatDocument existing = partenariatRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Non trouve"));
        if (!canAccess(user, existing)) {
            throw new IllegalArgumentException("Acces interdit.");
        }
        String titre = existing.getTitre();
        partenariatRepository.deleteById(id);
        userLogService.logAction(user.id(), "delete_partenariat", (titre == null ? id : titre) + " (id: " + id + ")");
    }

    public Map<String, Object> serialize(PartenariatDocument doc) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", doc.getId());
        out.put("titre", doc.getTitre());
        out.put("type_partenariat", doc.getTypePartenariat());
        out.put("nature", doc.getNature());
        out.put("domaine", doc.getDomaine());
        out.put("entite_cnss", doc.getEntiteCnss());
        out.put("entite_concernee", doc.getEntiteConcernee());
        out.put("partenaire", doc.getPartenaire());
        out.put("date_debut", doc.getDateDebut());
        out.put("date_fin", doc.getDateFin());
        out.put("date_prise_effet", doc.getDatePriseEffet());
        out.put("statut", doc.getStatut());
        out.put("description", doc.getDescription());
        out.put("company_name", doc.getCompanyName());
        out.put("created_by", doc.getCreatedBy() != null ? String.valueOf(doc.getCreatedBy()) : "user_name");
        out.put("created_at", doc.getCreatedAt());
        out.put("updated_at", doc.getUpdatedAt());
        return out;
    }

    private Criteria scopeFilter(RequestUser user) {
        if (user.admin()) {
            return new Criteria();
        }
        String company = user.companyName();
        if (StringUtils.hasText(company)) {
            return Criteria.where("company_name").is(company);
        }
        return Criteria.where("created_by").is(user.id());
    }

    private boolean canAccess(RequestUser user, PartenariatDocument doc) {
        if (user.admin()) return true;
        if (user.id().equals(String.valueOf(doc.getCreatedBy()))) return true;
        String company = user.companyName();
        return StringUtils.hasText(company) && company.equals(String.valueOf(doc.getCompanyName()));
    }

    private String resolveCompanyForCreate(RequestUser user, Map<String, Object> body) {
        String company = user.companyName();
        if (user.admin() && body.containsKey("company_name")) {
            company = normalizeCompany(body.get("company_name"));
        }
        return StringUtils.hasText(company) ? company : null;
    }

    private String normalizeCompany(Object raw) {
        if (raw == null) return null;
        String v = String.valueOf(raw).trim();
        return StringUtils.hasText(v) ? v : null;
    }

    private boolean existsByTitreAndCompany(String titre, String company, String excludeId) {
        Criteria c = Criteria.where("titre").is(titre);
        if (company == null) {
            c = c.and("company_name").is(null);
        } else {
            c = c.and("company_name").is(company);
        }
        if (StringUtils.hasText(excludeId)) {
            c = c.and("_id").ne(new ObjectId(excludeId));
        }
        return mongoTemplate.exists(new Query(c), PartenariatDocument.class, "partenariats");
    }

    private void validateDates(String dateDebut, String dateFin, String datePriseEffet) {
        if (StringUtils.hasText(dateDebut) && StringUtils.hasText(dateFin) && dateFin.compareTo(dateDebut) < 0) {
            throw new IllegalArgumentException("La date de fin ne peut pas etre anterieure a la date de debut.");
        }
        if (StringUtils.hasText(dateDebut) && StringUtils.hasText(datePriseEffet) && datePriseEffet.compareTo(dateDebut) < 0) {
            throw new IllegalArgumentException("La date de prise d'effet ne peut pas etre anterieure a la date de debut.");
        }
    }

    private String trim(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }

    private String nullableString(Object v) {
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        return StringUtils.hasText(s) ? s : null;
    }
}
