package com.example.volunteermatch.models;

import java.util.Date;

public class User {

    // Valeurs possibles du champ "role" (utilisées partout dans l'app)
    public static final String ROLE_PARTICIPANT = "participant";
    public static final String ROLE_ASSOCIATION = "association";

    private String uid;
    private String email;
    private String role;
    private Date createdAt;

    // Constructeur vide : obligatoire pour Firestore
    public User() {
    }

    public User(String uid, String email, String role, Date createdAt) {
        this.uid = uid;
        this.email = email;
        this.role = role;
        this.createdAt = createdAt;
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
}