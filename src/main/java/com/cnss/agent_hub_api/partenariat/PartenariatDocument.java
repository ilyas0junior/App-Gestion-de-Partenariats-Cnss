package com.cnss.agent_hub_api.partenariat;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "partenariats")
public class PartenariatDocument {

    @Id
    private String id;

    private String titre;

    @Field("type_partenariat")
    private String typePartenariat;

    private String nature;

    private String domaine;

    @Field("entite_cnss")
    private String entiteCnss;

    @Field("entite_concernee")
    private String entiteConcernee;

    private String partenaire;

    @Field("date_debut")
    private String dateDebut;

    @Field("date_fin")
    private String dateFin;

    @Field("date_prise_effet")
    private String datePriseEffet;

    private String statut;

    private String description;

    @Field("created_by")
    private String createdBy;

    @Field("company_name")
    private String companyName;

    @Field("created_at")
    private String createdAt;

    @Field("updated_at")
    private String updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getTypePartenariat() { return typePartenariat; }
    public void setTypePartenariat(String typePartenariat) { this.typePartenariat = typePartenariat; }
    public String getNature() { return nature; }
    public void setNature(String nature) { this.nature = nature; }
    public String getDomaine() { return domaine; }
    public void setDomaine(String domaine) { this.domaine = domaine; }
    public String getEntiteCnss() { return entiteCnss; }
    public void setEntiteCnss(String entiteCnss) { this.entiteCnss = entiteCnss; }
    public String getEntiteConcernee() { return entiteConcernee; }
    public void setEntiteConcernee(String entiteConcernee) { this.entiteConcernee = entiteConcernee; }
    public String getPartenaire() { return partenaire; }
    public void setPartenaire(String partenaire) { this.partenaire = partenaire; }
    public String getDateDebut() { return dateDebut; }
    public void setDateDebut(String dateDebut) { this.dateDebut = dateDebut; }
    public String getDateFin() { return dateFin; }
    public void setDateFin(String dateFin) { this.dateFin = dateFin; }
    public String getDatePriseEffet() { return datePriseEffet; }
    public void setDatePriseEffet(String datePriseEffet) { this.datePriseEffet = datePriseEffet; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
