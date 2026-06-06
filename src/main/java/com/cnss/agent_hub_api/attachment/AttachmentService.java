package com.cnss.agent_hub_api.attachment;

import com.cnss.agent_hub_api.auth.RequestUser;
import com.cnss.agent_hub_api.log.UserLogService;
import com.cnss.agent_hub_api.partenariat.PartenariatDocument;
import com.cnss.agent_hub_api.partenariat.PartenariatService;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AttachmentService {

    private final AttachmentRepository attachmentRepository;
    private final PartenariatService partenariatService;
    private final UserLogService userLogService;

    public AttachmentService(
            AttachmentRepository attachmentRepository,
            PartenariatService partenariatService,
            UserLogService userLogService
    ) {
        this.attachmentRepository = attachmentRepository;
        this.partenariatService = partenariatService;
        this.userLogService = userLogService;
    }

    public List<Map<String, Object>> listForPartenariat(RequestUser user, String partenariatId) {
        PartenariatDocument doc = partenariatService.findAccessible(user, partenariatId)
                .orElseThrow(() -> new IllegalArgumentException("Partenariat non trouve."));
        ObjectId oid = new ObjectId(doc.getId());
        List<AttachmentDocument> rows = attachmentRepository.findByPartenariatIdOrderByCreatedAtDesc(oid);
        List<Map<String, Object>> out = new ArrayList<>();
        for (AttachmentDocument row : rows) {
            out.add(serialize(row));
        }
        return out;
    }

    public Map<String, Object> create(RequestUser user, String partenariatId, Map<String, Object> body) {
        if (!user.canCreatePartenariat() && !user.canEditPartenariat()) {
            throw new IllegalArgumentException("Vous n'avez pas le droit d'ajouter une piece jointe.");
        }
        PartenariatDocument doc = partenariatService.findAccessible(user, partenariatId)
                .orElseThrow(() -> new IllegalArgumentException("Partenariat non trouve."));

        String fileName = trim(body.get("fileName"));
        String fileType = trim(body.get("fileType")).toLowerCase();
        String url = trim(body.get("url"));
        String notes = trim(body.get("notes"));
        Long fileSize = parseFileSize(body.get("fileSize"));

        if (!StringUtils.hasText(fileName)) {
            throw new IllegalArgumentException("Nom du fichier obligatoire.");
        }
        if (!"pdf".equals(fileType) && !"image".equals(fileType)) {
            throw new IllegalArgumentException("Type de fichier invalide.");
        }

        String now = Instant.now().toString();
        AttachmentDocument attachment = new AttachmentDocument();
        attachment.setPartenariatId(new ObjectId(doc.getId()));
        attachment.setFileName(fileName);
        attachment.setFileType(fileType);
        attachment.setFileSize(fileSize);
        attachment.setUrl(url);
        attachment.setNotes(notes);
        attachment.setCreatedBy(user.id());
        attachment.setCreatedAt(now);
        attachment.setUpdatedAt(now);

        AttachmentDocument saved = attachmentRepository.save(attachment);
        userLogService.logAction(
                user.id(),
                "create_attachment",
                fileName + " (" + (doc.getTitre() == null ? partenariatId : doc.getTitre()) + ")"
        );
        return serialize(saved);
    }

    public void delete(RequestUser user, String attachmentId) {
        if (!user.canEditPartenariat() && !user.canDeletePartenariat()) {
            throw new IllegalArgumentException("Vous n'avez pas le droit de supprimer une piece jointe.");
        }
        AttachmentDocument attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new IllegalArgumentException("Piece jointe non trouvee."));
        String partenariatId = attachment.getPartenariatId() == null ? null : attachment.getPartenariatId().toHexString();
        PartenariatDocument doc = partenariatService.findAccessible(user, partenariatId)
                .orElseThrow(() -> new IllegalArgumentException("Acces interdit."));
        attachmentRepository.deleteById(attachmentId);
        userLogService.logAction(
                user.id(),
                "delete_attachment",
                attachment.getFileName() + " (" + (doc.getTitre() == null ? partenariatId : doc.getTitre()) + ")"
        );
    }

    public Map<String, Object> serialize(AttachmentDocument doc) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", doc.getId());
        out.put("partenariatId", doc.getPartenariatId() == null ? null : doc.getPartenariatId().toHexString());
        out.put("fileName", doc.getFileName());
        out.put("fileType", doc.getFileType());
        out.put("fileSize", doc.getFileSize());
        out.put("url", doc.getUrl() == null ? "" : doc.getUrl());
        out.put("notes", doc.getNotes() == null ? "" : doc.getNotes());
        out.put("createdBy", doc.getCreatedBy());
        out.put("createdAt", doc.getCreatedAt());
        return out;
    }

    private Long parseFileSize(Object raw) {
        if (raw == null || "".equals(String.valueOf(raw).trim())) return null;
        try {
            double n = Double.parseDouble(String.valueOf(raw));
            if (!Double.isFinite(n) || n < 0) {
                throw new IllegalArgumentException("Taille de fichier invalide.");
            }
            return (long) n;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Taille de fichier invalide.");
        }
    }

    private String trim(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }
}
