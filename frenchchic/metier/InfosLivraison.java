package frenchchic.metier;

import jakarta.persistence.Embeddable;

/**
 * Regroupe les coordonnées de livraison du client invité.
 * Embarquée dans Commande (pas de table séparée).
 */
@Embeddable
public class InfosLivraison {

    private String nom;
    private String prenom;
    private String telephone;
    private String email;
    private String adresse;

    /** Constructeur vide obligatoire pour JPA. */
    protected InfosLivraison() {}

    public InfosLivraison(String nom, String prenom, String telephone,
                          String email, String adresse) {
        this.nom = nom;
        this.prenom = prenom;
        this.telephone = telephone;
        this.email = email;
        this.adresse = adresse;
    }

    public String getNom()       { return nom; }
    public String getPrenom()    { return prenom; }
    public String getTelephone() { return telephone; }
    public String getEmail()     { return email; }
    public String getAdresse()   { return adresse; }
}