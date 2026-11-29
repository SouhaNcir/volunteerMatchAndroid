package com.example.volunteermatch.models;

import java.util.Date;

public class ContactMessage {

    private String id;
    private String nom;
    private String prenom;
    private String email;
    private String message;
    private Date createdAt;

    public ContactMessage() {
    }

    public ContactMessage(String nom, String prenom, String email, String message, Date createdAt) {
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.message = message;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
}