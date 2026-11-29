package com.example.volunteermatch.models;

public class Participant {

    private String uid;
    private String nomComplet;
    private String ville;
    private String telephone;
    private String photoUrl;
    private String interets;

    public Participant() {
    }

    public Participant(String uid, String nomComplet, String ville) {
        this.uid = uid;
        this.nomComplet = nomComplet;
        this.ville = ville;
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getNomComplet() { return nomComplet; }
    public void setNomComplet(String nomComplet) { this.nomComplet = nomComplet; }

    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public String getInterets() { return interets; }
    public void setInterets(String interets) { this.interets = interets; }
}