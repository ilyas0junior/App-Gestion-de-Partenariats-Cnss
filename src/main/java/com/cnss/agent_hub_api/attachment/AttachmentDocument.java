package com.cnss.agent_hub_api.attachment;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "attachments")
public class AttachmentDocument {

    @Id
    private String id;

    @Field("partenariat_id")
    private ObjectId partenariatId;

    @Field("file_name")
    private String fileName;

    @Field("file_type")
    private String fileType;

    @Field("file_size")
    private Long fileSize;

    private String url;

    private String notes;

    @Field("created_by")
    private String createdBy;

    @Field("created_at")
    private String createdAt;

    @Field("updated_at")
    private String updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public ObjectId getPartenariatId() { return partenariatId; }
    public void setPartenariatId(ObjectId partenariatId) { this.partenariatId = partenariatId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
