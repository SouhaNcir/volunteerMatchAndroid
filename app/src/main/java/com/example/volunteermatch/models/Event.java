package com.example.volunteermatch.models;

import java.util.Date;
import java.io.Serializable;

public class Event implements Serializable{

    private String id;
    private String titre;
    private String imageUrl;
    private String description;
    private Date date;
    private String heureDebut;
    private String heureFin;
    private String lieu;
    private String categorie;
    private String associationId;
    private String associationNom;
    private int nombrePlaces;
    private int placesRestantes;
    private int heuresBenevolat;

    public Event() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Date getDate() { return date; }
    public void setDate(Date date) { this.date = date; }

    public String getHeureDebut() { return heureDebut; }
    public void setHeureDebut(String heureDebut) { this.heureDebut = heureDebut; }

    public String getHeureFin() { return heureFin; }
    public void setHeureFin(String heureFin) { this.heureFin = heureFin; }

    public String getLieu() { return lieu; }
    public void setLieu(String lieu) { this.lieu = lieu; }

    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }

    public String getAssociationId() { return associationId; }
    public void setAssociationId(String associationId) { this.associationId = associationId; }

    public String getAssociationNom() { return associationNom; }
    public void setAssociationNom(String associationNom) { this.associationNom = associationNom; }

    public int getNombrePlaces() { return nombrePlaces; }
    public void setNombrePlaces(int nombrePlaces) { this.nombrePlaces = nombrePlaces; }

    public int getPlacesRestantes() { return placesRestantes; }
    public void setPlacesRestantes(int placesRestantes) { this.placesRestantes = placesRestantes; }

    public int getHeuresBenevolat() { return heuresBenevolat; }
    public void setHeuresBenevolat(int heuresBenevolat) { this.heuresBenevolat = heuresBenevolat; }
}