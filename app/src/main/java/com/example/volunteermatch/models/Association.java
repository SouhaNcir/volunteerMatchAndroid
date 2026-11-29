package com.example.volunteermatch.models;

import java.util.Date;

public class Association {

    private String uid;
    private String nom;
    private String ville;
    private String logoUrl;
    private String slogan;
    private String description;
    private String domainesAction;
    private String emailContact;
    private String telephone;
    private String siteWeb;
    private Date createdAt;

    public Association() {
    }

    public Association(String uid, String nom, String ville) {
        this.uid = uid;
        this.nom = nom;
        this.ville = ville;
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }

    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }

    public String getSlogan() { return slogan; }
    public void setSlogan(String slogan) { this.slogan = slogan; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getDomainesAction() { return domainesAction; }
    public void setDomainesAction(String domainesAction) { this.domainesAction = domainesAction; }

    public String getEmailContact() { return emailContact; }
    public void setEmailContact(String emailContact) { this.emailContact = emailContact; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public String getSiteWeb() { return siteWeb; }
    public void setSiteWeb(String siteWeb) { this.siteWeb = siteWeb; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
}