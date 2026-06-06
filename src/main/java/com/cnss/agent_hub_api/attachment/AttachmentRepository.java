package com.cnss.agent_hub_api.attachment;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AttachmentRepository extends MongoRepository<AttachmentDocument, String> {
    List<AttachmentDocument> findByPartenariatIdOrderByCreatedAtDesc(ObjectId partenariatId);
}
